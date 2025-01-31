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

/** Strategy: Naked Single
 */
@Suppress("unused")
class NextStepDUMMY(
	private val context: Context,
	private val board: SudokuBoard,
	private val hintLevel: HintLevels ): NextStep( context, board, hintLevel ) {

	/** findNextStep
	 */
	override fun findNextStep(): Boolean {
		return checkForNakedSingle()
	}

	/** Strategy: Naked Single
	 *
	 * Find a cell with only one candidate
	 *
	 * Message:
	 * 			"Naked Single: {5} -> [r5c2]"
	 * 			"-> enter value {5} into [r5c2]"
	 */
	private fun checkForNakedSingle(): Boolean {
		val strategyName = context.getString(R.string.hint_strategy_naked_single)
		nextStepText = "$strategyName - hint level $hintLevel"
		cellsToHighlight[HintHighlight.REGION] = listOf(board.getCell(0,0)).map { it.rowIndex to it.columnIndex }
		return false
	}

}
