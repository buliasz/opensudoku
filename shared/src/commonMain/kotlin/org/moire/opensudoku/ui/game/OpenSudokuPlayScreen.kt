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
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import org.moire.opensudoku.ui.board.SudokuBoardCanvas
import org.moire.opensudoku.ui.control.SudokuControls
import org.moire.opensudoku.ui.control.SudokuHeader
import org.moire.opensudoku.ui.control.SudokuKeypad
import org.moire.opensudoku.ui.theme.LocalSudokuColors

@Composable
fun OpenSudokuPlayScreen(
    gameState: SudokuGameState,
    modifier: Modifier = Modifier,
    showTime: Boolean = true,
    showMistakes: Boolean = true,
    showNumberTotals: Boolean = false,
    onNavigateBack: () -> Unit = {},
    onSettingsClicked: (() -> Unit)? = null
) {
    val colors = LocalSudokuColors.current

    Scaffold(
        modifier = modifier.fillMaxSize(),
        containerColor = colors.background
    ) { paddingValues ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues)
                .padding(horizontal = 8.dp),
            verticalArrangement = Arrangement.SpaceBetween,
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            // Header with timer & mistake counter
            SudokuHeader(
                title = gameState.title,
                elapsedSeconds = gameState.elapsedSeconds,
                mistakesCount = gameState.mistakesCount,
                isPaused = gameState.isPaused,
                showTime = showTime,
                showMistakes = showMistakes,
                onNavigateBack = onNavigateBack,
                onSettingsClicked = onSettingsClicked,
                onPauseToggleClicked = { gameState.isPaused = !gameState.isPaused }
            )

            // Interactive Sudoku Board
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f, fill = false)
                    .padding(vertical = 4.dp),
                contentAlignment = Alignment.Center
            ) {
                SudokuBoardCanvas(
                    board = gameState.game.board,
                    selectedRow = gameState.selectedRow,
                    selectedCol = gameState.selectedCol,
                    highlightedValue = gameState.highlightedValue,
                    onCellClicked = { row, col ->
                        gameState.selectCell(row, col)
                    }
                )
            }

            // Controls & Keypad section
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 8.dp)
            ) {
                SudokuControls(
                    editMode = gameState.editMode,
                    canUndo = gameState.canUndo,
                    onEditModeChanged = { newMode -> gameState.editMode = newMode },
                    onUndoClicked = { gameState.undo() },
                    onEraseClicked = { gameState.eraseSelectedCell() },
                    onHintClicked = { gameState.requestHint() }
                )

                Spacer(modifier = Modifier.height(4.dp))

                SudokuKeypad(
                    digitsPlacedCount = gameState.digitsPlacedCount,
                    showDigitCount = showNumberTotals,
                    highlightedDigit = gameState.highlightedValue,
                    onDigitClicked = { digit -> gameState.inputDigit(digit) }
                )
            }
        }

        // Victory Dialog
        if (gameState.isCompleted) {
            AlertDialog(
                onDismissRequest = { },
                title = { Text("🎉 Puzzle Solved!") },
                text = {
                    Text(
                        "Congratulations! You completed the puzzle in " +
                                "${gameState.elapsedSeconds / 60}m ${gameState.elapsedSeconds % 60}s."
                    )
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
}
