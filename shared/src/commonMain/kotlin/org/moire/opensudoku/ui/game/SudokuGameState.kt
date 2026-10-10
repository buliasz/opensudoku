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

package org.moire.opensudoku.ui.game

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import org.moire.opensudoku.game.Cell
import org.moire.opensudoku.game.CellMarks
import org.moire.opensudoku.game.HintHighlight
import org.moire.opensudoku.game.NextStepHint
import org.moire.opensudoku.game.SudokuGame
import org.moire.opensudoku.game.nextstep.DefaultStringResolver
import org.moire.opensudoku.game.nextstep.HintLevels
import org.moire.opensudoku.game.nextstep.NextStep
import org.moire.opensudoku.game.nextstep.NextStepStates
import org.moire.opensudoku.game.nextstep.StrategyIds
import org.moire.opensudoku.gui.settings.InputMethodMode
import org.moire.opensudoku.gui.settings.WrongValueHighlightMode
import org.moire.opensudoku.ui.board.shouldHighlightAsInvalid
import org.moire.opensudoku.ui.control.SudokuEditMode

data class PendingOverwrite(
    val cell: Cell,
    val value: Int
)

class SudokuGameState(
    val game: SudokuGame,
    val title: String = "Sudoku",
    val folderName: String = "",
    initialInputMethod: InputMethodMode = InputMethodMode.CONTROL_PANEL,
    initialHighlightWrongValues: WrongValueHighlightMode = WrongValueHighlightMode.INDIRECT
) {
    var selectedRow by mutableStateOf(-1)
    var selectedCol by mutableStateOf(-1)
    var editMode by mutableStateOf(SudokuEditMode.VALUE)
    var inputMethod by mutableStateOf(initialInputMethod)
    var selectedKeypadDigit by mutableStateOf(0)
    var showPopupDial by mutableStateOf(false)
    var isPaused by mutableStateOf(false)
    var boardVersion by mutableStateOf(0)
    var isCompleted by mutableStateOf(game.board.isSolved)
    var highlightWrongValues by mutableStateOf(initialHighlightWrongValues)
    var pendingOverwrite by mutableStateOf<PendingOverwrite?>(null)

    var onStateChanged: (() -> Unit)? = null

    fun shouldConfirmOverwrite(cell: Cell, value: Int): Boolean {
        if (value == 0 || cell.value == 0 || cell.value == value || game.board.isEditMode || !cell.isEditable) {
            return false
        }
        val isInvalid = shouldHighlightAsInvalid(cell, game.board, highlightWrongValues)
        return !isInvalid
    }

    fun confirmOverwrite() {
        val overwrite = pendingOverwrite ?: return
        pendingOverwrite = null
        game.setCellValue(overwrite.cell, overwrite.value, isManual = true)
        boardVersion++
        isCompleted = game.board.isSolved
        onStateChanged?.invoke()
    }

    fun cancelOverwrite() {
        pendingOverwrite = null
    }

    init {
        if (game.state == SudokuGame.GAME_STATE_NOT_STARTED) {
            game.start()
        } else if (game.state == SudokuGame.GAME_STATE_PLAYING) {
            game.resume()
        }
    }

    val selectedCell: Cell?
        get() = if (selectedRow in 0..8 && selectedCol in 0..8) game.board.getCell(selectedRow, selectedCol) else null

    val highlightedValue: Int
        get() {
            return when (inputMethod) {
                InputMethodMode.INSERT_ON_TAP -> selectedKeypadDigit
                InputMethodMode.POPUP_DIAL -> selectedKeypadDigit
                InputMethodMode.CONTROL_PANEL -> selectedCell?.value ?: 0
            }
        }

    val digitsPlacedCount: Map<Int, Int>
        get() {
            boardVersion
            return (1..9).associateWith { game.board.valuesUseCount[it] }
        }

    val canUndo: Boolean
        get() {
            boardVersion
            return game.hasSomethingToUndo()
        }

    val hasCheckpoint: Boolean
        get() {
            boardVersion
            return game.hasUndoCheckpoint()
        }

    val givensCount: Int
        get() = (0..8).sumOf { r -> (0..8).count { c -> !game.board.getCell(r, c).isEditable } }

    val filledCellsCount: Int
        get() = (0..8).sumOf { r -> (0..8).count { c -> game.board.getCell(r, c).value != 0 } }

    val mistakesCount: Int?
        get() {
            boardVersion
            return game.mistakeCounter
        }

    val elapsedSeconds: Long
        get() {
            boardVersion
            return game.playingDuration / 1000L
        }

    fun tick() {
        boardVersion++
    }

    fun pause() {
        pendingOverwrite = null
        game.pause()
        boardVersion++
        onStateChanged?.invoke()
    }

    fun resume() {
        game.resume()
        boardVersion++
    }

    fun selectCell(row: Int, col: Int) {
        pendingOverwrite = null
        selectedRow = row
        selectedCol = col
        if (row in 0..8 && col in 0..8) {
            val cell = game.board.getCell(row, col)
            if (cell.value != 0 && (editMode == SudokuEditMode.CORNER_NOTE || editMode == SudokuEditMode.CENTER_NOTE)) {
                if (inputMethod == InputMethodMode.CONTROL_PANEL || inputMethod == InputMethodMode.POPUP_DIAL) {
                    editMode = SudokuEditMode.VALUE
                }
            }
        }
    }

    fun onCellClicked(row: Int, col: Int) {
        if (isPaused) return
        val cell = game.board.getCell(row, col)

        when (inputMethod) {
            InputMethodMode.CONTROL_PANEL -> {
                selectCell(row, col)
            }
            InputMethodMode.INSERT_ON_TAP -> {
                val isPencilMarksEnabled = editMode == SudokuEditMode.CORNER_NOTE || editMode == SudokuEditMode.CENTER_NOTE
                if (isPencilMarksEnabled && cell.value != 0) {
                    return
                }
                if (!cell.isEditable && !game.board.isEditMode) {
                    // Bidirectional selection: tapping a given selects that number for stamping (or deselects if already selected)
                    selectCell(row, col)
                    clearHintHighlights()
                    selectedKeypadDigit = if (selectedKeypadDigit == cell.value) 0 else cell.value
                } else {
                    selectCell(row, col)
                    if (selectedKeypadDigit in 1..9) {
                        clearHintHighlights()
                        when (editMode) {
                            SudokuEditMode.VALUE -> {
                                val newVal = if (cell.value == selectedKeypadDigit) 0 else selectedKeypadDigit
                                if (shouldConfirmOverwrite(cell, newVal)) {
                                    pendingOverwrite = PendingOverwrite(cell, newVal)
                                    return
                                }
                                game.setCellValue(cell, newVal, isManual = true)
                            }
                            SudokuEditMode.CORNER_NOTE -> {
                                val newMarks = cell.primaryMarks.toggleNumber(selectedKeypadDigit)
                                game.setCellPrimaryMarks(cell, newMarks, isManual = true)
                            }
                            SudokuEditMode.CENTER_NOTE -> {
                                val newMarks = cell.secondaryMarks.toggleNumber(selectedKeypadDigit)
                                game.setCellSecondaryMarks(cell, newMarks, isManual = true)
                            }
                            SudokuEditMode.COLOR -> {
                                setCellColor(selectedKeypadDigit)
                                return
                            }
                        }
                        boardVersion++
                        isCompleted = game.board.isSolved
                        onStateChanged?.invoke()
                    } else if (selectedKeypadDigit == 0) {
                        eraseSelectedCell()
                    }
                }
            }
            InputMethodMode.POPUP_DIAL -> {
                selectCell(row, col)
                if (cell.isEditable || game.board.isEditMode) {
                    if (cell.value != 0 && (editMode == SudokuEditMode.CORNER_NOTE || editMode == SudokuEditMode.CENTER_NOTE)) {
                        editMode = SudokuEditMode.VALUE
                    }
                    showPopupDial = true
                } else if (cell.value != 0) {
                    clearHintHighlights()
                    selectedKeypadDigit = if (selectedKeypadDigit == cell.value) 0 else cell.value
                }
            }
        }
    }

    fun onKeypadDigitClicked(digit: Int) {
        if (isPaused) return
        clearHintHighlights()
        when (inputMethod) {
            InputMethodMode.CONTROL_PANEL -> {
                inputDigit(digit)
            }
            InputMethodMode.INSERT_ON_TAP -> {
                selectedKeypadDigit = if (selectedKeypadDigit == digit) 0 else digit
            }
            InputMethodMode.POPUP_DIAL -> {
                selectedKeypadDigit = if (selectedKeypadDigit == digit) 0 else digit
            }
        }
    }

    fun cycleInputMethod(): InputMethodMode {
        pendingOverwrite = null
        inputMethod = inputMethod.next()
        selectedKeypadDigit = 0
        if (inputMethod == InputMethodMode.CONTROL_PANEL || inputMethod == InputMethodMode.POPUP_DIAL) {
            val cell = selectedCell
            if (cell != null && cell.value != 0 && (editMode == SudokuEditMode.CORNER_NOTE || editMode == SudokuEditMode.CENTER_NOTE)) {
                editMode = SudokuEditMode.VALUE
            }
        }
        return inputMethod
    }

    fun inputDigit(digit: Int) {
        clearHintHighlights()
        val cell = selectedCell ?: return
        if (!cell.isEditable && !game.board.isEditMode) return

        when (editMode) {
            SudokuEditMode.VALUE -> {
                val newVal = if (cell.value == digit) 0 else digit
                if (shouldConfirmOverwrite(cell, newVal)) {
                    pendingOverwrite = PendingOverwrite(cell, newVal)
                    showPopupDial = false
                    return
                }
                game.setCellValue(cell, newVal, isManual = true)
            }
            SudokuEditMode.CORNER_NOTE -> {
                val newMarks = cell.primaryMarks.toggleNumber(digit)
                game.setCellPrimaryMarks(cell, newMarks, isManual = true)
            }
            SudokuEditMode.CENTER_NOTE -> {
                val newMarks = cell.secondaryMarks.toggleNumber(digit)
                game.setCellSecondaryMarks(cell, newMarks, isManual = true)
            }
            SudokuEditMode.COLOR -> {
                setCellColor(digit)
                return
            }
        }
        boardVersion++
        isCompleted = game.board.isSolved
        onStateChanged?.invoke()
    }

    fun eraseSelectedCell() {
        pendingOverwrite = null
        clearHintHighlights()
        val cell = selectedCell ?: return
        if (!cell.isEditable && !game.board.isEditMode) return

        if (editMode == SudokuEditMode.COLOR) {
            if (cell.color != 0) {
                game.setCellColor(cell, 0, isManual = true)
                boardVersion++
                onStateChanged?.invoke()
            }
            return
        }

        if (cell.value != 0) {
            game.setCellValue(cell, 0, isManual = true)
        } else {
            game.setCellPrimaryMarks(cell, CellMarks.EMPTY, isManual = true)
            game.setCellSecondaryMarks(cell, CellMarks.EMPTY, isManual = true)
        }
        boardVersion++
        isCompleted = game.board.isSolved
        onStateChanged?.invoke()
    }

    fun undo() {
        pendingOverwrite = null
        clearHintHighlights()
        val undone = game.undo()
        if (undone != null) {
            selectedRow = undone.rowIndex
            selectedCol = undone.columnIndex
        }
        boardVersion++
        isCompleted = game.board.isSolved
        onStateChanged?.invoke()
    }

    private var lastHintSignature: String = ""
    private var lastHintLevel: HintLevels = HintLevels.LEVEL1

    fun findNextStepHint(hintLevel: HintLevels = HintLevels.LEVEL1): NextStep {
        val nextStep = NextStepHint(DefaultStringResolver, game.board, hintLevel).getNextStepHint()
        if (nextStep.nextStepState == NextStepStates.STEP_FOUND) {
            val signature = nextStep.getNextStepSignature()
            var currentUsage = game.hintUsage ?: 0
            if (signature == lastHintSignature) {
                if (hintLevel.getHintUsageValue() > lastHintLevel.getHintUsageValue()) {
                    currentUsage += (hintLevel.getHintUsageValue() - lastHintLevel.getHintUsageValue())
                    lastHintLevel = hintLevel
                }
            } else {
                currentUsage += hintLevel.getHintUsageValue()
                lastHintLevel = hintLevel
                lastHintSignature = signature
            }
            game.hintUsage = currentUsage
            applyHintHighlights(nextStep.cellsToHighlight)
            onStateChanged?.invoke()
        } else {
            lastHintLevel = HintLevels.LEVEL1
            lastHintSignature = ""
            clearHintHighlights()
        }
        return nextStep
    }

    fun applyHintHighlights(cellsToHighlight: Map<HintHighlight, List<Pair<Int, Int>>>) {
        clearHintHighlights()
        cellsToHighlight.forEach { (highlight, cellList) ->
            cellList.forEach { (r, c) ->
                game.board.getCell(r, c).hintHighlight = highlight
            }
        }
        cellsToHighlight[HintHighlight.TARGET]?.firstOrNull()?.let { (r, c) ->
            selectedRow = r
            selectedCol = c
        }
        boardVersion++
    }

    fun clearHintHighlights() {
        var changed = false
        for (r in 0..8) {
            for (c in 0..8) {
                val cell = game.board.getCell(r, c)
                if (cell.hintHighlight != HintHighlight.NONE) {
                    cell.hintHighlight = HintHighlight.NONE
                    changed = true
                }
            }
        }
        if (changed) boardVersion++
    }

    fun setCellColor(colorIndex: Int) {
        clearHintHighlights()
        val cell = selectedCell ?: return
        if (cell.isEditable || game.board.isEditMode) {
            val newColor = if (cell.color == colorIndex) 0 else colorIndex
            game.setCellColor(cell, newColor, isManual = true)
            boardVersion++
            onStateChanged?.invoke()
        }
    }

    fun applyNextStep(nextStep: NextStep) {
        for ((value, cells) in nextStep.nextStepActionSetValues) {
            for (cell in cells) {
                game.setCellValue(cell, value, isManual = true)
                selectedRow = cell.rowIndex
                selectedCol = cell.columnIndex
            }
        }
        for ((candidate, cells) in nextStep.nextStepActionRemoveCandidates) {
            for (cell in cells) {
                game.removeNumberFromCellPrimaryMarks(cell, candidate, isManual = true)
            }
        }
        if (nextStep.nextStepActionSetValues.isEmpty() && nextStep.nextStepActionRemoveCandidates.isEmpty()) {
            solveSelectedCell()
        }
        clearHintHighlights()
        boardVersion++
        isCompleted = game.board.isSolved
        onStateChanged?.invoke()
    }

    fun requestHint() {
        solveSelectedCell()
    }

    fun solveSelectedCell() {
        clearHintHighlights()
        val targetCell = selectedCell?.takeIf { it.isEditable && it.value == 0 } ?: run {
            (0..8).flatMap { r -> (0..8).map { c -> game.board.getCell(r, c) } }
                .firstOrNull { it.isEditable && it.value == 0 }
        }
        if (targetCell != null) {
            game.solveCell(targetCell)
            selectedRow = targetCell.rowIndex
            selectedCol = targetCell.columnIndex
            boardVersion++
            isCompleted = game.board.isSolved
            onStateChanged?.invoke()
        }
    }

    fun clearAllMarks() {
        clearHintHighlights()
        game.clearAllMarksManual()
        boardVersion++
        onStateChanged?.invoke()
    }

    fun clearPrimaryMarks() {
        clearHintHighlights()
        game.clearAllPrimaryMarksManual()
        boardVersion++
        onStateChanged?.invoke()
    }

    fun clearSecondaryMarks() {
        clearHintHighlights()
        game.clearAllSecondaryMarksManual()
        boardVersion++
        onStateChanged?.invoke()
    }

    fun fillInValidMarks() {
        clearHintHighlights()
        game.fillInMarksManual()
        boardVersion++
        onStateChanged?.invoke()
    }

    fun fillInAllMarks() {
        clearHintHighlights()
        game.fillInMarksWithAllValuesManual()
        boardVersion++
        onStateChanged?.invoke()
    }

    fun setCheckpoint() {
        game.setUndoCheckpoint()
        boardVersion++
        onStateChanged?.invoke()
    }

    fun undoToCheckpoint() {
        clearHintHighlights()
        game.undoToCheckpoint()
        boardVersion++
        isCompleted = game.board.isSolved
        onStateChanged?.invoke()
    }

    fun undoToBeforeMistake() {
        clearHintHighlights()
        game.undoToBeforeMistake()
        boardVersion++
        isCompleted = game.board.isSolved
        onStateChanged?.invoke()
    }

    fun solvePuzzle() {
        clearHintHighlights()
        game.solve()
        boardVersion++
        isCompleted = game.board.isSolved
        onStateChanged?.invoke()
    }

    fun reset() {
        pendingOverwrite = null
        clearHintHighlights()
        game.reset()
        game.start()
        boardVersion++
        isCompleted = false
        onStateChanged?.invoke()
    }

    fun restart() {
        reset()
    }
}
