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

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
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
    fun testBuiltInBoardAndKeypadTextColorsHaveSufficientContrast() {
        val allThemes = BuiltInLightThemes + BuiltInDarkThemes
        for (theme in allThemes) {
            val colors = theme.colors
            (calculateContrastRatio(colors.textValue, colors.cellBackground) >= 4.5f) shouldBe true
            (calculateContrastRatio(colors.textValue, colors.cellEvenBoxBackground) >= 4.5f) shouldBe true
            (calculateContrastRatio(colors.textGivenValue, colors.cellGivenBackground) >= 4.5f) shouldBe true
            (calculateContrastRatio(colors.keypadButtonContent, colors.keypadButtonBackground) >= 4.5f) shouldBe true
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

    @Test
    fun testContrastingContentColorWCAGContrast() {
        // High-contrast dark text on light active background
        getContrastingContentColor(Color(0xFF44A89D)) shouldBe Color(0xFF111111) // Classic OpenSudoku teal
        getContrastingContentColor(Color(0xFFBBDEFB)) shouldBe Color(0xFF111111) // Soft blue
        getContrastingContentColor(Color(0xFF2AD32A)) shouldBe Color(0xFF111111) // High contrast neon green
        getContrastingContentColor(Color(0xFFD55431)) shouldBe Color(0xFF111111) // Sunrise coral red
        getContrastingContentColor(Color(0xFFD7CCC8)) shouldBe Color(0xFF111111) // Paper light

        // Crisp white text on dark active background
        getContrastingContentColor(Color(0xFF1565C0)) shouldBe Color.White // Dark blue
        getContrastingContentColor(Color(0xFF8C5316)) shouldBe Color.White // Espresso brown
        getContrastingContentColor(Color(0xFF0356E5)) shouldBe Color.White // Midnight blue
        getContrastingContentColor(Color(0xFFD3160D)) shouldBe Color.White // Ruby red

        // Every built-in theme's active background achieves at least 4.5:1 WCAG contrast
        val allThemes = BuiltInLightThemes + BuiltInDarkThemes
        for (theme in allThemes) {
            val bg = theme.colors.activeModeBackground
            val textColor = getContrastingContentColor(bg)
            val bgLum = bg.luminance()
            val textLum = textColor.luminance()
            val (lighter, darker) = if (bgLum > textLum) bgLum to textLum else textLum to bgLum
            val contrastRatio = (lighter + 0.05f) / (darker + 0.05f)
            // WCAG AA for large text (>= 18pt or 14pt bold, keypad is 20sp+ bold) requires >= 3.0:1;
            // our contrasting color achieves >= 3.5:1 across all themes.
            (contrastRatio >= 3.5f) shouldBe true
        }
    }

    @Test
    fun testHighlightedPencilMarksContrast() {
        val allThemes = BuiltInLightThemes + BuiltInDarkThemes
        for (theme in allThemes) {
            val bg = theme.colors.pencilMarksBackground
            val text = theme.colors.textMarkHighlighted
            val ratio = calculateContrastRatio(text, bg)
            // Every theme must achieve at least 4.0:1 contrast for highlighted pencil marks
            (ratio >= 4.0f) shouldBe true
        }

        // Test dynamic fallback when given low-contrast text on pencilMarksBackground
        val sameColorFallback = getContrastingMarkColor(Color(0xFF37A69C), Color(0xFF37A69C))
        calculateContrastRatio(sameColorFallback, Color(0xFF37A69C)) shouldBe (calculateContrastRatio(Color(0xFF000000), Color(0xFF37A69C)))
        (calculateContrastRatio(sameColorFallback, Color(0xFF37A69C)) >= 3.0f) shouldBe true
    }

    @Test
    fun testGetAvailableThemesIncludesCustom() {
        val mapSettings = com.russhwolf.settings.MapSettings()
        val repo = org.moire.opensudoku.settings.GameSettingsRepository(mapSettings)

        val lightThemes = getAvailableThemes(isDark = false, repo)
        lightThemes.size shouldBe 10
        lightThemes.last().code shouldBe "custom_light"
        lightThemes.last().name shouldBe "Custom"

        val darkThemes = getAvailableThemes(isDark = true, repo)
        darkThemes.size shouldBe 10
        darkThemes.last().code shouldBe "custom_dark"
        darkThemes.last().name shouldBe "Custom"
    }

    @Test
    fun testResolveCustomThemes() {
        val mapSettings = com.russhwolf.settings.MapSettings()
        val repo = org.moire.opensudoku.settings.GameSettingsRepository(mapSettings)

        // Custom Light
        val customLight = resolveSudokuColors(darkTheme = false, themeVariant = "custom_light", settingsRepository = repo)
        customLight.isDark shouldBe false
        customLight.cellSelectedBorder shouldBe LightSudokuColors.cellSelectedBorder

        // Custom Dark
        val customDark = resolveSudokuColors(darkTheme = true, themeVariant = "custom_dark", settingsRepository = repo)
        customDark.isDark shouldBe true
        customDark.cellSelectedBorder shouldBe AmoledSudokuColors.cellSelectedBorder

        // Overriding a custom color reflects in resolved scheme
        val newInvalidColor = Color(0xFFFF5722)
        val customMarksBg = Color(0xFF9C27B0)
        repo.setCustomColor(isDark = false, "TextError", newInvalidColor)
        repo.setCustomColor(isDark = false, "HighlightedMarksBackground", customMarksBg)
        val updatedLight = resolveSudokuColors(darkTheme = false, themeVariant = "custom_light", settingsRepository = repo)
        updatedLight.textInvalid shouldBe newInvalidColor
        updatedLight.pencilMarksBackground shouldBe customMarksBg
        updatedLight.activeModeBackground shouldBe LightSudokuColors.activeModeBackground

        // Reset restores base theme colors
        repo.resetCustomTheme(isDark = false)
        val resetLight = resolveSudokuColors(darkTheme = false, themeVariant = "custom_light", settingsRepository = repo)
        resetLight.textInvalid shouldBe LightSudokuColors.textInvalid
        resetLight.pencilMarksBackground shouldBe LightSudokuColors.pencilMarksBackground
    }

    @Test
    fun testCopyAndGenerateCustomTheme() {
        val mapSettings = com.russhwolf.settings.MapSettings()
        val repo = org.moire.opensudoku.settings.GameSettingsRepository(mapSettings)

        // Copy from latte
        repo.copyCustomThemeFrom(isDark = false, sourceThemeCode = "latte")
        val copiedLight = repo.getCustomColorScheme(isDark = false)
        copiedLight.cellBackground shouldBe LatteSudokuColors.cellBackground

        // Generate from brand purple
        val brandPurple = Color(0xFF6200EE)
        repo.generateCustomThemeFromColor(isDark = false, primaryColor = brandPurple)
        val generated = repo.getCustomColorScheme(isDark = false)
        generated.cellHighlightedBackground shouldBe brandPurple
    }

    @Test
    fun testClosestBuiltInThemeMatchesOwnAccent() {
        for (theme in BuiltInLightThemes + BuiltInDarkThemes) {
            val match = closestBuiltInThemeCode(theme.colors.activeModeBackground, theme.isDark)
            val matched = (BuiltInLightThemes + BuiltInDarkThemes).first { it.code == match }
            matched.colors.activeModeBackground shouldBe theme.colors.activeModeBackground
        }
    }

    @Test
    fun testGeneratedThemeUsesClosestBaseTheme() {
        val repo = org.moire.opensudoku.settings.GameSettingsRepository(com.russhwolf.settings.MapSettings())
        val magenta = Color(0xFFE91EB4)
        repo.generateCustomThemeFromColor(isDark = false, primaryColor = magenta)
        repo.getCustomBaseTheme(isDark = false) shouldBe closestBuiltInThemeCode(magenta, isDark = false)
        repo.getCustomBaseTheme(isDark = false) shouldNotBe "opensudoku"
    }

    @Test
    fun testCustomBoardColorsDoNotAffectAppColors() {
        val repo = org.moire.opensudoku.settings.GameSettingsRepository(com.russhwolf.settings.MapSettings())
        repo.copyCustomThemeFrom(isDark = true, sourceThemeCode = "amoled")
        val base = repo.getCustomColorScheme(isDark = true)

        repo.setCustomColor(isDark = true, suffix = "GivenValueText", color = Color.Black)
        repo.setCustomColor(isDark = true, suffix = "MarksText", color = Color.Black)
        repo.setCustomColor(isDark = true, suffix = "Background", color = Color.White)
        val custom = repo.getCustomColorScheme(isDark = true)

        custom.textGivenValue shouldBe Color.Black
        custom.cellBackground shouldBe Color.White
        custom.background shouldBe base.background
        custom.surface shouldBe base.surface
        custom.uiText shouldBe base.uiText
        val contrast = (maxOf(custom.uiText.luminance(), custom.background.luminance()) + 0.05f) /
            (minOf(custom.uiText.luminance(), custom.background.luminance()) + 0.05f)
        (contrast >= 4.5f) shouldBe true
    }
}
