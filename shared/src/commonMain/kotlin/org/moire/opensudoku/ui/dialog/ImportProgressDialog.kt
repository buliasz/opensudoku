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

package org.moire.opensudoku.ui.dialog

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import org.moire.opensudoku.gui.settings.ImportStrategy
import org.moire.opensudoku.ui.theme.LocalSudokuColors
import org.moire.opensudoku.ui.theme.getContrastingContentColor
import kotlin.math.max

data class ImportProgressState(
    val targetFolderName: String,
    val total: Int,
    val current: Int = 0,
    val importedCount: Int = 0,
    val duplicatesCount: Int = 0,
    val updatedCount: Int = 0,
    val strategy: ImportStrategy = ImportStrategy.NO_DUPLICATES,
    val isComplete: Boolean = false,
    val isCancelled: Boolean = false
)

@Composable
fun ImportProgressDialog(
    state: ImportProgressState,
    onCancel: () -> Unit,
    onDone: () -> Unit
) {
    val colors = LocalSudokuColors.current

    val progress = if (state.total > 0) {
        (state.current.toFloat() / state.total).coerceIn(0f, 1f)
    } else {
        0f
    }
    val percentage = (progress * 100).toInt()

    if (!state.isComplete) {
        AlertDialog(
            onDismissRequest = { /* Prevent dismiss on outside touch during import */ },
            title = {
                Text("Importing Puzzles", fontWeight = FontWeight.Bold)
            },
            text = {
                Column(modifier = Modifier.fillMaxWidth()) {
                    Text(
                        text = "Folder: ${state.targetFolderName}",
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Medium,
                        color = colors.keypadButtonContent
                    )

                    Spacer(modifier = Modifier.height(14.dp))

                    LinearProgressIndicator(
                        progress = { progress },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(8.dp),
                        color = colors.activeModeBackground,
                        trackColor = colors.keypadButtonBackground
                    )

                    Spacer(modifier = Modifier.height(10.dp))

                    Text(
                        text = "Processed ${state.current} of ${state.total} ($percentage%)",
                        fontSize = 13.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = colors.keypadButtonContent
                    )

                    Spacer(modifier = Modifier.height(4.dp))

                    val progressDetails = buildList {
                        add("Imported: ${state.importedCount}")
                        if (state.duplicatesCount > 0) add("Duplicates: ${state.duplicatesCount}")
                        if (state.updatedCount > 0) add("Updated: ${state.updatedCount}")
                    }.joinToString("  •  ")

                    Text(
                        text = progressDetails,
                        fontSize = 12.sp,
                        color = colors.keypadButtonContent.copy(alpha = 0.7f)
                    )
                }
            },
            confirmButton = {},
            dismissButton = {
                TextButton(onClick = onCancel) {
                    Text("Cancel", color = colors.textInvalid)
                }
            }
        )
    } else {
        AlertDialog(
            onDismissRequest = onDone,
            title = {
                Text(
                    text = if (state.isCancelled) "Import Cancelled" else "Import Complete",
                    fontWeight = FontWeight.Bold
                )
            },
            text = {
                Column(modifier = Modifier.fillMaxWidth()) {
                    val summary = buildString {
                        if (state.isCancelled) {
                            appendLine("Import was cancelled.")
                        } else {
                            appendLine("Puzzles processed for \"${state.targetFolderName}\":")
                        }
                        appendLine()
                        appendLine("• ${state.importedCount} new puzzle${if (state.importedCount == 1) "" else "s"} imported.")
                        if (state.duplicatesCount > 0) {
                            appendLine("• ${state.duplicatesCount} duplicate${if (state.duplicatesCount == 1) "" else "s"} skipped.")
                        }
                        if (state.updatedCount > 0) {
                            appendLine("• ${state.updatedCount} puzzle${if (state.updatedCount == 1) "" else "s"} updated.")
                        }
                        appendLine()
                        append("Import strategy: ${state.strategy.title}")
                    }
                    Text(
                        text = summary,
                        fontSize = 14.sp,
                        color = colors.keypadButtonContent
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = onDone,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = colors.activeModeBackground,
                        contentColor = getContrastingContentColor(colors.activeModeBackground)
                    )
                ) {
                    Text("OK")
                }
            }
        )
    }
}
