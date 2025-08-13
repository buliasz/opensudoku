package org.moire.opensudoku.gui.rating

import android.content.Context
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import org.moire.opensudoku.R
import org.moire.opensudoku.db.SudokuDatabase
import org.moire.opensudoku.game.NextStepHint
import org.moire.opensudoku.game.SudokuBoard
import org.moire.opensudoku.game.SudokuGame
import org.moire.opensudoku.game.nextstep.HintLevels
import org.moire.opensudoku.game.nextstep.NextStepStates
import org.moire.opensudoku.gui.FolderTaskModel
import org.moire.opensudoku.gui.SuidGenerator3F
import org.moire.opensudoku.gui.fragments.SimpleDialog

/*** My Doc *** ToDo: delete

 -> PuzzleListActivity
 	-> startActivity( ... PuzzleRatingActivity ...)
 		-> RatingTask
*/

class RatingTask(val ratingParams: RatingTaskParams) : FolderTaskModel() {

	private fun ratePuzzle(ratingParams: RatingTaskParams, context: Context): Boolean {

		var isSuccess = true
		val game: SudokuGame

		// set values for ProgressUiState
		corruptedCount = 0
		maxValue = SudokuBoard.Companion.SUDOKU_SIZE * SudokuBoard.Companion.SUDOKU_SIZE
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

		// compute for all unsolved cell the solution and check the count solutions
		val solutionCount = game.solutionCount
		if (solutionCount == 0) {
			ratingParams.fileName = context.getString(R.string.puzzle_has_no_solution)
			return false
		} else if (solutionCount > 1) {
			ratingParams.fileName = context.getString(R.string.puzzle_has_multiple_solutions)
			return false
		}

		// fill board with central pencil marks
		board.fillInCentralMarks()

		// the next block will be replaced by the function to solve the puzzle by using next step
		if (false) {
			currentValue = board.valuesCount
			for (row in board.getHousesRows()) {
				for (rowCell in row.cells) {
					println("${rowCell.gridAddress} = ${rowCell.value} - ${rowCell.centralMarks.marksValues}")
					if (rowCell.value == 0) {
						game.setCellValue(rowCell, rowCell.solution, false)
						println("${rowCell.gridAddress} = ${rowCell.value} - Solution ${rowCell.solution}")
						currentValue = board.valuesCount
					}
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
		} else {
			ratingParams.fileName = ""
			currentValue = board.valuesCount
				for (i in 0..100) {
					val nextStepHint = NextStepHint(context, board, HintLevels.LEVEL4)
					val nextStep = nextStepHint.getNextStepHint()
					when(nextStep.nextStepState) {
						NextStepStates.PROBLEM_FOUND -> {
							ratingParams.fileName = nextStep.nextStepText
							isSuccess = false
							break
						}
						NextStepStates.STEP_NOT_FOUND -> {
							ratingParams.fileName = nextStep.nextStepText
							isSuccess = false
							break
						}
						NextStepStates.STEP_FOUND -> {
							ratingParams.fileName += "\n$i\n" + nextStep.nextStepText
							if (nextStep.nextStepActionSetValues.isNotEmpty()) {
								for (valueCells in nextStep.nextStepActionSetValues) {
									for (cell in valueCells.value) {
										game.setCellValue(cell,valueCells.key, false)
									}
								}
							}
							if (nextStep.nextStepActionRemoveCandidates.isNotEmpty()) {
								for (candidateCells in nextStep.nextStepActionRemoveCandidates) {
									for (cell in candidateCells.value) {
										game.removeNumberFromCellCentralMarks(cell,candidateCells.key, false)
									}
								}
							}
							// solved?
							currentValue = board.valuesCount
							if (currentValue >= SudokuBoard.SUDOKU_SIZE * SudokuBoard.SUDOKU_SIZE) {
								// solved
								ratingParams.fileName += "\nSOLVED\n"
								isSuccess = true
								//break
							}
						}
						else -> {
							ratingParams.fileName += "Illegal nextStepState -> check coding\n"
							isSuccess = false
							break
						}
					}
				}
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
