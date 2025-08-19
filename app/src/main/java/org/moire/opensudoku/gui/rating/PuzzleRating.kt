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
import org.moire.opensudoku.R
import org.moire.opensudoku.game.NextStepHint
import org.moire.opensudoku.game.SudokuBoard
import org.moire.opensudoku.game.SudokuGame
import org.moire.opensudoku.game.nextstep.HintLevels
import org.moire.opensudoku.game.nextstep.NextStepStates
import org.moire.opensudoku.game.nextstep.StrategyIds
import kotlin.collections.iterator
import kotlin.collections.set

enum class RatingResultState(){
	PROBLEM_FOUND,
	RATING_FINISHED,
}

class PuzzleRating(val game: SudokuGame, val context: Context) {

	val boardCellsCount = SudokuBoard.SUDOKU_SIZE * SudokuBoard.SUDOKU_SIZE
	var resultText = ""

	fun startRatingOriginal(): RatingResultState {
		// reset game, set board cells to given values
		game.reset()
		// fill board with central pencil marks
		game.board.fillInCentralMarks()
		return startRatingCurrent()
	}

	fun startRatingCurrent(): RatingResultState {

		var nextStepTextLast = ""
		var nextStepTextAll = ""

		var usedStrategiesTextMap = mutableMapOf<StrategyIds, String>()
		var usedStrategiesCountMap = mutableMapOf<StrategyIds, Int>()

		// compute for all unsolved cell the solution and check the count solutions
		val solutionCount = game.solutionCount
		if (solutionCount == 0) {
			resultText = context.getString(R.string.puzzle_has_no_solution)
			return RatingResultState.PROBLEM_FOUND
		} else if (solutionCount > 1) {
			resultText = context.getString(R.string.puzzle_has_multiple_solutions)
			return RatingResultState.PROBLEM_FOUND
		}

		// try to solve the puzzle step by step
		for (stepNbr in 1..1000) {
			val nextStepHint = NextStepHint(context, game.board, HintLevels.LEVEL4)
			val nextStep = nextStepHint.getNextStepHint()
			when(nextStep.nextStepState) {
				NextStepStates.PROBLEM_FOUND -> {
					resultText = nextStep.nextStepText
					if(stepNbr > 1)
						resultText += "\n\n$(stepNbr-1) Steps done before:\n$nextStepTextAll" //TODO
					return RatingResultState.PROBLEM_FOUND
				}
				NextStepStates.STEP_NOT_FOUND -> {
					resultText = nextStep.nextStepText
					if(stepNbr > 1)
						resultText += "\n\n$(stepNbr-1) Steps done before:\n$nextStepTextAll" //TODO
					return RatingResultState.PROBLEM_FOUND
				}
				NextStepStates.STEP_FOUND -> {
					nextStepTextLast = "\n=> Step $stepNbr\n" + nextStep.nextStepText + "\n"
					nextStepTextAll += nextStepTextLast
					usedStrategiesTextMap[nextStep.nextStepStrategyId] = nextStep.nextStepStrategyName
					val cnt = usedStrategiesCountMap.getOrDefault(nextStep.nextStepStrategyId,0)
					usedStrategiesCountMap[nextStep.nextStepStrategyId] = cnt + 1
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
					val valueCount = game.board.valuesCount
					if (valueCount >= boardCellsCount) {
						// solved
						usedStrategiesTextMap = usedStrategiesTextMap.toSortedMap()
						var txt = ""
						for (e in usedStrategiesTextMap) {
							val c = usedStrategiesCountMap[e.key]
							txt += "${"%3d".format(c)} * ${e.value} \n"
						}
						resultText = "$txt\n"
						resultText += "Solved with $stepNbr steps:\n$nextStepTextAll" //TODO
						return RatingResultState.RATING_FINISHED
					}
				}
				else -> {
					resultText += "Illegal nextStepState -> check coding\n" //TODO
					return RatingResultState.PROBLEM_FOUND
				}
			}
		}// for
		resultText = "Rating stopped after 1000 steps ..."
		return RatingResultState.PROBLEM_FOUND
	}

}
