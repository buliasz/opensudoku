package org.moire.opensudoku.gui.rating

import android.content.Context
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import org.moire.opensudoku.db.SudokuDatabase
import org.moire.opensudoku.game.NextStepHint
import org.moire.opensudoku.game.SudokuBoard
import org.moire.opensudoku.game.SudokuGame
import org.moire.opensudoku.game.nextstep.HintLevels
import org.moire.opensudoku.gui.FolderTaskModel
import org.moire.opensudoku.gui.SuidGenerator3F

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

		// compute for all unsolved cell the solution
		val solutionCount = game.solutionCount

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
				for (i in 0..5) {
					val nextStepHint = NextStepHint(context, board, HintLevels.LEVEL4)
					val nextStep = nextStepHint.getNextStepHintObject()
					ratingParams.fileName += "\n$i\n" + nextStep.nextStepText
					if (nextStep.nextStepActionSetValues.isNotEmpty()) {
						for (valueCells in nextStep.nextStepActionSetValues) {
							for (cell in valueCells.value) {
								game.setCellValue(cell,valueCells.key, false)
							}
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
