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

import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color

@Immutable
data class SudokuColorScheme(
    val background: Color,
    val surface: Color,
    val cellBackground: Color,
    val cellEvenBoxBackground: Color,
    val cellGivenBackground: Color,
    val cellTouchedBackground: Color,
    val cellHighlightedBackground: Color,
    val cellInvalidBackground: Color,
    val cellSelectedBorder: Color,
    val gridLine: Color,
    val sectorLine: Color,
    val textValue: Color,
    val textGivenValue: Color,
    val textTouched: Color,
    val textHighlighted: Color,
    val textInvalid: Color,
    val textMark: Color,
    val textMarkHighlighted: Color,
    val keypadButtonBackground: Color,
    val keypadButtonContent: Color,
    val activeModeBackground: Color,
    val isDark: Boolean
)

val LightSudokuColors = SudokuColorScheme(
    background = Color(0xFFF8F9FA),
    surface = Color(0xFFFFFFFF),
    cellBackground = Color(0xFFFFFFFF),
    cellEvenBoxBackground = Color(0xFFF1F3F4),
    cellGivenBackground = Color(0xFFF5F5F5),
    cellTouchedBackground = Color(0xFFE3F2FD),
    cellHighlightedBackground = Color(0xFFFFF9C4),
    cellInvalidBackground = Color(0xFFFFEBEE),
    cellSelectedBorder = Color(0xFF1976D2),
    gridLine = Color(0xFFE0E0E0),
    sectorLine = Color(0xFF212121),
    textValue = Color(0xFF1565C0),
    textGivenValue = Color(0xFF111111),
    textTouched = Color(0xFF0D47A1),
    textHighlighted = Color(0xFFF57F17),
    textInvalid = Color(0xFFC62828),
    textMark = Color(0xFF546E7A),
    textMarkHighlighted = Color(0xFFE65100),
    keypadButtonBackground = Color(0xFFECEFF1),
    keypadButtonContent = Color(0xFF263238),
    activeModeBackground = Color(0xFFBBDEFB),
    isDark = false
)

val DarkSudokuColors = SudokuColorScheme(
    background = Color(0xFF121212),
    surface = Color(0xFF1E1E1E),
    cellBackground = Color(0xFF1E1E1E),
    cellEvenBoxBackground = Color(0xFF252525),
    cellGivenBackground = Color(0xFF181818),
    cellTouchedBackground = Color(0xFF1B2E3D),
    cellHighlightedBackground = Color(0xFF38321B),
    cellInvalidBackground = Color(0xFF3E1818),
    cellSelectedBorder = Color(0xFF42A5F5),
    gridLine = Color(0xFF383838),
    sectorLine = Color(0xFFE0E0E0),
    textValue = Color(0xFF64B5F6),
    textGivenValue = Color(0xFFF5F5F5),
    textTouched = Color(0xFF90CAF9),
    textHighlighted = Color(0xFFFFD54F),
    textInvalid = Color(0xFFEF5350),
    textMark = Color(0xFF90A4AE),
    textMarkHighlighted = Color(0xFFFFB74D),
    keypadButtonBackground = Color(0xFF2A2A2A),
    keypadButtonContent = Color(0xFFEEEEEE),
    activeModeBackground = Color(0xFF1565C0),
    isDark = true
)

val LocalSudokuColors = staticCompositionLocalOf { LightSudokuColors }
