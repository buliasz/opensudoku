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

package org.moire.opensudoku.ui.dialog

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.delay
import org.moire.opensudoku.game.SudokuGame
import org.moire.opensudoku.game.formatDateTime
import org.moire.opensudoku.game.nextstep.DefaultStringResolver
import org.moire.opensudoku.game.nextstep.StrategyLevelIds
import org.moire.opensudoku.game.suid.SuidGenerator3F
import org.moire.opensudoku.ui.theme.LocalSudokuColors

@Composable
fun PuzzleDetailsDialog(
    game: SudokuGame,
    folderName: String = "",
    title: String = "Puzzle #${game.id}",
    elapsedSeconds: Long = game.playingDuration / 1000L,
    isActivelyPlaying: Boolean = false,
    isPaused: Boolean = false,
    hasCheckpoint: Boolean = false,
    onDismiss: () -> Unit,
    onEditNote: (() -> Unit)? = null
) {
    val colors = LocalSudokuColors.current
    val clipboardManager = LocalClipboardManager.current

    val totalSeconds = elapsedSeconds
    val minutes = totalSeconds / 60
    val seconds = totalSeconds % 60
    val formattedTime = "${minutes.toString().padStart(2, '0')}:${seconds.toString().padStart(2, '0')}"
    val givens = game.givensCount
    val completed = game.inputtedCellsCount
    val totalToFill = 81 - givens
    val progressPercent = if (totalToFill > 0) {
        ((completed * 100) / totalToFill).coerceIn(0, 100)
    } else 0

    val isSolved = game.board.isSolved || game.state == SudokuGame.GAME_STATE_COMPLETED
    val usedSolver = game.usedSolver()

    val status = when {
        isSolved && usedSolver -> "Solved (Solver) ⚡"
        isSolved -> "Solved 🎉"
        usedSolver -> "In Progress (Solver) ⚡"
        isActivelyPlaying && isPaused -> "Paused ⏸"
        isActivelyPlaying || game.state == SudokuGame.GAME_STATE_PLAYING || completed > 0 || game.playingDuration > 0 -> "In Progress"
        else -> "Not Started"
    }

    val suid = remember(game.id, game.suid) {
        game.suid?.takeIf { it.isNotBlank() } ?: run {
            val encoded = SuidGenerator3F().encode(game.board)
            if (encoded.isNotEmpty()) {
                game.suid = encoded
                encoded
            } else null
        }
    }
    var suidCopied by remember { mutableStateOf(false) }

    LaunchedEffect(suidCopied) {
        if (suidCopied) {
            delay(1500L)
            suidCopied = false
        }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(text = "ℹ️ ", fontSize = 20.sp)
                Text(text = title, fontWeight = FontWeight.Bold)
            }
        },
        text = {
            Column(
                modifier = Modifier.fillMaxWidth().padding(top = 4.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                InfoRow(label = "Folder", value = folderName.ifBlank { "Unfiled" })
                InfoRow(label = "Status", value = status)
                InfoRow(
                    label = "Date Created",
                    value = if (game.created > 0L) formatDateTime(game.created) else "N/A"
                )
                InfoRow(
                    label = "Last Played",
                    value = if (game.lastPlayed > 0L) formatDateTime(game.lastPlayed) else "Never"
                )
                InfoRow(
                    label = "Playing Time",
                    value = if (usedSolver) "Solver used ⚡" else formattedTime
                )
                InfoRow(label = "Givens / Clues", value = "$givens")
                InfoRow(label = "Cells Completed", value = "$completed ($progressPercent% done)")
                InfoRow(label = "Mistakes", value = "${game.mistakeCounter ?: 0}")
                InfoRow(label = "Hints Used", value = "${game.hintUsage ?: 0}")
                if (hasCheckpoint) {
                    InfoRow(label = "Checkpoint", value = "Active 🔖")
                }
                if (game.ratingLevel > 0) {
                    val levelEnum = StrategyLevelIds.getStrategyLevel(game.ratingLevel)
                    InfoRow(
                        label = "Difficulty Rating",
                        value = "${levelEnum.getStrategyLevelName(DefaultStringResolver)} (${game.ratingValue})"
                    )
                }
                InfoRow(
                    label = "SUID",
                    value = if (suidCopied) "✓ Copied" else (suid ?: "N/A"),
                    onClick = if (!suid.isNullOrBlank()) {
                        {
                            clipboardManager.setText(AnnotatedString("SUID:$suid"))
                            suidCopied = true
                        }
                    } else null
                )
                if (onEditNote != null) {
                    Spacer(modifier = Modifier.height(4.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("Note:", fontWeight = FontWeight.SemiBold, fontSize = 13.sp)
                        Text(
                            text = if (game.userNote.isNotBlank()) "✏️ Edit" else "+ Add Note",
                            fontSize = 12.sp,
                            color = colors.activeModeBackground,
                            fontWeight = FontWeight.SemiBold,
                            modifier = Modifier
                                .clip(RoundedCornerShape(4.dp))
                                .clickable {
                                    onDismiss()
                                    onEditNote()
                                }
                                .padding(horizontal = 6.dp, vertical = 2.dp)
                        )
                    }
                    if (game.userNote.isNotBlank()) {
                        Text(
                            game.userNote,
                            fontSize = 13.sp,
                            color = colors.keypadButtonContent.copy(alpha = 0.8f)
                        )
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text("OK", color = colors.activeModeBackground)
            }
        }
    )
}

@Composable
private fun InfoRow(
    label: String,
    value: String,
    onClick: (() -> Unit)? = null
) {
    val colors = LocalSudokuColors.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .then(
                if (onClick != null) {
                    Modifier
                        .clip(RoundedCornerShape(4.dp))
                        .clickable(onClick = onClick)
                } else Modifier
            ),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = label,
            fontSize = 13.sp,
            fontWeight = FontWeight.Medium,
            color = colors.keypadButtonContent.copy(alpha = 0.7f)
        )
        Text(
            text = value,
            fontSize = 13.sp,
            fontWeight = FontWeight.Bold,
            color = if (onClick != null) colors.activeModeBackground else colors.keypadButtonContent
        )
    }
}
