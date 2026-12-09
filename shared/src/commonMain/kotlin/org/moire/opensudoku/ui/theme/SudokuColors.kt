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
import androidx.compose.ui.graphics.luminance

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
    val pencilMarksBackground: Color = activeModeBackground,
    val isDark: Boolean
) {
    val uiText: Color get() = keypadButtonContent
    val uiTextSecondary: Color get() = keypadButtonContent.copy(alpha = 0.7f)
}

val LightSudokuColors = SudokuColorScheme(
    background = Color(0xFFF8F9FA),
    surface = Color(0xFFFFFFFF),
    cellBackground = Color(0xFFFFFFFF),
    cellEvenBoxBackground = Color(0xFFFFFFFF),
    cellGivenBackground = Color(0xFFD1FDF9),
    cellTouchedBackground = Color(0xFF4BAFA6),
    cellHighlightedBackground = Color(0xFF4EBDB3),
    cellInvalidBackground = Color(0xFFFFDAD6),
    cellSelectedBorder = Color(0xFFE2F700),
    gridLine = Color(0xFF009587),
    sectorLine = Color(0xFF009587),
    textValue = Color(0xFF000000),
    textGivenValue = Color(0xFF416D85),
    textTouched = Color(0xFFFFFFFF),
    textHighlighted = Color(0xFF000000),
    textInvalid = Color(0xFF410002),
    textMark = Color(0xFF000000),
    textMarkHighlighted = Color(0xFF000000),
    keypadButtonBackground = Color(0xFFECEFF1),
    keypadButtonContent = Color(0xFF263238),
    activeModeBackground = Color(0xFF44A89D),
    pencilMarksBackground = Color(0xFF44A89D),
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
    textMarkHighlighted = Color(0xFFFFFFFF),
    keypadButtonBackground = Color(0xFF2A2A2A),
    keypadButtonContent = Color(0xFFEEEEEE),
    activeModeBackground = Color(0xFF1565C0),
    isDark = true
)

val AmoledSudokuColors = SudokuColorScheme(
    background = Color(0xFF000000),
    surface = Color(0xFF0A0A0A),
    cellBackground = Color(0xFF000000),
    cellEvenBoxBackground = Color(0xFF111111),
    cellGivenBackground = Color(0xFF003848),
    cellTouchedBackground = Color(0xFF142436),
    cellHighlightedBackground = Color(0xFF166F71),
    cellInvalidBackground = Color(0xFF93000A),
    cellSelectedBorder = Color(0xFF00FFF5),
    gridLine = Color(0xFF262626),
    sectorLine = Color(0xFF378981),
    textValue = Color(0xFF90CAF9),
    textGivenValue = Color(0xFFCCCCCC),
    textTouched = Color(0xFFBBDEFB),
    textHighlighted = Color(0xFFFFFFFF),
    textInvalid = Color(0xFFFFB4AB),
    textMark = Color(0xFFB0BEC5),
    textMarkHighlighted = Color(0xFF000000),
    keypadButtonBackground = Color(0xFF161616),
    keypadButtonContent = Color(0xFFFFFFFF),
    activeModeBackground = Color(0xFF21A5A9),
    isDark = true
)

val LatteSudokuColors = SudokuColorScheme(
    background = Color(0xFFFDFBF7),
    surface = Color(0xFFFFFFFF),
    cellBackground = Color(0xFFFFFFFF),
    cellEvenBoxBackground = Color(0xFFF7F1EA),
    cellGivenBackground = Color(0xFFFFFDE7),
    cellTouchedBackground = Color(0xFFEBD5C5),
    cellHighlightedBackground = Color(0xFFE68A49),
    cellInvalidBackground = Color(0xFFFFDAD6),
    cellSelectedBorder = Color(0xFF432D24),
    gridLine = Color(0xFFD7C2B2),
    sectorLine = Color(0xFF955423),
    textValue = Color(0xFF432D24),
    textGivenValue = Color(0xFF000000),
    textTouched = Color(0xFF000000),
    textHighlighted = Color(0xFFFFFFFF),
    textInvalid = Color(0xFFB71C1C),
    textMark = Color(0xFF75553E),
    textMarkHighlighted = Color(0xFF000000),
    keypadButtonBackground = Color(0xFFF3ECE4),
    keypadButtonContent = Color(0xFF432D24),
    activeModeBackground = Color(0xFFD77834),
    isDark = false
)

val SunriseSudokuColors = SudokuColorScheme(
    background = Color(0xFFFFF8F6),
    surface = Color(0xFFFFFFFF),
    cellBackground = Color(0xFFFFFFFF),
    cellEvenBoxBackground = Color(0xFFFFF0EC),
    cellGivenBackground = Color(0xFFFFF3E0),
    cellTouchedBackground = Color(0xFFF7D6E4),
    cellHighlightedBackground = Color(0xFFEF9584),
    cellInvalidBackground = Color(0xFFFFDAD6),
    cellSelectedBorder = Color(0xFFF22972),
    gridLine = Color(0xFFF5C4B8),
    sectorLine = Color(0xFFCE4416),
    textValue = Color(0xFF3E1A11),
    textGivenValue = Color(0xFF000000),
    textTouched = Color(0xFF000000),
    textHighlighted = Color(0xFFFFFFFF),
    textInvalid = Color(0xFFB71C1C),
    textMark = Color(0xFF8D5545),
    textMarkHighlighted = Color(0xFF000000),
    keypadButtonBackground = Color(0xFFFFECE6),
    keypadButtonContent = Color(0xFF5C2010),
    activeModeBackground = Color(0xFFD55431),
    isDark = false
)

val CrystalSudokuColors = SudokuColorScheme(
    background = Color(0xFFF4FBFE),
    surface = Color(0xFFFFFFFF),
    cellBackground = Color(0xFFFFFFFF),
    cellEvenBoxBackground = Color(0xFFEAF5FA),
    cellGivenBackground = Color(0xFFE1F5FE),
    cellTouchedBackground = Color(0xFFB3E5FC),
    cellHighlightedBackground = Color(0xFF81D4FA),
    cellInvalidBackground = Color(0xFFFFDAD6),
    cellSelectedBorder = Color(0xFFD500F9),
    gridLine = Color(0xFFB3E5FC),
    sectorLine = Color(0xFF03A9F4),
    textValue = Color(0xFF01579B),
    textGivenValue = Color(0xFF000000),
    textTouched = Color(0xFF003865),
    textHighlighted = Color(0xFF000000),
    textInvalid = Color(0xFFB71C1C),
    textMark = Color(0xFF4D9DC1),
    textMarkHighlighted = Color(0xFF000000),
    keypadButtonBackground = Color(0xFFE1F5FE),
    keypadButtonContent = Color(0xFF01579B),
    activeModeBackground = Color(0xFF4D9DC1),
    isDark = false
)

val EmeraldSudokuColors = SudokuColorScheme(
    background = Color(0xFFF5FAF5),
    surface = Color(0xFFFFFFFF),
    cellBackground = Color(0xFFFFFFFF),
    cellEvenBoxBackground = Color(0xFFEBF5EB),
    cellGivenBackground = Color(0xFFD0F8CE),
    cellTouchedBackground = Color(0xFFB9F6CA),
    cellHighlightedBackground = Color(0xFF42BD41),
    cellInvalidBackground = Color(0xFFFFDAD6),
    cellSelectedBorder = Color(0xFF154D3E),
    gridLine = Color(0xFFA5D6A7),
    sectorLine = Color(0xFF259B24),
    textValue = Color(0xFF1B5E20),
    textGivenValue = Color(0xFF000000),
    textTouched = Color(0xFF004D10),
    textHighlighted = Color(0xFFFFFFFF),
    textInvalid = Color(0xFFB71C1C),
    textMark = Color(0xFF2D972C),
    textMarkHighlighted = Color(0xFF000000),
    keypadButtonBackground = Color(0xFFE8F5E9),
    keypadButtonContent = Color(0xFF154D3E),
    activeModeBackground = Color(0xFF2D972C),
    isDark = false
)

val AmethystSudokuColors = SudokuColorScheme(
    background = Color(0xFFFAF5FB),
    surface = Color(0xFFFFFFFF),
    cellBackground = Color(0xFFFFFFFF),
    cellEvenBoxBackground = Color(0xFFF3EAF5),
    cellGivenBackground = Color(0xFFF3E5F5),
    cellTouchedBackground = Color(0xFFE1BEE7),
    cellHighlightedBackground = Color(0xFFCE93D8),
    cellInvalidBackground = Color(0xFFFFDAD6),
    cellSelectedBorder = Color(0xFFAA00FF),
    gridLine = Color(0xFFCE93D8),
    sectorLine = Color(0xFF9C27B0),
    textValue = Color(0xFF4A148C),
    textGivenValue = Color(0xFF000000),
    textTouched = Color(0xFF38006B),
    textHighlighted = Color(0xFFFFFFFF),
    textInvalid = Color(0xFFB71C1C),
    textMark = Color(0xFF975BA0),
    textMarkHighlighted = Color(0xFF000000),
    keypadButtonBackground = Color(0xFFF3E5F5),
    keypadButtonContent = Color(0xFF4A148C),
    activeModeBackground = Color(0xFF975BA0),
    isDark = false
)

val PaperSudokuColors = SudokuColorScheme(
    background = Color(0xFFF7EED8),
    surface = Color(0xFFFCF6E8),
    cellBackground = Color(0xFFFCF6E8),
    cellEvenBoxBackground = Color(0xFFEFE2C6),
    cellGivenBackground = Color(0xFFF3E8CE),
    cellTouchedBackground = Color(0xFFE2D1B2),
    cellHighlightedBackground = Color(0xFFFFECB3),
    cellInvalidBackground = Color(0xFFFFCDD2),
    cellSelectedBorder = Color(0xFF8D6E63),
    gridLine = Color(0xFFD7CCC8),
    sectorLine = Color(0xFF4E342E),
    textValue = Color(0xFF3E2723),
    textGivenValue = Color(0xFF1B0000),
    textTouched = Color(0xFF5D4037),
    textHighlighted = Color(0xFFE65100),
    textInvalid = Color(0xFFB71C1C),
    textMark = Color(0xFF6D4C41),
    textMarkHighlighted = Color(0xFF000000),
    keypadButtonBackground = Color(0xFFEFE0C2),
    keypadButtonContent = Color(0xFF3E2723),
    activeModeBackground = Color(0xFFD7CCC8),
    isDark = false
)

val GraphPaperLightSudokuColors = SudokuColorScheme(
    background = Color(0xFFF4F6F8),
    surface = Color(0xFFFDFDFD),
    cellBackground = Color(0xFFFDFDFD),
    cellEvenBoxBackground = Color(0xFFCECECE),
    cellGivenBackground = Color(0xFFDDEDFD),
    cellTouchedBackground = Color(0xFFB2DFDB),
    cellHighlightedBackground = Color(0xFF82ADA9),
    cellInvalidBackground = Color(0xFFFFDAD6),
    cellSelectedBorder = Color(0xFF009688),
    gridLine = Color(0xFFBDBDBD),
    sectorLine = Color(0xFF8A8A8A),
    textValue = Color(0xFF004D40),
    textGivenValue = Color(0xFF020202),
    textTouched = Color(0xFF000000),
    textHighlighted = Color(0xFF000000),
    textInvalid = Color(0xFF410002),
    textMark = Color(0xFF546E7A),
    textMarkHighlighted = Color(0xFF000000),
    keypadButtonBackground = Color(0xFFECEFF1),
    keypadButtonContent = Color(0xFF263238),
    activeModeBackground = Color(0xFF37A69C),
    isDark = false
)

val HighContrastSudokuColors = SudokuColorScheme(
    background = Color(0xFFFFFFFF),
    surface = Color(0xFFFFFFFF),
    cellBackground = Color(0xFFFFFFFF),
    cellEvenBoxBackground = Color(0xFFEDEDED),
    cellGivenBackground = Color(0xFFDCDCDC),
    cellTouchedBackground = Color(0xFFCCCCFF),
    cellHighlightedBackground = Color(0xFF69DC69),
    cellInvalidBackground = Color(0xFFFFDAD6),
    cellSelectedBorder = Color(0xFF4747FF),
    gridLine = Color(0xFF757575),
    sectorLine = Color(0xFF000000),
    textValue = Color(0xFF000000),
    textGivenValue = Color(0xFF000000),
    textTouched = Color(0xFF000000),
    textHighlighted = Color(0xFF000000),
    textInvalid = Color(0xFFB71C1C),
    textMark = Color(0xFF424242),
    textMarkHighlighted = Color(0xFF000000),
    keypadButtonBackground = Color(0xFFE0E0E0),
    keypadButtonContent = Color(0xFF000000),
    activeModeBackground = Color(0xFF2AD32A),
    isDark = false
)

val EspressoSudokuColors = SudokuColorScheme(
    background = Color(0xFF140D07),
    surface = Color(0xFF1A120B),
    cellBackground = Color(0xFF000000),
    cellEvenBoxBackground = Color(0xFF1F160E),
    cellGivenBackground = Color(0xFF2F1A13),
    cellTouchedBackground = Color(0xFF543114),
    cellHighlightedBackground = Color(0xFF6D4111),
    cellInvalidBackground = Color(0xFF93000A),
    cellSelectedBorder = Color(0xFFFFFC85),
    gridLine = Color(0xFF432712),
    sectorLine = Color(0xFF8C5316),
    textValue = Color(0xFFE0D0C0),
    textGivenValue = Color(0xFFCCCCCC),
    textTouched = Color(0xFFFFFFFF),
    textHighlighted = Color(0xFFFFFFFF),
    textInvalid = Color(0xFFFFB4AB),
    textMark = Color(0xFFA08875),
    textMarkHighlighted = Color(0xFFFFFFFF),
    keypadButtonBackground = Color(0xFF2B1D12),
    keypadButtonContent = Color(0xFFE0D0C0),
    activeModeBackground = Color(0xFF8C5316),
    isDark = true
)

val HoneyBeeSudokuColors = SudokuColorScheme(
    background = Color(0xFF120B04),
    surface = Color(0xFF1A1005),
    cellBackground = Color(0xFF000000),
    cellEvenBoxBackground = Color(0xFF1F1508),
    cellGivenBackground = Color(0xFF592B06),
    cellTouchedBackground = Color(0xFF7A3E15),
    cellHighlightedBackground = Color(0xFFC57514),
    cellInvalidBackground = Color(0xFF93000A),
    cellSelectedBorder = Color(0xFFFFE47C),
    gridLine = Color(0xFF89381D),
    sectorLine = Color(0xFFE48411),
    textValue = Color(0xFFFFD580),
    textGivenValue = Color(0xFFCCCCCC),
    textTouched = Color(0xFFFFFFFF),
    textHighlighted = Color(0xFFFFFFFF),
    textInvalid = Color(0xFFFFB4AB),
    textMark = Color(0xFFB38954),
    textMarkHighlighted = Color(0xFF000000),
    keypadButtonBackground = Color(0xFF2C1C0A),
    keypadButtonContent = Color(0xFFFFE082),
    activeModeBackground = Color(0xFFE48411),
    isDark = true
)

val MidnightBlueSudokuColors = SudokuColorScheme(
    background = Color(0xFF060B18),
    surface = Color(0xFF0B1224),
    cellBackground = Color(0xFF000000),
    cellEvenBoxBackground = Color(0xFF0F1830),
    cellGivenBackground = Color(0xFF151D6D),
    cellTouchedBackground = Color(0xFF2D077A),
    cellHighlightedBackground = Color(0xFF0256A4),
    cellInvalidBackground = Color(0xFF93000A),
    cellSelectedBorder = Color(0xFF97DCFF),
    gridLine = Color(0xFF4555A6),
    sectorLine = Color(0xFF0356E5),
    textValue = Color(0xFF82B1FF),
    textGivenValue = Color(0xFFCCCCCC),
    textTouched = Color(0xFFFFFFFF),
    textHighlighted = Color(0xFFFFFFFF),
    textInvalid = Color(0xFFFFB4AB),
    textMark = Color(0xFF8C9EFF),
    textMarkHighlighted = Color(0xFFFFFFFF),
    keypadButtonBackground = Color(0xFF121B38),
    keypadButtonContent = Color(0xFFBBDEFB),
    activeModeBackground = Color(0xFF0356E5),
    isDark = true
)

val ForestSudokuColors = SudokuColorScheme(
    background = Color(0xFF061406),
    surface = Color(0xFF0B1F0B),
    cellBackground = Color(0xFF000000),
    cellEvenBoxBackground = Color(0xFF0F290F),
    cellGivenBackground = Color(0xFF073500),
    cellTouchedBackground = Color(0xFF015720),
    cellHighlightedBackground = Color(0xFF2F872F),
    cellInvalidBackground = Color(0xFF93000A),
    cellSelectedBorder = Color(0xFF65FF65),
    gridLine = Color(0xFF0A8F08),
    sectorLine = Color(0xFF38A638),
    textValue = Color(0xFFA5D6A7),
    textGivenValue = Color(0xFFCCCCCC),
    textTouched = Color(0xFFFFFFFF),
    textHighlighted = Color(0xFFFFFFFF),
    textInvalid = Color(0xFFFFB4AB),
    textMark = Color(0xFF81C784),
    textMarkHighlighted = Color(0xFF000000),
    keypadButtonBackground = Color(0xFF0F2B0F),
    keypadButtonContent = Color(0xFFC8E6C9),
    activeModeBackground = Color(0xFF38A638),
    isDark = true
)

val RubySudokuColors = SudokuColorScheme(
    background = Color(0xFF140507),
    surface = Color(0xFF1F090B),
    cellBackground = Color(0xFF000000),
    cellEvenBoxBackground = Color(0xFF290E11),
    cellGivenBackground = Color(0xFF400000),
    cellTouchedBackground = Color(0xFF710A2A),
    cellHighlightedBackground = Color(0xFFB0120A),
    cellInvalidBackground = Color(0xFF93000A),
    cellSelectedBorder = Color(0xFFFD75A0),
    gridLine = Color(0xFFDD191D),
    sectorLine = Color(0xFFD3160D),
    textValue = Color(0xFFFF8A80),
    textGivenValue = Color(0xFFCCCCCC),
    textTouched = Color(0xFFFFFFFF),
    textHighlighted = Color(0xFFFFFFFF),
    textInvalid = Color(0xFFFFB4AB),
    textMark = Color(0xFFE57373),
    textMarkHighlighted = Color(0xFFFFFFFF),
    keypadButtonBackground = Color(0xFF2B0C10),
    keypadButtonContent = Color(0xFFFFCDD2),
    activeModeBackground = Color(0xFFD3160D),
    isDark = true
)

val PaperDarkSudokuColors = SudokuColorScheme(
    background = Color(0xFF262626),
    surface = Color(0xFF323232),
    cellBackground = Color(0xFF323232),
    cellEvenBoxBackground = Color(0xFF3A3A3A),
    cellGivenBackground = Color(0xFF424242),
    cellTouchedBackground = Color(0xFF7F8C85),
    cellHighlightedBackground = Color(0xFF486F6A),
    cellInvalidBackground = Color(0xFF93000A),
    cellSelectedBorder = Color(0xFF63FAE7),
    gridLine = Color(0xFF757575),
    sectorLine = Color(0xFF709792),
    textValue = Color(0xFFD7CCC8),
    textGivenValue = Color(0xFFCCCCCC),
    textTouched = Color(0xFFFFFFFF),
    textHighlighted = Color(0xFFFFFFFF),
    textInvalid = Color(0xFFFFB4AB),
    textMark = Color(0xFFA1887F),
    textMarkHighlighted = Color(0xFF000000),
    keypadButtonBackground = Color(0xFF424242),
    keypadButtonContent = Color(0xFFD7CCC8),
    activeModeBackground = Color(0xFF709792),
    isDark = true
)

val GraphPaperDarkSudokuColors = SudokuColorScheme(
    background = Color(0xFF3D3D3D),
    surface = Color(0xFF515151),
    cellBackground = Color(0xFF515151),
    cellEvenBoxBackground = Color(0xFF424242),
    cellGivenBackground = Color(0xFF585F64),
    cellTouchedBackground = Color(0xFF6F8E92),
    cellHighlightedBackground = Color(0xFF5C837F),
    cellInvalidBackground = Color(0xFF93000A),
    cellSelectedBorder = Color(0xFF00FFDF),
    gridLine = Color(0xFF757575),
    sectorLine = Color(0xFF87BDB8),
    textValue = Color(0xFFFDFDFD),
    textGivenValue = Color(0xFFFDFDFD),
    textTouched = Color(0xFFFFFFFF),
    textHighlighted = Color(0xFFFFFFFF),
    textInvalid = Color(0xFFFFB4AB),
    textMark = Color(0xFFB0BEC5),
    textMarkHighlighted = Color(0xFF000000),
    keypadButtonBackground = Color(0xFF383838),
    keypadButtonContent = Color(0xFFFDFDFD),
    activeModeBackground = Color(0xFF87BDB8),
    isDark = true
)

val HighContrastDarkSudokuColors = SudokuColorScheme(
    background = Color(0xFF000000),
    surface = Color(0xFF000000),
    cellBackground = Color(0xFF000000),
    cellEvenBoxBackground = Color(0xFF141414),
    cellGivenBackground = Color(0xFF282828),
    cellTouchedBackground = Color(0xFF313168),
    cellHighlightedBackground = Color(0xFF124912),
    cellInvalidBackground = Color(0xFF93000A),
    cellSelectedBorder = Color(0xFFFFE93A),
    gridLine = Color(0xFF666666),
    sectorLine = Color(0xFFFFFFFF),
    textValue = Color(0xFFFFFFFF),
    textGivenValue = Color(0xFFFFFFFF),
    textTouched = Color(0xFFFFFFFF),
    textHighlighted = Color(0xFFFFFFFF),
    textInvalid = Color(0xFFFFB4AB),
    textMark = Color(0xFFCCCCCC),
    textMarkHighlighted = Color(0xFFFFFFFF),
    keypadButtonBackground = Color(0xFF222222),
    keypadButtonContent = Color(0xFFFFFFFF),
    activeModeBackground = Color(0xFF248C24),
    isDark = true
)

@Immutable
data class ThemeDefinition(
    val code: String,
    val name: String,
    val isDark: Boolean,
    val colors: SudokuColorScheme
)

val BuiltInLightThemes: List<ThemeDefinition> = listOf(
    ThemeDefinition("opensudoku", "Classic (OpenSudoku)", false, LightSudokuColors),
    ThemeDefinition("latte", "Caramel Latte", false, LatteSudokuColors),
    ThemeDefinition("sunrise", "Sunrise", false, SunriseSudokuColors),
    ThemeDefinition("crystal", "Crystal", false, CrystalSudokuColors),
    ThemeDefinition("emerald", "Emerald", false, EmeraldSudokuColors),
    ThemeDefinition("amethyst", "Amethyst", false, AmethystSudokuColors),
    ThemeDefinition("paper_light", "Paper", false, PaperSudokuColors),
    ThemeDefinition("graph_paper_light", "Graph Paper", false, GraphPaperLightSudokuColors),
    ThemeDefinition("high_contrast_light", "High Contrast", false, HighContrastSudokuColors)
)

val BuiltInDarkThemes: List<ThemeDefinition> = listOf(
    ThemeDefinition("amoled", "AMOLED (Pure Black)", true, AmoledSudokuColors),
    ThemeDefinition("espresso", "Espresso", true, EspressoSudokuColors),
    ThemeDefinition("honey_bee", "Honey Bee", true, HoneyBeeSudokuColors),
    ThemeDefinition("midnight_blue", "Midnight Blue", true, MidnightBlueSudokuColors),
    ThemeDefinition("forest", "Forest", true, ForestSudokuColors),
    ThemeDefinition("ruby", "Ruby", true, RubySudokuColors),
    ThemeDefinition("paper_dark", "Paper Dark", true, PaperDarkSudokuColors),
    ThemeDefinition("graph_paper_dark", "Graph Paper Dark", true, GraphPaperDarkSudokuColors),
    ThemeDefinition("high_contrast_dark", "High Contrast Dark", true, HighContrastDarkSudokuColors)
)

fun getAvailableThemes(
    isDark: Boolean,
    settingsRepository: org.moire.opensudoku.settings.GameSettingsRepository? = null
): List<ThemeDefinition> {
    val builtIn = if (isDark) BuiltInDarkThemes else BuiltInLightThemes
    val customCode = if (isDark) "custom_dark" else "custom_light"
    val customColors = if (settingsRepository != null) {
        settingsRepository.getCustomColorScheme(isDark)
    } else {
        if (isDark) AmoledSudokuColors else LightSudokuColors
    }
    val customTheme = ThemeDefinition(
        code = customCode,
        name = "Custom",
        isDark = isDark,
        colors = customColors
    )
    return builtIn + customTheme
}

val LocalSudokuColors = staticCompositionLocalOf { LightSudokuColors }
 
/**
 * Computes a high-contrast text color (dark charcoal/black or white) against any background color
 * using WCAG contrast ratios to ensure maximum readability for highlighted/active elements.
 */
fun getContrastingContentColor(backgroundColor: Color): Color {
    val lum = backgroundColor.luminance()
    val contrastWithWhite = 1.05f / (lum + 0.05f)
    val contrastWithBlack = (lum + 0.05f) / 0.05f
    return if (contrastWithBlack >= contrastWithWhite) Color(0xFF111111) else Color.White
}

/**
 * Calculates WCAG contrast ratio between two colors (ranging from 1.0 to 21.0).
 */
fun calculateContrastRatio(color1: Color, color2: Color): Float {
    val lum1 = color1.luminance()
    val lum2 = color2.luminance()
    val lighter = maxOf(lum1, lum2)
    val darker = minOf(lum1, lum2)
    return (lighter + 0.05f) / (darker + 0.05f)
}

/**
 * Returns a guaranteed contrasting color for pencil marks rendered on a background.
 * If textColor already has sufficient contrast (>= 3.0:1), textColor is returned;
 * otherwise dynamically falls back to high-contrast black or white.
 */
fun getContrastingMarkColor(textColor: Color, backgroundColor: Color): Color {
    return if (calculateContrastRatio(textColor, backgroundColor) < 3.0f) {
        val lum = backgroundColor.luminance()
        val contrastWithWhite = 1.05f / (lum + 0.05f)
        val contrastWithBlack = (lum + 0.05f) / 0.05f
        if (contrastWithBlack >= contrastWithWhite) Color(0xFF000000) else Color(0xFFFFFFFF)
    } else {
        textColor
    }
}
