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

package org.moire.opensudoku.ui.edit

import androidx.compose.foundation.background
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.launch
import org.moire.opensudoku.game.FolderInfo
import org.moire.opensudoku.game.SudokuBoard
import org.moire.opensudoku.game.SudokuGame
import org.moire.opensudoku.game.SudokuSolver
import org.moire.opensudoku.game.currentTimeMillis
import org.moire.opensudoku.game.suid.SuidGenerator3F
import org.moire.opensudoku.platform.BackHandler
import org.moire.opensudoku.gui.settings.WrongValueHighlightMode
import org.moire.opensudoku.ui.board.SudokuBoardCanvas
import org.moire.opensudoku.ui.common.OpenSudokuTopBar
import org.moire.opensudoku.ui.control.SudokuKeypad
import org.moire.opensudoku.ui.dialog.CopyToClipboardDialog
import org.moire.opensudoku.ui.theme.LocalSudokuColors
import org.moire.opensudoku.ui.theme.getContrastingContentColor

sealed interface SolvabilityStatus {
    data object Solvable : SolvabilityStatus
    data object NoSolution : SolvabilityStatus
    data object MultipleSolutions : SolvabilityStatus
}

@Composable
fun PuzzleEditScreen(
    puzzleId: Long? = null,
    initialFolderId: Long? = null,
    availableFolders: List<FolderInfo> = emptyList(),
    initialGame: SudokuGame? = null,
    onSavePuzzle: (SudokuGame, Long) -> Unit,
    onNavigateBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = LocalSudokuColors.current
    val clipboardManager = LocalClipboardManager.current
    val snackbarHostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()

    val game = remember(puzzleId, initialGame) {
        initialGame ?: SudokuGame.createEmptyGame(isEditMode = true).apply {
            if (initialFolderId != null) folderId = initialFolderId
        }
    }

    var selectedFolderId by remember(availableFolders, initialFolderId) {
        val defaultId = initialFolderId ?: initialGame?.folderId ?: availableFolders.firstOrNull()?.id ?: 1L
        mutableStateOf(defaultId)
    }

    var selectedRow by remember { mutableStateOf(-1) }
    var selectedCol by remember { mutableStateOf(-1) }
    var boardVersion by remember { mutableStateOf(0) }
    var isModified by remember { mutableStateOf(false) }

    // Dialog & menu states
    var showOptionsMenu by remember { mutableStateOf(false) }
    var showFolderMenu by remember { mutableStateOf(false) }
    var showDiscardDialog by remember { mutableStateOf(false) }
    var showClearConfirmDialog by remember { mutableStateOf(false) }
    var showSolvabilityDialog by remember { mutableStateOf<SolvabilityStatus?>(null) }
    var showSaveWarningDialog by remember { mutableStateOf<SolvabilityStatus?>(null) }
    var showCopyDialog by remember { mutableStateOf(false) }
    var showPasteDialog by remember { mutableStateOf(false) }
    var pasteInputText by remember { mutableStateOf("") }

    val isCreatingNew = puzzleId == null || puzzleId <= 0L
    val screenTitle = if (isCreatingNew) "Create Puzzle" else "Edit Puzzle #$puzzleId"

    val selectedFolder = availableFolders.firstOrNull { it.id == selectedFolderId }
    val folderDisplayName = selectedFolder?.name ?: "Folder #$selectedFolderId"

    boardVersion // Read to trigger recomposition on board changes

    val digitsCount = remember(boardVersion) {
        (1..9).associateWith { game.board.valuesUseCount[it] }
    }

    fun handleBack() {
        if (isModified) {
            showDiscardDialog = true
        } else {
            onNavigateBack()
        }
    }

    BackHandler(enabled = true) {
        handleBack()
    }

    fun checkSolvability(): SolvabilityStatus {
        val solutions = SudokuSolver.countSolutions(game.board, 2)
        return when (solutions) {
            1 -> SolvabilityStatus.Solvable
            0 -> SolvabilityStatus.NoSolution
            else -> SolvabilityStatus.MultipleSolutions
        }
    }

    fun executeSave() {
        game.folderId = selectedFolderId
        game.board.cells.forEach { row ->
            row.forEach { cell ->
                cell.isEditable = cell.value == 0
            }
        }
        game.reset()
        game.created = currentTimeMillis()
        game.ratingLevel = 0
        game.ratingValue = 0
        onSavePuzzle(game, selectedFolderId)
        onNavigateBack()
    }

    fun onSaveClicked() {
        if (game.board.isEmpty) {
            scope.launch {
                snackbarHostState.showSnackbar("Cannot save an empty puzzle. Please enter clues.")
            }
            return
        }

        val status = checkSolvability()
        if (status == SolvabilityStatus.Solvable) {
            executeSave()
        } else {
            showSaveWarningDialog = status
        }
    }

    Scaffold(
        modifier = modifier.fillMaxSize(),
        snackbarHost = { SnackbarHost(snackbarHostState) },
        topBar = {
            OpenSudokuTopBar(
                title = screenTitle,
                onNavigateBack = ::handleBack,
                actions = {
                    // Check solvability button
                    TextButton(
                        onClick = {
                            showSolvabilityDialog = checkSolvability()
                        }
                    ) {
                        Text(
                            text = "Check",
                            fontWeight = FontWeight.Bold,
                            color = colors.keypadButtonContent
                        )
                    }

                    // Save button
                    Button(
                        onClick = ::onSaveClicked,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = colors.activeModeBackground,
                            contentColor = getContrastingContentColor(colors.activeModeBackground)
                        ),
                        shape = RoundedCornerShape(8.dp),
                        modifier = Modifier.padding(horizontal = 4.dp)
                    ) {
                        Text("Save", fontWeight = FontWeight.Bold, fontSize = 13.sp)
                    }

                    // Overflow Menu
                    Box {
                        IconButton(onClick = { showOptionsMenu = true }) {
                            Text("⋮", fontSize = 22.sp, fontWeight = FontWeight.Bold, color = colors.keypadButtonContent)
                        }

                        DropdownMenu(
                            expanded = showOptionsMenu,
                            onDismissRequest = { showOptionsMenu = false },
                            modifier = Modifier.heightIn(max = 280.dp)
                        ) {
                            DropdownMenuItem(
                                text = { Text("Copy to Clipboard") },
                                onClick = {
                                    showOptionsMenu = false
                                    showCopyDialog = true
                                }
                            )
                            DropdownMenuItem(
                                text = { Text("Paste Puzzle") },
                                onClick = {
                                    showOptionsMenu = false
                                    pasteInputText = clipboardManager.getText()?.text ?: ""
                                    showPasteDialog = true
                                }
                            )
                            DropdownMenuItem(
                                text = { Text("Clear Board", color = Color(0xFFD32F2F)) },
                                onClick = {
                                    showOptionsMenu = false
                                    showClearConfirmDialog = true
                                }
                            )
                        }
                    }
                }
            )
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .background(colors.background)
                .padding(horizontal = 16.dp, vertical = 8.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            // Target folder selector
            if (availableFolders.isNotEmpty()) {
                Box(modifier = Modifier.fillMaxWidth()) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(8.dp))
                            .background(colors.keypadButtonBackground)
                            .clickable { showFolderMenu = true }
                            .padding(horizontal = 14.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column {
                            Text(
                                text = "Save to Folder",
                                fontSize = 11.sp,
                                color = colors.keypadButtonContent.copy(alpha = 0.6f)
                            )
                            Text(
                                text = folderDisplayName,
                                fontSize = 15.sp,
                                fontWeight = FontWeight.Bold,
                                color = colors.keypadButtonContent
                            )
                        }
                        Text("▾", fontSize = 16.sp, color = colors.keypadButtonContent)
                    }

                    DropdownMenu(
                        expanded = showFolderMenu,
                        onDismissRequest = { showFolderMenu = false },
                        modifier = Modifier.fillMaxWidth(0.9f).heightIn(max = 280.dp)
                    ) {
                        for (folder in availableFolders) {
                            DropdownMenuItem(
                                text = {
                                    Text(
                                        text = folder.name,
                                        fontWeight = if (folder.id == selectedFolderId) FontWeight.Bold else FontWeight.Normal
                                    )
                                },
                                onClick = {
                                    selectedFolderId = folder.id
                                    showFolderMenu = false
                                    isModified = true
                                }
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(6.dp))

            // 9x9 Board Canvas
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f, fill = false),
                contentAlignment = Alignment.Center
            ) {
                SudokuBoardCanvas(
                    board = game.board,
                    boardVersion = boardVersion,
                    selectedRow = selectedRow,
                    selectedCol = selectedCol,
                    highlightWrongValues = WrongValueHighlightMode.DIRECT,
                    modifier = Modifier.fillMaxWidth(),
                    onCellClicked = { r, c ->
                        selectedRow = r
                        selectedCol = c
                    }
                )
            }

            Spacer(modifier = Modifier.height(8.dp))

            // Action row: Undo & Erase
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 8.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                TextButton(
                    onClick = {
                        val undone = game.undo()
                        if (undone != null) {
                            selectedRow = undone.rowIndex
                            selectedCol = undone.columnIndex
                        }
                        boardVersion++
                        isModified = true
                    },
                    enabled = game.hasSomethingToUndo()
                ) {
                    Text("↶ Undo", fontWeight = FontWeight.SemiBold, fontSize = 14.sp)
                }

                Text(
                    text = "Tap a cell then pick a number (1-9)",
                    fontSize = 12.sp,
                    color = colors.keypadButtonContent.copy(alpha = 0.6f)
                )

                TextButton(
                    onClick = {
                        if (selectedRow in 0..8 && selectedCol in 0..8) {
                            val cell = game.board.getCell(selectedRow, selectedCol)
                            game.setCellValue(cell, 0, isManual = true)
                            boardVersion++
                            isModified = true
                        }
                    }
                ) {
                    Text("⌫ Clear", fontWeight = FontWeight.SemiBold, fontSize = 14.sp)
                }
            }

            // Keypad: 1 to 9
            val currentSelectedCell = if (selectedRow in 0..8 && selectedCol in 0..8) game.board.getCell(selectedRow, selectedCol) else null
            SudokuKeypad(
                digitsPlacedCount = digitsCount,
                showDigitCount = true,
                selectedCell = currentSelectedCell,
                boardVersion = boardVersion,
                isEditMode = true,
                onDigitClicked = { digit ->
                    if (selectedRow in 0..8 && selectedCol in 0..8) {
                        val cell = game.board.getCell(selectedRow, selectedCol)
                        val newDigit = if (cell.value == digit) 0 else digit
                        game.setCellValue(cell, newDigit, isManual = true)
                        boardVersion++
                        isModified = true
                    }
                },
                onEraseClicked = {
                    if (selectedRow in 0..8 && selectedCol in 0..8) {
                        val cell = game.board.getCell(selectedRow, selectedCol)
                        game.setCellValue(cell, 0, isManual = true)
                        boardVersion++
                        isModified = true
                    }
                }
            )

            Spacer(modifier = Modifier.height(4.dp))
        }
    }

    // --- DIALOGS ---

    // Solvability Result Dialog
    showSolvabilityDialog?.let { status ->
        val title = when (status) {
            SolvabilityStatus.Solvable -> "✅ Solvable"
            SolvabilityStatus.NoSolution -> "❌ No Solution"
            SolvabilityStatus.MultipleSolutions -> "⚠️ Multiple Solutions"
        }
        val message = when (status) {
            SolvabilityStatus.Solvable -> "This puzzle is valid and has exactly 1 unique solution."
            SolvabilityStatus.NoSolution -> "This puzzle contains conflicting clues and has 0 valid solutions."
            SolvabilityStatus.MultipleSolutions -> "This puzzle is underspecified and has more than 1 solution."
        }

        AlertDialog(
            onDismissRequest = { showSolvabilityDialog = null },
            title = { Text(title, fontWeight = FontWeight.Bold) },
            text = { Text(message, fontSize = 14.sp) },
            confirmButton = {
                TextButton(onClick = { showSolvabilityDialog = null }) {
                    Text("OK", fontWeight = FontWeight.Bold)
                }
            }
        )
    }

    // Save Warning Dialog (if 0 or multiple solutions)
    showSaveWarningDialog?.let { status ->
        val warningText = if (status == SolvabilityStatus.NoSolution) {
            "This puzzle has NO valid solutions. Do you still want to save it anyway?"
        } else {
            "This puzzle has MULTIPLE solutions and is not unique. Do you still want to save it anyway?"
        }

        AlertDialog(
            onDismissRequest = { showSaveWarningDialog = null },
            title = { Text("Save Incomplete Puzzle?", fontWeight = FontWeight.Bold) },
            text = { Text(warningText, fontSize = 14.sp) },
            confirmButton = {
                Button(
                    onClick = {
                        showSaveWarningDialog = null
                        executeSave()
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = colors.activeModeBackground,
                        contentColor = getContrastingContentColor(colors.activeModeBackground)
                    )
                ) {
                    Text("Save Anyway")
                }
            },
            dismissButton = {
                TextButton(onClick = { showSaveWarningDialog = null }) {
                    Text("Cancel")
                }
            }
        )
    }

    // Discard Confirmation Dialog
    if (showDiscardDialog) {
        AlertDialog(
            onDismissRequest = { showDiscardDialog = false },
            title = { Text("Discard Changes?") },
            text = { Text("You have unsaved changes to this puzzle. Are you sure you want to discard them?") },
            confirmButton = {
                Button(
                    onClick = {
                        showDiscardDialog = false
                        onNavigateBack()
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFD32F2F))
                ) {
                    Text("Discard", color = Color.White)
                }
            },
            dismissButton = {
                TextButton(onClick = { showDiscardDialog = false }) {
                    Text("Cancel")
                }
            }
        )
    }

    // Clear Board Confirmation Dialog
    if (showClearConfirmDialog) {
        AlertDialog(
            onDismissRequest = { showClearConfirmDialog = false },
            title = { Text("Clear Board?") },
            text = { Text("Are you sure you want to clear all clues from this board?") },
            confirmButton = {
                Button(
                    onClick = {
                        for (r in 0..8) {
                            for (c in 0..8) {
                                val cell = game.board.getCell(r, c)
                                if (cell.value != 0) {
                                    game.setCellValue(cell, 0, isManual = true)
                                }
                            }
                        }
                        boardVersion++
                        isModified = true
                        showClearConfirmDialog = false
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFD32F2F))
                ) {
                    Text("Clear", color = Color.White)
                }
            },
            dismissButton = {
                TextButton(onClick = { showClearConfirmDialog = false }) {
                    Text("Cancel")
                }
            }
        )
    }

    // Copy to Clipboard Dialog
    if (showCopyDialog) {
        CopyToClipboardDialog(
            game = game,
            onDismiss = { showCopyDialog = false },
            onCopied = { msg ->
                showCopyDialog = false
                scope.launch {
                    snackbarHostState.showSnackbar(msg)
                }
            }
        )
    }

    // Paste Puzzle Dialog
    if (showPasteDialog) {
        AlertDialog(
            onDismissRequest = { showPasteDialog = false },
            title = { Text("Paste Puzzle String") },
            text = {
                Column {
                    Text("Paste puzzle string (81 digits, dots, or SUID):", fontSize = 13.sp)
                    Spacer(modifier = Modifier.height(8.dp))
                    OutlinedTextField(
                        value = pasteInputText,
                        onValueChange = { pasteInputText = it },
                        modifier = Modifier.fillMaxWidth(),
                        maxLines = 4
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        val trimmed = pasteInputText.trim()
                        val parsedBoard: SudokuBoard? = if (trimmed.startsWith("SUID:", ignoreCase = true)) {
                            try {
                                val plainData = SuidGenerator3F().decode(trimmed.substring(5).trim())
                                val (b, _) = SudokuBoard.deserialize(plainData, isEditMode = true)
                                b
                            } catch (_: Exception) {
                                null
                            }
                        } else if (trimmed.length in 20..40 && !trimmed.contains('\n') && trimmed.all { it.isLetterOrDigit() }) {
                            try {
                                val plainData = SuidGenerator3F().decode(trimmed)
                                val (b, _) = SudokuBoard.deserialize(plainData, isEditMode = true)
                                b
                            } catch (_: Exception) {
                                val clean = trimmed.filter { it.isDigit() || it == '.' }
                                if (clean.length >= 81) {
                                    try {
                                        SudokuBoard.fromString(clean.substring(0, 81), isEditMode = true)
                                    } catch (_: Exception) {
                                        null
                                    }
                                } else null
                            }
                        } else {
                            val clean = trimmed.filter { it.isDigit() || it == '.' }
                            if (clean.length >= 81) {
                                try {
                                    SudokuBoard.fromString(clean.substring(0, 81), isEditMode = true)
                                } catch (_: Exception) {
                                    null
                                }
                            } else {
                                val clipVersion = SudokuBoard.getDataVersion(trimmed)
                                if (clipVersion >= SudokuBoard.DATA_VERSION_PLAIN) {
                                    try {
                                        val (b, _) = SudokuBoard.deserialize(trimmed, isEditMode = true)
                                        b
                                    } catch (_: Exception) {
                                        null
                                    }
                                } else null
                            }
                        }

                        if (parsedBoard != null) {
                            game.board.setCells(parsedBoard.cells)
                            boardVersion++
                            isModified = true
                            showPasteDialog = false
                            scope.launch {
                                snackbarHostState.showSnackbar("Pasted puzzle from clipboard!")
                            }
                        } else {
                            scope.launch {
                                snackbarHostState.showSnackbar("Invalid puzzle format. Provide an 81-character puzzle string or SUID.")
                            }
                        }
                    }
                ) {
                    Text("Apply")
                }
            },
            dismissButton = {
                TextButton(onClick = { showPasteDialog = false }) {
                    Text("Cancel")
                }
            }
        )
    }
}
