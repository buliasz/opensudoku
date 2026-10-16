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
import androidx.compose.material3.OutlinedTextField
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import opensudoku.shared.generated.resources.Res
import opensudoku.shared.generated.resources.cancel
import opensudoku.shared.generated.resources.choose_existing_folder
import opensudoku.shared.generated.resources.create_new_folder
import opensudoku.shared.generated.resources.folder_already_exists
import opensudoku.shared.generated.resources.folder_name
import opensudoku.shared.generated.resources.import_puzzles_count
import opensudoku.shared.generated.resources.import_puzzles_from_file
import opensudoku.shared.generated.resources.import_strategy_used
import opensudoku.shared.generated.resources.select_target_folder
import org.jetbrains.compose.resources.stringResource
import org.moire.opensudoku.game.FolderInfo
import org.moire.opensudoku.game.io.SudokuImportExport
import org.moire.opensudoku.gui.settings.ImportStrategy
import org.moire.opensudoku.ui.theme.LocalSudokuColors
import org.moire.opensudoku.ui.theme.getContrastingContentColor

@Composable
fun SelectTargetFolderDialog(
    folders: List<FolderInfo>,
    fileName: String?,
    puzzleCount: Int,
    currentStrategy: ImportStrategy = ImportStrategy.NO_DUPLICATES,
    onDismiss: () -> Unit,
    onConfirm: (targetFolderId: Long?, newFolderName: String?, folderDisplayName: String) -> Unit
) {
    val colors = LocalSudokuColors.current

    val defaultSuggestedName = remember(fileName) {
        SudokuImportExport.suggestFolderNameFromFileName(fileName)
    }

    val matchingFolder = remember(folders, defaultSuggestedName) {
        folders.firstOrNull { it.name.equals(defaultSuggestedName, ignoreCase = true) }
    }

    val existingFolderNames = remember(folders) { folders.map { it.name } }

    val suggestedUniqueNewName = remember(folders, defaultSuggestedName) {
        SudokuImportExport.suggestUniqueFolderName(defaultSuggestedName, existingFolderNames)
    }

    var isCreatingNewFolder by remember(matchingFolder) {
        mutableStateOf(matchingFolder == null)
    }

    var selectedFolderId by remember(folders, matchingFolder) {
        mutableStateOf(matchingFolder?.id ?: folders.firstOrNull()?.id ?: 1L)
    }

    var newFolderName by remember(suggestedUniqueNewName) {
        mutableStateOf(suggestedUniqueNewName)
    }

    var showFolderDropdown by remember { mutableStateOf(false) }

    val trimmedNewName = newFolderName.trim()
    val isDuplicateName = isCreatingNewFolder && folders.any { it.name.equals(trimmedNewName, ignoreCase = true) }
    val isNewNameBlank = isCreatingNewFolder && trimmedNewName.isEmpty()

    val canConfirm = if (isCreatingNewFolder) {
        !isNewNameBlank && !isDuplicateName
    } else {
        folders.any { it.id == selectedFolderId }
    }

    val selectedFolder = folders.firstOrNull { it.id == selectedFolderId }
    val selectedFolderName = selectedFolder?.name ?: "Folder #$selectedFolderId"

    val titleText = stringResource(Res.string.select_target_folder)
    val cancelText = stringResource(Res.string.cancel)
    val folderNameLabel = stringResource(Res.string.folder_name)
    val folderAlreadyExistsText = stringResource(Res.string.folder_already_exists)
    val createFolderText = stringResource(Res.string.create_new_folder)
    val chooseExistingText = stringResource(Res.string.choose_existing_folder)

    val subtitleText = if (!fileName.isNullOrBlank()) {
        stringResource(Res.string.import_puzzles_from_file)
            .replace("%1\$d", puzzleCount.toString())
            .replace("%d", puzzleCount.toString())
            .replace("%2\$s", fileName)
            .replace("%s", fileName)
    } else {
        stringResource(Res.string.import_puzzles_count)
            .replace("%1\$d", puzzleCount.toString())
            .replace("%d", puzzleCount.toString())
    }

    val strategyText = stringResource(Res.string.import_strategy_used)
        .replace("%1\$s", currentStrategy.title)
        .replace("%s", currentStrategy.title)

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(titleText, fontWeight = FontWeight.Bold)
        },
        text = {
            Column(modifier = Modifier.fillMaxWidth()) {
                Text(
                    text = subtitleText,
                    fontSize = 13.sp,
                    color = colors.keypadButtonContent.copy(alpha = 0.8f)
                )

                Spacer(modifier = Modifier.height(14.dp))

                // Option 1: Create New Folder
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(6.dp))
                        .clickable { isCreatingNewFolder = true }
                        .padding(vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    RadioButton(
                        selected = isCreatingNewFolder,
                        onClick = { isCreatingNewFolder = true },
                        colors = RadioButtonDefaults.colors(selectedColor = colors.activeModeBackground)
                    )
                    Text(
                        text = createFolderText,
                        fontSize = 14.sp,
                        fontWeight = if (isCreatingNewFolder) FontWeight.Bold else FontWeight.Normal,
                        color = colors.keypadButtonContent
                    )
                }

                if (isCreatingNewFolder) {
                    Column(modifier = Modifier.fillMaxWidth().padding(start = 32.dp, bottom = 8.dp)) {
                        OutlinedTextField(
                            value = newFolderName,
                            onValueChange = { newFolderName = it },
                            label = { Text(folderNameLabel) },
                            singleLine = true,
                            isError = isDuplicateName,
                            modifier = Modifier.fillMaxWidth()
                        )
                        if (isDuplicateName) {
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = folderAlreadyExistsText,
                                fontSize = 11.sp,
                                color = colors.textInvalid
                            )
                        }
                    }
                }

                // Option 2: Choose Existing Folder
                if (folders.isNotEmpty()) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(6.dp))
                            .clickable { isCreatingNewFolder = false }
                            .padding(vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        RadioButton(
                            selected = !isCreatingNewFolder,
                            onClick = { isCreatingNewFolder = false },
                            colors = RadioButtonDefaults.colors(selectedColor = colors.activeModeBackground)
                        )
                        Text(
                            text = chooseExistingText,
                            fontSize = 14.sp,
                            fontWeight = if (!isCreatingNewFolder) FontWeight.Bold else FontWeight.Normal,
                            color = colors.keypadButtonContent
                        )
                    }

                    if (!isCreatingNewFolder) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(start = 32.dp, bottom = 8.dp)
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(6.dp))
                                    .background(colors.keypadButtonBackground)
                                    .clickable { showFolderDropdown = true }
                                    .padding(horizontal = 12.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(
                                    text = selectedFolderName,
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

                Spacer(modifier = Modifier.height(10.dp))

                Text(
                    text = strategyText,
                    fontSize = 11.sp,
                    color = colors.keypadButtonContent.copy(alpha = 0.6f)
                )
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    if (canConfirm) {
                        if (isCreatingNewFolder) {
                            onConfirm(null, trimmedNewName, trimmedNewName)
                        } else {
                            onConfirm(selectedFolderId, null, selectedFolderName)
                        }
                    }
                },
                enabled = canConfirm,
                colors = ButtonDefaults.buttonColors(
                    containerColor = colors.activeModeBackground,
                    contentColor = getContrastingContentColor(colors.activeModeBackground)
                )
            ) {
                Text("Import ($puzzleCount)")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(cancelText)
            }
        }
    )
}
