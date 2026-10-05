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
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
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
    canUndo: Boolean = false,
    modifier: Modifier = Modifier,
    onUndoClicked: () -> Unit = {},
    onHintClicked: () -> Unit = {}
) {
    val colors = LocalSudokuColors.current

    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 6.dp, vertical = 2.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        // Undo button with authentic Android ic_undo icon
        Box(
            modifier = Modifier
                .weight(1f)
                .height(40.dp)
                .clip(RoundedCornerShape(8.dp))
                .background(
                    if (canUndo) colors.keypadButtonBackground
                    else colors.keypadButtonBackground.copy(alpha = 0.35f)
                )
                .clickable(enabled = canUndo, onClick = onUndoClicked),
            contentAlignment = Alignment.Center
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.Center
            ) {
                Icon(
                    imageVector = SudokuIcons.Undo,
                    contentDescription = "Undo",
                    tint = if (canUndo) colors.keypadButtonContent else colors.keypadButtonContent.copy(alpha = 0.35f),
                    modifier = Modifier.size(20.dp)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = "Undo",
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Medium,
                    color = if (canUndo) colors.keypadButtonContent else colors.keypadButtonContent.copy(alpha = 0.35f)
                )
            }
        }

        // Hint button (kept where it already is)
        Box(
            modifier = Modifier
                .weight(1f)
                .height(40.dp)
                .clip(RoundedCornerShape(8.dp))
                .background(colors.keypadButtonBackground)
                .clickable(onClick = onHintClicked),
            contentAlignment = Alignment.Center
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.Center
            ) {
                Text(text = "💡", fontSize = 15.sp)
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = "Hint",
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Medium,
                    color = colors.keypadButtonContent
                )
            }
        }
    }
}
