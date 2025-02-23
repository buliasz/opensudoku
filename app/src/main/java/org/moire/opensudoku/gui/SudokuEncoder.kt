/*
 * This file is part of Open Sudoku - an open-source Sudoku game.
 * Copyright (C) 2025-2025 by Open Sudoku authors.
 *
 * This program is free software: you can redistribute it and/or modify it under the terms of the GNU General Public License as published by the
 * Free Software Foundation, either version 3 of the License, or (at your option) any later version.
 *
 * This program is distributed in the hope that it will be useful, but WITHOUT ANY WARRANTY; without even the implied warranty of MERCHANTABILITY or
 * FITNESS FOR A PARTICULAR PURPOSE.  See the GNU General Public License for more details.
 *
 * You should have received a copy of the GNU General Public License along with this program.  If not, see <https://www.gnu.org/licenses/>.
 */

package org.moire.opensudoku.gui

import org.moire.opensudoku.game.SudokuBoard
import java.math.BigInteger
import kotlin.Array
import kotlin.plus

val base62codes = "0123456789ABCDEFGHIJKLMNOPQRSTUVWXYZabcdefghijklmnopqrstuvwxyz".toCharArray()
val base62values = base62codes.associateWith { code -> base62codes.indexOf(code) }
val bi62 = 62.toBigInteger()

val BigInteger.base62: String get() {
	var tmpBI = this
	var ret = ""
	while (tmpBI > 0.toBigInteger()) {
		ret = base62codes[(tmpBI % bi62).toInt()] + ret
		tmpBI /= bi62
	}
	return ret
}

fun String.base62ToBigInteger(): BigInteger {
	var bi = 0.toBigInteger()
	this.forEach { code -> bi = bi * bi62 + base62values[code]!!.toBigInteger() }
	return bi
}

class SudokuEncoder() {
	class Value(val digit: Int) {
		val possiblePlacements: Array<Array<Boolean>> = Array(9) { Array(9) { true } }
		var possiblePlacementsCount = 81

		fun reserveCell(rowIndex: Int, columnIndex: Int) {
			if (possiblePlacements[rowIndex][columnIndex]) {
				possiblePlacements[rowIndex][columnIndex] = false
				possiblePlacementsCount -= 1
			}
		}

		fun reserveRow(rowIndex: Int) {
			for (columnIndex in 0..8) {
				reserveCell(rowIndex, columnIndex)
			}
		}

		fun reserveColumn(columnIndex: Int) {
			for (rowIndex in 0..8) {
				reserveCell(rowIndex, columnIndex)
			}
		}

		fun reserveBox(rowBy3: Int, columnBy3: Int) {
			for (rowIndex in rowBy3*3..rowBy3*3+2) {
				for (columnIndex in columnBy3*3..columnBy3*3+2) {
					reserveCell(rowIndex, columnIndex)
				}
			}
		}

		private fun reserveAllCellsAbove(row: Int, column: Int) {
			for (rowIndex in 0..row - 1) {
				for (columnIndex in 0..8) {
					reserveCell(rowIndex, columnIndex)
				}
			}
			for (columnIndex in 0..column) {
				reserveCell(row, columnIndex)
			}
		}

		fun reserveDependedAreas(row: Int, column: Int) {
			reserveRow(row)
			reserveColumn(column)
			reserveBox(row / 3, column / 3)
			reserveAllCellsAbove(row, column)
		}

		// 1-based index (0 is reserved for no more of this digit situation)
		fun rowColToPossiblePlacement(targetRowIndex: Int, targetColumnIndex: Int): Int {
			var possibleIndex = 0
			for (rowIndex in 0..8) {
				for (columnIndex in 0..8) {
					if (!possiblePlacements[rowIndex][columnIndex] ) continue
					possibleIndex += 1
					if (rowIndex == targetRowIndex && columnIndex == targetColumnIndex) return possibleIndex
				}
			}
			throw IllegalArgumentException("It is not a solvable Sudoku")
		}

		fun possiblePlacementToRowCol(possiblePlacement: Int): Pair<Int, Int> {
			var possibleIndex = 0
			for (rowIndex in 0..8) {
				for (columnIndex in 0..8) {
					if (!possiblePlacements[rowIndex][columnIndex] ) continue
					possibleIndex += 1
					if (possibleIndex == possiblePlacement) return Pair(rowIndex, columnIndex)
				}
			}
			throw IllegalArgumentException("It is not a solvable Sudoku")
		}
	}

	val values: Array<Value> = arrayOf(Value(1), Value(2), Value(3), Value(4), Value(5), Value(6), Value(7), Value(8), Value(9))

	fun reserveDependentCells(currentValue: Value, rowIndex: Int, columnIndex: Int) {
		// prevent all visible cells from being used by the current digit
		currentValue.reserveDependedAreas(rowIndex, columnIndex)
		// prevent the same cell from being used by the other digits
		values.forEach { v-> v.reserveCell(rowIndex, columnIndex) }
	}

	fun encode(board: SudokuBoard): String {
		val workingBoard = board.copyOriginal()
		var encodedBI: BigInteger = 0.toBigInteger()
		var multiplier: BigInteger = 1.toBigInteger()

		for (value in values) {
			var numberOfCellsWithThisDigitPlaced = 0
			do {
				val currentCell = workingBoard.getFirstCell(value.digit)?.apply {
					this.value = 0 // set to 0 to skip it one on the next loop
					encodedBI += value.rowColToPossiblePlacement(rowIndex, columnIndex).toBigInteger() * multiplier
				}
				multiplier *= (value.possiblePlacementsCount + 1).toBigInteger()
				currentCell?.apply { reserveDependentCells(value, rowIndex, columnIndex) }
				numberOfCellsWithThisDigitPlaced += 1
			} while (currentCell != null && numberOfCellsWithThisDigitPlaced < 9)
		}
		return encodedBI.base62
	}

	fun decode(encodedBase62: String): String {
		var remainingEncodedBI = encodedBase62.base62ToBigInteger()
		val placedDigits = Array(81) {0}
		for (value in values) {
			for (placement in 1..9) {
				val divider = (value.possiblePlacementsCount + 1).toBigInteger()
				val possiblePlacement = (remainingEncodedBI % divider).toInt()
				remainingEncodedBI /= divider
				if (possiblePlacement == 0) {
					break // no more of this digit, continue with the next one
				}
				val (rowInd, colInd) = value.possiblePlacementToRowCol(possiblePlacement)
				reserveDependentCells(value, rowInd, colInd)
				placedDigits[rowInd * 9 + colInd] = value.digit
			}
		}
		return placedDigits.joinToString("")
	}
}
