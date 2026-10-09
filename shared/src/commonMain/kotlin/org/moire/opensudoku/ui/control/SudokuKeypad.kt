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

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.rememberVectorPainter
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import org.moire.opensudoku.gui.settings.InputMethodMode
import org.moire.opensudoku.ui.board.getCellTintColor
import org.moire.opensudoku.ui.theme.LocalSudokuColors

private val LocalKeypadButtonHeight = compositionLocalOf { 50.dp }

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
    editMode: SudokuEditMode = SudokuEditMode.VALUE,
    selectedCellColor: Int = 0,
    isPopupMode: Boolean = false,
    isColoringEnabled: Boolean = true,
    isDoubleMarksEnabled: Boolean = true,
    isEraseActive: Boolean = false,
    inputMethod: InputMethodMode = InputMethodMode.CONTROL_PANEL,
    selectedFont: String = "123456789",
    modifier: Modifier = Modifier,
    buttonHeight: Dp = 50.dp,
    onDigitClicked: (Int) -> Unit = {},
    onEditModeChanged: (SudokuEditMode) -> Unit = {},
    onEraseClicked: () -> Unit = {},
    onCycleInputMethod: () -> Unit = {}
) {
    val colors = LocalSudokuColors.current

    CompositionLocalProvider(LocalKeypadButtonHeight provides buttonHeight) {
        Column(
            modifier = modifier
                .fillMaxWidth()
                .padding(horizontal = 6.dp, vertical = 4.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
        // Row 0: [ 1 ] [ 2 ] [ 3 ] [ Value Mode ] [ Erase ]
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            DigitKeypadButton(
                digit = 1,
                selectedFont = selectedFont,
                digitsPlacedCount = digitsPlacedCount,
                showDigitCount = showDigitCount,
                highlightCompletedValues = highlightCompletedValues,
                highlightedDigit = highlightedDigit,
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
                highlightedDigit = highlightedDigit,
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
                highlightedDigit = highlightedDigit,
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
                modifier = Modifier.weight(1f),
                onClick = onEraseClicked
            )
        }

        // Row 1: [ 4 ] [ 5 ] [ 6 ] [ Corner Pencil Marks ] [ Background Color ]
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            DigitKeypadButton(
                digit = 4,
                selectedFont = selectedFont,
                digitsPlacedCount = digitsPlacedCount,
                showDigitCount = showDigitCount,
                highlightCompletedValues = highlightCompletedValues,
                highlightedDigit = highlightedDigit,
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
                highlightedDigit = highlightedDigit,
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
                highlightedDigit = highlightedDigit,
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
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            DigitKeypadButton(
                digit = 7,
                selectedFont = selectedFont,
                digitsPlacedCount = digitsPlacedCount,
                showDigitCount = showDigitCount,
                highlightCompletedValues = highlightCompletedValues,
                highlightedDigit = highlightedDigit,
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
                highlightedDigit = highlightedDigit,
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
                highlightedDigit = highlightedDigit,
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
                modifier = Modifier.weight(1f),
                onClick = onCycleInputMethod
            )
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
    highlightedDigit: Int,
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
    val isHighlighted = digit == highlightedDigit
    val isColorSelected = isColorMode && selectedCellColor == digit
    val colorTint = if (isColorMode) getCellTintColor(digit, colors.isDark) else null

    val buttonBackground = when {
        colorTint != null -> colorTint
        isHighlighted && isCompleted -> colors.activeModeBackground.copy(alpha = 0.35f)
        isHighlighted -> colors.activeModeBackground
        isCompleted -> colors.keypadButtonBackground.copy(alpha = 0.4f)
        else -> colors.keypadButtonBackground
    }

    val activeContentColor = if (colors.activeModeBackground.luminance() > 0.5f) colors.keypadButtonContent else Color.White

    val contentColor = when {
        colorTint != null -> if (colors.isDark) Color.White else Color(0xFF1E1E1E)
        isHighlighted && isCompleted -> activeContentColor.copy(alpha = 0.45f)
        isHighlighted -> activeContentColor
        isCompleted -> colors.keypadButtonContent.copy(alpha = 0.35f)
        else -> colors.keypadButtonContent
    }

    val borderModifier = when {
        isColorSelected || (isHighlighted && !isColorMode) -> {
            val borderColor = if (isCompleted) colors.cellSelectedBorder.copy(alpha = 0.65f) else colors.cellSelectedBorder
            Modifier.border(2.dp, borderColor, RoundedCornerShape(8.dp))
        }
        else -> Modifier
    }

    Box(
        modifier = modifier
            .height(buttonHeight)
            .clip(RoundedCornerShape(8.dp))
            .then(borderModifier)
            .background(buttonBackground)
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Text(
                text = org.moire.opensudoku.ui.board.formatSudokuDigit(digit, selectedFont),
                fontSize = if (buttonHeight < 45.dp) 17.sp else 20.sp,
                fontWeight = if (isHighlighted || isColorSelected) FontWeight.Bold else FontWeight.SemiBold,
                color = contentColor
            )
            if (isColorMode) {
                if (isColorSelected) {
                    Text(
                        text = "●",
                        fontSize = if (buttonHeight < 45.dp) 7.sp else 8.sp,
                        fontWeight = FontWeight.Bold,
                        color = if (colors.isDark) Color.White else colors.cellSelectedBorder
                    )
                }
            } else if (showDigitCount && placed > 0) {
                Text(
                    text = if (isCompleted) "✓" else "${9 - placed}",
                    fontSize = if (buttonHeight < 45.dp) 8.sp else 10.sp,
                    fontWeight = FontWeight.Medium,
                    color = contentColor.copy(alpha = 0.7f)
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
    val activeContentColor = if (colors.activeModeBackground.luminance() > 0.5f) colors.keypadButtonContent else Color.White
    val iconTint = if (isSelected) activeContentColor else colors.keypadButtonContent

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
            imageVector = icon,
            contentDescription = contentDescription,
            tint = iconTint,
            modifier = Modifier.size(if (buttonHeight < 45.dp) 20.dp else 24.dp)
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
    val activeContentColor = if (colors.activeModeBackground.luminance() > 0.5f) colors.keypadButtonContent else Color.White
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
            modifier = Modifier.size(if (buttonHeight < 45.dp) 20.dp else 24.dp)
        )
    }
}

@Composable
private fun ActionKeypadButton(
    icon: ImageVector,
    contentDescription: String,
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
    val activeContentColor = if (colors.activeModeBackground.luminance() > 0.5f) colors.keypadButtonContent else Color.White
    val iconTint = if (isSelected) activeContentColor else colors.keypadButtonContent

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
            imageVector = icon,
            contentDescription = contentDescription,
            tint = iconTint,
            modifier = Modifier.size(if (buttonHeight < 45.dp) 19.dp else 22.dp)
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
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    val colors = LocalSudokuColors.current
    val buttonHeight = LocalKeypadButtonHeight.current

    val (line1, line2) = when (inputMethod) {
        InputMethodMode.CONTROL_PANEL -> "Select on" to "cell tap"
        InputMethodMode.INSERT_ON_TAP -> "Insert on" to "cell tap"
        InputMethodMode.POPUP_DIAL -> "Pop-up on" to "cell tap"
    }

    Box(
        modifier = modifier
            .height(buttonHeight)
            .clip(RoundedCornerShape(8.dp))
            .background(colors.keypadButtonBackground)
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Text(
                text = line1,
                fontSize = if (buttonHeight < 45.dp) 9.sp else 10.sp,
                fontWeight = FontWeight.SemiBold,
                color = colors.keypadButtonContent,
                textAlign = TextAlign.Center
            )
            Text(
                text = line2,
                fontSize = if (buttonHeight < 45.dp) 9.sp else 10.sp,
                fontWeight = FontWeight.SemiBold,
                color = colors.keypadButtonContent,
                textAlign = TextAlign.Center
            )
        }
    }
}
