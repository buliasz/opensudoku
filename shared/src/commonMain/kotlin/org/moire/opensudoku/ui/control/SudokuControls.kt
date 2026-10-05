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

package org.moire.opensudoku.ui.control

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import org.moire.opensudoku.ui.theme.LocalSudokuColors

enum class SudokuEditMode {
    VALUE,
    CORNER_NOTE,
    CENTER_NOTE,
    COLOR
}

@Composable
fun SudokuControls(
    editMode: SudokuEditMode = SudokuEditMode.VALUE,
    canUndo: Boolean = false,
    isColoringEnabled: Boolean = true,
    modifier: Modifier = Modifier,
    onEditModeChanged: (SudokuEditMode) -> Unit = {},
    onUndoClicked: () -> Unit = {},
    onEraseClicked: () -> Unit = {},
    onHintClicked: () -> Unit = {}
) {
    val colors = LocalSudokuColors.current

    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 4.dp, vertical = 4.dp),
        horizontalArrangement = Arrangement.spacedBy(4.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        // Undo button
        ControlButton(
            text = "↶ Undo",
            enabled = canUndo,
            modifier = Modifier.weight(1f),
            onClick = onUndoClicked
        )

        // Erase button
        ControlButton(
            text = "⌫ Erase",
            modifier = Modifier.weight(1f),
            onClick = onEraseClicked
        )

        // Mode: Normal Value
        val isNormal = editMode == SudokuEditMode.VALUE
        ControlButton(
            text = "123",
            isSelected = isNormal,
            modifier = Modifier.weight(0.9f),
            onClick = { onEditModeChanged(SudokuEditMode.VALUE) }
        )

        // Mode: Corner Note
        val isCorner = editMode == SudokuEditMode.CORNER_NOTE
        ControlButton(
            text = "✎ Note",
            isSelected = isCorner,
            modifier = Modifier.weight(1.05f),
            onClick = {
                onEditModeChanged(
                    if (isCorner) SudokuEditMode.VALUE else SudokuEditMode.CORNER_NOTE
                )
            }
        )

        // Mode: Center Note
        val isCenter = editMode == SudokuEditMode.CENTER_NOTE
        ControlButton(
            text = "• Cent",
            isSelected = isCenter,
            modifier = Modifier.weight(1.05f),
            onClick = {
                onEditModeChanged(
                    if (isCenter) SudokuEditMode.VALUE else SudokuEditMode.CENTER_NOTE
                )
            }
        )

        // Mode: Color
        if (isColoringEnabled) {
            val isColor = editMode == SudokuEditMode.COLOR
            ControlButton(
                text = "🎨 Color",
                isSelected = isColor,
                modifier = Modifier.weight(1.1f),
                onClick = {
                    onEditModeChanged(
                        if (isColor) SudokuEditMode.VALUE else SudokuEditMode.COLOR
                    )
                }
            )
        }

        // Hint button
        ControlButton(
            text = "💡 Hint",
            modifier = Modifier.weight(1f),
            onClick = onHintClicked
        )
    }
}

@Composable
private fun ControlButton(
    text: String,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    isSelected: Boolean = false,
    onClick: () -> Unit = {}
) {
    val colors = LocalSudokuColors.current

    val backgroundColor = when {
        !enabled -> colors.keypadButtonBackground.copy(alpha = 0.3f)
        isSelected -> colors.activeModeBackground
        else -> colors.keypadButtonBackground
    }

    val textColor = when {
        !enabled -> colors.keypadButtonContent.copy(alpha = 0.35f)
        isSelected -> if (colors.isDark) Color.White else colors.cellSelectedBorder
        else -> colors.keypadButtonContent
    }

    Box(
        modifier = modifier
            .height(42.dp)
            .clip(RoundedCornerShape(8.dp))
            .background(backgroundColor)
            .clickable(enabled = enabled, onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = text,
            fontSize = 11.sp,
            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
            color = textColor,
            maxLines = 1
        )
    }
}
