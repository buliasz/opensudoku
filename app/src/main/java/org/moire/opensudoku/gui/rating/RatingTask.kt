/*
 * This file is part of Open Sudoku - an open-source Sudoku game.
 * Copyright (C) 2009-2025 by Open Sudoku authors.
 *
 * This program is free software: you can redistribute it and/or modify it under the terms of the GNU General Public License as published by the
 * Free Software Foundation, either version 3 of the License, or (at your option) any later version.
 *
 * This program is distributed in the hope that it will be useful, but WITHOUT ANY WARRANTY; without even the implied warranty of MERCHANTABILITY or
 * FITNESS FOR A PARTICULAR PURPOSE.  See the GNU General Public License for more details.
 *
 * You should have received a copy of the GNU General Public License along with this program.  If not, see <https://www.gnu.org/licenses/>.
 */

package org.moire.opensudoku.gui.rating

import android.content.Context
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import org.moire.opensudoku.db.SudokuDatabase
import org.moire.opensudoku.game.SudokuBoard
import org.moire.opensudoku.game.SudokuGame
import org.moire.opensudoku.gui.FolderTaskModel
import org.moire.opensudoku.gui.SuidGenerator3F

/*** My Doc *** ToDo: delete

 -> PuzzleListActivity
 	-> startActivity( ... PuzzleRatingActivity ...)
 		-> RatingTask
*/

class RatingTask(val ratingParams: RatingTaskParams) : FolderTaskModel() {

	private suspend fun ratePuzzle(ratingParams: RatingTaskParams, context: Context): Boolean {

		var isSuccess = true
		val game: SudokuGame

		// set values for ProgressUiState
		corruptedCount = 0
		maxValue = SudokuBoard.SUDOKU_SIZE * SudokuBoard.SUDOKU_SIZE
		currentValue = 0
		/*folderName*/ titleParam = "${ratingParams.puzzleId}"
		ratingParams.fileName = "rating result"

		// use database to get the data for the puzzle
		SudokuDatabase(context, true).use { db ->
			game  = db.getPuzzle(ratingParams.puzzleId!!, false)!!
		}
		val board = game.board

		titleParam = SuidGenerator3F().encode(board)
		//if (game.userNote.isNotEmpty()) titleParam += "\nNote: " + game.userNote

		// reset game, set board cells to given values
		game.reset()

		// compute for all unsolved cell the solution
		val solutionCount = game.solutionCount

		// fill board with central pencil marks
		board.fillInCentralMarks()

		// the next block will be replaced by the function to solve the puzzle by using next step
		if (true) {
			currentValue = board.valuesCount
			for (row in board.getHousesRows()) {
				for (rowCell in row.cells) {
					println("${rowCell.gridAddress} = ${rowCell.value} - ${rowCell.centralMarks.marksValues}")
					if (rowCell.value == 0) {
						game.setCellValue(rowCell, rowCell.solution, false)
						println("${rowCell.gridAddress} = ${rowCell.value} - Solution ${rowCell.solution}")
						currentValue = board.valuesCount
					}
					delay(100)
				}
			}
			ratingParams.fileName =
				"""
				The puzzle can be solved by using:
				➠ 001 * Full House
				➠ 011 * Naked Single
				➠ 111 * Hidden Single
				➠ 001 * Unique Rectangle 1
				➠ 001 * Unique Rectangle 2
				➠ 001 * Unique Rectangle 3
				➠ 001 * Unique Rectangle 4
				➠ 001 * Unique Rectangle 5
				➠ 001 * Unique Rectangle 6
				➠ 001 * Unique Rectangle 7
			""".trimIndent()
		}

		return isSuccess
	}

	override suspend fun run(context: Context, onTaskFinished: (Long, Boolean, String) -> Unit) {
		CoroutineScope(Dispatchers.IO).launch {
		val ratingDone = ratePuzzle(ratingParams, context)
		onTaskFinished(0, ratingDone, ratingParams.fileName!!)
		}
	}

}
