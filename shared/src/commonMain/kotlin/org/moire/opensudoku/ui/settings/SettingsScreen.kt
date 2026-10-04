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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import org.moire.opensudoku.settings.GameSettingsRepository
import org.moire.opensudoku.ui.common.OpenSudokuTopBar
import org.moire.opensudoku.ui.theme.LocalSudokuColors

@Composable
fun SettingsScreen(
    settingsRepository: GameSettingsRepository?,
    onNavigateBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = LocalSudokuColors.current

    var showTime by remember {
        mutableStateOf(settingsRepository?.isShowTime ?: true)
    }
    var showMistakes by remember {
        mutableStateOf(settingsRepository?.isShowMistakeCounter ?: true)
    }
    var highlightTouched by remember {
        mutableStateOf(settingsRepository?.highlightTouchedCell ?: true)
    }
    var highlightSimilar by remember {
        mutableStateOf(settingsRepository?.isHighlightSimilar ?: true)
    }
    var removeMarksOnInput by remember {
        mutableStateOf(settingsRepository?.isRemoveMarksOnInput ?: true)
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
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // Gameplay Section
            item {
                SectionHeader("Gameplay & Display")
            }

            item {
                SettingSwitchRow(
                    title = "Show Timer",
                    subtitle = "Display elapsed playing time during game",
                    checked = showTime,
                    onCheckedChange = { checked ->
                        showTime = checked
                        settingsRepository?.isShowTime = checked
                    }
                )
            }

            item {
                SettingSwitchRow(
                    title = "Show Mistake Counter",
                    subtitle = "Track and display number of incorrect inputs",
                    checked = showMistakes,
                    onCheckedChange = { checked ->
                        showMistakes = checked
                        settingsRepository?.isShowMistakeCounter = checked
                    }
                )
            }

            item {
                SettingSwitchRow(
                    title = "Highlight Touched Cell",
                    subtitle = "Highlight the row, column, and 3x3 block of the selected cell",
                    checked = highlightTouched,
                    onCheckedChange = { checked ->
                        highlightTouched = checked
                        settingsRepository?.highlightTouchedCell = checked
                    }
                )
            }

            item {
                SettingSwitchRow(
                    title = "Highlight Similar Numbers",
                    subtitle = "Highlight all matching numbers on the board",
                    checked = highlightSimilar,
                    onCheckedChange = { checked ->
                        highlightSimilar = checked
                        settingsRepository?.isHighlightSimilar = checked
                    }
                )
            }

            item {
                SettingSwitchRow(
                    title = "Auto-remove Pencil Marks",
                    subtitle = "Automatically erase notes in row, column, and block when digit is entered",
                    checked = removeMarksOnInput,
                    onCheckedChange = { checked ->
                        removeMarksOnInput = checked
                        settingsRepository?.isRemoveMarksOnInput = checked
                    }
                )
            }
        }
    }
}

@Composable
private fun SectionHeader(title: String) {
    val colors = LocalSudokuColors.current
    Text(
        text = title,
        fontSize = 14.sp,
        fontWeight = FontWeight.Bold,
        color = colors.cellSelectedBorder,
        modifier = Modifier.padding(top = 8.dp, bottom = 4.dp)
    )
}

@Composable
private fun SettingSwitchRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    val colors = LocalSudokuColors.current

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(colors.keypadButtonBackground)
            .clickable { onCheckedChange(!checked) }
            .padding(horizontal = 16.dp, vertical = 12.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f).padding(end = 16.dp)) {
                Text(
                    text = title,
                    fontSize = 16.sp,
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
                onCheckedChange = onCheckedChange
            )
        }
    }
}
