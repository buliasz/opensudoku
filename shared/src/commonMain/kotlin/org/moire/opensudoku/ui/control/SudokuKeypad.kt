/*
 * This file is part of Open Sudoku - an open-source Sudoku game.
 * Copyright (C) 2026 by Open Sudoku authors.
 *
 * This program is free software: you can redistribute it and/or modify it under the terms of the GNU General Public License as published by the
 * Free Software Foundation, either version 3 of the License, or (at your option) any later version.
 *
 * This program is distributed in the hope that it will be useful, but WITHOUT ANY WARRANTY; without even the implied warranty of MERCHANTABILITY or
 * FITNESS FOR A PARTICULAR PURPOSE.  See the GNU General Public License for more details.
 */

package org.moire.opensudoku.ui.control

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.rememberVectorPainter
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import org.moire.opensudoku.game.Cell
import org.moire.opensudoku.gui.settings.InputMethodMode
import org.moire.opensudoku.ui.board.getCellTintColor
import org.moire.opensudoku.ui.theme.LocalSudokuColors
import org.moire.opensudoku.ui.theme.getContrastingContentColor

private val LocalKeypadButtonHeight = compositionLocalOf { 58.dp }

/**
 * Determines whether a digit on the keypad should be highlighted.
 * - In [InputMethodMode.CONTROL_PANEL] ("Select on cell tap"):
 *   - When editing pencil marks (primary or secondary), highlights keys that match the pencil marks
 *     set on the active cell (matching SudokuPopupDial behavior).
 *   - In value mode, highlights the digit matching the selected cell's value.
 *   - When no cell is selected, falls back to highlightedDigit / selectedKeypadDigit.
 * - In [InputMethodMode.INSERT_ON_TAP] ("Insert on tap"):
 *   - Only highlights the key that is armed to be inserted when a cell is tapped (selectedKeypadDigit > 0).
 * - In [InputMethodMode.POPUP_DIAL] ("Pop-up on cell tap"):
 *   - Only highlights the currently highlighted value on the board (highlightedDigit > 0 or selectedKeypadDigit > 0),
 *     never cell pencil marks.
 */
fun isKeypadDigitHighlighted(
    digit: Int,
    inputMethod: InputMethodMode = InputMethodMode.CONTROL_PANEL,
    selectedKeypadDigit: Int = 0,
    selectedCell: Cell? = null,
    editMode: SudokuEditMode = SudokuEditMode.VALUE,
    highlightedDigit: Int = 0
): Boolean {
    return when (inputMethod) {
        InputMethodMode.CONTROL_PANEL -> {
            if (selectedCell != null) {
                when (editMode) {
                    SudokuEditMode.VALUE -> selectedCell.value == digit
                    SudokuEditMode.CORNER_NOTE -> selectedCell.primaryMarks.hasNumber(digit)
                    SudokuEditMode.CENTER_NOTE -> selectedCell.secondaryMarks.hasNumber(digit)
                    SudokuEditMode.COLOR -> false
                }
            } else {
                (selectedKeypadDigit > 0 && digit == selectedKeypadDigit) ||
                    (highlightedDigit > 0 && digit == highlightedDigit)
            }
        }
        InputMethodMode.INSERT_ON_TAP -> {
            selectedKeypadDigit > 0 && digit == selectedKeypadDigit
        }
        InputMethodMode.POPUP_DIAL -> {
            (selectedKeypadDigit > 0 && digit == selectedKeypadDigit) ||
                (highlightedDigit > 0 && digit == highlightedDigit)
        }
    }
}

/**
 * 5x3 Virtual Keypad matching the Android OpenSudoku layout:
 * - Columns 0..2: 3x3 numpad for digits 1–9
 * - Column 3: Mode selectors (Value, Corner Pencil Marks, Center Pencil Marks)
 * - Column 4: Clear/Erase, Cell Color Mode, and Reserved slot for cell coloring
 */
@Composable
fun SudokuKeypad(
    digitsPlacedCount: Map<Int, Int> = emptyMap(),
    showDigitCount: Boolean = true,
    highlightCompletedValues: Boolean = true,
    highlightedDigit: Int = 0,
    selectedCell: Cell? = null,
    selectedKeypadDigit: Int = 0,
    boardVersion: Int = 0,
    editMode: SudokuEditMode = SudokuEditMode.VALUE,
    selectedCellColor: Int = 0,
    isPopupMode: Boolean = false,
    isColoringEnabled: Boolean = true,
    isDoubleMarksEnabled: Boolean = true,
    isEraseActive: Boolean = false,
    inputMethod: InputMethodMode = InputMethodMode.CONTROL_PANEL,
    selectedFont: String = "123456789",
    modifier: Modifier = Modifier,
    canCycleInputMode: Boolean = true,
    buttonHeight: Dp = Dp.Unspecified,
    isEditMode: Boolean = false,
    onDigitClicked: (Int) -> Unit = {},
    onEditModeChanged: (SudokuEditMode) -> Unit = {},
    onEraseClicked: () -> Unit = {},
    onEraseLongClicked: (() -> Unit)? = null,
    onCycleInputMethod: () -> Unit = {}
) {
    val colors = LocalSudokuColors.current

    val arePencilMarksEnabled = when (inputMethod) {
        InputMethodMode.CONTROL_PANEL -> selectedCell == null || selectedCell.value == 0
        InputMethodMode.INSERT_ON_TAP,
        InputMethodMode.POPUP_DIAL -> true
    }

    val isNonModifiableCell = !isEditMode &&
        inputMethod == InputMethodMode.CONTROL_PANEL &&
        selectedCell != null &&
        !selectedCell.isEditable

    val isValueKeysDimmed = isNonModifiableCell && editMode != SudokuEditMode.COLOR
    val isEraseEnabled = !isNonModifiableCell || editMode == SudokuEditMode.COLOR

    BoxWithConstraints(
        modifier = modifier
    ) {
        val totalKeypadWidth = maxWidth
        val computedButtonWidth = ((totalKeypadWidth - 12.dp - 20.dp) / 5f).coerceAtLeast(32.dp)
        val effectiveButtonHeight = if (buttonHeight != Dp.Unspecified && buttonHeight > 0.dp) {
            buttonHeight
        } else {
            computedButtonWidth
        }
        val rowSpacing = 5.dp

        CompositionLocalProvider(LocalKeypadButtonHeight provides effectiveButtonHeight) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 6.dp, vertical = 2.dp),
                verticalArrangement = Arrangement.spacedBy(rowSpacing)
            ) {
                @Suppress("UNUSED_EXPRESSION")
                boardVersion // Read to trigger recomposition when board contents change

            // Row 0: [ 1 ] [ 2 ] [ 3 ] [ Value Mode ] [ Erase ]
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    DigitKeypadButton(
                        digit = 1,
                        selectedFont = selectedFont,
                        digitsPlacedCount = digitsPlacedCount,
                        showDigitCount = showDigitCount,
                        highlightCompletedValues = highlightCompletedValues,
                        isHighlighted = isKeypadDigitHighlighted(1, inputMethod, selectedKeypadDigit, selectedCell, editMode, highlightedDigit),
                        isDimmed = isValueKeysDimmed,
                        editMode = editMode,
                        selectedCellColor = selectedCellColor,
                        modifier = Modifier.weight(1f),
                        onClick = { onDigitClicked(1) }
                    )
                    DigitKeypadButton(
                        digit = 2,
                        selectedFont = selectedFont,
                        digitsPlacedCount = digitsPlacedCount,
                        showDigitCount = showDigitCount,
                        highlightCompletedValues = highlightCompletedValues,
                        isHighlighted = isKeypadDigitHighlighted(2, inputMethod, selectedKeypadDigit, selectedCell, editMode, highlightedDigit),
                        isDimmed = isValueKeysDimmed,
                        editMode = editMode,
                        selectedCellColor = selectedCellColor,
                        modifier = Modifier.weight(1f),
                        onClick = { onDigitClicked(2) }
                    )
                    DigitKeypadButton(
                        digit = 3,
                        selectedFont = selectedFont,
                        digitsPlacedCount = digitsPlacedCount,
                        showDigitCount = showDigitCount,
                        highlightCompletedValues = highlightCompletedValues,
                        isHighlighted = isKeypadDigitHighlighted(3, inputMethod, selectedKeypadDigit, selectedCell, editMode, highlightedDigit),
                        isDimmed = isValueKeysDimmed,
                        editMode = editMode,
                        selectedCellColor = selectedCellColor,
                        modifier = Modifier.weight(1f),
                        onClick = { onDigitClicked(3) }
                    )
                    ModeKeypadButton(
                        icon = SudokuIcons.EnterNumber,
                        contentDescription = "Value Mode",
                        isSelected = editMode == SudokuEditMode.VALUE,
                        isVisible = !isPopupMode,
                        modifier = Modifier.weight(1f),
                        onClick = { onEditModeChanged(SudokuEditMode.VALUE) }
                    )
                    ActionKeypadButton(
                        icon = SudokuIcons.Eraser,
                        contentDescription = "Erase",
                        isSelected = isEraseActive,
                        isVisible = !isPopupMode,
                        isEnabled = isEraseEnabled,
                        modifier = Modifier.weight(1f),
                        onClick = onEraseClicked,
                        onLongClick = onEraseLongClicked
                    )
                }

                // Row 1: [ 4 ] [ 5 ] [ 6 ] [ Corner Pencil Marks ] [ Background Color ]
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    DigitKeypadButton(
                        digit = 4,
                        selectedFont = selectedFont,
                        digitsPlacedCount = digitsPlacedCount,
                        showDigitCount = showDigitCount,
                        highlightCompletedValues = highlightCompletedValues,
                        isHighlighted = isKeypadDigitHighlighted(4, inputMethod, selectedKeypadDigit, selectedCell, editMode, highlightedDigit),
                        isDimmed = isValueKeysDimmed,
                        editMode = editMode,
                        selectedCellColor = selectedCellColor,
                        modifier = Modifier.weight(1f),
                        onClick = { onDigitClicked(4) }
                    )
                    DigitKeypadButton(
                        digit = 5,
                        selectedFont = selectedFont,
                        digitsPlacedCount = digitsPlacedCount,
                        showDigitCount = showDigitCount,
                        highlightCompletedValues = highlightCompletedValues,
                        isHighlighted = isKeypadDigitHighlighted(5, inputMethod, selectedKeypadDigit, selectedCell, editMode, highlightedDigit),
                        isDimmed = isValueKeysDimmed,
                        editMode = editMode,
                        selectedCellColor = selectedCellColor,
                        modifier = Modifier.weight(1f),
                        onClick = { onDigitClicked(5) }
                    )
                    DigitKeypadButton(
                        digit = 6,
                        selectedFont = selectedFont,
                        digitsPlacedCount = digitsPlacedCount,
                        showDigitCount = showDigitCount,
                        highlightCompletedValues = highlightCompletedValues,
                        isHighlighted = isKeypadDigitHighlighted(6, inputMethod, selectedKeypadDigit, selectedCell, editMode, highlightedDigit),
                        isDimmed = isValueKeysDimmed,
                        editMode = editMode,
                        selectedCellColor = selectedCellColor,
                        modifier = Modifier.weight(1f),
                        onClick = { onDigitClicked(6) }
                    )
                    ModeKeypadButton(
                        icon = SudokuIcons.PrimaryMark,
                        contentDescription = "Primary Pencil Marks",
                        isSelected = editMode == SudokuEditMode.CORNER_NOTE,
                        isVisible = !isPopupMode,
                        isEnabled = arePencilMarksEnabled,
                        modifier = Modifier.weight(1f),
                        onClick = {
                            onEditModeChanged(
                                if (editMode == SudokuEditMode.CORNER_NOTE) SudokuEditMode.VALUE
                                else SudokuEditMode.CORNER_NOTE
                            )
                        }
                    )
                    ColorModeKeypadButton(
                        isSelected = editMode == SudokuEditMode.COLOR,
                        isVisible = !isPopupMode && isColoringEnabled,
                        modifier = Modifier.weight(1f),
                        onClick = {
                            onEditModeChanged(
                                if (editMode == SudokuEditMode.COLOR) SudokuEditMode.VALUE
                                else SudokuEditMode.COLOR
                            )
                        }
                    )
                }

                // Row 2: [ 7 ] [ 8 ] [ 9 ] [ Secondary Pencil Marks ] [ Reserved for Cell Coloring ]
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    DigitKeypadButton(
                        digit = 7,
                        selectedFont = selectedFont,
                        digitsPlacedCount = digitsPlacedCount,
                        showDigitCount = showDigitCount,
                        highlightCompletedValues = highlightCompletedValues,
                        isHighlighted = isKeypadDigitHighlighted(7, inputMethod, selectedKeypadDigit, selectedCell, editMode, highlightedDigit),
                        isDimmed = isValueKeysDimmed,
                        editMode = editMode,
                        selectedCellColor = selectedCellColor,
                        modifier = Modifier.weight(1f),
                        onClick = { onDigitClicked(7) }
                    )
                    DigitKeypadButton(
                        digit = 8,
                        selectedFont = selectedFont,
                        digitsPlacedCount = digitsPlacedCount,
                        showDigitCount = showDigitCount,
                        highlightCompletedValues = highlightCompletedValues,
                        isHighlighted = isKeypadDigitHighlighted(8, inputMethod, selectedKeypadDigit, selectedCell, editMode, highlightedDigit),
                        isDimmed = isValueKeysDimmed,
                        editMode = editMode,
                        selectedCellColor = selectedCellColor,
                        modifier = Modifier.weight(1f),
                        onClick = { onDigitClicked(8) }
                    )
                    DigitKeypadButton(
                        digit = 9,
                        selectedFont = selectedFont,
                        digitsPlacedCount = digitsPlacedCount,
                        showDigitCount = showDigitCount,
                        highlightCompletedValues = highlightCompletedValues,
                        isHighlighted = isKeypadDigitHighlighted(9, inputMethod, selectedKeypadDigit, selectedCell, editMode, highlightedDigit),
                        isDimmed = isValueKeysDimmed,
                        editMode = editMode,
                        selectedCellColor = selectedCellColor,
                        modifier = Modifier.weight(1f),
                        onClick = { onDigitClicked(9) }
                    )
                    ModeKeypadButton(
                        icon = SudokuIcons.SecondaryMark,
                        contentDescription = "Secondary Pencil Marks",
                        isSelected = editMode == SudokuEditMode.CENTER_NOTE,
                        isVisible = !isPopupMode && isDoubleMarksEnabled,
                        isEnabled = arePencilMarksEnabled,
                        modifier = Modifier.weight(1f),
                        onClick = {
                            onEditModeChanged(
                                if (editMode == SudokuEditMode.CENTER_NOTE) SudokuEditMode.VALUE
                                else SudokuEditMode.CENTER_NOTE
                            )
                        }
                    )
                    SwitchInputModeKeypadButton(
                        inputMethod = inputMethod,
                        isEnabled = canCycleInputMode,
                        modifier = Modifier.weight(1f),
                        onClick = onCycleInputMethod
                    )
                }
            }
        }
    }
}



@Composable
private fun DigitKeypadButton(
    digit: Int,
    selectedFont: String = "123456789",
    digitsPlacedCount: Map<Int, Int>,
    showDigitCount: Boolean,
    highlightCompletedValues: Boolean = true,
    isHighlighted: Boolean,
    isDimmed: Boolean = false,
    editMode: SudokuEditMode,
    selectedCellColor: Int,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    val colors = LocalSudokuColors.current
    val buttonHeight = LocalKeypadButtonHeight.current
    val isColorMode = editMode == SudokuEditMode.COLOR
    val placed = digitsPlacedCount[digit] ?: 0
    val isCompleted = highlightCompletedValues && placed >= 9 && !isColorMode
    val isColorSelected = isColorMode && selectedCellColor == digit
    val settingsRepo = org.moire.opensudoku.settings.LocalGameSettingsRepository.current
    val colorTint = if (isColorMode) getCellTintColor(digit, colors.isDark, settingsRepo) else null
    val isEffectivelyDimmed = isDimmed || isCompleted

    val buttonBackground = when {
        colorTint != null -> colorTint
        isHighlighted && isEffectivelyDimmed -> colors.activeModeBackground.copy(alpha = 0.35f)
        isHighlighted -> colors.activeModeBackground
        isEffectivelyDimmed -> colors.keypadButtonBackground.copy(alpha = 0.4f)
        else -> colors.keypadButtonBackground
    }

    val activeTextColor = if (colorTint != null) {
        getContrastingContentColor(colorTint)
    } else {
        getContrastingContentColor(colors.activeModeBackground)
    }

    val contentColor = when {
        isHighlighted && isEffectivelyDimmed -> activeTextColor.copy(alpha = 0.5f)
        isHighlighted -> activeTextColor
        colorTint != null -> activeTextColor
        isEffectivelyDimmed -> colors.keypadButtonContent.copy(alpha = 0.35f)
        else -> colors.keypadButtonContent
    }

    val borderModifier = when {
        isColorSelected || (isHighlighted && !isColorMode) -> {
            val borderColor = if (isEffectivelyDimmed) colors.cellSelectedBorder.copy(alpha = 0.65f) else colors.cellSelectedBorder
            Modifier.border(2.dp, borderColor, RoundedCornerShape(8.dp))
        }
        else -> Modifier
    }

    val clickModifier = if (isDimmed) Modifier else Modifier.clickable(onClick = onClick)

    Box(
        modifier = modifier
            .height(buttonHeight)
            .clip(RoundedCornerShape(8.dp))
            .then(borderModifier)
            .background(buttonBackground)
            .then(clickModifier),
        contentAlignment = Alignment.Center
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            val digitFontSize = when {
                buttonHeight < 45.dp -> 19.sp
                buttonHeight < 58.dp -> 23.sp
                else -> 27.sp
            }
            Text(
                text = org.moire.opensudoku.ui.board.formatSudokuDigit(digit, selectedFont),
                fontSize = digitFontSize,
                lineHeight = digitFontSize,
                fontWeight = if (isHighlighted || isColorSelected) FontWeight.Bold else FontWeight.SemiBold,
                color = contentColor
            )
            if (isColorMode) {
                if (isColorSelected) {
                    Text(
                        text = "●",
                        fontSize = if (buttonHeight < 45.dp) 7.sp else 9.sp,
                        lineHeight = if (buttonHeight < 45.dp) 8.sp else 10.sp,
                        fontWeight = FontWeight.Bold,
                        color = contentColor
                    )
                }
            } else if (showDigitCount && placed > 0) {
                Text(
                    text = if (isCompleted) "✓" else "${9 - placed}",
                    fontSize = if (buttonHeight < 45.dp) 10.sp else 12.sp,
                    lineHeight = if (buttonHeight < 45.dp) 11.sp else 13.sp,
                    fontWeight = FontWeight.Medium,
                    color = if (isCompleted) contentColor.copy(alpha = 0.7f) else contentColor
                )
            }
        }
    }
}

@Composable
private fun ModeKeypadButton(
    icon: ImageVector,
    contentDescription: String,
    isSelected: Boolean,
    isVisible: Boolean,
    isEnabled: Boolean = true,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    val colors = LocalSudokuColors.current
    val buttonHeight = LocalKeypadButtonHeight.current

    if (!isVisible) {
        Box(modifier = modifier.height(buttonHeight).alpha(0f))
        return
    }

    val backgroundColor = if (isSelected && isEnabled) colors.activeModeBackground else colors.keypadButtonBackground
    val activeContentColor = getContrastingContentColor(colors.activeModeBackground)
    val baseContentColor = if (isSelected && isEnabled) activeContentColor else colors.keypadButtonContent
    val iconTint = if (isEnabled) baseContentColor else colors.keypadButtonContent.copy(alpha = 0.35f)

    val borderModifier = if (isSelected && isEnabled) {
        Modifier.border(2.dp, colors.cellSelectedBorder, RoundedCornerShape(8.dp))
    } else Modifier

    val clickModifier = if (isEnabled) Modifier.clickable(onClick = onClick) else Modifier

    Box(
        modifier = modifier
            .height(buttonHeight)
            .clip(RoundedCornerShape(8.dp))
            .then(borderModifier)
            .background(if (isEnabled) backgroundColor else colors.keypadButtonBackground.copy(alpha = 0.4f))
            .then(clickModifier),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = icon,
            contentDescription = contentDescription,
            tint = iconTint,
            modifier = Modifier.size(if (buttonHeight < 45.dp) 20.dp else if (buttonHeight >= 60.dp) 28.dp else 24.dp)
        )
    }
}

@Composable
private fun ColorModeKeypadButton(
    isSelected: Boolean,
    isVisible: Boolean,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    val colors = LocalSudokuColors.current
    val buttonHeight = LocalKeypadButtonHeight.current

    if (!isVisible) {
        Box(modifier = modifier.height(buttonHeight).alpha(0f))
        return
    }

    val backgroundColor = if (isSelected) colors.activeModeBackground else colors.keypadButtonBackground
    val activeContentColor = getContrastingContentColor(colors.activeModeBackground)
    val frameColor = if (isSelected) activeContentColor else colors.keypadButtonContent

    val borderModifier = if (isSelected) {
        Modifier.border(2.dp, colors.cellSelectedBorder, RoundedCornerShape(8.dp))
    } else Modifier

    Box(
        modifier = modifier
            .height(buttonHeight)
            .clip(RoundedCornerShape(8.dp))
            .then(borderModifier)
            .background(backgroundColor)
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            painter = rememberVectorPainter(SudokuIcons.backgroundColorVector(frameColor)),
            contentDescription = "Cell Color Mode",
            tint = Color.Unspecified,
            modifier = Modifier.size(if (buttonHeight < 45.dp) 20.dp else if (buttonHeight >= 60.dp) 28.dp else 24.dp)
        )
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun ActionKeypadButton(
    icon: ImageVector,
    contentDescription: String,
    isSelected: Boolean,
    isVisible: Boolean,
    isEnabled: Boolean = true,
    modifier: Modifier = Modifier,
    onClick: () -> Unit,
    onLongClick: (() -> Unit)? = null
) {
    val colors = LocalSudokuColors.current
    val buttonHeight = LocalKeypadButtonHeight.current

    if (!isVisible) {
        Box(modifier = modifier.height(buttonHeight).alpha(0f))
        return
    }

    val backgroundColor = if (isSelected && isEnabled) colors.activeModeBackground else colors.keypadButtonBackground
    val activeContentColor = getContrastingContentColor(colors.activeModeBackground)
    val baseContentColor = if (isSelected && isEnabled) activeContentColor else colors.keypadButtonContent
    val iconTint = if (isEnabled) baseContentColor else colors.keypadButtonContent.copy(alpha = 0.35f)

    val borderModifier = if (isSelected && isEnabled) {
        Modifier.border(2.dp, colors.cellSelectedBorder, RoundedCornerShape(8.dp))
    } else Modifier

    val clickModifier = if (isEnabled) {
        if (onLongClick != null) {
            Modifier.combinedClickable(
                onClick = onClick,
                onLongClick = onLongClick
            )
        } else {
            Modifier.clickable(onClick = onClick)
        }
    } else Modifier

    Box(
        modifier = modifier
            .height(buttonHeight)
            .clip(RoundedCornerShape(8.dp))
            .then(borderModifier)
            .background(if (isEnabled) backgroundColor else colors.keypadButtonBackground.copy(alpha = 0.4f))
            .then(clickModifier),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = icon,
            contentDescription = contentDescription,
            tint = iconTint,
            modifier = Modifier.size(if (buttonHeight < 45.dp) 19.dp else if (buttonHeight >= 60.dp) 26.dp else 22.dp)
        )
    }
}

/**
 * Bottom-right button for cycling input modes, matching Android OpenSudoku (im_keypad.xml).
 * Always visible across all input methods (including Popup mode) to allow switching back.
 */
@Composable
private fun SwitchInputModeKeypadButton(
    inputMethod: InputMethodMode,
    isEnabled: Boolean = true,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    val colors = LocalSudokuColors.current
    val buttonHeight = LocalKeypadButtonHeight.current
    val textMeasurer = rememberTextMeasurer()
    val density = LocalDensity.current

    val (line1, line2) = when (inputMethod) {
        InputMethodMode.CONTROL_PANEL -> "Select on" to "cell tap"
        InputMethodMode.INSERT_ON_TAP -> "Insert on" to "cell tap"
        InputMethodMode.POPUP_DIAL -> "Pop-up on" to "cell tap"
    }

    val clickModifier = if (isEnabled) Modifier.clickable(onClick = onClick) else Modifier

    BoxWithConstraints(
        modifier = modifier
            .height(buttonHeight)
            .clip(RoundedCornerShape(8.dp))
            .background(if (isEnabled) colors.keypadButtonBackground else colors.keypadButtonBackground.copy(alpha = 0.4f))
            .then(clickModifier),
        contentAlignment = Alignment.Center
    ) {
        val buttonMaxWidth = maxWidth
        val buttonMaxHeight = maxHeight
        val availableWidthPx = with(density) { (buttonMaxWidth - 4.dp).toPx().coerceAtLeast(1f) }
        val availableHeightPx = with(density) { (buttonMaxHeight - 4.dp).toPx().coerceAtLeast(1f) }

        val optimalFontSize = remember(line1, line2, buttonMaxWidth, buttonMaxHeight, density) {
            val candidateSizes = listOf(
                11f, 10.5f, 10f, 9.5f, 9f, 8.5f, 8f, 7.5f, 7f, 6.5f, 6f
            )
            candidateSizes.firstOrNull { sizeSp ->
                val layout1 = textMeasurer.measure(
                    text = line1,
                    style = TextStyle(fontSize = sizeSp.sp, fontWeight = FontWeight.SemiBold),
                    maxLines = 1,
                    softWrap = false
                )
                val layout2 = textMeasurer.measure(
                    text = line2,
                    style = TextStyle(fontSize = sizeSp.sp, fontWeight = FontWeight.SemiBold),
                    maxLines = 1,
                    softWrap = false
                )
                val fitsWidth = layout1.size.width <= availableWidthPx && layout2.size.width <= availableWidthPx
                val fitsHeight = (layout1.size.height + layout2.size.height) <= availableHeightPx
                fitsWidth && fitsHeight
            }?.sp ?: 6.sp
        }

        val calculatedLineHeight = optimalFontSize * 1.15f

        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
            modifier = Modifier
                .padding(horizontal = 2.dp)
                .alpha(if (isEnabled) 1f else 0.4f)
        ) {
            Text(
                text = line1,
                fontSize = optimalFontSize,
                lineHeight = calculatedLineHeight,
                fontWeight = FontWeight.SemiBold,
                color = colors.keypadButtonContent,
                textAlign = TextAlign.Center,
                maxLines = 1,
                softWrap = false,
                overflow = TextOverflow.Clip
            )
            Text(
                text = line2,
                fontSize = optimalFontSize,
                lineHeight = calculatedLineHeight,
                fontWeight = FontWeight.SemiBold,
                color = colors.keypadButtonContent,
                textAlign = TextAlign.Center,
                maxLines = 1,
                softWrap = false,
                overflow = TextOverflow.Clip
            )
        }
    }
}
