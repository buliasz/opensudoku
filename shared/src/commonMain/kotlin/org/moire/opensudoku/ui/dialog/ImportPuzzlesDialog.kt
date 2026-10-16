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
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.RadioButtonDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import opensudoku.shared.generated.resources.Res
import opensudoku.shared.generated.resources.choose_existing_folder
import opensudoku.shared.generated.resources.create_new_folder
import opensudoku.shared.generated.resources.folder_already_exists
import opensudoku.shared.generated.resources.folder_name
import opensudoku.shared.generated.resources.target_folder_defined_in_file
import opensudoku.shared.generated.resources.target_folder_defined_in_file_desc
import org.jetbrains.compose.resources.stringResource
import androidx.compose.runtime.LaunchedEffect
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
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.moire.opensudoku.game.FolderInfo
import org.moire.opensudoku.game.io.ParsedPuzzle
import org.moire.opensudoku.game.io.SudokuImportExport
import org.moire.opensudoku.gui.settings.ImportStrategy
import org.moire.opensudoku.platform.rememberDocumentPicker
import org.moire.opensudoku.ui.theme.LocalSudokuColors
import org.moire.opensudoku.ui.theme.getContrastingContentColor

@Composable
fun ImportPuzzlesDialog(
    folders: List<FolderInfo>,
    initialFolderId: Long? = null,
    currentStrategy: ImportStrategy = ImportStrategy.NO_DUPLICATES,
    onDismiss: () -> Unit,
    onImport: (targetFolderId: Long?, newFolderName: String?, folderDisplayName: String, puzzles: List<ParsedPuzzle>) -> Unit
) {
    val colors = LocalSudokuColors.current
    val clipboardManager = LocalClipboardManager.current
    val documentPicker = rememberDocumentPicker()

    var selectedFolderId by remember(folders, initialFolderId) {
        val defaultId = initialFolderId ?: folders.firstOrNull()?.id ?: 1L
        mutableStateOf(defaultId)
    }

    var isCreatingNewFolder by remember { mutableStateOf(false) }
    var newFolderName by remember { mutableStateOf("") }
    var showFolderDropdown by remember { mutableStateOf(false) }

    var inputText by remember { mutableStateOf("") }
    var selectedFileName by remember { mutableStateOf<String?>(null) }
    var selectedFileContent by remember { mutableStateOf<String?>(null) }

    val activeContent = selectedFileContent ?: inputText

    var isParsing by remember { mutableStateOf(false) }
    var parsedPuzzles by remember { mutableStateOf<List<ParsedPuzzle>>(emptyList()) }

    LaunchedEffect(activeContent) {
        val content = activeContent.trim()
        if (content.isEmpty()) {
            parsedPuzzles = emptyList()
            isParsing = false
            return@LaunchedEffect
        }
        isParsing = true
        val result = withContext(Dispatchers.Default) {
            SudokuImportExport.parse(content)
        }
        parsedPuzzles = result
        isParsing = false
    }

    val hasFolderNames = SudokuImportExport.hasExplicitFolderNames(parsedPuzzles)
    val selectedFolder = folders.firstOrNull { it.id == selectedFolderId }
    val effectiveDisplayName = if (isCreatingNewFolder) {
        if (newFolderName.isNotBlank()) "New: $newFolderName" else "New Folder"
    } else {
        selectedFolder?.name ?: "Folder #$selectedFolderId"
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text("Import Puzzles", fontWeight = FontWeight.Bold)
        },
        text = {
            Column(modifier = Modifier.fillMaxWidth()) {
                Text(
                    text = "Select a file or paste .opensudoku XML, SDM, or 81-character puzzle strings:",
                    fontSize = 13.sp,
                    color = colors.keypadButtonContent.copy(alpha = 0.8f)
                )

                Spacer(modifier = Modifier.height(10.dp))

                // Target Folder Selection
                if (hasFolderNames) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(6.dp))
                            .background(colors.keypadButtonBackground)
                            .padding(horizontal = 12.dp, vertical = 8.dp)
                    ) {
                        Column {
                            Text(
                                text = "Target Folder",
                                fontSize = 10.sp,
                                color = colors.keypadButtonContent.copy(alpha = 0.6f)
                            )
                            Text(
                                text = stringResource(Res.string.target_folder_defined_in_file),
                                fontSize = 14.sp,
                                fontWeight = FontWeight.Bold,
                                color = colors.activeModeBackground
                            )
                            Text(
                                text = stringResource(Res.string.target_folder_defined_in_file_desc),
                                fontSize = 11.sp,
                                color = colors.keypadButtonContent.copy(alpha = 0.7f)
                            )
                        }
                    }
                    Spacer(modifier = Modifier.height(8.dp))
                } else {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(6.dp))
                            .clickable { isCreatingNewFolder = true }
                            .padding(vertical = 2.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        RadioButton(
                            selected = isCreatingNewFolder,
                            onClick = { isCreatingNewFolder = true },
                            colors = RadioButtonDefaults.colors(selectedColor = colors.activeModeBackground)
                        )
                        Text(
                            text = stringResource(Res.string.create_new_folder),
                            fontSize = 13.sp,
                            fontWeight = if (isCreatingNewFolder) FontWeight.Bold else FontWeight.Normal,
                            color = colors.keypadButtonContent
                        )
                    }

                    if (isCreatingNewFolder) {
                        val isDuplicateName = folders.any { it.name.equals(newFolderName.trim(), ignoreCase = true) }
                        Column(modifier = Modifier.fillMaxWidth().padding(start = 32.dp, bottom = 6.dp)) {
                            OutlinedTextField(
                                value = newFolderName,
                                onValueChange = { newFolderName = it },
                                label = { Text(stringResource(Res.string.folder_name)) },
                                singleLine = true,
                                isError = isDuplicateName,
                                modifier = Modifier.fillMaxWidth()
                            )
                            if (isDuplicateName) {
                                Spacer(modifier = Modifier.height(2.dp))
                                Text(
                                    text = stringResource(Res.string.folder_already_exists),
                                    fontSize = 11.sp,
                                    color = colors.textInvalid
                                )
                            }
                        }
                    }

                    if (folders.isNotEmpty()) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(6.dp))
                                .clickable { isCreatingNewFolder = false }
                                .padding(vertical = 2.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            RadioButton(
                                selected = !isCreatingNewFolder,
                                onClick = { isCreatingNewFolder = false },
                                colors = RadioButtonDefaults.colors(selectedColor = colors.activeModeBackground)
                            )
                            Text(
                                text = stringResource(Res.string.choose_existing_folder),
                                fontSize = 13.sp,
                                fontWeight = if (!isCreatingNewFolder) FontWeight.Bold else FontWeight.Normal,
                                color = colors.keypadButtonContent
                            )
                        }

                        if (!isCreatingNewFolder) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(start = 32.dp, bottom = 6.dp)
                            ) {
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
                                    Text(
                                        text = effectiveDisplayName,
                                        fontSize = 14.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        color = colors.keypadButtonContent
                                    )
                                    Text("▾", fontSize = 14.sp, color = colors.keypadButtonContent)
                                }

                                DropdownMenu(
                                    expanded = showFolderDropdown,
                                    onDismissRequest = { showFolderDropdown = false },
                                    modifier = Modifier.fillMaxWidth(0.75f).heightIn(max = 240.dp)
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
                        }
                    }
                    Spacer(modifier = Modifier.height(4.dp))
                }

                // File card or text input area
                if (selectedFileContent != null) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(8.dp))
                            .background(colors.keypadButtonBackground)
                            .padding(12.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "📄 ${selectedFileName ?: "Selected file"}",
                                    fontSize = 14.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = colors.keypadButtonContent
                                )
                                val sizeKb = (selectedFileContent?.length ?: 0) / 1024
                                val sizeStr = if (sizeKb > 1024) "${sizeKb / 1024} MB" else "$sizeKb KB"
                                Text(
                                    text = "Size: $sizeStr",
                                    fontSize = 12.sp,
                                    color = colors.keypadButtonContent.copy(alpha = 0.7f)
                                )
                            }
                            TextButton(onClick = {
                                selectedFileContent = null
                                selectedFileName = null
                            }) {
                                Text("Clear", color = colors.textInvalid, fontSize = 12.sp)
                            }
                        }
                    }
                } else {
                    OutlinedTextField(
                        value = inputText,
                        onValueChange = { inputText = it },
                        placeholder = { Text("Paste puzzle data here...", fontSize = 13.sp) },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(120.dp),
                        maxLines = 6
                    )
                }

                Spacer(modifier = Modifier.height(8.dp))

                // Paste & Browse buttons
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    OutlinedButton(
                        onClick = {
                            val clipText = clipboardManager.getText()?.text.orEmpty().trim()
                            if (clipText.isNotBlank()) {
                                selectedFileContent = null
                                selectedFileName = null
                                inputText = clipText
                            }
                        },
                        modifier = Modifier.weight(1f)
                    ) {
                        Text("📋 Paste", fontSize = 12.sp)
                    }

                    OutlinedButton(
                        onClick = {
                            documentPicker.pickDocument { fileName, content ->
                                if (content.isNotBlank()) {
                                    selectedFileName = fileName
                                    selectedFileContent = content
                                    inputText = ""

                                    val suggestedName = SudokuImportExport.suggestFolderNameFromFileName(fileName)
                                    val matching = folders.firstOrNull { it.name.equals(suggestedName, ignoreCase = true) }
                                    val existingNames = folders.map { it.name }
                                    if (matching != null) {
                                        selectedFolderId = matching.id
                                        newFolderName = SudokuImportExport.suggestUniqueFolderName(suggestedName, existingNames)
                                        isCreatingNewFolder = false
                                    } else {
                                        newFolderName = suggestedName
                                        isCreatingNewFolder = true
                                    }
                                }
                            }
                        },
                        modifier = Modifier.weight(1f)
                    ) {
                        Text("📁 Browse File", fontSize = 12.sp)
                    }
                }

                // Status indication
                if (isParsing) {
                    Spacer(modifier = Modifier.height(10.dp))
                    LinearProgressIndicator(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(4.dp),
                        color = colors.activeModeBackground,
                        trackColor = colors.keypadButtonBackground
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = "Analyzing puzzles...",
                        fontSize = 12.sp,
                        color = colors.keypadButtonContent.copy(alpha = 0.7f)
                    )
                } else if (parsedPuzzles.isNotEmpty()) {
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = "Found: ${parsedPuzzles.size} puzzle${if (parsedPuzzles.size == 1) "" else "s"}",
                        fontWeight = FontWeight.Bold,
                        fontSize = 13.sp,
                        color = colors.activeModeBackground
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = "Strategy: ${currentStrategy.title}",
                        fontSize = 12.sp,
                        color = colors.keypadButtonContent.copy(alpha = 0.7f)
                    )
                }
            }
        },
        confirmButton = {
            val trimmedNewName = newFolderName.trim()
            val isDuplicateName = isCreatingNewFolder && folders.any { it.name.equals(trimmedNewName, ignoreCase = true) }
            val isNewNameBlank = isCreatingNewFolder && trimmedNewName.isEmpty()
            val canConfirm = parsedPuzzles.isNotEmpty() && !isParsing && (
                hasFolderNames ||
                (isCreatingNewFolder && !isNewNameBlank && !isDuplicateName) ||
                (!isCreatingNewFolder && folders.any { it.id == selectedFolderId })
            )

            Button(
                onClick = {
                    if (canConfirm) {
                        if (hasFolderNames) {
                            onImport(null, null, "Defined in file", parsedPuzzles)
                        } else if (isCreatingNewFolder) {
                            onImport(null, trimmedNewName, trimmedNewName, parsedPuzzles)
                        } else {
                            onImport(selectedFolderId, null, effectiveDisplayName, parsedPuzzles)
                        }
                    }
                },
                enabled = canConfirm,
                colors = ButtonDefaults.buttonColors(
                    containerColor = colors.activeModeBackground,
                    contentColor = getContrastingContentColor(colors.activeModeBackground)
                )
            ) {
                Text(if (isParsing) "Analyzing..." else "Import (${parsedPuzzles.size})")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel")
            }
        }
    )
}
