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

package org.moire.opensudoku.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider

@Composable
fun OpenSudokuTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    themeVariant: String = "opensudoku",
    content: @Composable () -> Unit
) {
    val sudokuColors = when {
        darkTheme && themeVariant == "amoled" -> AmoledSudokuColors
        darkTheme -> DarkSudokuColors
        themeVariant == "paper" -> PaperSudokuColors
        themeVariant == "high_contrast" -> HighContrastSudokuColors
        else -> LightSudokuColors
    }
    val materialColors = if (darkTheme) {
        darkColorScheme(
            primary = sudokuColors.cellSelectedBorder,
            background = sudokuColors.background,
            surface = sudokuColors.surface,
            error = sudokuColors.textInvalid
        )
    } else {
        lightColorScheme(
            primary = sudokuColors.cellSelectedBorder,
            background = sudokuColors.background,
            surface = sudokuColors.surface,
            error = sudokuColors.textInvalid
        )
    }

    CompositionLocalProvider(LocalSudokuColors provides sudokuColors) {
        MaterialTheme(
            colorScheme = materialColors,
            content = content
        )
    }
}
