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
import androidx.compose.material3.HorizontalDivider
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import opensudoku.shared.generated.resources.Res
import opensudoku.shared.generated.resources.cancel
import opensudoku.shared.generated.resources.folder_already_exists
import opensudoku.shared.generated.resources.folder_name
import opensudoku.shared.generated.resources.import_puzzles_count
import opensudoku.shared.generated.resources.import_puzzles_from_file
import opensudoku.shared.generated.resources.select_target_folder
import opensudoku.shared.generated.resources.target_folder_defined_in_file
import opensudoku.shared.generated.resources.target_folder_defined_in_file_desc
import org.jetbrains.compose.resources.stringResource
import org.moire.opensudoku.game.FolderInfo
import org.moire.opensudoku.game.io.ParsedPuzzle
import org.moire.opensudoku.game.io.SudokuImportExport
import org.moire.opensudoku.gui.settings.ImportStrategy
import org.moire.opensudoku.ui.theme.LocalSudokuColors
import org.moire.opensudoku.ui.theme.getContrastingContentColor

private const val CREATE_NEW_FOLDER_ID = -1L

@Composable
fun SelectTargetFolderDialog(
    folders: List<FolderInfo>,
    fileName: String?,
    puzzleCount: Int,
    puzzles: List<ParsedPuzzle> = emptyList(),
    currentStrategy: ImportStrategy = ImportStrategy.NO_DUPLICATES,
    onDismiss: () -> Unit,
    onConfirm: (targetFolderId: Long?, newFolderName: String?, folderDisplayName: String, strategy: ImportStrategy) -> Unit
) {
    val colors = LocalSudokuColors.current

    val hasFolderNames = remember(puzzles) { SudokuImportExport.hasExplicitFolderNames(puzzles) }
    var selectedStrategy by remember(currentStrategy) { mutableStateOf(currentStrategy) }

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

    var selectedFolderId by remember(folders, matchingFolder) {
        val initialId = matchingFolder?.id ?: folders.firstOrNull()?.id ?: CREATE_NEW_FOLDER_ID
        mutableStateOf(initialId)
    }

    var newFolderName by remember(suggestedUniqueNewName) {
        mutableStateOf(suggestedUniqueNewName)
    }

    var showFolderDropdown by remember { mutableStateOf(false) }

    val isCreatingNewFolder = selectedFolderId == CREATE_NEW_FOLDER_ID
    val trimmedNewName = newFolderName.trim()
    val isDuplicateName = isCreatingNewFolder && folders.any { it.name.equals(trimmedNewName, ignoreCase = true) }
    val isNewNameBlank = isCreatingNewFolder && trimmedNewName.isEmpty()

    val canConfirm = hasFolderNames || if (isCreatingNewFolder) {
        !isNewNameBlank && !isDuplicateName
    } else {
        folders.any { it.id == selectedFolderId }
    }

    val selectedFolder = folders.firstOrNull { it.id == selectedFolderId }
    val selectedFolderName = if (isCreatingNewFolder) {
        if (trimmedNewName.isNotEmpty()) trimmedNewName else "New Folder"
    } else {
        selectedFolder?.name ?: "Folder #$selectedFolderId"
    }

    val titleText = stringResource(Res.string.select_target_folder)
    val cancelText = stringResource(Res.string.cancel)
    val folderNameLabel = stringResource(Res.string.folder_name)
    val folderAlreadyExistsText = stringResource(Res.string.folder_already_exists)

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
                } else {
                    Text(
                        text = "Target Folder",
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = colors.keypadButtonContent
                    )
                    Spacer(modifier = Modifier.height(4.dp))

                    Box(modifier = Modifier.fillMaxWidth()) {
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
                                text = if (isCreatingNewFolder) "<Create New Folder>" else selectedFolderName,
                                fontSize = 14.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = if (isCreatingNewFolder) colors.activeModeBackground else colors.keypadButtonContent
                            )
                            Text("▾", fontSize = 14.sp, color = colors.keypadButtonContent)
                        }

                        DropdownMenu(
                            expanded = showFolderDropdown,
                            onDismissRequest = { showFolderDropdown = false },
                            modifier = Modifier.fillMaxWidth(0.75f).heightIn(max = 240.dp)
                        ) {
                            DropdownMenuItem(
                                text = {
                                    Text(
                                        text = "<Create New Folder>",
                                        fontWeight = FontWeight.Bold,
                                        color = colors.activeModeBackground
                                    )
                                },
                                onClick = {
                                    selectedFolderId = CREATE_NEW_FOLDER_ID
                                    showFolderDropdown = false
                                }
                            )
                            if (folders.isNotEmpty()) {
                                HorizontalDivider(
                                    modifier = Modifier.padding(horizontal = 8.dp),
                                    color = colors.keypadButtonContent.copy(alpha = 0.12f)
                                )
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

                    if (isCreatingNewFolder) {
                        Spacer(modifier = Modifier.height(6.dp))
                        OutlinedTextField(
                            value = newFolderName,
                            onValueChange = { newFolderName = it },
                            label = { Text(folderNameLabel) },
                            singleLine = true,
                            isError = isDuplicateName,
                            modifier = Modifier.fillMaxWidth()
                        )
                        if (isDuplicateName) {
                            Spacer(modifier = Modifier.height(2.dp))
                            Text(
                                text = folderAlreadyExistsText,
                                fontSize = 11.sp,
                                color = colors.textInvalid
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))

                ImportStrategySelector(
                    selectedStrategy = selectedStrategy,
                    onStrategySelected = { selectedStrategy = it },
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    if (canConfirm) {
                        if (hasFolderNames) {
                            onConfirm(null, null, "Defined in file", selectedStrategy)
                        } else if (isCreatingNewFolder) {
                            onConfirm(null, trimmedNewName, trimmedNewName, selectedStrategy)
                        } else {
                            onConfirm(selectedFolderId, null, selectedFolderName, selectedStrategy)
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
