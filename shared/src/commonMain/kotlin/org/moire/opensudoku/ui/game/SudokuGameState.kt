/*
 * This file is part of Open Sudoku - an open-source Sudoku game.
 * Copyright (C) 2026 by Open Sudoku authors.
 *
 * This program is free software: you can redistribute it and/or modify it under the terms of the GNU General Public License as published by the
 * Free Software Foundation, either version 3 of the License, or (at your option) any later version.
 *
 * This program is distributed in the hope that it will be useful, but WITHOUT ANY WARRANTY; without even the implied warranty of MERCHANTABILITY or
 * FITNESS FOR A PARTICULAR PURPOSE.  See the GNU General Public License for more details.
 *
 * You should have received a copy of the GNU General Public License along with this program.  If not, see <https://www.gnu.org/licenses/>.
 */

package org.moire.opensudoku.ui.game

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import org.moire.opensudoku.game.Cell
import org.moire.opensudoku.game.CellMarks
import org.moire.opensudoku.game.SudokuGame
import org.moire.opensudoku.ui.control.SudokuEditMode

class SudokuGameState(
    val game: SudokuGame,
    val title: String = "Sudoku"
) {
    var selectedRow by mutableStateOf(-1)
    var selectedCol by mutableStateOf(-1)
    var editMode by mutableStateOf(SudokuEditMode.VALUE)
    var isPaused by mutableStateOf(false)
    var boardVersion by mutableStateOf(0)
    var isCompleted by mutableStateOf(game.board.isSolved)

    val selectedCell: Cell?
        get() = if (selectedRow in 0..8 && selectedCol in 0..8) game.board.getCell(selectedRow, selectedCol) else null

    val highlightedValue: Int
        get() = selectedCell?.value ?: 0

    val digitsPlacedCount: Map<Int, Int>
        get() {
            boardVersion // read state to ensure recomposition on change
            return (1..9).associateWith { game.board.valuesUseCount[it] }
        }

    val canUndo: Boolean
        get() {
            boardVersion
            return game.hasSomethingToUndo()
        }

    val mistakesCount: Int?
        get() {
            boardVersion
            return game.mistakeCounter
        }

    val elapsedSeconds: Long
        get() {
            boardVersion
            return game.playingDuration / 1000L
        }

    fun selectCell(row: Int, col: Int) {
        selectedRow = row
        selectedCol = col
    }

    fun inputDigit(digit: Int) {
        val cell = selectedCell ?: return
        if (!cell.isEditable && !game.board.isEditMode) return

        when (editMode) {
            SudokuEditMode.VALUE -> {
                val newVal = if (cell.value == digit) 0 else digit
                game.setCellValue(cell, newVal, isManual = true)
            }
            SudokuEditMode.CORNER_NOTE -> {
                val newMarks = cell.primaryMarks.toggleNumber(digit)
                game.setCellPrimaryMarks(cell, newMarks, isManual = true)
            }
            SudokuEditMode.CENTER_NOTE -> {
                val newMarks = cell.secondaryMarks.toggleNumber(digit)
                game.setCellSecondaryMarks(cell, newMarks, isManual = true)
            }
        }
        boardVersion++
        isCompleted = game.board.isSolved
    }

    fun eraseSelectedCell() {
        val cell = selectedCell ?: return
        if (!cell.isEditable && !game.board.isEditMode) return

        if (cell.value != 0) {
            game.setCellValue(cell, 0, isManual = true)
        } else {
            game.setCellPrimaryMarks(cell, CellMarks.EMPTY, isManual = true)
            game.setCellSecondaryMarks(cell, CellMarks.EMPTY, isManual = true)
        }
        boardVersion++
        isCompleted = game.board.isSolved
    }

    fun undo() {
        game.undo()
        boardVersion++
        isCompleted = game.board.isSolved
    }

    fun requestHint() {
        for (r in 0..8) {
            for (c in 0..8) {
                val cell = game.board.getCell(r, c)
                if (cell.isEditable && cell.value == 0) {
                    game.solveCell(cell)
                    selectedRow = r
                    selectedCol = c
                    boardVersion++
                    isCompleted = game.board.isSolved
                    return
                }
            }
        }
    }

    fun restart() {
        game.reset()
        boardVersion++
        isCompleted = false
    }
}
