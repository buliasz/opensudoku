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

package org.moire.opensudoku.ui.settings

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import org.moire.opensudoku.game.nextstep.HintLevels
import org.moire.opensudoku.gui.settings.DoubleMarksMode
import org.moire.opensudoku.gui.settings.ImportStrategy
import org.moire.opensudoku.gui.settings.InputMethodMode
import org.moire.opensudoku.gui.settings.SameValueHighlightMode
import org.moire.opensudoku.gui.settings.WrongValueHighlightMode
import org.moire.opensudoku.settings.GameSettingsRepository
import org.moire.opensudoku.settings.THEME_AMOLED
import org.moire.opensudoku.settings.THEME_HIGH_CONTRAST
import org.moire.opensudoku.settings.THEME_OPENSUDOKU
import org.moire.opensudoku.settings.THEME_PAPER
import org.moire.opensudoku.settings.UI_MODE_DARK
import org.moire.opensudoku.settings.UI_MODE_LIGHT
import org.moire.opensudoku.settings.UI_MODE_SYSTEM
import org.moire.opensudoku.ui.common.OpenSudokuTopBar
import org.moire.opensudoku.ui.dialog.ThemePickerDialog
import org.moire.opensudoku.ui.dialog.ThemeSwatchChip
import org.moire.opensudoku.ui.theme.BuiltInDarkThemes
import org.moire.opensudoku.ui.theme.BuiltInLightThemes
import org.moire.opensudoku.ui.theme.LocalSudokuColors
import org.moire.opensudoku.ui.theme.SudokuColorScheme
import org.moire.opensudoku.ui.theme.getAvailableThemes
import org.moire.opensudoku.ui.theme.getContrastingContentColor

@Composable
fun SettingsScreen(
    settingsRepository: GameSettingsRepository?,
    onNavigateBack: () -> Unit,
    onSettingsChanged: () -> Unit = {},
    onNavigateToCustomTheme: ((isDark: Boolean) -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val colors = LocalSudokuColors.current

    var uiMode by remember {
        mutableStateOf(settingsRepository?.uiMode ?: UI_MODE_SYSTEM)
    }
    var lightTheme by remember {
        mutableStateOf(settingsRepository?.theme ?: THEME_OPENSUDOKU)
    }
    var darkTheme by remember {
        mutableStateOf(settingsRepository?.darkTheme ?: THEME_AMOLED)
    }

    var showLightThemePicker by remember { mutableStateOf(false) }
    var showDarkThemePicker by remember { mutableStateOf(false) }

    val currentLightThemeDef = getAvailableThemes(false, settingsRepository).firstOrNull {
        it.code.equals(lightTheme, ignoreCase = true) ||
            (it.code == "paper_light" && lightTheme.equals("paper", ignoreCase = true)) ||
            (it.code == "high_contrast_light" && lightTheme.equals("high_contrast", ignoreCase = true)) ||
            (it.code == "opensudoku" && lightTheme.equals("classic", ignoreCase = true)) ||
            (it.code == "custom_light" && lightTheme.equals("custom", ignoreCase = true))
    } ?: BuiltInLightThemes.first()

    val currentDarkThemeDef = getAvailableThemes(true, settingsRepository).firstOrNull {
        it.code.equals(darkTheme, ignoreCase = true) ||
            (it.code == "paper_dark" && darkTheme.equals("paper", ignoreCase = true)) ||
            (it.code == "high_contrast_dark" && darkTheme.equals("high_contrast", ignoreCase = true)) ||
            (it.code == "custom_dark" && darkTheme.equals("custom", ignoreCase = true))
    } ?: BuiltInDarkThemes.first()

    var activeInputMethod by remember {
        mutableStateOf(settingsRepository?.activeInputMethod ?: InputMethodMode.CONTROL_PANEL)
    }
    var isControlPanelEnabled by remember {
        mutableStateOf(settingsRepository?.isControlPanelEnabled ?: true)
    }
    var isInsertOnTapEnabled by remember {
        mutableStateOf(settingsRepository?.isInsertOnTapEnabled ?: true)
    }
    var isPopupEnabled by remember {
        mutableStateOf(settingsRepository?.isPopupEnabled ?: true)
    }

    var showTime by remember {
        mutableStateOf(settingsRepository?.isShowTime ?: true)
    }
    var showMistakes by remember {
        mutableStateOf(settingsRepository?.isShowMistakeCounter ?: true)
    }
    var showNumberTotals by remember {
        mutableStateOf(settingsRepository?.isShowNumberTotals ?: false)
    }
    var highlightTouched by remember {
        mutableStateOf(settingsRepository?.highlightTouchedCell ?: true)
    }
    var highlightSimilar by remember {
        mutableStateOf(settingsRepository?.isHighlightSimilar ?: true)
    }
    var similarMarksMode by remember {
        mutableStateOf(settingsRepository?.sameValueHighlightMode ?: SameValueHighlightMode.NUMBERS_AND_MARK_VALUES)
    }
    var doubleMarksMode by remember {
        mutableStateOf(settingsRepository?.doubleMarksMode ?: DoubleMarksMode.SINGLE)
    }
    var selectedFont by remember {
        mutableStateOf(settingsRepository?.selectedFont ?: "123456789")
    }
    var validatePencilMarks by remember {
        mutableStateOf(settingsRepository?.isValidatePencilMarks ?: false)
    }
    var showHints by remember {
        mutableStateOf(settingsRepository?.isShowHints ?: true)
    }
    var highlightCompleted by remember {
        mutableStateOf(settingsRepository?.isHighlightCompletedValues ?: true)
    }
    var highlightWrong by remember {
        mutableStateOf(settingsRepository?.highlightWrongValues ?: WrongValueHighlightMode.INDIRECT)
    }
    var removeMarksOnInput by remember {
        mutableStateOf(settingsRepository?.isRemoveMarksOnInput ?: true)
    }

    var skipTitleScreen by remember {
        mutableStateOf(settingsRepository?.isShowPuzzleListOnStartup ?: false)
    }
    var keepScreenOn by remember {
        mutableStateOf(settingsRepository?.keepScreenOn ?: true)
    }
    var screenBorderSize by remember {
        mutableStateOf(settingsRepository?.screenBorderSize ?: 0)
    }
    var bellEnabled by remember {
        mutableStateOf(settingsRepository?.bellEnabled ?: false)
    }
    var hapticFeedbackEnabled by remember {
        mutableStateOf(settingsRepository?.isHapticFeedbackEnabled ?: true)
    }
    var defaultHintLevel by remember {
        mutableStateOf(settingsRepository?.defaultHintLevel ?: HintLevels.LEVEL1)
    }
    var randomOnlyUnsolved by remember {
        mutableStateOf(settingsRepository?.randomOnlyUnsolved ?: true)
    }
    var randomOnlyWithMistakes by remember {
        mutableStateOf(settingsRepository?.randomOnlyWithMistakes ?: false)
    }
    var randomOnlyWithHints by remember {
        mutableStateOf(settingsRepository?.randomOnlyWithHints ?: false)
    }
    var isCellColoringEnabled by remember {
        mutableStateOf(settingsRepository?.isBackgroundColorEnabled ?: true)
    }
    var importStrategy by remember {
        mutableStateOf(settingsRepository?.importStrategy ?: ImportStrategy.NO_DUPLICATES)
    }

    Scaffold(
        modifier = modifier.fillMaxSize(),
        containerColor = colors.background,
        topBar = {
            OpenSudokuTopBar(
                title = "Settings",
                onNavigateBack = onNavigateBack
            )
        }
    ) { paddingValues ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // --- APPEARANCE & THEMES ---
            item {
                SectionHeader("Appearance & Themes")
            }

            // UI Mode: System / Light / Dark
            item {
                SegmentedPickerRow(
                    title = "Theme Mode",
                    options = listOf(
                        UI_MODE_SYSTEM to "System",
                        UI_MODE_LIGHT to "Light",
                        UI_MODE_DARK to "Dark"
                    ),
                    selected = uiMode,
                    onSelectedChange = { newMode ->
                        uiMode = newMode
                        settingsRepository?.uiMode = newMode
                        onSettingsChanged()
                    }
                )
            }

            // Light Theme Variant
            if (uiMode == UI_MODE_SYSTEM || uiMode == UI_MODE_LIGHT) {
                val isCustomLight = currentLightThemeDef.code == "custom_light"
                item {
                    SettingThemePickerRow(
                        title = "Light Theme Palette",
                        selectedThemeName = currentLightThemeDef.name,
                        colorsForTheme = currentLightThemeDef.colors,
                        onClick = { showLightThemePicker = true },
                        onEditClick = if (isCustomLight && onNavigateToCustomTheme != null) {
                            { onNavigateToCustomTheme(false) }
                        } else null
                    )
                }
            }

            // Dark Theme Variant
            if (uiMode == UI_MODE_SYSTEM || uiMode == UI_MODE_DARK) {
                val isCustomDark = currentDarkThemeDef.code == "custom_dark"
                item {
                    SettingThemePickerRow(
                        title = "Dark Theme Palette",
                        selectedThemeName = currentDarkThemeDef.name,
                        colorsForTheme = currentDarkThemeDef.colors,
                        onClick = { showDarkThemePicker = true },
                        onEditClick = if (isCustomDark && onNavigateToCustomTheme != null) {
                            { onNavigateToCustomTheme(true) }
                        } else null
                    )
                }
            }

            // --- GAMEPLAY RULES ---
            item {
                SectionHeader("Gameplay & Highlighting")
            }

            item {
                SegmentedPickerRow(
                    title = "Highlight Incorrect Values",
                    options = listOf(
                        WrongValueHighlightMode.DIRECT to "Immediate",
                        WrongValueHighlightMode.INDIRECT to "On Conflict",
                        WrongValueHighlightMode.OFF to "Off"
                    ),
                    selected = highlightWrong,
                    onSelectedChange = { newMode ->
                        highlightWrong = newMode
                        settingsRepository?.highlightWrongValues = newMode
                    }
                )
            }

            item {
                SettingSwitchRow(
                    title = "Highlight Touched Cell",
                    subtitle = "Highlight row, column, and 3x3 block of active cell",
                    checked = highlightTouched,
                    onCheckedChange = { checked ->
                        highlightTouched = checked
                        settingsRepository?.highlightTouchedCell = checked
                        onSettingsChanged()
                    }
                )
            }

            item {
                SettingSwitchRow(
                    title = "Highlight Similar Numbers",
                    subtitle = "Highlight all cells with the same number as selected",
                    checked = highlightSimilar,
                    onCheckedChange = { checked ->
                        highlightSimilar = checked
                        settingsRepository?.isHighlightSimilar = checked
                        if (!checked) {
                            similarMarksMode = SameValueHighlightMode.NONE
                        } else if (similarMarksMode == SameValueHighlightMode.NONE) {
                            similarMarksMode = SameValueHighlightMode.NUMBERS_AND_MARK_VALUES
                            settingsRepository?.sameValueHighlightMode = SameValueHighlightMode.NUMBERS_AND_MARK_VALUES
                        }
                        onSettingsChanged()
                    }
                )
            }

            if (highlightSimilar) {
                item {
                    SegmentedPickerRow(
                        title = "Similar Pencil Marks Mode",
                        subtitle = "Choose how matching pencil marks are highlighted",
                        options = listOf(
                            SameValueHighlightMode.NUMBERS_AND_MARK_VALUES to "Values Only",
                            SameValueHighlightMode.NUMBERS_AND_MARK_CELLS to "Whole Cells",
                            SameValueHighlightMode.NONE to "Off"
                        ),
                        selected = similarMarksMode,
                        onSelectedChange = { newMode ->
                            similarMarksMode = newMode
                            settingsRepository?.sameValueHighlightMode = newMode
                        }
                    )
                }
            }

            item {
                SegmentedPickerRow(
                    title = "Secondary Pencil Marks",
                    subtitle = when (doubleMarksMode) {
                        DoubleMarksMode.SINGLE -> "Secondary pencil marks disabled (single marks only)"
                        DoubleMarksMode.WITH_POSITIONAL -> "Predefined positions along top and bottom edges"
                        DoubleMarksMode.WITH_CORNER -> "Fill corners first, then towards the center"
                    },
                    options = listOf(
                        DoubleMarksMode.SINGLE to "Off",
                        DoubleMarksMode.WITH_POSITIONAL to "Positional",
                        DoubleMarksMode.WITH_CORNER to "Corners First"
                    ),
                    selected = doubleMarksMode,
                    onSelectedChange = { newMode ->
                        doubleMarksMode = newMode
                        settingsRepository?.doubleMarksMode = newMode
                    }
                )
            }

            item {
                SegmentedPickerRow(
                    title = "Board Symbols",
                    subtitle = "Select symbol set used to represent digits 1 through 9",
                    options = listOf(
                        "123456789" to "123",
                        "ABCDEFGHI" to "ABC",
                        "١٢٣٤٥٦٧٨٩" to "١٢٣",
                        "一二三四五六七八九" to "一二三",
                        "αβγδεζηθι" to "αβγ"
                    ),
                    selected = selectedFont,
                    onSelectedChange = { newFont ->
                        selectedFont = newFont
                        settingsRepository?.selectedFont = newFont
                    }
                )
            }

            item {
                SettingSwitchRow(
                    title = "Validate Pencil Marks",
                    subtitle = "Highlight conflicting pencil marks in row, column, or block",
                    checked = validatePencilMarks,
                    onCheckedChange = { checked ->
                        validatePencilMarks = checked
                        settingsRepository?.isValidatePencilMarks = checked
                        onSettingsChanged()
                    }
                )
            }

            item {
                SettingSwitchRow(
                    title = "Highlight Completed Numbers",
                    subtitle = "Dim numbers on keypad once all 9 are placed",
                    checked = highlightCompleted,
                    onCheckedChange = { checked ->
                        highlightCompleted = checked
                        settingsRepository?.isHighlightCompletedValues = checked
                        onSettingsChanged()
                    }
                )
            }

            item {
                SettingSwitchRow(
                    title = "Auto-remove Pencil Marks",
                    subtitle = "Erase pencil marks in row, column, and block when digit is placed",
                    checked = removeMarksOnInput,
                    onCheckedChange = { checked ->
                        removeMarksOnInput = checked
                        settingsRepository?.isRemoveMarksOnInput = checked
                        onSettingsChanged()
                    }
                )
            }

            item {
                SettingSwitchRow(
                    title = "Cell Background Coloring",
                    subtitle = "Enable 9-color pastel palette for cell marking and advanced solving techniques",
                    checked = isCellColoringEnabled,
                    onCheckedChange = { checked ->
                        isCellColoringEnabled = checked
                        settingsRepository?.isBackgroundColorEnabled = checked
                        onSettingsChanged()
                    }
                )
            }

            // --- INPUT METHOD ---
            item {
                SectionHeader("Input Method")
            }

            item {
                SegmentedPickerRow(
                    title = "Default Input Method",
                    options = listOf(
                        InputMethodMode.CONTROL_PANEL to "Cell-First",
                        InputMethodMode.INSERT_ON_TAP to "Digit-First",
                        InputMethodMode.POPUP_DIAL to "Popup"
                    ),
                    selected = activeInputMethod,
                    isOptionEnabled = { mode ->
                        when (mode) {
                            InputMethodMode.CONTROL_PANEL -> isControlPanelEnabled
                            InputMethodMode.INSERT_ON_TAP -> isInsertOnTapEnabled
                            InputMethodMode.POPUP_DIAL -> isPopupEnabled
                        }
                    },
                    onSelectedChange = { newMode ->
                        activeInputMethod = newMode
                        settingsRepository?.activeInputMethod = newMode
                        onSettingsChanged()
                    }
                )
            }

            item {
                SettingSwitchRow(
                    title = "Cell-First (Select on cell tap)",
                    subtitle = "Select cell first, then choose digit from keypad",
                    checked = isControlPanelEnabled,
                    enabled = !isControlPanelEnabled || isInsertOnTapEnabled || isPopupEnabled,
                    onCheckedChange = { checked ->
                        if (checked || isInsertOnTapEnabled || isPopupEnabled) {
                            isControlPanelEnabled = checked
                            settingsRepository?.isControlPanelEnabled = checked
                            if (!checked && activeInputMethod == InputMethodMode.CONTROL_PANEL) {
                                val fallback = if (isInsertOnTapEnabled) InputMethodMode.INSERT_ON_TAP else InputMethodMode.POPUP_DIAL
                                activeInputMethod = fallback
                                settingsRepository?.activeInputMethod = fallback
                            }
                            onSettingsChanged()
                        }
                    }
                )
            }

            item {
                SettingSwitchRow(
                    title = "Digit-First (Insert on tap)",
                    subtitle = "Select digit first, then tap cells to fill",
                    checked = isInsertOnTapEnabled,
                    enabled = !isInsertOnTapEnabled || isControlPanelEnabled || isPopupEnabled,
                    onCheckedChange = { checked ->
                        if (checked || isControlPanelEnabled || isPopupEnabled) {
                            isInsertOnTapEnabled = checked
                            settingsRepository?.isInsertOnTapEnabled = checked
                            if (!checked && activeInputMethod == InputMethodMode.INSERT_ON_TAP) {
                                val fallback = if (isControlPanelEnabled) InputMethodMode.CONTROL_PANEL else InputMethodMode.POPUP_DIAL
                                activeInputMethod = fallback
                                settingsRepository?.activeInputMethod = fallback
                            }
                            onSettingsChanged()
                        }
                    }
                )
            }

            item {
                SettingSwitchRow(
                    title = "Popup (Pop-up on cell tap)",
                    subtitle = "Tap a cell to open radial/pop-up dial",
                    checked = isPopupEnabled,
                    enabled = !isPopupEnabled || isControlPanelEnabled || isInsertOnTapEnabled,
                    onCheckedChange = { checked ->
                        if (checked || isControlPanelEnabled || isInsertOnTapEnabled) {
                            isPopupEnabled = checked
                            settingsRepository?.isPopupEnabled = checked
                            if (!checked && activeInputMethod == InputMethodMode.POPUP_DIAL) {
                                val fallback = if (isControlPanelEnabled) InputMethodMode.CONTROL_PANEL else InputMethodMode.INSERT_ON_TAP
                                activeInputMethod = fallback
                                settingsRepository?.activeInputMethod = fallback
                            }
                            onSettingsChanged()
                        }
                    }
                )
            }

            // --- DISPLAY & CONTROLS ---
            item {
                SectionHeader("Display")
            }

            item {
                SettingSwitchRow(
                    title = "Show Playing Timer",
                    subtitle = "Track and show elapsed time during gameplay",
                    checked = showTime,
                    onCheckedChange = { checked ->
                        showTime = checked
                        settingsRepository?.isShowTime = checked
                        onSettingsChanged()
                    }
                )
            }

            item {
                SettingSwitchRow(
                    title = "Show Mistake Counter",
                    subtitle = "Count and display number of incorrect inputs",
                    checked = showMistakes,
                    onCheckedChange = { checked ->
                        showMistakes = checked
                        settingsRepository?.isShowMistakeCounter = checked
                        onSettingsChanged()
                    }
                )
            }

            item {
                SettingSwitchRow(
                    title = "Show Number Totals",
                    subtitle = "Show counts of remaining digits below keypad",
                    checked = showNumberTotals,
                    onCheckedChange = { checked ->
                        showNumberTotals = checked
                        settingsRepository?.isShowNumberTotals = checked
                        onSettingsChanged()
                    }
                )
            }

            item {
                SettingSwitchRow(
                    title = "Skip Title Screen",
                    subtitle = "Open puzzle folders directly on application launch",
                    checked = skipTitleScreen,
                    onCheckedChange = { checked ->
                        skipTitleScreen = checked
                        settingsRepository?.isShowPuzzleListOnStartup = checked
                        onSettingsChanged()
                    }
                )
            }

            item {
                SettingSwitchRow(
                    title = "Keep Screen Awake",
                    subtitle = "Prevent screen timeout while playing a puzzle",
                    checked = keepScreenOn,
                    onCheckedChange = { checked ->
                        keepScreenOn = checked
                        settingsRepository?.keepScreenOn = checked
                        onSettingsChanged()
                    }
                )
            }

            item {
                SegmentedPickerRow(
                    title = "Screen Border Inset",
                    options = listOf(
                        0 to "None (0 dp)",
                        8 to "Standard (8 dp)",
                        16 to "Wide (16 dp)"
                    ),
                    selected = screenBorderSize,
                    onSelectedChange = { newInset ->
                        screenBorderSize = newInset
                        settingsRepository?.screenBorderSize = newInset
                        onSettingsChanged()
                    }
                )
            }

            // --- SOUND & HAPTICS ---
            item {
                SectionHeader("Sound & Haptics")
            }

            item {
                SettingSwitchRow(
                    title = "Haptic Feedback",
                    subtitle = "Tactile feedback on button presses and puzzle completion",
                    checked = hapticFeedbackEnabled,
                    onCheckedChange = { checked ->
                        hapticFeedbackEnabled = checked
                        settingsRepository?.isHapticFeedbackEnabled = checked
                        onSettingsChanged()
                    }
                )
            }

            item {
                SettingSwitchRow(
                    title = "Sound Effects",
                    subtitle = "Play audio feedback for mistakes, completed digits, and puzzle completion",
                    checked = bellEnabled,
                    onCheckedChange = { checked ->
                        bellEnabled = checked
                        settingsRepository?.bellEnabled = checked
                        onSettingsChanged()
                    }
                )
            }

            // --- HINTS & ASSISTANCE ---
            item {
                SectionHeader("Hints & Assistance")
            }

            item {
                SettingSwitchRow(
                    title = "Enable Hints",
                    subtitle = "Show hint recommendations and solving guidance during gameplay",
                    checked = showHints,
                    onCheckedChange = { checked ->
                        showHints = checked
                        settingsRepository?.isShowHints = checked
                        onSettingsChanged()
                    }
                )
            }

            if (showHints) {
                item {
                    SegmentedPickerRow(
                        title = "Default Hint Detail",
                        options = listOf(
                            HintLevels.LEVEL1 to "1: Nudge",
                            HintLevels.LEVEL2 to "2: Values",
                            HintLevels.LEVEL3 to "3: Cells",
                            HintLevels.LEVEL4 to "4: Full"
                        ),
                        selected = defaultHintLevel,
                        onSelectedChange = { newLevel ->
                            defaultHintLevel = newLevel
                            settingsRepository?.defaultHintLevel = newLevel
                            onSettingsChanged()
                        }
                    )
                }
            }

            // --- RANDOM PUZZLE FILTERS ---
            item {
                SectionHeader("Random Puzzle Filters")
            }

            item {
                SettingSwitchRow(
                    title = "Only Unsolved Puzzles",
                    subtitle = "Filter out completed puzzles when selecting random",
                    checked = randomOnlyUnsolved,
                    onCheckedChange = { checked ->
                        randomOnlyUnsolved = checked
                        settingsRepository?.randomOnlyUnsolved = checked
                        onSettingsChanged()
                    }
                )
            }

            item {
                SettingSwitchRow(
                    title = "With Recorded Mistakes",
                    subtitle = "Include only puzzles where mistakes were recorded",
                    checked = randomOnlyWithMistakes,
                    onCheckedChange = { checked ->
                        randomOnlyWithMistakes = checked
                        settingsRepository?.randomOnlyWithMistakes = checked
                        onSettingsChanged()
                    }
                )
            }

            item {
                SettingSwitchRow(
                    title = "With Used Hints",
                    subtitle = "Include only puzzles where hints were used",
                    checked = randomOnlyWithHints,
                    onCheckedChange = { checked ->
                        randomOnlyWithHints = checked
                        settingsRepository?.randomOnlyWithHints = checked
                        onSettingsChanged()
                    }
                )
            }

            // --- IMPORT & EXPORT ---
            item {
                SectionHeader("Import & Export")
            }

            item {
                SegmentedPickerRow(
                    title = "Default Import Strategy",
                    subtitle = importStrategy.summary,
                    options = listOf(
                        ImportStrategy.NO_DUPLICATES to "No Duplicates",
                        ImportStrategy.CLEAN to "Clean",
                        ImportStrategy.SYNCHRONIZE to "Sync"
                    ),
                    selected = importStrategy,
                    onSelectedChange = { newStrategy ->
                        importStrategy = newStrategy
                        settingsRepository?.importStrategy = newStrategy
                        onSettingsChanged()
                    }
                )
            }
        }
    }

    if (showLightThemePicker) {
        ThemePickerDialog(
            isDark = false,
            currentThemeCode = lightTheme,
            settingsRepository = settingsRepository,
            onThemeSelected = { newTheme ->
                lightTheme = newTheme
                settingsRepository?.theme = newTheme
                onSettingsChanged()
            },
            onEditCustomTheme = {
                onNavigateToCustomTheme?.invoke(false)
            },
            onDismiss = { showLightThemePicker = false }
        )
    }

    if (showDarkThemePicker) {
        ThemePickerDialog(
            isDark = true,
            currentThemeCode = darkTheme,
            settingsRepository = settingsRepository,
            onThemeSelected = { newDarkTheme ->
                darkTheme = newDarkTheme
                settingsRepository?.darkTheme = newDarkTheme
                onSettingsChanged()
            },
            onEditCustomTheme = {
                onNavigateToCustomTheme?.invoke(true)
            },
            onDismiss = { showDarkThemePicker = false }
        )
    }
}

@Composable
private fun SectionHeader(title: String) {
    val colors = LocalSudokuColors.current
    Text(
        text = title,
        fontSize = 14.sp,
        fontWeight = FontWeight.Bold,
        color = colors.activeModeBackground,
        modifier = Modifier.padding(top = 10.dp, bottom = 4.dp)
    )
}

@Composable
private fun <T> SegmentedPickerRow(
    title: String,
    subtitle: String? = null,
    options: List<Pair<T, String>>,
    selected: T,
    isOptionEnabled: (T) -> Boolean = { true },
    onSelectedChange: (T) -> Unit
) {
    val colors = LocalSudokuColors.current

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(colors.keypadButtonBackground)
            .padding(14.dp)
    ) {
        Text(
            text = title,
            fontSize = 15.sp,
            fontWeight = FontWeight.SemiBold,
            color = colors.textGivenValue
        )

        if (subtitle != null) {
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = subtitle,
                fontSize = 12.sp,
                color = colors.keypadButtonContent.copy(alpha = 0.7f)
            )
        }

        Spacer(modifier = Modifier.height(10.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            for ((value, label) in options) {
                val isSelected = selected == value
                val isEnabled = isOptionEnabled(value)
                val clickModifier = if (isEnabled) Modifier.clickable { onSelectedChange(value) } else Modifier
                val selectedBg = colors.activeModeBackground
                val selectedText = getContrastingContentColor(selectedBg)
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(8.dp))
                        .alpha(if (isEnabled) 1f else 0.4f)
                        .background(if (isSelected) selectedBg else colors.background)
                        .border(
                            1.dp,
                            if (isSelected) selectedBg else colors.gridLine,
                            RoundedCornerShape(8.dp)
                        )
                        .then(clickModifier)
                        .padding(vertical = 10.dp, horizontal = 4.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = label,
                        fontSize = 12.sp,
                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                        color = if (isSelected) selectedText else colors.keypadButtonContent
                    )
                }
            }
        }
    }
}

@Composable
private fun SettingSwitchRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    enabled: Boolean = true,
    onCheckedChange: (Boolean) -> Unit
) {
    val colors = LocalSudokuColors.current
    val clickModifier = if (enabled) Modifier.clickable { onCheckedChange(!checked) } else Modifier

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(colors.keypadButtonBackground)
            .then(clickModifier)
            .padding(horizontal = 16.dp, vertical = 12.dp)
            .alpha(if (enabled) 1f else 0.5f)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f).padding(end = 16.dp)) {
                Text(
                    text = title,
                    fontSize = 15.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = colors.textGivenValue
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = subtitle,
                    fontSize = 12.sp,
                    color = colors.keypadButtonContent.copy(alpha = 0.65f)
                )
            }

            Switch(
                checked = checked,
                enabled = enabled,
                onCheckedChange = null
            )
        }
    }
}

@Composable
private fun SettingThemePickerRow(
    title: String,
    selectedThemeName: String,
    colorsForTheme: SudokuColorScheme,
    onClick: () -> Unit,
    onEditClick: (() -> Unit)? = null
) {
    val colors = LocalSudokuColors.current

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(colors.keypadButtonBackground)
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 12.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f).padding(end = 12.dp)) {
                Text(
                    text = title,
                    fontSize = 15.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = colors.textGivenValue
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = selectedThemeName,
                    fontSize = 13.sp,
                    color = colors.activeModeBackground,
                    fontWeight = FontWeight.Medium
                )
            }

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                if (onEditClick != null) {
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(6.dp))
                            .background(colors.surface)
                            .border(1.dp, colors.activeModeBackground, RoundedCornerShape(6.dp))
                            .clickable(onClick = onEditClick)
                            .padding(horizontal = 8.dp, vertical = 4.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = "✎ Edit",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                            color = colors.activeModeBackground
                        )
                    }
                }
                ThemeSwatchChip(colors = colorsForTheme)
            }
        }
    }
}
