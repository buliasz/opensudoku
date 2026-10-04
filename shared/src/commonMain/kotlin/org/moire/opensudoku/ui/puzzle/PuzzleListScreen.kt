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

package org.moire.opensudoku.ui.puzzle

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import org.moire.opensudoku.game.SudokuGame
import org.moire.opensudoku.ui.common.OpenSudokuTopBar
import org.moire.opensudoku.ui.theme.LocalSudokuColors

@Composable
fun PuzzleListScreen(
    folderName: String,
    puzzles: List<SudokuGame>,
    onPuzzleClicked: (Long) -> Unit,
    onNavigateBack: () -> Unit,
    onSettingsClicked: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = LocalSudokuColors.current

    Scaffold(
        modifier = modifier.fillMaxSize(),
        containerColor = colors.background,
        topBar = {
            OpenSudokuTopBar(
                title = folderName,
                onNavigateBack = onNavigateBack,
                onSettingsClicked = onSettingsClicked
            )
        }
    ) { paddingValues ->
        if (puzzles.isEmpty()) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(paddingValues),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = "No puzzles in this folder.",
                    color = colors.keypadButtonContent.copy(alpha = 0.6f),
                    fontSize = 16.sp
                )
            }
        } else {
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(paddingValues),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                items(puzzles, key = { it.id }) { game ->
                    PuzzleRow(
                        game = game,
                        onClick = { onPuzzleClicked(game.id) }
                    )
                }
            }
        }
    }
}

@Composable
private fun PuzzleRow(
    game: SudokuGame,
    onClick: () -> Unit
) {
    val colors = LocalSudokuColors.current
    val totalSeconds = game.playingDuration / 1000L
    val minutes = totalSeconds / 60
    val seconds = totalSeconds % 60
    val timeFormatted = "${minutes.toString().padStart(2, '0')}:${seconds.toString().padStart(2, '0')}"

    val (badgeText, badgeBg, badgeTextColor) = when (game.state) {
        SudokuGame.GAME_STATE_COMPLETED -> {
            Triple("✓ Solved ($timeFormatted)", Color(0xFF2E7D32), Color.White)
        }
        SudokuGame.GAME_STATE_PLAYING -> {
            Triple("⏱ $timeFormatted", colors.cellSelectedBorder, Color.White)
        }
        else -> {
            Triple("Not Started", colors.background, colors.keypadButtonContent.copy(alpha = 0.7f))
        }
    }

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(10.dp))
            .background(colors.keypadButtonBackground)
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 14.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column {
                Text(
                    text = "Puzzle #${game.id}",
                    fontSize = 16.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = colors.textGivenValue
                )
                if ((game.mistakeCounter ?: 0) > 0 || (game.hintUsage ?: 0) > 0) {
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = "Mistakes: ${game.mistakeCounter ?: 0}  •  Hints: ${game.hintUsage ?: 0}",
                        fontSize = 11.sp,
                        color = colors.keypadButtonContent.copy(alpha = 0.6f)
                    )
                }
            }

            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(6.dp))
                    .background(badgeBg)
                    .padding(horizontal = 10.dp, vertical = 5.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = badgeText,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold,
                    color = badgeTextColor
                )
            }
        }
    }
}
