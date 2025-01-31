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

@file:Suppress("HardCodedStringLiteral", "KDocUnresolvedReference")

package org.moire.opensudoku.game.nextstep

import android.content.Context
import org.moire.opensudoku.R
import org.moire.opensudoku.game.HintHighlight
import org.moire.opensudoku.game.SudokuBoard

/** NextStepPreChecks
 *
 * Subclass with all pre-checks, done before a call to find a next should to be done.
 *
 * 	- Check all cells in the grid for a wrong value
 * 	- Check that every empty cell contains in minimum a candidate
 *    which corresponds to the solution value
 * 	- Check every cell for obsolete candidates
 */
class NextStepPreChecks( private val context: Context,
						 private val board: SudokuBoard,
						 private val hintLevel: HintLevels ): NextStep( context, board, hintLevel ) {

	/** info
	 *
	 * We use the same structure to check for problems as to find a next step.
	 * The result of the check will be stored in nextStepFound => problemFound!
	 */

	/** findNextStep
	 *
	 * Special case: in this subclass we will scan for problems instead of a next step.
	 * This function is not in use in this class.
 	 */
	override fun findNextStep(): Boolean {
		error("Methode 'findNextStep()' not in use in this subclass 'NextStepPreChecks'!")
		return false
	}

	/** doPreChecks
	 *
	 * do all pre checks
	 */
	fun doPreChecks(): Boolean {

		// default: checks are OK
		nextStepFound = false

		// 'if' will break if one call is true
		if (   checkCellsForWrongValue()
			|| checkCandidatesForMissingSolutionValue()
			|| checkCandidatesForObsoleteValue()
			) {
			// one check failed; nextStepText and cellsToHighlight are filled
			nextStepFound = true
		}
		return nextStepFound
	}

	/** checkCellsForWrongValue()
	 *
	 * Check all cells in the grid for a wrong value
	 *
	 * Message:
	 * 			"Wrong value: {9} -> [r5c7]"
	 * 			"-> enter value {4} into [r5c7]"
	 */
	private fun checkCellsForWrongValue(): Boolean {
		board.cells.forEach {
			it.forEach forCells@{ cell ->
				if (!cell.isEditable) return@forCells // cell was given
				if (cell.value == 0) return@forCells // cell is empty
				if (cell.value != cell.solution) {
					nextStepText =
						context.getString(R.string.hint_wrong_value,
							"{${cell.value}}", "[${getCellAdr(cell)}]", "{${cell.solution}}")
					cellsToHighlight[HintHighlight.TARGET] = listOf(cell.rowIndex to cell.columnIndex)
					return@checkCellsForWrongValue true
				}
			}
		}
		return false
	}

	/** checkCandidatesForMissingSolutionValue()
	 *
	 * Check every empty cell in central marks for missing of the solution value
	 *
	 * Message:
	 * 			"Missing Candidate: {5} -> [r3c6]"
	 * 			"-> add candidate {5} into [r3c6]"
	 */
	private fun checkCandidatesForMissingSolutionValue(): Boolean {
		board.cells.forEach { row ->
			row.forEach forCells@{ cell ->
				if (cell.value > 0) return@forCells // cell has already a value
				if (!cell.centralMarks.hasNumber(cell.solution)) {
					nextStepText =
						context.getString(R.string.hint_missing_candidate,
							"{${cell.solution}}", "[${getCellAdr(cell)}]")
					cellsToHighlight[HintHighlight.TARGET] = listOf(cell.rowIndex to cell.columnIndex)
					return@checkCandidatesForMissingSolutionValue true
				}
			}
		}
		return false
	}

	/**
	 * checkCandidatesForObsoleteValue()
	 *
	 * Check central marks for obsolete value
	 *
	 * Check the candidates in central marks for all empty cells.
	 * Each candidate for this cell should not be used as a value for a cell in
	 * the houses row, column and sector related to this cell.
	 *
	 * Message:
	 *  		"Obsolete candidate: {6} -> [r5c9]"
	 *  		"-> remove candidate {6} from [r5c9]"
	 */
	private fun checkCandidatesForObsoleteValue(): Boolean {
		board.cells.forEach { row ->
			row.forEach forCells@{ cell ->
				if (cell.value > 0) return@forCells // cell has already a value
				val rowCells = cell.row
				val colCells = cell.column
				val boxCells = cell.sector
				for (candidate in cell.centralMarks.marksValues) {
					for (group in arrayOf(rowCells, colCells, boxCells)) {
						if ((group ?: continue).contains(candidate)) {
							nextStepText =
								context.getString(R.string.hint_obsolete_candidate,
									"{${candidate}}", "[${getCellAdr(cell)}]")
							cellsToHighlight[HintHighlight.REGION] = group.cells.map { it.rowIndex to it.columnIndex }
							cellsToHighlight[HintHighlight.CAUSE] = group.cells
								.filter { it.value == candidate }
								.map { it.rowIndex to it.columnIndex }
							cellsToHighlight[HintHighlight.TARGET] = listOf(cell).map { it.rowIndex to it.columnIndex }
							return@checkCandidatesForObsoleteValue true
						}
					}
				}
			}
		}
		return false
	}

}

