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

package org.moire.opensudoku.ui.game

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.focusable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.key.onKeyEvent
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.moire.opensudoku.game.SudokuGame
import org.moire.opensudoku.game.getTimestamp
import org.moire.opensudoku.game.io.SudokuImportExport
import org.moire.opensudoku.game.suid.SuidGenerator3F
import org.moire.opensudoku.gui.settings.DoubleMarksMode
import org.moire.opensudoku.gui.settings.InputMethodMode
import org.moire.opensudoku.gui.settings.SameValueHighlightMode
import org.moire.opensudoku.gui.settings.WrongValueHighlightMode
import org.moire.opensudoku.game.nextstep.DefaultStringResolver
import org.moire.opensudoku.game.nextstep.HintLevels
import org.moire.opensudoku.game.nextstep.NextStep
import org.moire.opensudoku.game.nextstep.NextStepStates
import org.moire.opensudoku.game.nextstep.StrategyIds
import org.moire.opensudoku.game.nextstep.StrategyLevelIds
import org.moire.opensudoku.platform.BackHandler
import org.moire.opensudoku.platform.HapticFeedbackType
import org.moire.opensudoku.platform.getPlatformFeedback
import org.moire.opensudoku.platform.rememberShareService
import org.moire.opensudoku.ui.board.SudokuBoardCanvas
import org.moire.opensudoku.ui.control.SudokuControls
import org.moire.opensudoku.ui.control.SudokuEditMode
import org.moire.opensudoku.ui.control.SudokuHeader
import org.moire.opensudoku.ui.control.SudokuKeypad
import org.moire.opensudoku.ui.dialog.CopyToClipboardDialog
import org.moire.opensudoku.ui.dialog.EditUserNoteDialog
import org.moire.opensudoku.ui.dialog.PuzzleRatingDialog
import org.moire.opensudoku.ui.dialog.SudokuPopupDial
import org.jetbrains.compose.resources.stringResource
import opensudoku.shared.generated.resources.Res
import opensudoku.shared.generated.resources.well_done
import opensudoku.shared.generated.resources.congrats
import opensudoku.shared.generated.resources.congrats_duration
import opensudoku.shared.generated.resources.congrats_mistakes
import opensudoku.shared.generated.resources.congrats_hints
import opensudoku.shared.generated.resources.solver_used
import opensudoku.shared.generated.resources.used_solver
import org.moire.opensudoku.ui.theme.LocalSudokuColors
import org.moire.opensudoku.ui.theme.getContrastingContentColor

enum class ClearBoardDialogType {
    VALUES,
    PRIMARY_MARKS,
    SECONDARY_MARKS,
    COLORS
}

@Composable
fun OpenSudokuPlayScreen(
    gameState: SudokuGameState,
    modifier: Modifier = Modifier,
    showTime: Boolean = true,
    showMistakes: Boolean = true,
    showNumberTotals: Boolean = false,
    bellEnabled: Boolean = false,
    isHapticFeedbackEnabled: Boolean = true,
    screenBorderSize: Int = 0,
    defaultHintLevel: HintLevels = HintLevels.LEVEL1,
    isCellColoringEnabled: Boolean = true,
    highlightCompletedValues: Boolean = true,
    selectedFont: String = "123456789",
    doubleMarksMode: DoubleMarksMode = DoubleMarksMode.SINGLE,
    sameValueHighlightMode: SameValueHighlightMode = SameValueHighlightMode.NUMBERS_AND_MARK_VALUES,
    highlightInvalidPencilMarks: Boolean = false,
    highlightWrongValues: WrongValueHighlightMode = WrongValueHighlightMode.INDIRECT,
    showHints: Boolean = true,
    enabledInputMethods: List<InputMethodMode> = InputMethodMode.entries,
    highlightTouchedCell: Boolean = true,
    onNavigateBack: () -> Unit = {},
    onSettingsClicked: (() -> Unit)? = null,
    onExportPuzzle: ((SudokuGame) -> Unit)? = null,
    onToggleBell: ((Boolean) -> Unit)? = null,
    onInputMethodChanged: ((InputMethodMode) -> Unit)? = null
) {
    val colors = LocalSudokuColors.current
    val clipboardManager = LocalClipboardManager.current
    val platformFeedback = remember { getPlatformFeedback() }
    val shareService = rememberShareService()
    val coroutineScope = rememberCoroutineScope()
    val focusRequester = remember { FocusRequester() }
    var clearBoardDialogType by remember { mutableStateOf<ClearBoardDialogType?>(null) }
    var currentBellEnabled by remember(bellEnabled) { mutableStateOf(bellEnabled) }

    BackHandler(enabled = true) {
        onNavigateBack()
    }

    LaunchedEffect(Unit) {
        focusRequester.requestFocus()
    }

    // Audio & blink listeners for completed digits and invalid entries
    DisposableEffect(gameState.game, currentBellEnabled, isHapticFeedbackEnabled, highlightCompletedValues) {
        gameState.game.onDigitFinishedManuallyListener = { digit ->
            if (highlightCompletedValues) {
                coroutineScope.launch {
                    gameState.blinkDigit(digit)
                }
            }
            if (currentBellEnabled) {
                platformFeedback.playDigitFinishedSound()
            }
        }
        gameState.game.onInvalidDigitEnteredListener = {
            if (isHapticFeedbackEnabled) {
                platformFeedback.playHaptic(HapticFeedbackType.ERROR)
            }
            if (currentBellEnabled) {
                platformFeedback.playErrorSound()
            }
        }
        onDispose {
            gameState.game.onDigitFinishedManuallyListener = null
            gameState.game.onInvalidDigitEnteredListener = null
        }
    }

    // Completion celebrations (chime and haptic)
    LaunchedEffect(gameState.isCompleted, currentBellEnabled) {
        if (gameState.isCompleted && !gameState.game.usedSolver()) {
            if (isHapticFeedbackEnabled) {
                platformFeedback.playHaptic(HapticFeedbackType.SUCCESS)
            }
            if (currentBellEnabled) {
                platformFeedback.playCompletionSound()
            }
        }
    }

    // Active timer loop
    LaunchedEffect(gameState.isPaused, gameState.isCompleted, gameState.isSolverUsed) {
        if (!gameState.isPaused && !gameState.isCompleted && !gameState.isSolverUsed) {
            gameState.resume()
            while (true) {
                delay(1000L)
                gameState.tick()
            }
        } else {
            gameState.pause()
        }
    }

    // Dialog states
    var showOptionsMenu by remember { mutableStateOf(false) }
    var showInfoDialog by remember { mutableStateOf(false) }
    var showRatingDialog by remember { mutableStateOf(false) }
    var showEditNoteDialog by remember { mutableStateOf(false) }
    var showCopyDialog by remember { mutableStateOf(false) }
    var showResetDialog by remember { mutableStateOf(false) }
    var showClearPencilMarksDialog by remember { mutableStateOf(false) }
    var showSolvePuzzleDialog by remember { mutableStateOf(false) }
    var showUndoToBeforeMistakeDialog by remember { mutableStateOf(false) }
    var activeHint by remember { mutableStateOf<NextStep?>(null) }
    var currentHintLevel by remember(defaultHintLevel) { mutableStateOf(gameState.getActiveHintLevel(defaultHintLevel)) }
    var bannerMessage by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(bannerMessage) {
        if (bannerMessage != null) {
            delay(2000L)
            bannerMessage = null
        }
    }

    LaunchedEffect(highlightWrongValues) {
        gameState.highlightWrongValues = highlightWrongValues
    }

    Scaffold(
        modifier = modifier.fillMaxSize(),
        containerColor = colors.background
    ) { paddingValues ->
        val topInset = paddingValues.calculateTopPadding()
        val bottomInset = (paddingValues.calculateBottomPadding() - 10.dp).coerceAtLeast(2.dp)
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxSize()
                .padding(top = topInset, bottom = bottomInset)
                .padding(horizontal = (8 + screenBorderSize).dp)
                .focusRequester(focusRequester)
                .focusable()
                .onKeyEvent { gameState.handleKeyEvent(it) }
        ) {
            val screenMaxWidth = maxWidth
            val screenMaxHeight = maxHeight
            val isLandscape = screenMaxWidth > screenMaxHeight
            val isCompactLandscapeHeight = screenMaxHeight < 360.dp

            LaunchedEffect(isLandscape) {
                showOptionsMenu = false
            }

            val headerContent = @Composable {
                SudokuHeader(
                    title = gameState.title,
                    elapsedSeconds = gameState.elapsedSeconds,
                    mistakesCount = gameState.mistakesCount,
                    hintsCount = gameState.hintUsageCount,
                    isPaused = gameState.isPaused,
                    isSolverUsed = gameState.isSolverUsed,
                    showTime = showTime,
                    showMistakes = showMistakes,
                    canUndo = gameState.canUndo && !gameState.isPaused,
                    onUndoClicked = {
                        if (!gameState.isPaused) {
                            if (isHapticFeedbackEnabled) {
                                platformFeedback.playHaptic(HapticFeedbackType.LIGHT)
                            }
                            gameState.undo()
                        }
                    },
                    onNavigateBack = onNavigateBack,
                    onSettingsClicked = null,
                    onPauseToggleClicked = {
                        gameState.isPaused = !gameState.isPaused
                    },
                    actions = {
                        Box {
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(8.dp))
                                    .clickable { showOptionsMenu = true }
                                    .padding(horizontal = 6.dp, vertical = 6.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = "⋮",
                                    fontSize = 18.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = colors.keypadButtonContent
                                )
                            }

                            DropdownMenu(
                                expanded = showOptionsMenu,
                                onDismissRequest = { showOptionsMenu = false },
                                modifier = Modifier.heightIn(
                                    max = (screenMaxHeight - 24.dp).coerceAtLeast(200.dp)
                                )
                            ) {
                                DropdownMenuItem(
                                    text = { Text("ℹ️  Puzzle Info") },
                                    onClick = {
                                        showOptionsMenu = false
                                        showInfoDialog = true
                                    }
                                )
                                DropdownMenuItem(
                                    text = { Text("⭐  Difficulty Rating Details") },
                                    onClick = {
                                        showOptionsMenu = false
                                        showRatingDialog = true
                                    }
                                )
                                DropdownMenuItem(
                                    text = { Text("📝  Edit User Note") },
                                    onClick = {
                                        showOptionsMenu = false
                                        showEditNoteDialog = true
                                    }
                                )
                                DropdownMenuItem(
                                    text = { Text("📋  Copy to Clipboard") },
                                    onClick = {
                                        showOptionsMenu = false
                                        showCopyDialog = true
                                    }
                                )
                                DropdownMenuItem(
                                    text = { Text("📤  Export to File") },
                                    onClick = {
                                        showOptionsMenu = false
                                        if (onExportPuzzle != null) {
                                            onExportPuzzle(gameState.game)
                                        } else {
                                            coroutineScope.launch(Dispatchers.Default) {
                                                val folderName = gameState.folderName.ifEmpty { "Sudoku" }
                                                val cleanFolderName = folderName.replace(Regex("[^a-zA-Z0-9_-]"), "_").trim('_').ifEmpty { "puzzle" }
                                                val timestamp = getTimestamp()
                                                val xml = SudokuImportExport.exportToXml(folderName, gameState.game)
                                                withContext(Dispatchers.Main) {
                                                    shareService.shareFile("$cleanFolderName-puzzle-${gameState.game.id}-$timestamp.opensudoku", xml)
                                                }
                                            }
                                        }
                                        bannerMessage = "✓ Exported puzzle"
                                    }
                                )
                                DropdownMenuItem(
                                    text = { Text("🎮  Input: ${gameState.inputMethod.shortName}") },
                                    enabled = enabledInputMethods.size > 1,
                                    onClick = {
                                        showOptionsMenu = false
                                        val newMode = gameState.cycleInputMethod(enabledInputMethods)
                                        onInputMethodChanged?.invoke(newMode)
                                        bannerMessage = "Input: ${newMode.shortName}"
                                    }
                                )
                                DropdownMenuItem(
                                    text = { Text(if (currentBellEnabled) "🔊  Sound: On" else "🔇  Sound: Off") },
                                    onClick = {
                                        showOptionsMenu = false
                                        val newState = !currentBellEnabled
                                        currentBellEnabled = newState
                                        onToggleBell?.invoke(newState)
                                        bannerMessage = if (newState) "Sound: On" else "Sound: Off"
                                    }
                                )
                                DropdownMenuItem(
                                    text = { Text("💡  Hint / Next Step") },
                                    onClick = {
                                        showOptionsMenu = false
                                        if (!gameState.isPaused) {
                                            if (isHapticFeedbackEnabled) {
                                                platformFeedback.playHaptic(HapticFeedbackType.LIGHT)
                                            }
                                            currentHintLevel = gameState.getActiveHintLevel(defaultHintLevel)
                                            activeHint = gameState.findNextStepHint(currentHintLevel)
                                        }
                                    }
                                )

                                HorizontalDivider(modifier = Modifier.padding(vertical = 4.dp))

                                DropdownMenuItem(
                                    text = { Text("🔖  Set Checkpoint") },
                                    onClick = {
                                        showOptionsMenu = false
                                        gameState.setCheckpoint()
                                        bannerMessage = "Checkpoint saved"
                                    }
                                )
                                DropdownMenuItem(
                                    text = { Text("↩️  Undo to Checkpoint") },
                                    enabled = gameState.hasCheckpoint,
                                    onClick = {
                                        showOptionsMenu = false
                                        gameState.undoToCheckpoint()
                                        bannerMessage = "Restored to checkpoint"
                                    }
                                )
                                val isIndirectHighlight = highlightWrongValues == WrongValueHighlightMode.INDIRECT
                                val canUndoToMistake = if (isIndirectHighlight) {
                                    gameState.canUndo && gameState.hasMistakes
                                } else {
                                    gameState.canUndo
                                }
                                DropdownMenuItem(
                                    text = { Text("⏪  Undo to Before Mistake") },
                                    enabled = canUndoToMistake,
                                    onClick = {
                                        showOptionsMenu = false
                                        if (!gameState.hasMistakes) {
                                            bannerMessage = "No mistakes found"
                                        } else {
                                            showUndoToBeforeMistakeDialog = true
                                        }
                                    }
                                )

                                HorizontalDivider(modifier = Modifier.padding(vertical = 4.dp))

                                DropdownMenuItem(
                                    text = { Text("✏️  Fill Valid Pencil Marks") },
                                    onClick = {
                                        showOptionsMenu = false
                                        gameState.fillInValidMarks()
                                        bannerMessage = "Filled valid pencil marks"
                                    }
                                )
                                DropdownMenuItem(
                                    text = { Text("📝  Fill All Pencil Marks (1–9)") },
                                    onClick = {
                                        showOptionsMenu = false
                                        gameState.fillInAllMarks()
                                        bannerMessage = "Filled all pencil marks"
                                    }
                                )
                                DropdownMenuItem(
                                    text = { Text("🧹  Clear All Pencil Marks") },
                                    onClick = {
                                        showOptionsMenu = false
                                        showClearPencilMarksDialog = true
                                    }
                                )

                                HorizontalDivider(modifier = Modifier.padding(vertical = 4.dp))

                                val canSolveCell = gameState.selectedCell?.let { it.isEditable && it.value == 0 } == true
                                DropdownMenuItem(
                                    text = { Text("🎯  Solve Selected Cell") },
                                    enabled = canSolveCell,
                                    onClick = {
                                        showOptionsMenu = false
                                        gameState.solveSelectedCell()
                                        bannerMessage = "Solved selected cell"
                                    }
                                )
                                DropdownMenuItem(
                                    text = { Text("⚡  Solve Entire Puzzle", color = Color(0xFFD32F2F)) },
                                    onClick = {
                                        showOptionsMenu = false
                                        showSolvePuzzleDialog = true
                                    }
                                )

                                HorizontalDivider(modifier = Modifier.padding(vertical = 4.dp))

                                DropdownMenuItem(
                                    text = { Text("🔄  Restart Puzzle") },
                                    onClick = {
                                        showOptionsMenu = false
                                        showResetDialog = true
                                    }
                                )

                                if (onSettingsClicked != null) {
                                    HorizontalDivider(modifier = Modifier.padding(vertical = 4.dp))

                                    DropdownMenuItem(
                                        text = { Text("⚙️  Settings") },
                                        onClick = {
                                            showOptionsMenu = false
                                            onSettingsClicked()
                                        }
                                    )
                                }
                            }
                        }
                    }
                )
            }

            val bannerContent = @Composable {
                AnimatedVisibility(
                    visible = bannerMessage != null,
                    enter = fadeIn() + expandVertically(),
                    exit = fadeOut() + shrinkVertically()
                ) {
                    bannerMessage?.let { msg ->
                        Box(
                            modifier = Modifier
                                .padding(vertical = 2.dp)
                                .clip(RoundedCornerShape(16.dp))
                                .background(colors.activeModeBackground.copy(alpha = 0.15f))
                                .padding(horizontal = 14.dp, vertical = 5.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = msg,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = colors.activeModeBackground
                            )
                        }
                    }
                }
            }

            val keypadSection = @Composable { buttonHeight: Dp ->
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    if (showHints) {
                        val hintButtonHeight = when {
                            buttonHeight < 45.dp -> 32.dp
                            buttonHeight >= 60.dp -> 44.dp
                            else -> 38.dp
                        }
                        SudokuControls(
                            buttonHeight = hintButtonHeight,
                            onHintClicked = {
                                if (!gameState.isPaused) {
                                    if (isHapticFeedbackEnabled) {
                                        platformFeedback.playHaptic(HapticFeedbackType.LIGHT)
                                    }
                                    currentHintLevel = gameState.getActiveHintLevel(defaultHintLevel)
                                    activeHint = gameState.findNextStepHint(currentHintLevel)
                                }
                            }
                        )

                        Spacer(modifier = Modifier.height(if (buttonHeight < 45.dp) 2.dp else 4.dp))
                    }

                    SudokuKeypad(
                        digitsPlacedCount = gameState.digitsPlacedCount,
                        showDigitCount = showNumberTotals,
                        highlightCompletedValues = highlightCompletedValues,
                        highlightedDigit = gameState.highlightedValue,
                        selectedCell = gameState.selectedCell,
                        selectedKeypadDigit = gameState.selectedKeypadDigit,
                        boardVersion = gameState.boardVersion,
                        editMode = gameState.editMode,
                        selectedCellColor = gameState.selectedCell?.color ?: 0,
                        isPopupMode = gameState.inputMethod == InputMethodMode.POPUP_DIAL,
                        isColoringEnabled = isCellColoringEnabled,
                        isDoubleMarksEnabled = doubleMarksMode != DoubleMarksMode.SINGLE,
                        isEraseActive = gameState.inputMethod == InputMethodMode.INSERT_ON_TAP && gameState.selectedKeypadDigit == 0,
                        inputMethod = gameState.inputMethod,
                        selectedFont = selectedFont,
                        canCycleInputMode = enabledInputMethods.size > 1,
                        buttonHeight = buttonHeight,
                        onDigitClicked = { digit ->
                            if (!gameState.isPaused) {
                                if (isHapticFeedbackEnabled) {
                                    platformFeedback.playHaptic(HapticFeedbackType.LIGHT)
                                }
                                gameState.onKeypadDigitClicked(digit)
                            }
                        },
                        onEditModeChanged = { newMode ->
                            if (!gameState.isPaused) {
                                if (gameState.inputMethod == InputMethodMode.CONTROL_PANEL &&
                                    (newMode == SudokuEditMode.CORNER_NOTE || newMode == SudokuEditMode.CENTER_NOTE) &&
                                    gameState.selectedCell?.value != 0 &&
                                    gameState.selectedCell != null
                                ) {
                                    return@SudokuKeypad
                                }
                                if (isHapticFeedbackEnabled) {
                                    platformFeedback.playHaptic(HapticFeedbackType.LIGHT)
                                }
                                gameState.editMode = newMode
                            }
                        },
                        onEraseClicked = {
                            if (!gameState.isPaused) {
                                if (isHapticFeedbackEnabled) {
                                    platformFeedback.playHaptic(HapticFeedbackType.LIGHT)
                                }
                                if (gameState.inputMethod == InputMethodMode.INSERT_ON_TAP) {
                                    gameState.selectedKeypadDigit = 0
                                } else {
                                    gameState.eraseSelectedCell()
                                }
                            }
                        },
                        onEraseLongClicked = {
                            if (!gameState.isPaused) {
                                when (gameState.editMode) {
                                    SudokuEditMode.VALUE -> clearBoardDialogType = ClearBoardDialogType.VALUES
                                    SudokuEditMode.CORNER_NOTE -> clearBoardDialogType = ClearBoardDialogType.PRIMARY_MARKS
                                    SudokuEditMode.CENTER_NOTE -> clearBoardDialogType = ClearBoardDialogType.SECONDARY_MARKS
                                    SudokuEditMode.COLOR -> clearBoardDialogType = ClearBoardDialogType.COLORS
                                }
                            }
                        },
                        onCycleInputMethod = {
                            if (!gameState.isPaused) {
                                if (isHapticFeedbackEnabled) {
                                    platformFeedback.playHaptic(HapticFeedbackType.LIGHT)
                                }
                                val newMode = gameState.cycleInputMethod(enabledInputMethods)
                                onInputMethodChanged?.invoke(newMode)
                                bannerMessage = "Input: ${newMode.shortName}"
                            }
                        }
                    )
                }
            }

            if (isLandscape) {
                val availableLandscapeHeight = screenMaxHeight - 50.dp
                val landscapeHintReserve = if (showHints) 44.dp else 0.dp
                val maxLandscapeButtonHeight = ((availableLandscapeHeight - landscapeHintReserve - 14.dp) / 3f).coerceAtLeast(36.dp)
                val availableLandscapeRightPaneWidth = (screenMaxWidth / 2f) - 16.dp
                val maxLandscapeButtonWidth = ((availableLandscapeRightPaneWidth - 32.dp) / 5f).coerceAtLeast(36.dp)
                val theoreticalPortraitButtonSize = ((screenMaxHeight - (8 + screenBorderSize).dp * 2 - 32.dp) / 5f).coerceIn(40.dp, 72.dp)
                val landscapeButtonSize = minOf(theoreticalPortraitButtonSize, maxLandscapeButtonHeight, maxLandscapeButtonWidth, 68.dp).coerceAtLeast(36.dp)
                val landscapeKeypadWidth = landscapeButtonSize * 5 + 32.dp

                Column(
                    modifier = Modifier.fillMaxSize(),
                    verticalArrangement = Arrangement.Top,
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    headerContent()
                    bannerContent()

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f)
                            .padding(vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Center
                    ) {
                        PlayBoardView(
                            gameState = gameState,
                            isCellColoringEnabled = isCellColoringEnabled,
                            isHapticFeedbackEnabled = isHapticFeedbackEnabled,
                            platformFeedback = platformFeedback,
                            selectedFont = selectedFont,
                            doubleMarksMode = doubleMarksMode,
                            sameValueHighlightMode = sameValueHighlightMode,
                            highlightInvalidPencilMarks = highlightInvalidPencilMarks,
                            highlightWrongValues = highlightWrongValues,
                            highlightTouchedCell = highlightTouchedCell,
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxHeight()
                                .padding(end = 6.dp)
                        )

                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxHeight()
                                .padding(start = 6.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Box(
                                modifier = Modifier
                                    .width(landscapeKeypadWidth),
                                contentAlignment = Alignment.Center
                            ) {
                                keypadSection(landscapeButtonSize)
                            }
                        }
                    }
                }
            } else {
                val availablePortraitWidth = screenMaxWidth - (8 + screenBorderSize).dp * 2
                val maxPortraitButtonWidth = ((availablePortraitWidth - 32.dp) / 5f).coerceAtLeast(36.dp)
                val headerAndSpacingReserve = 58.dp
                val hintReserve = if (showHints) 48.dp else 0.dp
                val maxPortraitButtonHeight = ((screenMaxHeight - screenMaxWidth - headerAndSpacingReserve - hintReserve - 16.dp) / 3f).coerceAtLeast(36.dp)
                val portraitButtonSize = minOf(maxPortraitButtonWidth, maxPortraitButtonHeight, 72.dp).coerceAtLeast(36.dp)
                val portraitKeypadWidth = portraitButtonSize * 5 + 32.dp

                Column(
                    modifier = Modifier.fillMaxSize(),
                    verticalArrangement = Arrangement.SpaceBetween,
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    headerContent()
                    bannerContent()

                    PlayBoardView(
                        gameState = gameState,
                        isCellColoringEnabled = isCellColoringEnabled,
                        isHapticFeedbackEnabled = isHapticFeedbackEnabled,
                        platformFeedback = platformFeedback,
                        selectedFont = selectedFont,
                        doubleMarksMode = doubleMarksMode,
                        sameValueHighlightMode = sameValueHighlightMode,
                        highlightInvalidPencilMarks = highlightInvalidPencilMarks,
                        highlightWrongValues = highlightWrongValues,
                        highlightTouchedCell = highlightTouchedCell,
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f, fill = false)
                            .padding(vertical = 2.dp)
                    )

                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(bottom = 2.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Box(
                            modifier = Modifier.width(portraitKeypadWidth),
                            contentAlignment = Alignment.Center
                        ) {
                            keypadSection(portraitButtonSize)
                        }
                    }
                }
            }
        }

        // --- DIALOGS ---

        // Puzzle Solvability Alert Dialog
        gameState.solvabilityAlertMessage?.let { alertMsg ->
            AlertDialog(
                onDismissRequest = { gameState.solvabilityAlertMessage = null },
                title = { Text("⚠️ Puzzle Notice") },
                text = { Text(alertMsg) },
                confirmButton = {
                    TextButton(onClick = { gameState.solvabilityAlertMessage = null }) {
                        Text("OK")
                    }
                }
            )
        }

        // Solver-Guided Hint Dialog
        activeHint?.let { hint ->
            val isStepFound = hint.nextStepState == NextStepStates.STEP_FOUND
            val isProblemFound = hint.nextStepState == NextStepStates.PROBLEM_FOUND

            val titleText = when {
                isProblemFound -> "⚠️ Check Your Work"
                isStepFound -> "💡 Hint: ${hint.nextStepStrategyName.ifBlank { "Next Step" }}"
                else -> "💡 Hint Guidance"
            }

            val explanation = when {
                hint.nextStepText.isNotBlank() -> hint.nextStepText
                isStepFound -> "A logical deduction is available using ${hint.nextStepStrategyName}."
                else -> "No logical next step was found with current pencil marks. Would you like to solve a cell?"
            }

            AlertDialog(
                onDismissRequest = {
                    activeHint = null
                },
                containerColor = colors.background.copy(alpha = 0.9f),
                title = {
                    Column {
                        Text(titleText, fontWeight = FontWeight.Bold)
                        if (isStepFound) {
                            val levelLabel = when (currentHintLevel) {
                                HintLevels.LEVEL1 -> "Detail Level 1 of 4: Strategy Nudge"
                                HintLevels.LEVEL2 -> "Detail Level 2 of 4: Target Values"
                                HintLevels.LEVEL3 -> "Detail Level 3 of 4: Cell Coordinates"
                                HintLevels.LEVEL4 -> "Detail Level 4 of 4: Full Deduction"
                            }
                            Text(
                                text = levelLabel,
                                fontSize = 12.sp,
                                color = colors.activeModeBackground,
                                fontWeight = FontWeight.SemiBold,
                                modifier = Modifier.padding(top = 2.dp)
                            )
                        }
                    }
                },
                text = {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(explanation, fontSize = 14.sp)
                        if (isStepFound && currentHintLevel != HintLevels.LEVEL4) {
                            Text(
                                text = "Tip: Need more help? Tap 'Reveal More Detail' to show the next clue step.",
                                fontSize = 12.sp,
                                color = Color.Gray
                            )
                        }
                    }
                },
                confirmButton = {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        if (isStepFound && currentHintLevel != HintLevels.LEVEL4) {
                            TextButton(
                                onClick = {
                                    val nextLevel = when (currentHintLevel) {
                                        HintLevels.LEVEL1 -> HintLevels.LEVEL2
                                        HintLevels.LEVEL2 -> HintLevels.LEVEL3
                                        HintLevels.LEVEL3 -> HintLevels.LEVEL4
                                        HintLevels.LEVEL4 -> HintLevels.LEVEL4
                                    }
                                    currentHintLevel = nextLevel
                                    activeHint = gameState.findNextStepHint(nextLevel)
                                }
                            ) {
                                Text("🔍 Reveal More Detail")
                            }
                        }

                        if (isStepFound) {
                            TextButton(
                                onClick = {
                                    gameState.applyNextStep(hint)
                                    activeHint = null
                                }
                            ) {
                                Text("Apply Step", fontWeight = FontWeight.Bold)
                            }
                        } else if (!isProblemFound) {
                            TextButton(
                                onClick = {
                                    gameState.solveSelectedCell()
                                    activeHint = null
                                }
                            ) {
                                Text("Solve Cell", fontWeight = FontWeight.Bold)
                            }
                        } else {
                            TextButton(
                                onClick = {
                                    activeHint = null
                                }
                            ) {
                                Text("OK")
                            }
                        }
                    }
                },
                dismissButton = {
                    TextButton(
                        onClick = {
                            activeHint = null
                        }
                    ) {
                        Text("Close")
                    }
                }
            )
        }

        // Reset Puzzle Dialog
        if (showResetDialog) {
            AlertDialog(
                onDismissRequest = { showResetDialog = false },
                title = { Text("Reset Puzzle") },
                text = {
                    Text("Are you sure you want to reset this puzzle? All entered values, pencil marks, and elapsed time will be cleared.")
                },
                confirmButton = {
                    TextButton(
                        onClick = {
                            gameState.reset()
                            showResetDialog = false
                        }
                    ) {
                        Text("Reset", color = Color(0xFFD32F2F))
                    }
                },
                dismissButton = {
                    TextButton(onClick = { showResetDialog = false }) {
                        Text("Cancel")
                    }
                }
            )
        }

        // Clear All Pencil Marks Dialog
        if (showClearPencilMarksDialog) {
            AlertDialog(
                onDismissRequest = { showClearPencilMarksDialog = false },
                title = { Text("Clear All Pencil Marks") },
                text = {
                    Text("Are you sure you want to clear all pencil marks across the entire board?")
                },
                confirmButton = {
                    TextButton(
                        onClick = {
                            gameState.clearAllMarks()
                            showClearPencilMarksDialog = false
                        }
                    ) {
                        Text("Clear Pencil Marks")
                    }
                },
                dismissButton = {
                    TextButton(onClick = { showClearPencilMarksDialog = false }) {
                        Text("Cancel")
                    }
                }
            )
        }

        // Clear Board Confirmation Dialog (from Erase button long-press)
        clearBoardDialogType?.let { type ->
            val (title, message, onConfirm) = when (type) {
                ClearBoardDialogType.VALUES -> Triple(
                    "Clear Inputted Values",
                    "Clear all inputted values on the board?",
                    { gameState.clearAllValues() }
                )
                ClearBoardDialogType.PRIMARY_MARKS -> Triple(
                    "Clear Primary Pencil Marks",
                    "Clear all primary pencil marks on the board?",
                    { gameState.clearPrimaryMarks() }
                )
                ClearBoardDialogType.SECONDARY_MARKS -> Triple(
                    "Clear Secondary Pencil Marks",
                    "Clear all secondary pencil marks on the board?",
                    { gameState.clearSecondaryMarks() }
                )
                ClearBoardDialogType.COLORS -> Triple(
                    "Clear Cell Colors",
                    "Clear all cell colors on the board?",
                    { gameState.clearAllColors() }
                )
            }
            AlertDialog(
                onDismissRequest = { clearBoardDialogType = null },
                title = { Text(title) },
                text = { Text(message) },
                confirmButton = {
                    TextButton(
                        onClick = {
                            onConfirm()
                            clearBoardDialogType = null
                        }
                    ) {
                        Text("Clear", color = Color(0xFFD32F2F))
                    }
                },
                dismissButton = {
                    TextButton(onClick = { clearBoardDialogType = null }) {
                        Text("Cancel")
                    }
                }
            )
        }

        // Solve Puzzle (Give Up) Dialog
        if (showSolvePuzzleDialog) {
            AlertDialog(
                onDismissRequest = { showSolvePuzzleDialog = false },
                title = { Text("Solve Puzzle") },
                text = {
                    Text("Are you sure you want to automatically solve the entire puzzle? This will complete the game.")
                },
                confirmButton = {
                    TextButton(
                        onClick = {
                            gameState.solvePuzzle()
                            showSolvePuzzleDialog = false
                        }
                    ) {
                        Text("Solve Entire Board", color = Color(0xFFD32F2F))
                    }
                },
                dismissButton = {
                    TextButton(onClick = { showSolvePuzzleDialog = false }) {
                        Text("Cancel")
                    }
                }
            )
        }

        // Undo to Before Mistake Confirmation Dialog
        if (showUndoToBeforeMistakeDialog) {
            AlertDialog(
                onDismissRequest = { showUndoToBeforeMistakeDialog = false },
                title = { Text("Undo to Before Mistake") },
                text = {
                    Text("Are you sure you want to undo all moves made after the first mistake?")
                },
                confirmButton = {
                    TextButton(
                        onClick = {
                            gameState.undoToBeforeMistake()
                            showUndoToBeforeMistakeDialog = false
                            bannerMessage = "Undone to before mistake"
                        }
                    ) {
                        Text("Undo", color = Color(0xFFD32F2F))
                    }
                },
                dismissButton = {
                    TextButton(onClick = { showUndoToBeforeMistakeDialog = false }) {
                        Text("Cancel")
                    }
                }
            )
        }

        // Copy to Clipboard Dialog
        if (showCopyDialog) {
            CopyToClipboardDialog(
                game = gameState.game,
                onDismiss = { showCopyDialog = false },
                onCopied = { msg ->
                    showCopyDialog = false
                    bannerMessage = msg
                },
                onUpdatePuzzleSuid = { _, suid ->
                    gameState.game.suid = suid
                }
            )
        }

        // Completion Dialogs
        if (gameState.isCompleted) {
            val usedSolver = gameState.game.usedSolver()
            if (usedSolver) {
                LaunchedEffect(Unit) {
                    gameState.game.playingDuration = 0L
                }
                AlertDialog(
                    onDismissRequest = onNavigateBack,
                    title = { Text("⚡ " + stringResource(Res.string.solver_used)) },
                    text = {
                        Text(stringResource(Res.string.used_solver))
                    },
                    confirmButton = {
                        Button(onClick = onNavigateBack) {
                            Text("Continue")
                        }
                    },
                    dismissButton = {
                        Button(onClick = { gameState.restart() }) {
                            Text("Play Again")
                        }
                    }
                )
            } else {
                val totalSeconds = gameState.elapsedSeconds
                val minutes = totalSeconds / 60
                val seconds = totalSeconds % 60
                val formattedTime = if (minutes >= 60) {
                    val hours = minutes / 60
                    val remMinutes = minutes % 60
                    "${hours}:${remMinutes.toString().padStart(2, '0')}:${seconds.toString().padStart(2, '0')}"
                } else {
                    "${minutes.toString().padStart(2, '0')}:${seconds.toString().padStart(2, '0')}"
                }

                val summaryMessage = buildString {
                    append(stringResource(Res.string.congrats))
                    if (showTime) {
                        val durationText = stringResource(Res.string.congrats_duration, formattedTime)
                            .replace("%1\$s", formattedTime)
                            .replace("%s", formattedTime)
                        append(durationText)
                    }
                    if (showMistakes) {
                        val mistakes = gameState.mistakesCount ?: 0
                        val mistakesText = stringResource(Res.string.congrats_mistakes, mistakes)
                            .replace("%1\$d", mistakes.toString())
                            .replace("%d", mistakes.toString())
                        append(mistakesText)
                        val hints = gameState.hintUsageCount ?: 0
                        val hintsText = stringResource(Res.string.congrats_hints, hints)
                            .replace("%1\$d", hints.toString())
                            .replace("%d", hints.toString())
                        append(hintsText)
                    }
                }

                AlertDialog(
                    onDismissRequest = onNavigateBack,
                    title = { Text(stringResource(Res.string.well_done)) },
                    text = {
                        Text(summaryMessage)
                    },
                    confirmButton = {
                        Button(onClick = onNavigateBack) {
                            Text("Continue")
                        }
                    },
                    dismissButton = {
                        Button(onClick = { gameState.restart() }) {
                            Text("Play Again")
                        }
                    }
                )
            }
        }

        // Puzzle Info Dialog
        if (showInfoDialog) {
            val totalSeconds = gameState.elapsedSeconds
            val minutes = totalSeconds / 60
            val seconds = totalSeconds % 60
            val formattedTime = "${minutes.toString().padStart(2, '0')}:${seconds.toString().padStart(2, '0')}"
            val givens = gameState.givensCount
            val completed = gameState.inputtedCellsCount
            val totalToFill = 81 - givens
            val progressPercent = if (totalToFill > 0) {
                ((completed * 100) / totalToFill).coerceIn(0, 100)
            } else 0
            val suid = remember(gameState.game.id, gameState.game.suid) {
                gameState.game.suid?.takeIf { it.isNotBlank() } ?: run {
                    val encoded = SuidGenerator3F().encode(gameState.game.board)
                    if (encoded.isNotEmpty()) {
                        gameState.game.suid = encoded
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
                onDismissRequest = { showInfoDialog = false },
                title = {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(text = "ℹ️ ", fontSize = 20.sp)
                        Text(text = gameState.title, fontWeight = FontWeight.Bold)
                    }
                },
                text = {
                    Column(
                        modifier = Modifier.fillMaxWidth().padding(top = 4.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        InfoRow(label = "Folder", value = gameState.folderName.ifBlank { "Unfiled" })
                        InfoRow(
                            label = "Status",
                            value = when {
                                gameState.isCompleted && gameState.game.usedSolver() -> "Solved (Solver) ⚡"
                                gameState.isCompleted -> "Solved 🎉"
                                gameState.game.usedSolver() -> "In Progress (Solver) ⚡"
                                gameState.isPaused -> "Paused ⏸"
                                completed > 0 -> "In Progress"
                                else -> "Not Started"
                            }
                        )
                        InfoRow(
                            label = "Playing Time",
                            value = if (gameState.game.usedSolver()) "Solver used ⚡" else formattedTime
                        )
                        InfoRow(label = "Givens / Clues", value = "$givens")
                        InfoRow(label = "Cells Completed", value = "$completed ($progressPercent% done)")
                        InfoRow(label = "Mistakes", value = "${gameState.mistakesCount ?: 0}")
                        InfoRow(label = "Hints Used", value = "${gameState.game.hintUsage ?: 0}")
                        if (gameState.hasCheckpoint) {
                            InfoRow(label = "Checkpoint", value = "Active 🔖")
                        }
                        if (gameState.game.ratingLevel > 0) {
                            val levelEnum = StrategyLevelIds.getStrategyLevel(gameState.game.ratingLevel)
                            InfoRow(
                                label = "Difficulty Rating",
                                value = "${levelEnum.getStrategyLevelName(DefaultStringResolver)} (${gameState.game.ratingValue})"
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
                        Spacer(modifier = Modifier.height(4.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text("Note:", fontWeight = FontWeight.SemiBold, fontSize = 13.sp)
                            Text(
                                text = if (gameState.game.userNote.isNotBlank()) "✏️ Edit" else "+ Add Note",
                                fontSize = 12.sp,
                                color = colors.activeModeBackground,
                                fontWeight = FontWeight.SemiBold,
                                modifier = Modifier
                                    .clip(RoundedCornerShape(4.dp))
                                    .clickable {
                                        showInfoDialog = false
                                        showEditNoteDialog = true
                                    }
                                    .padding(horizontal = 6.dp, vertical = 2.dp)
                            )
                        }
                        if (gameState.game.userNote.isNotBlank()) {
                            Text(
                                gameState.game.userNote,
                                fontSize = 13.sp,
                                color = colors.keypadButtonContent.copy(alpha = 0.8f)
                            )
                        }
                    }
                },
                confirmButton = {
                    TextButton(onClick = { showInfoDialog = false }) {
                        Text("Close", fontWeight = FontWeight.Bold)
                    }
                }
            )
        }

        // Puzzle Difficulty Rating Dialog
        if (showRatingDialog) {
            PuzzleRatingDialog(
                game = gameState.game,
                onDismiss = { showRatingDialog = false },
                onApplyRating = { level, value, strategies ->
                    gameState.game.ratingLevel = level
                    gameState.game.ratingValue = value
                    gameState.game.ratingStrategies = strategies
                    gameState.game.ratingVersion = StrategyIds.RATING_VERSION
                    gameState.onStateChanged?.invoke()
                    showRatingDialog = false
                }
            )
        }

        // Edit User Note Dialog
        if (showEditNoteDialog) {
            EditUserNoteDialog(
                initialNote = gameState.game.userNote,
                puzzleTitle = gameState.title,
                onDismiss = { showEditNoteDialog = false },
                onSave = { newNote ->
                    gameState.game.userNote = newNote
                    gameState.onStateChanged?.invoke()
                    showEditNoteDialog = false
                    bannerMessage = "✓ Note updated"
                }
            )
        }

        // Cell Popup Dial Dialog
        if (gameState.showPopupDial && gameState.selectedCell != null) {
            val cell = gameState.selectedCell!!
            SudokuPopupDial(
                cell = cell,
                editMode = gameState.editMode,
                boardVersion = gameState.boardVersion,
                digitsPlacedCount = gameState.digitsPlacedCount,
                showDigitCount = showNumberTotals,
                highlightCompletedValues = highlightCompletedValues,
                isColoringEnabled = isCellColoringEnabled,
                isDoubleMarksEnabled = doubleMarksMode != DoubleMarksMode.SINGLE,
                selectedFont = selectedFont,
                onDismiss = { gameState.showPopupDial = false },
                onDigitSelected = { digit ->
                    gameState.inputDigit(digit)
                    if (gameState.editMode == SudokuEditMode.VALUE && cell.value != 0 && gameState.pendingOverwrite == null) {
                        gameState.showPopupDial = false
                    }
                },
                onEditModeChanged = { newMode ->
                    if (cell.value == 0 || (newMode != SudokuEditMode.CORNER_NOTE && newMode != SudokuEditMode.CENTER_NOTE)) {
                        gameState.editMode = newMode
                    }
                },
                onEraseClicked = {
                    gameState.eraseSelectedCell()
                }
            )
        }

        // Overwrite Confirmation Dialog
        if (gameState.pendingOverwrite != null) {
            AlertDialog(
                onDismissRequest = {
                    gameState.cancelOverwrite()
                },
                text = {
                    Text("This cell already has a value. Do you want to overwrite it?")
                },
                confirmButton = {
                    TextButton(
                        onClick = {
                            if (isHapticFeedbackEnabled) {
                                platformFeedback.playHaptic(HapticFeedbackType.LIGHT)
                            }
                            gameState.confirmOverwrite()
                        }
                    ) {
                        Text("OK")
                    }
                },
                dismissButton = {
                    TextButton(
                        onClick = {
                            gameState.cancelOverwrite()
                        }
                    ) {
                        Text("Cancel")
                    }
                }
            )
        }
    }
}

@Composable
private fun InfoRow(
    label: String,
    value: String,
    onClick: (() -> Unit)? = null
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .then(
                if (onClick != null) {
                    Modifier
                        .clip(RoundedCornerShape(4.dp))
                        .clickable(onClick = onClick)
                        .padding(vertical = 2.dp)
                } else {
                    Modifier
                }
            ),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = label,
            fontSize = 13.sp,
            color = LocalSudokuColors.current.keypadButtonContent.copy(alpha = 0.7f)
        )
        Text(
            text = value,
            fontSize = 13.sp,
            fontWeight = FontWeight.Medium,
            color = LocalSudokuColors.current.textGivenValue,
            textAlign = TextAlign.End,
            modifier = Modifier.weight(1f, fill = false).padding(start = 8.dp)
        )
    }
}

@Composable
private fun PlayBoardView(
    gameState: SudokuGameState,
    isCellColoringEnabled: Boolean,
    isHapticFeedbackEnabled: Boolean,
    platformFeedback: org.moire.opensudoku.platform.PlatformFeedback,
    selectedFont: String = "123456789",
    doubleMarksMode: DoubleMarksMode = DoubleMarksMode.SINGLE,
    sameValueHighlightMode: SameValueHighlightMode = SameValueHighlightMode.NUMBERS_AND_MARK_VALUES,
    highlightInvalidPencilMarks: Boolean = false,
    highlightWrongValues: WrongValueHighlightMode = WrongValueHighlightMode.INDIRECT,
    highlightTouchedCell: Boolean = true,
    modifier: Modifier = Modifier
) {
    val colors = LocalSudokuColors.current

    BoxWithConstraints(
        modifier = modifier,
        contentAlignment = Alignment.Center
    ) {
        val boardSize = if (maxHeight == Dp.Infinity || maxHeight.value <= 0f) {
            maxWidth
        } else if (maxWidth == Dp.Infinity || maxWidth.value <= 0f) {
            maxHeight
        } else {
            minOf(maxWidth, maxHeight)
        }

        Box(
            modifier = Modifier.size(boardSize),
            contentAlignment = Alignment.Center
        ) {
            SudokuBoardCanvas(
                board = gameState.game.board,
                boardVersion = gameState.boardVersion,
                selectedRow = gameState.selectedRow,
                selectedCol = gameState.selectedCol,
                highlightedValue = gameState.highlightedValue,
                isBackgroundColorEnabled = isCellColoringEnabled,
                doubleMarksMode = doubleMarksMode,
                sameValueHighlightMode = sameValueHighlightMode,
                selectedFont = selectedFont,
                highlightInvalidPencilMarks = highlightInvalidPencilMarks,
                highlightWrongValues = highlightWrongValues,
                highlightTouchedCell = highlightTouchedCell,
                blinkingDigit = gameState.blinkingDigit,
                isStrategyHighlightActive = gameState.isStrategyHighlightActive,
                activeHintCandidates = gameState.activeHintCandidates,
                activeHintChainLinks = gameState.activeHintChainLinks,
                activeHintErrorCells = gameState.activeHintErrorCells,
                modifier = Modifier.size(boardSize),
                onCellClicked = { row, col ->
                    if (!gameState.isPaused) {
                        if (isHapticFeedbackEnabled) {
                            platformFeedback.playHaptic(HapticFeedbackType.LIGHT)
                        }
                        gameState.onCellClicked(row, col)
                    }
                }
            )

            // Frosted Pause Overlay when game is paused
            if (gameState.isPaused) {
                Box(
                    modifier = Modifier
                        .matchParentSize()
                        .clip(RoundedCornerShape(12.dp))
                        .background(colors.background.copy(alpha = 0.94f))
                        .clickable { gameState.isPaused = false },
                    contentAlignment = Alignment.Center
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center,
                        modifier = Modifier.padding(16.dp)
                    ) {
                        Text(text = "⏸", fontSize = if (boardSize < 260.dp) 32.sp else 44.sp)
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = "Game Paused",
                            fontSize = if (boardSize < 260.dp) 18.sp else 22.sp,
                            fontWeight = FontWeight.Bold,
                            color = colors.textGivenValue
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = "Board hidden while clock is stopped.",
                            fontSize = 12.sp,
                            color = colors.keypadButtonContent.copy(alpha = 0.7f),
                            textAlign = TextAlign.Center
                        )
                        Spacer(modifier = Modifier.height(12.dp))
                        Button(
                            onClick = { gameState.isPaused = false },
                            shape = RoundedCornerShape(8.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = colors.activeModeBackground,
                                contentColor = getContrastingContentColor(colors.activeModeBackground)
                            )
                        ) {
                            Text(
                                text = "Resume",
                                fontWeight = FontWeight.Bold,
                                fontSize = 14.sp
                            )
                        }
                    }
                }
            }
        }
    }
}

