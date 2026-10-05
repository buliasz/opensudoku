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
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import org.moire.opensudoku.ui.board.getCellTintColor
import org.moire.opensudoku.ui.theme.LocalSudokuColors

@Composable
fun SudokuKeypad(
    digitsPlacedCount: Map<Int, Int> = emptyMap(),
    showDigitCount: Boolean = true,
    highlightedDigit: Int = 0,
    editMode: SudokuEditMode = SudokuEditMode.VALUE,
    selectedCellColor: Int = 0,
    modifier: Modifier = Modifier,
    onDigitClicked: (Int) -> Unit = {}
) {
    val colors = LocalSudokuColors.current
    val isColorMode = editMode == SudokuEditMode.COLOR

    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 4.dp, vertical = 6.dp),
        horizontalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        for (digit in 1..9) {
            val placed = digitsPlacedCount[digit] ?: 0
            val isCompleted = placed >= 9 && !isColorMode
            val isHighlighted = digit == highlightedDigit
            val isColorSelected = isColorMode && selectedCellColor == digit
            val colorTint = if (isColorMode) getCellTintColor(digit, colors.isDark) else null

            val buttonBackground = when {
                colorTint != null -> colorTint
                isHighlighted -> colors.activeModeBackground
                isCompleted -> colors.keypadButtonBackground.copy(alpha = 0.4f)
                else -> colors.keypadButtonBackground
            }

            val contentColor = when {
                colorTint != null -> if (colors.isDark) Color.White else Color(0xFF1E1E1E)
                isHighlighted -> if (colors.isDark) Color.White else colors.cellSelectedBorder
                isCompleted -> colors.keypadButtonContent.copy(alpha = 0.35f)
                else -> colors.keypadButtonContent
            }

            val borderModifier = if (isColorSelected) {
                Modifier.border(2.5.dp, colors.cellSelectedBorder, RoundedCornerShape(8.dp))
            } else Modifier

            Box(
                modifier = Modifier
                    .weight(1f)
                    .height(52.dp)
                    .clip(RoundedCornerShape(8.dp))
                    .then(borderModifier)
                    .background(buttonBackground)
                    .clickable { onDigitClicked(digit) },
                contentAlignment = Alignment.Center
            ) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center
                ) {
                    Text(
                        text = "$digit",
                        fontSize = 20.sp,
                        fontWeight = if (isColorSelected) FontWeight.Bold else FontWeight.SemiBold,
                        color = contentColor
                    )
                    if (isColorMode) {
                        if (isColorSelected) {
                            Text(
                                text = "●",
                                fontSize = 9.sp,
                                fontWeight = FontWeight.Bold,
                                color = if (colors.isDark) Color.White else colors.cellSelectedBorder
                            )
                        }
                    } else if (showDigitCount && placed > 0) {
                        Text(
                            text = if (isCompleted) "✓" else "${9 - placed}",
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Medium,
                            color = contentColor.copy(alpha = 0.7f)
                        )
                    }
                }
            }
        }
    }
}
