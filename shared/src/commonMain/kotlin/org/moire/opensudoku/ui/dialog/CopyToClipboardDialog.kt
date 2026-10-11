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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.RadioButton
import androidx.compose.material3.RadioButtonDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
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
import org.moire.opensudoku.game.SudokuBoard
import org.moire.opensudoku.game.SudokuGame
import org.moire.opensudoku.game.suid.SuidGenerator3F
import org.moire.opensudoku.ui.theme.LocalSudokuColors
import org.moire.opensudoku.ui.theme.getContrastingContentColor

enum class PuzzleCopyFormat {
    CURRENT_VALUES,
    INITIAL_VALUES,
    SUID
}

@Composable
fun CopyToClipboardDialog(
    game: SudokuGame,
    onDismiss: () -> Unit,
    onCopied: (message: String) -> Unit,
    onUpdatePuzzleSuid: ((puzzleId: Long, suid: String) -> Unit)? = null
) {
    val colors = LocalSudokuColors.current
    val clipboardManager = LocalClipboardManager.current
    var selectedFormat by remember { mutableStateOf(PuzzleCopyFormat.CURRENT_VALUES) }
    var errorMessage by remember { mutableStateOf<String?>(null) }

    if (errorMessage != null) {
        AlertDialog(
            onDismissRequest = { errorMessage = null },
            title = {
                Text(
                    text = "Cannot Generate SUID",
                    fontWeight = FontWeight.Bold,
                    color = colors.textGivenValue
                )
            },
            text = {
                Text(
                    text = errorMessage.orEmpty(),
                    fontSize = 14.sp,
                    color = colors.keypadButtonContent
                )
            },
            confirmButton = {
                TextButton(onClick = { errorMessage = null }) {
                    Text(
                        text = "OK",
                        fontWeight = FontWeight.SemiBold,
                        color = colors.activeModeBackground
                    )
                }
            },
            containerColor = colors.surface
        )
        return
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                text = "Copy to clipboard",
                fontWeight = FontWeight.Bold,
                color = colors.textGivenValue
            )
        },
        text = {
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                CopyFormatOption(
                    title = "Current values",
                    subtitle = "Includes user entered numbers",
                    selected = selectedFormat == PuzzleCopyFormat.CURRENT_VALUES,
                    onClick = { selectedFormat = PuzzleCopyFormat.CURRENT_VALUES }
                )

                CopyFormatOption(
                    title = "Initial values",
                    subtitle = "Starting puzzle clues only",
                    selected = selectedFormat == PuzzleCopyFormat.INITIAL_VALUES,
                    onClick = { selectedFormat = PuzzleCopyFormat.INITIAL_VALUES }
                )

                CopyFormatOption(
                    title = "SUID (Sudoku Unique ID)",
                    subtitle = "Unique identifier for valid Sudoku",
                    selected = selectedFormat == PuzzleCopyFormat.SUID,
                    onClick = { selectedFormat = PuzzleCopyFormat.SUID }
                )
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    when (selectedFormat) {
                        PuzzleCopyFormat.CURRENT_VALUES -> {
                            val serialized = game.board.serialize(SudokuBoard.DATA_VERSION_PLAIN)
                            clipboardManager.setText(AnnotatedString(serialized))
                            onCopied("✓ Copied to clipboard")
                            onDismiss()
                        }

                        PuzzleCopyFormat.INITIAL_VALUES -> {
                            val initial = game.board.originalValues.ifEmpty {
                                game.board.serialize(SudokuBoard.DATA_VERSION_PLAIN)
                            }
                            clipboardManager.setText(AnnotatedString(initial))
                            onCopied("✓ Copied to clipboard")
                            onDismiss()
                        }

                        PuzzleCopyFormat.SUID -> {
                            val workingBoard = game.board.copyOriginal(false)
                            val solCount = workingBoard.solutionCount
                            when {
                                solCount == 0 -> {
                                    errorMessage = "This puzzle has no solution and cannot be assigned a SUID."
                                }
                                solCount > 1 -> {
                                    errorMessage = "This puzzle has multiple solutions and cannot be assigned a SUID."
                                }
                                else -> {
                                    val encoded = game.suid ?: SuidGenerator3F().encode(workingBoard)
                                    if (encoded.isNotEmpty()) {
                                        if (game.suid == null && game.id > 0) {
                                            game.suid = encoded
                                            onUpdatePuzzleSuid?.invoke(game.id, encoded)
                                        }
                                        clipboardManager.setText(AnnotatedString("SUID:$encoded"))
                                        onCopied("✓ Copied to clipboard")
                                        onDismiss()
                                    } else {
                                        errorMessage = "This puzzle cannot be assigned a SUID."
                                    }
                                }
                            }
                        }
                    }
                },
                colors = ButtonDefaults.buttonColors(
                    containerColor = colors.activeModeBackground,
                    contentColor = getContrastingContentColor(colors.activeModeBackground)
                )
            ) {
                Text("Copy")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(
                    text = "Cancel",
                    color = colors.activeModeBackground,
                    fontWeight = FontWeight.SemiBold
                )
            }
        },
        containerColor = colors.surface
    )
}

@Composable
private fun CopyFormatOption(
    title: String,
    subtitle: String,
    selected: Boolean,
    onClick: () -> Unit
) {
    val colors = LocalSudokuColors.current

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(8.dp))
            .clickable(onClick = onClick)
            .padding(vertical = 6.dp, horizontal = 4.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        RadioButton(
            selected = selected,
            onClick = null,
            colors = RadioButtonDefaults.colors(
                selectedColor = colors.activeModeBackground,
                unselectedColor = colors.keypadButtonContent.copy(alpha = 0.6f)
            )
        )
        Spacer(modifier = Modifier.width(8.dp))
        Column {
            Text(
                text = title,
                fontSize = 15.sp,
                fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal,
                color = colors.textGivenValue
            )
            Text(
                text = subtitle,
                fontSize = 12.sp,
                color = colors.keypadButtonContent.copy(alpha = 0.7f)
            )
        }
    }
}
