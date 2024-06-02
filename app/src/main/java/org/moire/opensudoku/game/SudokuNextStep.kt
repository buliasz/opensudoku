/*
 * This file is part of Open Sudoku - an open-source Sudoku game.
 * Copyright (C) 2009-2023 by original authors.
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU General Public License as published by
 * the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 *
 * This program is distributed in the hope that it will be useful,
 * but WITHOUT ANY WARRANTY; without even the implied warranty of
 * MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE.  See the
 * GNU General Public License for more details.
 *
 * You should have received a copy of the GNU General Public License
 * along with this program.  If not, see <https://www.gnu.org/licenses/>.
 */

package org.moire.opensudoku.game

/**
 * enum class for the base types of a house
 *
 * a house could be:
 * 		- cells in a row
 * 		- cells in a column
 * 		- cells in a box (or sector)
 */
enum class HouseTypes(val value: Int) {
	ROW(0), COL(1), BOX(3);

	fun houseName(): String {
		val names = arrayOf("row","column","box")
		return names[this.ordinal]
	}

	private fun houseShortcut(): String {
		val names = arrayOf("r","c","b")
		return names[this.ordinal]
	}

	fun houseNumber(cell: Cell): Int {
		val number = when(this) {
			ROW -> { cell.rowIndex + 1 }
			COL -> { cell.columnIndex + 1 }
			BOX -> { ( (cell.rowIndex / 3 * 3) + (cell.columnIndex / 3) + 1 ) }
		}
		return number
	}

	fun houseAddress(cell: Cell): String {
		return this.houseShortcut() + this.houseNumber(cell).toString()
	}

}


private const val numRows = CellCollection.SUDOKU_SIZE
private const val numCols = CellCollection.SUDOKU_SIZE


/**
 * This calls tries to find teh next step to solve the puzzle.
 * Data used to find the next step:
 * 	- value of the cells
 * 		- given and entered
 * 	- the central marks, the corner marks are not used
 *  - solutions value for the cell
 *
 * Check to be done up front:
 *
 * 	- Check cells for wrong values
 * 	- Check central marks for missing of the solution value for the cell
 *  - Check central marks for obsolete value
 *
 *  Strategies used to reduce the candidates and to find a value for a cell:
 *
 * 	- Check for full house
 * 	- Check for naked single
 * 	- Check for hidden single
 * 	- Check for naked pair
 * 	- Check for pointing pairs and triples
 *  - ...
 *
 *  - MISSING
 *  	- hidden pair
 *  	- naked triples
 *  	- hidden triples
 *  	- naked quads
 *  	- hidden quads
 *  	- box/line reduction
 *  	- x-wings
 *  	- y-wings
 *  	- swordfish
 *  	- xyz-wings
 *  	- rectangle elimination
 *
 * The next step will returned only as a message from type string.
 *
 */


class SudokuNextStep(cellCollection: CellCollection) {

	private val mCells = cellCollection
	private val mMsgList =  mutableListOf<String>()

	private fun buildCellAddress(row: Int, column: Int): String {
		return ("r" + (row+1) + "c" + (column+1))
	}

	fun getNextStep(): List<String> {

		//testHouseTypes()
		//testGroupCollection()

		do {
			if (checkCellsForWrongValue()) break
			if (checkCandidatesForMissingSolutionValue()) break
			if (checkCandidatesForObsoleteValue()) break
			if (checkForFullHouse()) break
			if (checkForNakedSingle()) break
			if (checkForHiddenSingle()) break
			if (checkForNakedPair()) break
			if (checkForPointingPairsTriples()) break
			mMsgList.add("Under construction - no step found")
		} while (false)

		//return mMsgList.reversed().joinToString("\n")
		return mMsgList.reversed()
	}

	private fun checkCellsForWrongValue(): Boolean {
		/**
		 * Check all cells in the grid for a wrong value.
		 */
		val board = mCells.cells
		var problemFound = false
		// check all cells in the grid
		forCells@ for (row in 0..<numRows) {
			for (col in 0..<numCols) {
				val cell = board[row][col]
				if (!cell.isEditable) continue // cell was given
				if (cell.value == 0) continue // cell is empty
				if (cell.value != cell.solution) {
					//mMsgList.add("Wrong value in cell " + buildCellAddress(row,col))
					mMsgList.add("Wrong cell value: found in cell " + buildCellAddress(row,col)
						+ "!"
						+ "\n"
						+ "The correct value for cell " + buildCellAddress(row,col)
						+ " is " + cell.solution + "."
					)
					problemFound = true
					break@forCells
				}
			}
		}
		if (!problemFound) mMsgList.add("Check cells for wrong value done")
		return problemFound
	}

	private fun checkCandidatesForMissingSolutionValue(): Boolean {
		/**
		 * Check the candidates for all empty cells.
		 * The marks should contain the in the grid for a wrong value.
		 */
		val board = mCells.cells
		var problemFound = false
		forCells@ for (row in 0..<numRows) {
			for (col in 0..<numCols) {
				val cell = board[row][col]
				if (cell.value > 0) continue // cell has already a value
				if (!cell.centralMarks.hasNumber(cell.solution)) {
					mMsgList.add("Candidate missing: cell = " + buildCellAddress(row,col)
						+ "  value = "	+ cell.solution
						+ "\n"
						+ "Check your candidates!"
						+ "\n"
						+ "Add candidate " + cell.solution
						+ " for cell " + buildCellAddress(row,col) + "!"
					)
					problemFound = true
					break@forCells
				}
			}
		}
		if (!problemFound) mMsgList.add("Check candidates for missing solution value done")
		return problemFound
	}

	private fun checkCandidatesForObsoleteValue(): Boolean {
		val board = mCells.cells
		var problemFound = false
		forCells@ for (row in 0..<numRows) {
			for (col in 0..<numCols) {
				val cell = board[row][col]
				if (cell.value > 0) continue // cell has already a value
				val cellMarksValues = cell.centralMarks.marksValues
				val rowCells = cell.row
				val colCells = cell.column
				val boxCells = cell.sector
				for (n in cellMarksValues) {
					if (rowCells!!.contains(n) || colCells!!.contains(n) || boxCells!!.contains(n)) {
						mMsgList.add("Obsolete candidate: cell = " + buildCellAddress(row,col)
							+ "  value = " + n
							+ "\n"
							+ "Remove candidate " + n
							+ " from cell " + buildCellAddress(row,col) + "!"
						)
						problemFound = true
						break@forCells
					}
				}
			}
		}
		if (!problemFound) mMsgList.add("Check candidates for obsolete value done")
		return problemFound
	}

	private fun checkForFullHouse(): Boolean {

		// full house
		// last cell in a house (row, column or box) without a value

		var stepFound = false

		// loop over all house types
		forAll@ for (houseType in HouseTypes.entries) {

			// get all houses for the house type
			val houseCellsArray = when (houseType) {
				HouseTypes.ROW -> { mCells.getHousesRows() }
				HouseTypes.COL -> { mCells.getHousesColumns() }
				HouseTypes.BOX -> { mCells.getHousesSectors() }
			}

			// loop over all houses
			forHouse@ for (houseCells in houseCellsArray){
				val cellsToCheck = houseCells.cells.filter { it.value == 0 }.toSet()
				if (cellsToCheck.count() != 1) continue@forHouse
				val emptyCell = cellsToCheck.elementAt(0)
				mMsgList.add(
					"Full house:  in = ${houseType.houseAddress(emptyCell)}  value = ${emptyCell.solution}"
						+ "\n"
						+ "Fill cell "
						+ buildCellAddress(emptyCell.rowIndex,emptyCell.columnIndex)
						+ " with " + emptyCell.solution + "."
				)
				stepFound = true
				break@forAll
			}
		}

		if (!stepFound) mMsgList.add("Check for full house done")
		return stepFound
	}

	private fun checkForNakedSingle(): Boolean {

		val board = mCells.cells
		var stepFound = false

		forCells@ for (row in 0..<numRows) {
			for (col in 0..<numCols) {
				val cell = board[row][col]
				if (cell.value > 0) continue // cell has already a value
				val cellMarksValues = cell.centralMarks.marksValues
				if (cellMarksValues.count() == 1) {
					mMsgList.add(
						"Naked single: " + cellMarksValues[0] + " in cell "
						+ buildCellAddress(cell.rowIndex,cell.columnIndex)
						+ "\n"
						+ "Fill cell "
						+ buildCellAddress(cell.rowIndex,cell.columnIndex)
						+ " with " + cellMarksValues[0] + "."
					)
					stepFound = true
					break@forCells
				}
			}
		}

		if (!stepFound) mMsgList.add("Check for naked single done")
		return stepFound
	}

	private fun checkForHiddenSingle(): Boolean {

		var stepFound = false

		// loop over all house types
		forAll@ for (houseType in HouseTypes.entries) {

			// get all houses for the house type
			val houseCellsArray = when (houseType) {
				HouseTypes.ROW -> mCells.getHousesRows()
				HouseTypes.COL -> mCells.getHousesColumns()
				HouseTypes.BOX -> mCells.getHousesSectors()
			}

			// loop over all houses
			forHouse@ for (houseCells in houseCellsArray) {
				val markValueCountMap = mutableMapOf<Int, Int>()
				val markValueCellMap = mutableMapOf<Int, Cell>()
				for (cell in houseCells.cells) {
					if (cell.value > 0) continue
					val marksValues = cell.centralMarks.marksValues
					for (v in marksValues) {
						val count = markValueCountMap.getOrDefault(v, 0)
						markValueCountMap[v] = count + 1
						markValueCellMap[v] = cell
					}
				}
				val markValueCountMapSingle = markValueCountMap.filter { it.value == 1 }
				if (markValueCountMapSingle.isNotEmpty()) {
					val markValue = markValueCountMapSingle.keys.toIntArray()[0]
					val cell = markValueCellMap[markValue]!!
					mMsgList.add(
						"Hidden single: house = ${houseType.houseAddress(cell)}"
							+ "  cell = " + buildCellAddress(cell.rowIndex, cell.columnIndex)
							+ "  value = " + markValue
							+ "\n"
							+ "Fill cell " + buildCellAddress(cell.rowIndex, cell.columnIndex)
							+ " with value " + markValue + "."
					)
					stepFound = true
					break@forAll
				}
			}
		}
		if (!stepFound) mMsgList.add("Check for hidden single done")
		return stepFound
	}

	private fun checkForNakedPair(): Boolean {

		/** Naked pair
		 *  Find 2 and only 2 cells with 2 candidates in a house.
		 *  The 2 candidates must be the same in both in both cells.
		 *  If found, the 2 candidates can be removed from the
		 *  cell marks of the other cells of the house.
		 *  In addition it must be checked for the house type BOX, if both cells are in the
		 *  same row or the same column. If this is the case, then the 2 candidates can
		 *  be deleted from the other cells in the row or column.
		 */

		var stepFound = false

		// loop over all house types
		forAll@ for (houseType in HouseTypes.entries) {

			// get all houses for the house types
			val houseCellsArray = when (houseType) {
				HouseTypes.ROW -> { mCells.getHousesRows() }
				HouseTypes.COL -> { mCells.getHousesColumns() }
				HouseTypes.BOX -> { mCells.getHousesSectors() }
			}

			// loop over all houses
			forHouse@ for (houseCells in houseCellsArray){
				forCellInHouse@ for (n1 in 0..< houseCells.cells.count()) {
					// Start work for a cell in the house
					val houseCell1 = houseCells.cells[n1]
					//println("Naked pair: house = ${houseName}${houseNumber}  cell " + buildCellAddress(houseCell1.rowIndex,houseCell1.columnIndex))
					if (houseCell1.value > 0) continue // not empty, next cell
					if (houseCell1.centralMarks.marksValues.count() != 2) continue // not only two candidates
					val marks1 = houseCell1.centralMarks.marksValues.sorted()
					//println("Naked pair: house = ${houseName}${houseNumber}  cell1 = "
					//	+ buildCellAddress(houseCell1.rowIndex,houseCell1.columnIndex)
					//	+ "  marks = " + marks1)
					// Search for second cell
					for (n2 in (n1+1)..<houseCells.cells.count()) {
						val houseCell2 = houseCells.cells[n2]
						if (houseCell2.value > 0) continue // not empty, next cell
						if (houseCell2.centralMarks.marksValues.count() != 2) continue // not only two candidates
						val marks2 = houseCell2.centralMarks.marksValues.sorted()
						if (marks1 != marks2) continue // not the same candidates
						//println("Naked pair: house = ${houseName}${houseNumber}  cell2 = "
						//	+ buildCellAddress(houseCell2.rowIndex,houseCell2.columnIndex)
						//	+ "  marks = " + marks2)
						// Search for third cell
						for (n3 in (n2+1)..<houseCells.cells.count()) {
							val houseCell3 = houseCells.cells[n3]
							if (houseCell3.value > 0) continue // not empty, next cell
							if (houseCell3.centralMarks.marksValues.count() != 2) continue // not only two candidates
							val marks3 = houseCell3.centralMarks.marksValues.sorted()
							if (marks1 != marks3) continue // not the same candidates
							//println("Naked pair: house = ${houseName}${houseNumber}  cell3 = "
							//	+ buildCellAddress(houseCell3.rowIndex,houseCell3.columnIndex)
							//	+ "  marks = " + marks3)
							mMsgList.add(
								"Naked pair: More then two naked pairs in a house found !"
									+ "\n"
									+ "Please check the candidates in house ${houseType.houseAddress(houseCell1)}!"
									+ "\n"
									+ "The cells are: "
									+ buildCellAddress(houseCell1.rowIndex,houseCell1.columnIndex) + "  "
									+ buildCellAddress(houseCell2.rowIndex,houseCell2.columnIndex) + "  "
									+ buildCellAddress(houseCell3.rowIndex,houseCell3.columnIndex)
							)
							stepFound = true
							break@forAll
						}
						// no third cell found :-) -> naked pair found
						//println("Naked pair: FOUND -> check if actions are needed ...")
						// var cellsToCheck = mutableSetOf<Cell>()
						var cellsToCheck = setOf<Cell>()
						if (houseCell2 in houseCell1.row!!.cells) {
							cellsToCheck = cellsToCheck.union(houseCell1.row!!.cells.toSet())
						}
						if (houseCell2 in houseCell1.column!!.cells) {
							cellsToCheck = cellsToCheck.union(houseCell1.column!!.cells.toSet())
						}
						if (houseCell2 in houseCell1.sector!!.cells) {
							cellsToCheck = cellsToCheck.union(houseCell1.sector!!.cells.toSet())
						}
						// remove the pair cells from the list
						cellsToCheck = cellsToCheck.filter { it != houseCell1 }.toSet()
						cellsToCheck = cellsToCheck.filter { it != houseCell2 }.toSet()
						// remove all solved cells from the list
						cellsToCheck = cellsToCheck.filter { it.value == 0 }.toSet()
						if (cellsToCheck.isEmpty()) continue@forCellInHouse // no action needed
						// filter cells for pair candidates (pair A and pair B)
						val markPairA = marks1[0]
						val markPairB = marks1[1]
						val cellsWithMarkPairA = cellsToCheck.filter { markPairA in it.centralMarks.marksValues }.toSet()
						val cellsWithMarkPairB = cellsToCheck.filter { markPairB in it.centralMarks.marksValues }.toSet()
						if ( (cellsWithMarkPairA.isEmpty()) && (cellsWithMarkPairB.isEmpty()) ) continue@forCellInHouse // no action needed
						var msg = "Naked pair: found ($markPairA,$markPairB) in cells (" +
						          buildCellAddress(houseCell1.rowIndex,houseCell1.columnIndex) + "," +
								  buildCellAddress(houseCell2.rowIndex,houseCell2.columnIndex) + ")\n"
						if (cellsWithMarkPairA.isNotEmpty()) {
							msg += "Remove candidate $markPairA from cells "
							for (c in cellsWithMarkPairA) { msg += buildCellAddress(c.rowIndex,c.columnIndex) + " " }
							msg += "\n"
						}
						if (cellsWithMarkPairB.isNotEmpty()) {
							msg += "Remove candidate $markPairB from cells "
							for (c in cellsWithMarkPairB) { msg += buildCellAddress(c.rowIndex,c.columnIndex) + " " }
							msg += "\n"
						}
						mMsgList.add(msg)
						stepFound = true
						break@forAll
					}
				}
			}
		}

		if (!stepFound) mMsgList.add("Check for naked pairs done")
		return stepFound

	}

	private fun checkForPointingPairsTriples(): Boolean {

		/** Intersection Removal - Pointing Pairs / Triples
		 *  Check if in a box a number exists only in a row or column.
		 *  That means that this number will block the row or column
		 *  outside of the box.
		 *  You can delete all candidate with this number from the cells of
		 *  the row or column outside of the box.
		 */

		var stepFound = false

		// get all houses from type BOX
		val houseType = HouseTypes.BOX
		val houseCellsArray =  mCells.getHousesSectors()

		// loop over all houses
		forHouseInArray@ for (houseCells in houseCellsArray){
			// loop over all cells in the house
			val markValueCellsMap = mutableMapOf< Int, MutableList<Cell>>()
			forCellInHouse@ for (houseCell in houseCells.cells) {
				if (houseCell.value > 0) continue // already solved
				val marksValues = houseCell.centralMarks.marksValues
				for (markValue in marksValues) {
					val markValueCells =
						markValueCellsMap.getOrDefault(markValue, mutableListOf<Cell>())
					markValueCells.add(houseCell)
					markValueCellsMap[markValue] = markValueCells
				}
			}
			if (markValueCellsMap.isEmpty()) continue@forHouseInArray // box already solved

			val markValueCellsMapToCheck = markValueCellsMap
				.filter { it.value.count() <= 3 }
				.toList()
				.sortedBy { (_, value) -> value.count() }
				.toMap()

			for (mapItem in markValueCellsMapToCheck) {
				val markValue = mapItem.key
				val cells = mapItem.value
				// special case: SINGLE
				if (cells.count() == 1) {
					val cell = cells[0]
					mMsgList.add(
						"Pointed pairs/triples: SINGLE found in ${houseType.houseAddress(cell)} !!!"
							+ "\n"
							+ "cell = " + buildCellAddress(cell.rowIndex, cell.columnIndex)
							+ "  value = " + markValue
							+ "\n"
							+ "Please inform the developer, "
							+ "because a single should be found before by another function!"
					)
					stepFound = true
					break@forHouseInArray
				}

				// all cells in one row?
				val markValueInRows = cells.map { it.rowIndex }.toSet()
				if (markValueInRows.count()==1){
					val rowCellsToCheck = cells[0].row!!.cells
						.filter{ it !in cells }
						.filter{ it.value == 0 }
						.filter{ it.centralMarks.hasNumber(markValue) }
					if (rowCellsToCheck.isNotEmpty()) {
						var msg = ""
						if (cells.count() == 2){
							msg += "Pointed Pair: "
							msg += "box = ${houseType.houseAddress(houseCells.cells[0])}  "
							msg += "row = ${markValueInRows.elementAt(0)+1}  "
							msg += "candidate = $markValue  "
							msg += "cells = " +
								buildCellAddress(cells[0].rowIndex,cells[0].columnIndex) +
								" " +
								buildCellAddress(cells[1].rowIndex,cells[1].columnIndex)
							msg += "\n"
							msg += "Remove candidate $markValue from "
							for (c in rowCellsToCheck) { msg += buildCellAddress(c.rowIndex, c.columnIndex) + " " }
						} else {
							msg += "Pointed Triple:"
							msg += "box = ${houseType.houseAddress(houseCells.cells[0])}  "
							msg += "row = ${markValueInRows.elementAt(0)+1}  "
							msg += "candidate = $markValue  "
							msg += "cells = " +
								buildCellAddress(cells[0].rowIndex,cells[0].columnIndex) +
								" " +
								buildCellAddress(cells[1].rowIndex,cells[1].columnIndex) +
								" " +
								buildCellAddress(cells[2].rowIndex,cells[2].columnIndex)
							msg += "\n"
							msg += "Remove candidate $markValue from "
							for (c in rowCellsToCheck) { msg += buildCellAddress(c.rowIndex, c.columnIndex) + " " }
						}
						mMsgList.add(msg)
						stepFound = true
						break@forHouseInArray
					}
				}

				// all cells in one column?
				val markValueInCols = cells.map { it.columnIndex }.toSet()
				if (markValueInCols.count()==1){
					val colCellsToCheck = cells[0].column!!.cells
						.filter{ it !in cells }
						.filter{ it.value == 0 }
						.filter{ it.centralMarks.hasNumber(markValue) }
					if (colCellsToCheck.isNotEmpty()) {
						var msg = ""
						if (cells.count() == 2){
							msg += "Pointed Pair: "
							msg += "box = ${houseType.houseAddress(houseCells.cells[0])}  "
							msg += "column = ${markValueInCols.elementAt(0)+1}  "
							msg += "candidate = $markValue  "
							msg += "cells = " +
								buildCellAddress(cells[0].rowIndex,cells[0].columnIndex) +
								" " +
								buildCellAddress(cells[1].rowIndex,cells[1].columnIndex)
							msg += "\n"
							msg += "Remove candidate $markValue from "
							for (c in colCellsToCheck) { msg += buildCellAddress(c.rowIndex, c.columnIndex) + " " }
						} else {
							msg += "Pointed Triple:"
							msg += "box = ${houseType.houseAddress(houseCells.cells[0])}  "
							msg += "column = ${markValueInCols.elementAt(0)+1}  "
							msg += "candidate = $markValue  "
							msg += "cells = " +
								buildCellAddress(cells[0].rowIndex,cells[0].columnIndex) +
								" " +
								buildCellAddress(cells[1].rowIndex,cells[1].columnIndex) +
								" " +
								buildCellAddress(cells[2].rowIndex,cells[2].columnIndex)
							msg += "\n"
							msg += "Remove candidate $markValue from "
							for (c in colCellsToCheck) { msg += buildCellAddress(c.rowIndex, c.columnIndex) + " " }
						}
						mMsgList.add(msg)
						stepFound = true
						break@forHouseInArray
					}
				}
			}
		}

		if (!stepFound) mMsgList.add("Check for pointed pairs / triples done")
		return stepFound

	}

	/**
 	* Tests
 	*/

	fun testGroupCollection() {

		val board = mCells.cells

		//val cell = board[row][col]

		val cells = listOf<Cell>(board[0][0],board[4][4],board[8][8])

		for (cell in cells) {

			println("cell = ${buildCellAddress(cell.rowIndex,cell.columnIndex)}")

			val rowCells = cell.row
			var rowCellsTxt = "rowCells = "
			for (c in rowCells!!.cells) {
				rowCellsTxt += 	" r" + (c.rowIndex + 1) + "c" + (c.columnIndex + 1) + " "
			}
			println(rowCellsTxt)
			// Assumed: rowCells =  R1C1  R1C2  R1C3  R1C4  R1C5  R1C6  R1C7  R1C8  R1C9
			// Output:  rowCells =  R1C3  R2C3  R3C3  R4C3  R5C3  R6C3  R7C3  R8C3  R9C3

			val colCells = cell.column
			var colCellsTxt = "colCells = "
			for (c in colCells!!.cells) {
				colCellsTxt += 	" r" + (c.rowIndex + 1) + "c" + (c.columnIndex + 1) + " "
			}
			println(colCellsTxt)
			// Assumed: colCells =  R1C3  R2C3  R3C3  R4C3  R5C3  R6C3  R7C3  R8C3  R9C3
			// Output:  colCells =  R1C1  R1C2  R1C3  R1C4  R1C5  R1C6  R1C7  R1C8  R1C9

			val boxCells = cell.sector
			var boxCellsTxt = "boxCells = "
			for (c in boxCells!!.cells) {
				boxCellsTxt += 	" r" + (c.rowIndex + 1) + "c" + (c.columnIndex + 1) + " "
			}
			println(boxCellsTxt)
			// Assumed: boxCells =  R1C1  R1C2  R1C3  R2C1  R2C2  R2C3  R3C1  R3C2  R3C3
			// Output:  boxCells =  R1C1  R1C2  R1C3  R2C1  R2C2  R2C3  R3C1  R3C2  R3C3

		}

		for (houseType in HouseTypes.entries){
			val houseCellsArray = when (houseType) {
				HouseTypes.ROW -> { mCells.getHousesRows() }
				HouseTypes.COL -> { mCells.getHousesColumns() }
				HouseTypes.BOX -> { mCells.getHousesSectors() }
			}
			for (houseCells in houseCellsArray) {
				val cell = houseCells.cells[0]
				println("$houseType  ${houseType.houseAddress(cell)}")
			}
		}

		return
	}

	fun testHouseTypes() {
		val cells = mutableListOf<Cell>()
		cells.add(mCells.cells[0][0])
		cells.add(mCells.cells[4][1])
		cells.add(mCells.cells[8][2])
		cells.add(mCells.cells[8][8])

		for (houseType in HouseTypes.entries) {
			println("$houseType  ${houseType.value}  ${houseType.ordinal}  "+
				    "$houseType  ${houseType.houseName()}")
			for (c in cells) {
				println("\t" +
					"${buildCellAddress(c.rowIndex,c.columnIndex)}  " +
					"${houseType.houseNumber(c)}  " +
					"${houseType.houseAddress(c)}  "
				)
			}
		}
	}

}
