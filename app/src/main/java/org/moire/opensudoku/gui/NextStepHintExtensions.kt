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

package org.moire.opensudoku.gui

import android.annotation.SuppressLint
import android.content.Context
import org.moire.opensudoku.game.NextStepHint
import org.moire.opensudoku.game.SudokuBoard
import org.moire.opensudoku.game.nextstep.HintLevels
import org.moire.opensudoku.game.nextstep.StringResolver

fun Context.asStringResolver(): StringResolver = object : StringResolver {
	@SuppressLint("DiscouragedApi")
	override fun getString(stringRes: String, vararg formatArgs: Any): String {
		val id = resources.getIdentifier(stringRes, "string", packageName)
		return if (id != 0) this@asStringResolver.getString(id, *formatArgs) else stringRes
	}

	@SuppressLint("DiscouragedApi")
	override fun getQuantityString(pluralsRes: String, quantity: Int, vararg formatArgs: Any): String {
		val id = resources.getIdentifier(pluralsRes, "plurals", packageName)
		return if (id != 0) this@asStringResolver.resources.getQuantityString(id, quantity, *formatArgs) else pluralsRes
	}
}

fun NextStepHint(context: Context, board: SudokuBoard, hintLevel: HintLevels): NextStepHint =
	NextStepHint(context.asStringResolver(), board, hintLevel)
