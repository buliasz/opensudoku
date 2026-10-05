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

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import org.moire.opensudoku.game.FolderInfo
import org.moire.opensudoku.game.io.ParsedPuzzle
import org.moire.opensudoku.game.io.SudokuImportExport
import org.moire.opensudoku.platform.rememberDocumentPicker
import org.moire.opensudoku.ui.theme.LocalSudokuColors

@Composable
fun ImportPuzzlesDialog(
    folders: List<FolderInfo>,
    initialFolderId: Long? = null,
    onDismiss: () -> Unit,
    onImport: (targetFolderId: Long, puzzles: List<ParsedPuzzle>) -> Unit
) {
    val colors = LocalSudokuColors.current
    val clipboardManager = LocalClipboardManager.current
    val documentPicker = rememberDocumentPicker()

    var selectedFolderId by remember(folders, initialFolderId) {
        val defaultId = initialFolderId ?: folders.firstOrNull()?.id ?: 1L
        mutableStateOf(defaultId)
    }

    var showFolderDropdown by remember { mutableStateOf(false) }
    var inputText by remember { mutableStateOf("") }

    val parsedPuzzles = remember(inputText) {
        SudokuImportExport.parse(inputText)
    }

    val selectedFolder = folders.firstOrNull { it.id == selectedFolderId }
    val folderDisplayName = selectedFolder?.name ?: "Folder #$selectedFolderId"

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text("Import Puzzles", fontWeight = FontWeight.Bold)
        },
        text = {
            Column(modifier = Modifier.fillMaxWidth()) {
                Text(
                    text = "Paste .opensudoku XML, SDM, or 81-character puzzle strings below:",
                    fontSize = 13.sp,
                    color = colors.keypadButtonContent.copy(alpha = 0.8f)
                )

                Spacer(modifier = Modifier.height(8.dp))

                // Target Folder Dropdown
                if (folders.isNotEmpty()) {
                    Box(modifier = Modifier.fillMaxWidth()) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(6.dp))
                                .background(colors.keypadButtonBackground)
                                .clickable { showFolderDropdown = true }
                                .padding(horizontal = 12.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column {
                                Text(
                                    text = "Target Pack",
                                    fontSize = 10.sp,
                                    color = colors.keypadButtonContent.copy(alpha = 0.6f)
                                )
                                Text(
                                    text = folderDisplayName,
                                    fontSize = 14.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = colors.keypadButtonContent
                                )
                            }
                            Text("▾", fontSize = 14.sp, color = colors.keypadButtonContent)
                        }

                        DropdownMenu(
                            expanded = showFolderDropdown,
                            onDismissRequest = { showFolderDropdown = false },
                            modifier = Modifier.fillMaxWidth(0.85f)
                        ) {
                            for (folder in folders) {
                                DropdownMenuItem(
                                    text = {
                                        Text(
                                            text = folder.name,
                                            fontWeight = if (folder.id == selectedFolderId) FontWeight.Bold else FontWeight.Normal
                                        )
                                    },
                                    onClick = {
                                        selectedFolderId = folder.id
                                        showFolderDropdown = false
                                    }
                                )
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(8.dp))
                }

                // Text Input Area
                OutlinedTextField(
                    value = inputText,
                    onValueChange = { inputText = it },
                    placeholder = { Text("Paste puzzle data here...", fontSize = 13.sp) },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(130.dp),
                    maxLines = 6
                )

                Spacer(modifier = Modifier.height(6.dp))

                // Paste Clipboard & Browse File Buttons
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    OutlinedButton(
                        onClick = {
                            val clipText = clipboardManager.getText()?.text
                            if (!clipText.isNullOrBlank()) {
                                inputText = clipText
                            }
                        },
                        modifier = Modifier.weight(1f)
                    ) {
                        Text("📋 Paste", fontSize = 12.sp)
                    }

                    OutlinedButton(
                        onClick = {
                            documentPicker.pickDocument { content ->
                                if (content.isNotBlank()) {
                                    inputText = content
                                }
                            }
                        },
                        modifier = Modifier.weight(1f)
                    ) {
                        Text("📁 Browse File", fontSize = 12.sp)
                    }
                }

                if (parsedPuzzles.isNotEmpty()) {
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = "Found: ${parsedPuzzles.size} puzzle${if (parsedPuzzles.size == 1) "" else "s"}",
                        fontWeight = FontWeight.Bold,
                        fontSize = 13.sp,
                        color = colors.cellSelectedBorder
                    )
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    if (parsedPuzzles.isNotEmpty()) {
                        onImport(selectedFolderId, parsedPuzzles)
                    }
                },
                enabled = parsedPuzzles.isNotEmpty(),
                colors = ButtonDefaults.buttonColors(containerColor = colors.cellSelectedBorder)
            ) {
                Text("Import (${parsedPuzzles.size})")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel")
            }
        }
    )
}
