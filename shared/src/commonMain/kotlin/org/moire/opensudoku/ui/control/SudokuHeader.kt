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
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import org.moire.opensudoku.ui.theme.LocalSudokuColors

@Composable
fun SudokuHeader(
    title: String = "Sudoku",
    elapsedSeconds: Long = 0L,
    mistakesCount: Int? = null,
    isPaused: Boolean = false,
    modifier: Modifier = Modifier,
    onPauseToggleClicked: () -> Unit = {}
) {
    val colors = LocalSudokuColors.current

    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 12.dp, vertical = 8.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column {
            Text(
                text = title,
                fontSize = 18.sp,
                fontWeight = FontWeight.Bold,
                color = colors.textGivenValue
            )
            if (mistakesCount != null && mistakesCount > 0) {
                Text(
                    text = "Mistakes: $mistakesCount",
                    fontSize = 12.sp,
                    color = colors.textInvalid,
                    fontWeight = FontWeight.Medium
                )
            }
        }

        Box(
            modifier = Modifier
                .clip(RoundedCornerShape(8.dp))
                .background(colors.keypadButtonBackground)
                .clickable { onPauseToggleClicked() }
                .padding(horizontal = 12.dp, vertical = 6.dp),
            contentAlignment = Alignment.Center
        ) {
            val minutes = elapsedSeconds / 60
            val seconds = elapsedSeconds % 60
            val timeText = if (minutes >= 60) {
                val hours = minutes / 60
                val remMinutes = minutes % 60
                "${hours}:${remMinutes.toString().padStart(2, '0')}:${seconds.toString().padStart(2, '0')}"
            } else {
                "${minutes.toString().padStart(2, '0')}:${seconds.toString().padStart(2, '0')}"
            }

            Text(
                text = if (isPaused) "⏸ Paused" else "⏱ $timeText",
                fontSize = 14.sp,
                fontWeight = FontWeight.SemiBold,
                color = colors.keypadButtonContent
            )
        }
    }
}
