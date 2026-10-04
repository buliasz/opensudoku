/*
 * This file is part of Open Sudoku - an open-source Sudoku game.
 * Copyright (C) 2009-2026 by Open Sudoku authors.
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
import org.moire.opensudoku.game.SudokuGame
import org.moire.opensudoku.gui.asStringResolver

typealias RatingResultState = org.moire.opensudoku.game.rating.RatingResultState
typealias PuzzleRatingStepData = org.moire.opensudoku.game.rating.PuzzleRatingStepData

/**
 * Android compatibility wrapper delegating to the shared Multiplatform PuzzleRating engine.
 */
class PuzzleRating(
	game: SudokuGame,
	val context: Context
) : org.moire.opensudoku.game.rating.PuzzleRating(game, context.asStringResolver())
