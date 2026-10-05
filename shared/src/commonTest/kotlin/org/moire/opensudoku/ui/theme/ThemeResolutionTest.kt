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

import io.kotest.matchers.shouldBe
import io.kotest.matchers.shouldNotBe
import kotlin.test.Test

class ThemeResolutionTest {

    @Test
    fun testBuiltInLightThemesCountAndProperties() {
        BuiltInLightThemes.size shouldBe 9
        for (theme in BuiltInLightThemes) {
            theme.isDark shouldBe false
            theme.name.isNotEmpty() shouldBe true
            theme.code.isNotEmpty() shouldBe true
            theme.colors.isDark shouldBe false
        }
    }

    @Test
    fun testBuiltInDarkThemesCountAndProperties() {
        BuiltInDarkThemes.size shouldBe 9
        for (theme in BuiltInDarkThemes) {
            theme.isDark shouldBe true
            theme.name.isNotEmpty() shouldBe true
            theme.code.isNotEmpty() shouldBe true
            theme.colors.isDark shouldBe true
        }
    }

    @Test
    fun testResolveLightThemes() {
        resolveSudokuColors(darkTheme = false, themeVariant = "opensudoku") shouldBe LightSudokuColors
        resolveSudokuColors(darkTheme = false, themeVariant = "latte") shouldBe LatteSudokuColors
        resolveSudokuColors(darkTheme = false, themeVariant = "sunrise") shouldBe SunriseSudokuColors
        resolveSudokuColors(darkTheme = false, themeVariant = "crystal") shouldBe CrystalSudokuColors
        resolveSudokuColors(darkTheme = false, themeVariant = "emerald") shouldBe EmeraldSudokuColors
        resolveSudokuColors(darkTheme = false, themeVariant = "amethyst") shouldBe AmethystSudokuColors
        resolveSudokuColors(darkTheme = false, themeVariant = "paper_light") shouldBe PaperSudokuColors
        resolveSudokuColors(darkTheme = false, themeVariant = "paper") shouldBe PaperSudokuColors
        resolveSudokuColors(darkTheme = false, themeVariant = "graph_paper_light") shouldBe GraphPaperLightSudokuColors
        resolveSudokuColors(darkTheme = false, themeVariant = "high_contrast_light") shouldBe HighContrastSudokuColors
        resolveSudokuColors(darkTheme = false, themeVariant = "high_contrast") shouldBe HighContrastSudokuColors
    }

    @Test
    fun testResolveDarkThemes() {
        resolveSudokuColors(darkTheme = true, themeVariant = "amoled") shouldBe AmoledSudokuColors
        resolveSudokuColors(darkTheme = true, themeVariant = "espresso") shouldBe EspressoSudokuColors
        resolveSudokuColors(darkTheme = true, themeVariant = "honey_bee") shouldBe HoneyBeeSudokuColors
        resolveSudokuColors(darkTheme = true, themeVariant = "midnight_blue") shouldBe MidnightBlueSudokuColors
        resolveSudokuColors(darkTheme = true, themeVariant = "forest") shouldBe ForestSudokuColors
        resolveSudokuColors(darkTheme = true, themeVariant = "ruby") shouldBe RubySudokuColors
        resolveSudokuColors(darkTheme = true, themeVariant = "paper_dark") shouldBe PaperDarkSudokuColors
        resolveSudokuColors(darkTheme = true, themeVariant = "paper") shouldBe PaperDarkSudokuColors
        resolveSudokuColors(darkTheme = true, themeVariant = "graph_paper_dark") shouldBe GraphPaperDarkSudokuColors
        resolveSudokuColors(darkTheme = true, themeVariant = "high_contrast_dark") shouldBe HighContrastDarkSudokuColors
        resolveSudokuColors(darkTheme = true, themeVariant = "high_contrast") shouldBe HighContrastDarkSudokuColors
    }

    @Test
    fun testFallbacks() {
        resolveSudokuColors(darkTheme = false, themeVariant = "non_existent") shouldBe LightSudokuColors
        resolveSudokuColors(darkTheme = true, themeVariant = "non_existent") shouldBe AmoledSudokuColors
    }
}
