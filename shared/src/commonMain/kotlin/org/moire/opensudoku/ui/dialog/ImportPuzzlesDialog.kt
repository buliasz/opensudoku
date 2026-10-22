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
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import opensudoku.shared.generated.resources.Res
import opensudoku.shared.generated.resources.folder_already_exists
import opensudoku.shared.generated.resources.folder_name
import opensudoku.shared.generated.resources.target_folder_defined_in_file
import org.jetbrains.compose.resources.stringResource
import org.moire.opensudoku.game.FolderInfo
import org.moire.opensudoku.game.io.ParsedPuzzle
import org.moire.opensudoku.game.io.SudokuImportExport
import org.moire.opensudoku.gui.settings.ImportStrategy
import org.moire.opensudoku.platform.rememberDocumentPicker
import org.moire.opensudoku.ui.theme.LocalSudokuColors
import org.moire.opensudoku.ui.theme.getContrastingContentColor

enum class ImportSourceTab { FROM_CLIPBOARD, FROM_FILE }

private const val CREATE_NEW_FOLDER_ID = -1L
private const val FOLDER_DEFINED_IN_FILE_ID = -2L

@Composable
fun ImportPuzzlesDialog(
    folders: List<FolderInfo>,
    initialFolderId: Long? = null,
    currentStrategy: ImportStrategy = ImportStrategy.NO_DUPLICATES,
    onDismiss: () -> Unit,
    onImport: (targetFolderId: Long?, newFolderName: String?, folderDisplayName: String, puzzles: List<ParsedPuzzle>, strategy: ImportStrategy) -> Unit
) {
    val colors = LocalSudokuColors.current
    val clipboardManager = LocalClipboardManager.current
    val documentPicker = rememberDocumentPicker()

    var activeTab by remember { mutableStateOf(ImportSourceTab.FROM_CLIPBOARD) }
    var selectedStrategy by remember(currentStrategy) { mutableStateOf(currentStrategy) }

    var selectedFolderId by remember(folders, initialFolderId) {
        val defaultId = initialFolderId ?: folders.firstOrNull()?.id ?: CREATE_NEW_FOLDER_ID
        mutableStateOf(defaultId)
    }

    var newFolderName by remember { mutableStateOf("") }
    var showFolderDropdown by remember { mutableStateOf(false) }

    var inputText by remember { mutableStateOf("") }
    var selectedFileName by remember { mutableStateOf<String?>(null) }
    var selectedFileContent by remember { mutableStateOf<String?>(null) }

    val activeContent = if (activeTab == ImportSourceTab.FROM_FILE) {
        selectedFileContent.orEmpty()
    } else {
        inputText
    }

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

    val hasFolderNames = activeTab == ImportSourceTab.FROM_FILE && SudokuImportExport.hasExplicitFolderNames(parsedPuzzles)

    LaunchedEffect(hasFolderNames) {
        if (hasFolderNames) {
            selectedFolderId = FOLDER_DEFINED_IN_FILE_ID
        } else if (selectedFolderId == FOLDER_DEFINED_IN_FILE_ID) {
            selectedFolderId = initialFolderId ?: folders.firstOrNull()?.id ?: CREATE_NEW_FOLDER_ID
        }
    }

    val isFolderDefinedInFile = selectedFolderId == FOLDER_DEFINED_IN_FILE_ID
    val isCreatingNewFolder = selectedFolderId == CREATE_NEW_FOLDER_ID
    val selectedFolder = folders.firstOrNull { it.id == selectedFolderId }
    val effectiveDisplayName = when {
        isFolderDefinedInFile -> stringResource(Res.string.target_folder_defined_in_file)
        isCreatingNewFolder -> if (newFolderName.isNotBlank()) newFolderName.trim() else "New Folder"
        else -> selectedFolder?.name ?: "Folder #$selectedFolderId"
    }

    val trimmedNewName = newFolderName.trim()
    val isDuplicateName = isCreatingNewFolder && folders.any { it.name.equals(trimmedNewName, ignoreCase = true) }
    val isNewNameBlank = isCreatingNewFolder && trimmedNewName.isEmpty()

    val isTargetFolderValid = when {
        isFolderDefinedInFile -> true
        isCreatingNewFolder -> !isNewNameBlank && !isDuplicateName
        else -> folders.any { it.id == selectedFolderId }
    }

    val canConfirm = parsedPuzzles.isNotEmpty() && !isParsing && isTargetFolderValid

    fun pickFile() {
        documentPicker.pickDocument { fileName, content ->
            if (content.isNotBlank()) {
                selectedFileName = fileName
                selectedFileContent = content

                val suggestedName = SudokuImportExport.suggestFolderNameFromFileName(fileName)
                val matching = folders.firstOrNull { it.name.equals(suggestedName, ignoreCase = true) }
                val existingNames = folders.map { it.name }
                if (matching != null) {
                    selectedFolderId = matching.id
                    newFolderName = SudokuImportExport.suggestUniqueFolderName(suggestedName, existingNames)
                } else {
                    selectedFolderId = CREATE_NEW_FOLDER_ID
                    newFolderName = suggestedName
                }
            }
        }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text("Import Puzzles", fontWeight = FontWeight.Bold)
        },
        text = {
            Column(modifier = Modifier.fillMaxWidth()) {
                // Top Tab Selector (From Clipboard / From File)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(8.dp))
                        .background(colors.keypadButtonBackground)
                        .padding(3.dp),
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    val isClipboard = activeTab == ImportSourceTab.FROM_CLIPBOARD
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(6.dp))
                            .background(if (isClipboard) colors.activeModeBackground else colors.keypadButtonBackground)
                            .clickable {
                                activeTab = ImportSourceTab.FROM_CLIPBOARD
                            }
                            .padding(vertical = 8.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = "From Clipboard",
                            fontSize = 13.sp,
                            fontWeight = if (isClipboard) FontWeight.Bold else FontWeight.Normal,
                            color = if (isClipboard) getContrastingContentColor(colors.activeModeBackground) else colors.keypadButtonContent
                        )
                    }

                    val isFile = activeTab == ImportSourceTab.FROM_FILE
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(6.dp))
                            .background(if (isFile) colors.activeModeBackground else colors.keypadButtonBackground)
                            .clickable {
                                activeTab = ImportSourceTab.FROM_FILE
                                if (selectedFileContent == null) {
                                    pickFile()
                                }
                            }
                            .padding(vertical = 8.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = "From File",
                            fontSize = 13.sp,
                            fontWeight = if (isFile) FontWeight.Bold else FontWeight.Normal,
                            color = if (isFile) getContrastingContentColor(colors.activeModeBackground) else colors.keypadButtonContent
                        )
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))

                if (activeTab == ImportSourceTab.FROM_CLIPBOARD) {
                    // Clipboard Tab Content
                    OutlinedTextField(
                        value = inputText,
                        onValueChange = { inputText = it },
                        placeholder = { Text("Paste puzzle data here...", fontSize = 13.sp) },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(110.dp),
                        maxLines = 5
                    )

                    Spacer(modifier = Modifier.height(8.dp))

                    OutlinedButton(
                        onClick = {
                            val clipText = clipboardManager.getText()?.text.orEmpty().trim()
                            if (clipText.isNotBlank()) {
                                inputText = clipText
                            }
                        },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text("📋 Paste", fontSize = 13.sp)
                    }

                    Spacer(modifier = Modifier.height(12.dp))

                    // Target Folder Selection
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
                                text = when {
                                    isFolderDefinedInFile -> "<${stringResource(Res.string.target_folder_defined_in_file)}>"
                                    isCreatingNewFolder -> "<Create New Folder>"
                                    else -> selectedFolder?.name ?: "Folder #$selectedFolderId"
                                },
                                fontSize = 14.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = if (isFolderDefinedInFile || isCreatingNewFolder) colors.activeModeBackground else colors.keypadButtonContent
                            )
                            Text("▾", fontSize = 14.sp, color = colors.keypadButtonContent)
                        }

                        DropdownMenu(
                            expanded = showFolderDropdown,
                            onDismissRequest = { showFolderDropdown = false },
                            modifier = Modifier.fillMaxWidth(0.75f).heightIn(max = 280.dp)
                        ) {
                            if (hasFolderNames) {
                                DropdownMenuItem(
                                    text = {
                                        Text(
                                            text = "<${stringResource(Res.string.target_folder_defined_in_file)}>",
                                            fontWeight = FontWeight.Bold,
                                            color = colors.activeModeBackground
                                        )
                                    },
                                    onClick = {
                                        selectedFolderId = FOLDER_DEFINED_IN_FILE_ID
                                        showFolderDropdown = false
                                    }
                                )
                            }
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
                } else {
                    // File Tab Content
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
                                TextButton(onClick = { pickFile() }) {
                                    Text("Change File", color = colors.activeModeBackground, fontSize = 12.sp)
                                }
                            }
                        }

                        Spacer(modifier = Modifier.height(10.dp))

                        // Target Folder Selection for File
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
                                    text = when {
                                        isFolderDefinedInFile -> "<${stringResource(Res.string.target_folder_defined_in_file)}>"
                                        isCreatingNewFolder -> "<Create New Folder>"
                                        else -> selectedFolder?.name ?: "Folder #$selectedFolderId"
                                    },
                                    fontSize = 14.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = if (isFolderDefinedInFile || isCreatingNewFolder) colors.activeModeBackground else colors.keypadButtonContent
                                )
                                Text("▾", fontSize = 14.sp, color = colors.keypadButtonContent)
                            }

                            DropdownMenu(
                                expanded = showFolderDropdown,
                                onDismissRequest = { showFolderDropdown = false },
                                modifier = Modifier.fillMaxWidth(0.75f).heightIn(max = 280.dp)
                            ) {
                                if (hasFolderNames) {
                                    DropdownMenuItem(
                                        text = {
                                            Text(
                                                text = "<${stringResource(Res.string.target_folder_defined_in_file)}>",
                                                fontWeight = FontWeight.Bold,
                                                color = colors.activeModeBackground
                                            )
                                        },
                                        onClick = {
                                            selectedFolderId = FOLDER_DEFINED_IN_FILE_ID
                                            showFolderDropdown = false
                                        }
                                    )
                                }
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
                    } else {
                        OutlinedButton(
                            onClick = { pickFile() },
                            modifier = Modifier.fillMaxWidth().padding(vertical = 12.dp)
                        ) {
                            Text("📁 Select File", fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
                        }
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))

                // Import Strategy Selector (ALWAYS present for both Clipboard and File tabs)
                ImportStrategySelector(
                    selectedStrategy = selectedStrategy,
                    onStrategySelected = { selectedStrategy = it },
                    modifier = Modifier.fillMaxWidth()
                )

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
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = "Found: ${parsedPuzzles.size} puzzle${if (parsedPuzzles.size == 1) "" else "s"}",
                        fontWeight = FontWeight.Bold,
                        fontSize = 13.sp,
                        color = colors.activeModeBackground
                    )
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    if (canConfirm) {
                        if (isFolderDefinedInFile) {
                            onImport(null, null, "Defined in file", parsedPuzzles, selectedStrategy)
                        } else if (isCreatingNewFolder) {
                            onImport(null, trimmedNewName, trimmedNewName, parsedPuzzles, selectedStrategy)
                        } else {
                            onImport(selectedFolderId, null, effectiveDisplayName, parsedPuzzles, selectedStrategy)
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

@Composable
fun ImportStrategySelector(
    selectedStrategy: ImportStrategy,
    onStrategySelected: (ImportStrategy) -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = LocalSudokuColors.current
    var showDropdown by remember { mutableStateOf(false) }

    Box(modifier = modifier) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(6.dp))
                .background(colors.keypadButtonBackground)
                .clickable { showDropdown = true }
                .padding(horizontal = 12.dp, vertical = 8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Import Strategy: ${selectedStrategy.title}",
                    fontSize = 13.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = colors.keypadButtonContent
                )
                Text("▾", fontSize = 13.sp, color = colors.keypadButtonContent)
            }
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = selectedStrategy.summary,
                fontSize = 11.sp,
                color = colors.keypadButtonContent.copy(alpha = 0.7f)
            )
        }

        DropdownMenu(
            expanded = showDropdown,
            onDismissRequest = { showDropdown = false },
            modifier = Modifier.fillMaxWidth(0.85f)
        ) {
            for ((index, strategy) in ImportStrategy.entries.withIndex()) {
                if (index > 0) {
                    HorizontalDivider(
                        modifier = Modifier.padding(horizontal = 8.dp),
                        color = colors.keypadButtonContent.copy(alpha = 0.12f)
                    )
                }
                DropdownMenuItem(
                    text = {
                        Column(modifier = Modifier.padding(vertical = 2.dp)) {
                            Text(
                                text = strategy.title,
                                fontWeight = FontWeight.Bold,
                                fontSize = 13.sp,
                                color = if (strategy == selectedStrategy) colors.activeModeBackground else colors.keypadButtonContent
                            )
                            Spacer(modifier = Modifier.height(2.dp))
                            Text(
                                text = strategy.summary,
                                fontSize = 11.sp,
                                color = colors.keypadButtonContent.copy(alpha = 0.7f)
                            )
                        }
                    },
                    onClick = {
                        onStrategySelected(strategy)
                        showDropdown = false
                    }
                )
            }
        }
    }
}
