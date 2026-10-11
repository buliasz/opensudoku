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

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import org.moire.opensudoku.game.SudokuBoard
import org.moire.opensudoku.gui.settings.SameValueHighlightMode
import org.moire.opensudoku.gui.settings.WrongValueHighlightMode
import org.moire.opensudoku.settings.GameSettingsRepository
import org.moire.opensudoku.settings.LocalGameSettingsRepository
import org.moire.opensudoku.ui.board.SudokuBoardCanvas
import org.moire.opensudoku.ui.common.OpenSudokuTopBar
import org.moire.opensudoku.ui.dialog.BaseThemePickerDialog
import org.moire.opensudoku.ui.dialog.CellBackgroundColorsDialog
import org.moire.opensudoku.ui.dialog.ColorPickerDialog
import org.moire.opensudoku.ui.dialog.ThemePickerDialog
import org.moire.opensudoku.ui.dialog.ThemeSwatchChip

private const val PREVIEW_BOARD_DATA =
    "version: 4\n" +
    "9|32|0|0|0|42|10|1|3|0|0|1|0|2|2|1|7|0|0|0|5|32|0|1|0|40|8|1|8|0|0|0|1|0|0|1|" +
    "5|32|0|0|0|42|10|1|8|0|0|1|0|6|2|1|1|0|0|0|0|36|32|1|0|40|8|1|7|0|0|0|9|0|0|1|" +
    "0|32|0|1|7|32|0|1|1|0|0|1|9|0|0|0|4|0|0|1|8|32|32|1|3|32|0|1|2|0|0|1|5|0|0|0|" +
    "9|128|0|1|1|0|0|0|5|0|0|1|6|128|0|1|2|128|0|0|9|0|0|1|0|192|128|1|3|0|0|1|0|192|128|1|" +
    "0|160|160|1|0|32|32|1|7|0|0|1|0|133|128|1|5|128|0|1|0|5|0|1|2|0|0|1|9|0|0|0|4|128|0|0|" +
    "2|128|128|1|3|0|0|1|9|0|0|1|7|128|0|1|0|128|128|1|4|0|0|0|1|0|0|1|5|0|0|0|6|128|0|0|" +
    "0|64|0|1|8|0|0|0|4|0|0|1|5|0|0|1|6|0|0|0|2|64|0|0|9|64|0|0|1|0|0|1|3|64|0|1|" +
    "0|65|1|1|9|0|0|1|2|0|0|0|4|129|0|0|3|128|128|1|0|65|64|1|5|192|0|1|6|0|0|1|0|192|128|1|" +
    "3|65|1|1|5|0|0|0|6|0|0|0|0|129|128|1|9|128|0|1|0|65|64|1|0|192|128|1|4|0|0|1|2|192|0|1|"

private data class ColorPreferenceItem(
    val title: String,
    val suffix: String,
    val allowAlpha: Boolean = false
)

private data class ColorCategory(
    val title: String,
    val items: List<ColorPreferenceItem>
)

@Composable
fun CustomThemeScreen(
    isDark: Boolean,
    settingsRepository: GameSettingsRepository?,
    onNavigateBack: () -> Unit,
    onSettingsChanged: () -> Unit,
    modifier: Modifier = Modifier
) {
    var themeUpdateVersion by remember { mutableIntStateOf(0) }

    // Dialog state
    var showOverflowMenu by remember { mutableStateOf(false) }
    var showCopyThemeDialog by remember { mutableStateOf(false) }
    var showCreateFromColorDialog by remember { mutableStateOf(false) }
    var showResetConfirmDialog by remember { mutableStateOf(false) }
    var showBaseThemeDialog by remember { mutableStateOf(false) }
    var showCellColorsDialog by remember { mutableStateOf(false) }

    // Color picker target
    var activeColorItem by remember { mutableStateOf<ColorPreferenceItem?>(null) }

    // Live preview board state
    val previewBoard = remember {
        val (b, _) = SudokuBoard.deserialize(PREVIEW_BOARD_DATA, false)
        var colorIdx = 1
        for (r in 3..5) {
            for (c in 6..8) {
                val cell = b.getCell(r, c)
                cell.color = colorIdx++
                cell.value = 0
                cell.isEditable = true
            }
        }
        b.validateAllCells()
        b
    }

    var selectedRow by remember { mutableIntStateOf(2) }
    var selectedCol by remember { mutableIntStateOf(1) }
    var touchedRow by remember { mutableIntStateOf(1) }
    var touchedCol by remember { mutableIntStateOf(3) }
    var highlightedValue by remember { mutableIntStateOf(3) }

    val currentScheme = remember(themeUpdateVersion, isDark, settingsRepository) {
        settingsRepository?.getCustomColorScheme(isDark) ?: if (isDark) AmoledSudokuColors else LightSudokuColors
    }

    val currentBaseThemeCode = settingsRepository?.getCustomBaseTheme(isDark) ?: (if (isDark) "amoled" else "opensudoku")
    val isEvenBoxEnabled = settingsRepository?.isEvenBoxColoringEnabled(isDark) ?: false

    val screenTitle = if (isDark) "Dark Theme Colors" else "Light Theme Colors"

    CompositionLocalProvider(
        LocalSudokuColors provides currentScheme,
        LocalGameSettingsRepository provides settingsRepository
    ) {
        Scaffold(
            modifier = modifier.fillMaxSize(),
            containerColor = currentScheme.background,
            topBar = {
                OpenSudokuTopBar(
                    title = screenTitle,
                    onNavigateBack = onNavigateBack,
                    actions = {
                        Box {
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(8.dp))
                                    .clickable { showOverflowMenu = true }
                                    .padding(horizontal = 8.dp, vertical = 6.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = "⋮",
                                    fontSize = 20.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = currentScheme.textGivenValue
                                )
                            }
                            DropdownMenu(
                                expanded = showOverflowMenu,
                                onDismissRequest = { showOverflowMenu = false }
                            ) {
                                DropdownMenuItem(
                                    text = { Text("Copy from existing theme") },
                                    onClick = {
                                        showOverflowMenu = false
                                        showCopyThemeDialog = true
                                    }
                                )
                                DropdownMenuItem(
                                    text = { Text("Create from single color") },
                                    onClick = {
                                        showOverflowMenu = false
                                        showCreateFromColorDialog = true
                                    }
                                )
                                DropdownMenuItem(
                                    text = { Text("Reset to default colors") },
                                    onClick = {
                                        showOverflowMenu = false
                                        showResetConfirmDialog = true
                                    }
                                )
                            }
                        }
                    }
                )
            }
        ) { paddingValues ->
            BoxWithConstraints(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(paddingValues)
            ) {
                val screenMaxWidth = maxWidth
                val screenMaxHeight = maxHeight
                val isLandscape = screenMaxWidth > screenMaxHeight

                if (isLandscape) {
                    Row(
                        modifier = Modifier.fillMaxSize().padding(12.dp),
                        horizontalArrangement = Arrangement.spacedBy(16.dp)
                    ) {
                        // Left: Interactive Board Preview (50% width)
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxHeight(),
                            contentAlignment = Alignment.Center
                        ) {
                            SudokuBoardCanvas(
                                board = previewBoard,
                                boardVersion = themeUpdateVersion,
                                selectedRow = selectedRow,
                                selectedCol = selectedCol,
                                touchedRow = touchedRow,
                                touchedCol = touchedCol,
                                highlightedValue = highlightedValue,
                                sameValueHighlightMode = SameValueHighlightMode.NUMBERS_AND_MARK_VALUES,
                                highlightWrongValues = WrongValueHighlightMode.DIRECT,
                                highlightTouchedCell = true,
                                highlightInvalidPencilMarks = true,
                                isEvenBoxColoringEnabled = isEvenBoxEnabled,
                                isBackgroundColorEnabled = true,
                                onCellClicked = { r, c ->
                                    selectedRow = r
                                    selectedCol = c
                                    touchedRow = r
                                    touchedCol = c
                                    val cell = previewBoard.getCell(r, c)
                                    highlightedValue = cell.value
                                },
                                modifier = Modifier
                                    .fillMaxHeight()
                                    .aspectRatio(1f)
                            )
                        }

                        // Right: Scrollable Settings (50% width)
                        LazyColumn(
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxHeight(),
                            contentPadding = PaddingValues(bottom = 24.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            renderColorCategoryItems(
                                isDark = isDark,
                                isEvenBoxEnabled = isEvenBoxEnabled,
                                currentBaseThemeCode = currentBaseThemeCode,
                                currentScheme = currentScheme,
                                settingsRepository = settingsRepository,
                                onOpenBaseThemePicker = { showBaseThemeDialog = true },
                                onToggleEvenBox = { enabled ->
                                    settingsRepository?.setEvenBoxColoringEnabled(isDark, enabled)
                                    themeUpdateVersion++
                                    onSettingsChanged()
                                },
                                onOpenCellColors = { showCellColorsDialog = true },
                                onColorItemClicked = { item -> activeColorItem = item }
                            )
                        }
                    }
                } else {
                    // Portrait: Top Board Preview, Bottom Scrollable Settings
                    Column(
                        modifier = Modifier.fillMaxSize().padding(horizontal = 16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        // Top: Board Preview
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 4.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            val boardSize = minOf(screenMaxWidth - 32.dp, 280.dp)
                            SudokuBoardCanvas(
                                board = previewBoard,
                                boardVersion = themeUpdateVersion,
                                selectedRow = selectedRow,
                                selectedCol = selectedCol,
                                touchedRow = touchedRow,
                                touchedCol = touchedCol,
                                highlightedValue = highlightedValue,
                                sameValueHighlightMode = SameValueHighlightMode.NUMBERS_AND_MARK_VALUES,
                                highlightWrongValues = WrongValueHighlightMode.DIRECT,
                                highlightTouchedCell = true,
                                highlightInvalidPencilMarks = true,
                                isEvenBoxColoringEnabled = isEvenBoxEnabled,
                                isBackgroundColorEnabled = true,
                                onCellClicked = { r, c ->
                                    selectedRow = r
                                    selectedCol = c
                                    touchedRow = r
                                    touchedCol = c
                                    val cell = previewBoard.getCell(r, c)
                                    highlightedValue = cell.value
                                },
                                modifier = Modifier
                                    .size(boardSize)
                                    .aspectRatio(1f)
                            )
                        }

                        // Bottom: Scrollable Categories
                        LazyColumn(
                            modifier = Modifier.weight(1f).fillMaxWidth(),
                            contentPadding = PaddingValues(bottom = 24.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            renderColorCategoryItems(
                                isDark = isDark,
                                isEvenBoxEnabled = isEvenBoxEnabled,
                                currentBaseThemeCode = currentBaseThemeCode,
                                currentScheme = currentScheme,
                                settingsRepository = settingsRepository,
                                onOpenBaseThemePicker = { showBaseThemeDialog = true },
                                onToggleEvenBox = { enabled ->
                                    settingsRepository?.setEvenBoxColoringEnabled(isDark, enabled)
                                    themeUpdateVersion++
                                    onSettingsChanged()
                                },
                                onOpenCellColors = { showCellColorsDialog = true },
                                onColorItemClicked = { item -> activeColorItem = item }
                            )
                        }
                    }
                }
            }
        }
    }

    // Dialog: Color Picker for a specific setting
    activeColorItem?.let { item ->
        val fallbackColor = getFallbackColorForSuffix(item.suffix, currentScheme)
        val initialColor = settingsRepository?.getCustomColor(isDark, item.suffix, fallbackColor) ?: fallbackColor

        ColorPickerDialog(
            title = item.title,
            initialColor = initialColor,
            allowAlpha = item.allowAlpha,
            onColorSelected = { selectedColor ->
                settingsRepository?.setCustomColor(isDark, item.suffix, selectedColor)
                themeUpdateVersion++
                onSettingsChanged()
                activeColorItem = null
            },
            onDismiss = { activeColorItem = null }
        )
    }

    // Dialog: Base Theme Picker
    if (showBaseThemeDialog) {
        BaseThemePickerDialog(
            isDark = isDark,
            currentBaseThemeCode = currentBaseThemeCode,
            onThemeSelected = { newBaseCode ->
                settingsRepository?.setCustomBaseTheme(isDark, newBaseCode)
                themeUpdateVersion++
                onSettingsChanged()
            },
            onDismiss = { showBaseThemeDialog = false }
        )
    }

    // Dialog: Cell Coloring (Digits 1..9)
    if (showCellColorsDialog) {
        CellBackgroundColorsDialog(
            isDark = isDark,
            settingsRepository = settingsRepository,
            onColorsChanged = {
                themeUpdateVersion++
                onSettingsChanged()
            },
            onDismiss = { showCellColorsDialog = false }
        )
    }

    // Dialog: Copy from existing theme
    if (showCopyThemeDialog) {
        ThemePickerDialog(
            isDark = isDark,
            currentThemeCode = currentBaseThemeCode,
            onThemeSelected = { selectedCode ->
                settingsRepository?.copyCustomThemeFrom(isDark, selectedCode)
                themeUpdateVersion++
                onSettingsChanged()
                showCopyThemeDialog = false
            },
            onDismiss = { showCopyThemeDialog = false }
        )
    }

    // Dialog: Create from single color
    if (showCreateFromColorDialog) {
        ColorPickerDialog(
            title = "Choose Base Color for Theme",
            initialColor = currentScheme.cellSelectedBorder,
            allowAlpha = false,
            onColorSelected = { baseColor ->
                settingsRepository?.generateCustomThemeFromColor(isDark, baseColor)
                themeUpdateVersion++
                onSettingsChanged()
                showCreateFromColorDialog = false
            },
            onDismiss = { showCreateFromColorDialog = false }
        )
    }

    // Dialog: Reset Confirmation
    if (showResetConfirmDialog) {
        AlertDialog(
            onDismissRequest = { showResetConfirmDialog = false },
            title = { Text("Reset Custom Theme") },
            text = { Text("Reset all custom colors to the base theme default colors?") },
            confirmButton = {
                TextButton(
                    onClick = {
                        settingsRepository?.resetCustomThemeColors(isDark)
                        themeUpdateVersion++
                        onSettingsChanged()
                        showResetConfirmDialog = false
                    }
                ) {
                    Text("Reset", color = Color(0xFFE53935), fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { showResetConfirmDialog = false }) {
                    Text("Cancel")
                }
            }
        )
    }
}

private fun androidx.compose.foundation.lazy.LazyListScope.renderColorCategoryItems(
    isDark: Boolean,
    isEvenBoxEnabled: Boolean,
    currentBaseThemeCode: String,
    currentScheme: SudokuColorScheme,
    settingsRepository: GameSettingsRepository?,
    onOpenBaseThemePicker: () -> Unit,
    onToggleEvenBox: (Boolean) -> Unit,
    onOpenCellColors: () -> Unit,
    onColorItemClicked: (ColorPreferenceItem) -> Unit
) {
    // 1. Primary Base Theme
    item {
        CategoryCard(title = "Base Theme & Primary Color") {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(8.dp))
                    .clickable(onClick = onOpenBaseThemePicker)
                    .padding(8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Primary Base Theme",
                        fontSize = 15.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = currentScheme.textGivenValue
                    )
                    Text(
                        text = currentBaseThemeCode.replaceFirstChar { it.uppercase() },
                        fontSize = 13.sp,
                        color = currentScheme.textMark
                    )
                }
                ThemeSwatchChip(colors = currentScheme)
            }
        }
    }

    // 2. Borders
    item {
        CategoryCard(title = "Borders") {
            ColorSettingRow(
                title = "Cell Border",
                color = settingsRepository?.getCustomColor(isDark, "Line", currentScheme.gridLine) ?: currentScheme.gridLine,
                onClick = { onColorItemClicked(ColorPreferenceItem("Cell Border", "Line", allowAlpha = true)) }
            )
            ColorSettingRow(
                title = "Box Border (3x3)",
                color = settingsRepository?.getCustomColor(isDark, "SectorLine", currentScheme.sectorLine) ?: currentScheme.sectorLine,
                onClick = { onColorItemClicked(ColorPreferenceItem("Box Border (3x3)", "SectorLine", allowAlpha = true)) }
            )
        }
    }

    // 3. Editable Cells
    item {
        CategoryCard(title = "Editable Cells") {
            ColorSettingRow(
                title = "Cell Value Text",
                color = settingsRepository?.getCustomColor(isDark, "ValueText", currentScheme.textValue) ?: currentScheme.textValue,
                onClick = { onColorItemClicked(ColorPreferenceItem("Editable Cell Value Text", "ValueText")) }
            )
            ColorSettingRow(
                title = "Pencil Marks Text",
                color = settingsRepository?.getCustomColor(isDark, "MarksText", currentScheme.textMark) ?: currentScheme.textMark,
                onClick = { onColorItemClicked(ColorPreferenceItem("Pencil Marks Text", "MarksText")) }
            )
            ColorSettingRow(
                title = "Cell Background",
                color = settingsRepository?.getCustomColor(isDark, "Background", currentScheme.cellBackground) ?: currentScheme.cellBackground,
                onClick = { onColorItemClicked(ColorPreferenceItem("Cell Background", "Background")) }
            )
        }
    }

    // 4. Given Clue Digits
    item {
        CategoryCard(title = "Given Clue Digits") {
            ColorSettingRow(
                title = "Clue Value Text",
                color = settingsRepository?.getCustomColor(isDark, "GivenValueText", currentScheme.textGivenValue) ?: currentScheme.textGivenValue,
                onClick = { onColorItemClicked(ColorPreferenceItem("Clue Value Text", "GivenValueText")) }
            )
            ColorSettingRow(
                title = "Clue Background",
                color = settingsRepository?.getCustomColor(isDark, "GivenValueBackground", currentScheme.cellGivenBackground) ?: currentScheme.cellGivenBackground,
                onClick = { onColorItemClicked(ColorPreferenceItem("Clue Background", "GivenValueBackground")) }
            )
        }
    }

    // 5. Touched Cells
    item {
        CategoryCard(title = "Touched Row, Column & Block") {
            ColorSettingRow(
                title = "Touched Value Text",
                color = settingsRepository?.getCustomColor(isDark, "TouchedText", currentScheme.textTouched) ?: currentScheme.textTouched,
                onClick = { onColorItemClicked(ColorPreferenceItem("Touched Value Text", "TouchedText")) }
            )
            ColorSettingRow(
                title = "Touched Pencil Marks Text",
                color = settingsRepository?.getCustomColor(isDark, "TouchedMarksText", currentScheme.textMark) ?: currentScheme.textMark,
                onClick = { onColorItemClicked(ColorPreferenceItem("Touched Pencil Marks Text", "TouchedMarksText")) }
            )
            ColorSettingRow(
                title = "Touched Background",
                color = settingsRepository?.getCustomColor(isDark, "TouchedBackground", currentScheme.cellTouchedBackground) ?: currentScheme.cellTouchedBackground,
                onClick = { onColorItemClicked(ColorPreferenceItem("Touched Background", "TouchedBackground")) }
            )
        }
    }

    // 6. Selected Cell
    item {
        CategoryCard(title = "Selected Cell Frame") {
            ColorSettingRow(
                title = "Selection Border Color",
                color = settingsRepository?.getCustomColor(isDark, "SelectedBackground", currentScheme.cellSelectedBorder) ?: currentScheme.cellSelectedBorder,
                onClick = { onColorItemClicked(ColorPreferenceItem("Selection Border Color", "SelectedBackground")) }
            )
        }
    }

    // 7. Highlighted Matching Numbers
    item {
        CategoryCard(title = "Matching Number Highlights") {
            ColorSettingRow(
                title = "Highlighted Value Text",
                color = settingsRepository?.getCustomColor(isDark, "HighlightedText", currentScheme.textHighlighted) ?: currentScheme.textHighlighted,
                onClick = { onColorItemClicked(ColorPreferenceItem("Highlighted Value Text", "HighlightedText")) }
            )
            ColorSettingRow(
                title = "Highlighted Background",
                color = settingsRepository?.getCustomColor(isDark, "HighlightedBackground", currentScheme.cellHighlightedBackground) ?: currentScheme.cellHighlightedBackground,
                onClick = { onColorItemClicked(ColorPreferenceItem("Highlighted Background", "HighlightedBackground")) }
            )
            ColorSettingRow(
                title = "Highlighted Pencil Marks Text",
                color = settingsRepository?.getCustomColor(isDark, "HighlightedMarksText", currentScheme.textMarkHighlighted) ?: currentScheme.textMarkHighlighted,
                onClick = { onColorItemClicked(ColorPreferenceItem("Highlighted Pencil Marks Text", "HighlightedMarksText")) }
            )
            ColorSettingRow(
                title = "Pencil Marks Background",
                color = settingsRepository?.getCustomColor(isDark, "HighlightedMarksBackground", currentScheme.pencilMarksBackground) ?: currentScheme.pencilMarksBackground,
                onClick = { onColorItemClicked(ColorPreferenceItem("Pencil Marks Background", "HighlightedMarksBackground", allowAlpha = true)) }
            )
        }
    }

    // 8. Errors & Invalid Cells
    item {
        CategoryCard(title = "Errors & Rule Conflicts") {
            ColorSettingRow(
                title = "Error Value Text",
                color = settingsRepository?.getCustomColor(isDark, "TextError", currentScheme.textInvalid) ?: currentScheme.textInvalid,
                onClick = { onColorItemClicked(ColorPreferenceItem("Error Value Text", "TextError")) }
            )
            ColorSettingRow(
                title = "Error Cell Background",
                color = settingsRepository?.getCustomColor(isDark, "BackgroundError", currentScheme.cellInvalidBackground) ?: currentScheme.cellInvalidBackground,
                onClick = { onColorItemClicked(ColorPreferenceItem("Error Cell Background", "BackgroundError")) }
            )
        }
    }

    // 9. Even/Odd Box Shading
    item {
        CategoryCard(title = "Even/Odd Box Shading") {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(8.dp))
                    .clickable { onToggleEvenBox(!isEvenBoxEnabled) }
                    .padding(8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Alternating Boxes Shading",
                        fontSize = 15.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = currentScheme.textGivenValue
                    )
                    Text(
                        text = "Apply custom colors to alternating 3x3 boxes",
                        fontSize = 13.sp,
                        color = currentScheme.textMark
                    )
                }
                Switch(
                    checked = isEvenBoxEnabled,
                    onCheckedChange = null,
                    colors = SwitchDefaults.colors(
                        checkedThumbColor = currentScheme.activeModeBackground,
                        checkedTrackColor = currentScheme.activeModeBackground.copy(alpha = 0.5f)
                    )
                )
            }

            if (isEvenBoxEnabled) {
                ColorSettingRow(
                    title = "Even Box Value Text",
                    color = settingsRepository?.getCustomColor(isDark, "EvenText", currentScheme.textValue) ?: currentScheme.textValue,
                    onClick = { onColorItemClicked(ColorPreferenceItem("Even Box Value Text", "EvenText")) }
                )
                ColorSettingRow(
                    title = "Even Box Pencil Marks Text",
                    color = settingsRepository?.getCustomColor(isDark, "EvenMarksText", currentScheme.textMark) ?: currentScheme.textMark,
                    onClick = { onColorItemClicked(ColorPreferenceItem("Even Box Pencil Marks Text", "EvenMarksText")) }
                )
                ColorSettingRow(
                    title = "Even Box Background",
                    color = settingsRepository?.getCustomColor(isDark, "EvenBackground", currentScheme.cellEvenBoxBackground) ?: currentScheme.cellEvenBoxBackground,
                    onClick = { onColorItemClicked(ColorPreferenceItem("Even Box Background", "EvenBackground")) }
                )
                ColorSettingRow(
                    title = "Even Box Clue Text",
                    color = settingsRepository?.getCustomColor(isDark, "EvenGivenValueText", currentScheme.textGivenValue) ?: currentScheme.textGivenValue,
                    onClick = { onColorItemClicked(ColorPreferenceItem("Even Box Clue Text", "EvenGivenValueText")) }
                )
                ColorSettingRow(
                    title = "Even Box Clue Background",
                    color = settingsRepository?.getCustomColor(isDark, "EvenGivenValueBackground", currentScheme.cellGivenBackground) ?: currentScheme.cellGivenBackground,
                    onClick = { onColorItemClicked(ColorPreferenceItem("Even Box Clue Background", "EvenGivenValueBackground")) }
                )
            }
        }
    }

    // 10. Cell Coloring Mode
    item {
        CategoryCard(title = "Cell Coloring") {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(8.dp))
                    .clickable(onClick = onOpenCellColors)
                    .padding(8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Cell Background Colors",
                        fontSize = 15.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = currentScheme.textGivenValue
                    )
                    Text(
                        text = "Customize colors for cell coloring digits 1–9",
                        fontSize = 13.sp,
                        color = currentScheme.textMark
                    )
                }
                Text(
                    text = "›",
                    fontSize = 22.sp,
                    fontWeight = FontWeight.Bold,
                    color = currentScheme.textMark
                )
            }
        }
    }
}

@Composable
private fun CategoryCard(
    title: String,
    content: @Composable ColumnScope.() -> Unit
) {
    val colors = LocalSudokuColors.current

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(colors.keypadButtonBackground)
            .padding(12.dp)
    ) {
        Text(
            text = title,
            fontSize = 14.sp,
            fontWeight = FontWeight.Bold,
            color = colors.activeModeBackground,
            modifier = Modifier.padding(bottom = 6.dp)
        )
        content()
    }
}

@Composable
private fun ColorSettingRow(
    title: String,
    color: Color,
    onClick: () -> Unit
) {
    val colors = LocalSudokuColors.current

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(8.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 8.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(
            text = title,
            fontSize = 14.sp,
            fontWeight = FontWeight.Medium,
            color = colors.textGivenValue,
            modifier = Modifier.weight(1f)
        )
        Box(
            modifier = Modifier
                .size(28.dp)
                .clip(CircleShape)
                .background(color)
                .border(1.5.dp, colors.gridLine, CircleShape)
        )
    }
}

private fun getFallbackColorForSuffix(suffix: String, fallback: SudokuColorScheme): Color {
    return when (suffix) {
        "Line" -> fallback.gridLine
        "SectorLine" -> fallback.sectorLine
        "ValueText" -> fallback.textValue
        "MarksText" -> fallback.textMark
        "Background" -> fallback.cellBackground
        "GivenValueText" -> fallback.textGivenValue
        "GivenValueBackground" -> fallback.cellGivenBackground
        "TouchedText" -> fallback.textTouched
        "TouchedMarksText" -> fallback.textMark
        "TouchedBackground" -> fallback.cellTouchedBackground
        "SelectedBackground" -> fallback.cellSelectedBorder
        "HighlightedText" -> fallback.textHighlighted
        "HighlightedBackground" -> fallback.cellHighlightedBackground
        "HighlightedMarksText" -> fallback.textMarkHighlighted
        "HighlightedMarksBackground" -> fallback.pencilMarksBackground
        "TextError" -> fallback.textInvalid
        "BackgroundError" -> fallback.cellInvalidBackground
        "EvenText" -> fallback.textValue
        "EvenMarksText" -> fallback.textMark
        "EvenBackground" -> fallback.cellEvenBoxBackground
        "EvenGivenValueText" -> fallback.textGivenValue
        "EvenGivenValueBackground" -> fallback.cellGivenBackground
        else -> Color.Gray
    }
}
