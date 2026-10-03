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

package org.moire.opensudoku.ui

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import org.moire.opensudoku.game.SudokuBoard
import org.moire.opensudoku.game.SudokuGame
import org.moire.opensudoku.ui.game.OpenSudokuPlayScreen
import org.moire.opensudoku.ui.game.SudokuGameState
import org.moire.opensudoku.ui.theme.OpenSudokuTheme

private const val DEFAULT_PUZZLE = "052006000160900004049803620400000800083201590001000002097305240200009056000100970"

/**
 * Top-level root application Composable for OpenSudoku across all platforms.
 */
@Composable
fun OpenSudokuApp(
    modifier: Modifier = Modifier,
    initialPuzzle: String = DEFAULT_PUZZLE,
    title: String = "OpenSudoku",
    darkTheme: Boolean = false
) {
    val gameState = remember(initialPuzzle, title) {
        val (board, _) = SudokuBoard.deserialize(initialPuzzle, false)
        val game = SudokuGame(board)
        SudokuGameState(game = game, title = title)
    }

    OpenSudokuTheme(darkTheme = darkTheme) {
        OpenSudokuPlayScreen(
            gameState = gameState,
            modifier = modifier
        )
    }
}
