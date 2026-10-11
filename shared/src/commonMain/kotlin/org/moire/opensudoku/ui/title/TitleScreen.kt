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

package org.moire.opensudoku.ui.title

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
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
import opensudoku.shared.generated.resources.Res
import opensudoku.shared.generated.resources.about
import opensudoku.shared.generated.resources.browse_puzzles
import opensudoku.shared.generated.resources.browse_puzzles_subtitle
import opensudoku.shared.generated.resources.clean_open_source_sudoku
import opensudoku.shared.generated.resources.hint_strategies_menue_item
import opensudoku.shared.generated.resources.main_banner
import opensudoku.shared.generated.resources.play_random_puzzle
import opensudoku.shared.generated.resources.play_random_puzzle_subtitle
import opensudoku.shared.generated.resources.resume_puzzle
import opensudoku.shared.generated.resources.resume_puzzle_subtitle
import opensudoku.shared.generated.resources.save_logs
import opensudoku.shared.generated.resources.whats_new
import org.jetbrains.compose.resources.painterResource
import org.jetbrains.compose.resources.stringResource
import org.moire.opensudoku.ui.common.OpenSudokuTopBar
import org.moire.opensudoku.ui.theme.LocalSudokuColors
import org.moire.opensudoku.ui.theme.getContrastingContentColor

@Composable
fun TitleScreen(
    onContinueClicked: () -> Unit,
    onRandomClicked: () -> Unit,
    onRandomFilterClicked: (() -> Unit)? = null,
    onFoldersClicked: () -> Unit,
    onSettingsClicked: () -> Unit,
    onAboutClicked: () -> Unit,
    onWhatsNewClicked: () -> Unit = {},
    onSaveLogsClicked: () -> Unit = {},
    onHintStrategiesClicked: () -> Unit = {},
    hasResumePuzzle: Boolean = false,
    resumePuzzleTitle: String? = null,
    modifier: Modifier = Modifier
) {
    val colors = LocalSudokuColors.current
    var showOptionsMenu by remember { mutableStateOf(false) }

    Scaffold(
        modifier = modifier.fillMaxSize(),
        containerColor = colors.background,
        topBar = {
            OpenSudokuTopBar(
                title = "OpenSudoku",
                actions = {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(8.dp))
                                .background(colors.keypadButtonBackground)
                                .clickable { onSettingsClicked() }
                                .padding(horizontal = 10.dp, vertical = 6.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = "⚙️",
                                fontSize = 18.sp
                            )
                        }

                        Box {
                            Box(
                                modifier = Modifier
                                .clip(RoundedCornerShape(8.dp))
                                .background(colors.keypadButtonBackground)
                                .clickable { showOptionsMenu = true }
                                .padding(horizontal = 10.dp, vertical = 6.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = "⋮",
                                fontSize = 20.sp,
                                fontWeight = FontWeight.Bold,
                                color = colors.keypadButtonContent
                            )
                        }

                        DropdownMenu(
                            expanded = showOptionsMenu,
                            onDismissRequest = { showOptionsMenu = false },
                            modifier = Modifier.heightIn(max = 280.dp)
                        ) {
                            DropdownMenuItem(
                                text = { Text("💾  " + stringResource(Res.string.save_logs)) },
                                onClick = {
                                    showOptionsMenu = false
                                    onSaveLogsClicked()
                                }
                            )
                            DropdownMenuItem(
                                text = { Text("💡  " + stringResource(Res.string.hint_strategies_menue_item)) },
                                onClick = {
                                    showOptionsMenu = false
                                    onHintStrategiesClicked()
                                }
                            )
                            DropdownMenuItem(
                                text = { Text("📰  " + stringResource(Res.string.whats_new)) },
                                onClick = {
                                    showOptionsMenu = false
                                    onWhatsNewClicked()
                                }
                            )
                            DropdownMenuItem(
                                text = { Text("ℹ️  " + stringResource(Res.string.about)) },
                                onClick = {
                                    showOptionsMenu = false
                                    onAboutClicked()
                                }
                            )
                        }
                        }
                    }
                }
            )
        }
    ) { paddingValues ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues)
                .padding(horizontal = 24.dp)
                .verticalScroll(rememberScrollState()),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            // Brand Logo / Hero Image
            Image(
                painter = painterResource(Res.drawable.main_banner),
                contentDescription = "OpenSudoku",
                modifier = Modifier
                    .size(165.dp)
            )

            Spacer(modifier = Modifier.height(16.dp))

            Text(
                text = "OpenSudoku",
                fontSize = 30.sp,
                fontWeight = FontWeight.Bold,
                color = colors.textGivenValue
            )

            Text(
                text = stringResource(Res.string.clean_open_source_sudoku),
                fontSize = 14.sp,
                color = colors.keypadButtonContent.copy(alpha = 0.7f)
            )

            Spacer(modifier = Modifier.height(36.dp))

            // Action Buttons
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                if (hasResumePuzzle) {
                    TitleActionButton(
                        title = "▶  " + stringResource(Res.string.resume_puzzle),
                        subtitle = resumePuzzleTitle ?: stringResource(Res.string.resume_puzzle_subtitle),
                        isPrimary = true,
                        onClick = onContinueClicked
                    )
                }

                TitleActionButton(
                    title = "🎲  " + stringResource(Res.string.play_random_puzzle),
                    subtitle = stringResource(Res.string.play_random_puzzle_subtitle),
                    isPrimary = !hasResumePuzzle,
                    onClick = onRandomClicked,
                    trailingIcon = onRandomFilterClicked?.let { onClickFilter ->
                        {
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(8.dp))
                                    .clickable { onClickFilter() }
                                    .padding(8.dp)
                            ) {
                                Text(text = "⚙️", fontSize = 18.sp)
                            }
                        }
                    }
                )

                TitleActionButton(
                    title = "📂  " + stringResource(Res.string.browse_puzzles),
                    subtitle = stringResource(Res.string.browse_puzzles_subtitle),
                    isPrimary = false,
                    onClick = onFoldersClicked
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(12.dp))
                            .background(colors.keypadButtonBackground)
                            .clickable { onWhatsNewClicked() }
                            .padding(vertical = 12.dp, horizontal = 8.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Text(text = "📰", fontSize = 15.sp)
                            Text(
                                text = stringResource(Res.string.whats_new),
                                fontSize = 13.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = colors.keypadButtonContent
                            )
                        }
                    }

                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(12.dp))
                            .background(colors.keypadButtonBackground)
                            .clickable { onAboutClicked() }
                            .padding(vertical = 12.dp, horizontal = 8.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Text(text = "ℹ️", fontSize = 15.sp)
                            Text(
                                text = stringResource(Res.string.about),
                                fontSize = 13.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = colors.keypadButtonContent
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun TitleActionButton(
    title: String,
    subtitle: String,
    isPrimary: Boolean,
    onClick: () -> Unit,
    trailingIcon: (@Composable () -> Unit)? = null
) {
    val colors = LocalSudokuColors.current
    val primaryContentColor = getContrastingContentColor(colors.activeModeBackground)

    val bg = if (isPrimary) {
        colors.activeModeBackground
    } else {
        colors.keypadButtonBackground
    }

    val textCol = if (isPrimary) {
        primaryContentColor
    } else {
        colors.keypadButtonContent
    }

    val subTextCol = if (isPrimary) {
        primaryContentColor.copy(alpha = 0.8f)
    } else {
        colors.keypadButtonContent.copy(alpha = 0.65f)
    }

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .background(bg)
            .clickable(onClick = onClick)
            .padding(horizontal = 20.dp, vertical = 16.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    fontSize = 17.sp,
                    fontWeight = FontWeight.Bold,
                    color = textCol
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = subtitle,
                    fontSize = 12.sp,
                    color = subTextCol
                )
            }
            if (trailingIcon != null) {
                trailingIcon()
            }
        }
    }
}
