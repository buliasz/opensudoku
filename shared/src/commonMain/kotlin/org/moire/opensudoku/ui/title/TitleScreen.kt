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

package org.moire.opensudoku.ui.title

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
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
import org.moire.opensudoku.ui.common.OpenSudokuTopBar
import org.moire.opensudoku.ui.theme.LocalSudokuColors

@Composable
fun TitleScreen(
    onContinueClicked: () -> Unit,
    onRandomClicked: () -> Unit,
    onRandomFilterClicked: (() -> Unit)? = null,
    onFoldersClicked: () -> Unit,
    onSettingsClicked: () -> Unit,
    onAboutClicked: () -> Unit,
    hasResumePuzzle: Boolean = false,
    resumePuzzleTitle: String? = null,
    modifier: Modifier = Modifier
) {
    val colors = LocalSudokuColors.current

    Scaffold(
        modifier = modifier.fillMaxSize(),
        containerColor = colors.background,
        topBar = {
            OpenSudokuTopBar(
                title = "OpenSudoku",
                onSettingsClicked = onSettingsClicked,
                actions = {
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(8.dp))
                            .clickable { onAboutClicked() }
                            .padding(horizontal = 10.dp, vertical = 6.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(text = "ℹ️", fontSize = 18.sp)
                    }
                }
            )
        }
    ) { paddingValues ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues)
                .padding(horizontal = 24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            // Brand Logo / Icon Representation
            Box(
                modifier = Modifier
                    .size(100.dp)
                    .clip(RoundedCornerShape(20.dp))
                    .background(colors.keypadButtonBackground)
                    .border(2.dp, colors.cellSelectedBorder, RoundedCornerShape(20.dp)),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = "9",
                    fontSize = 54.sp,
                    fontWeight = FontWeight.ExtraBold,
                    color = colors.cellSelectedBorder
                )
            }

            Spacer(modifier = Modifier.height(16.dp))

            Text(
                text = "OpenSudoku",
                fontSize = 28.sp,
                fontWeight = FontWeight.Bold,
                color = colors.textGivenValue
            )

            Text(
                text = "Clean, open-source Sudoku",
                fontSize = 14.sp,
                color = colors.keypadButtonContent.copy(alpha = 0.7f)
            )

            Spacer(modifier = Modifier.height(48.dp))

            // Action Buttons
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                if (hasResumePuzzle) {
                    TitleActionButton(
                        title = "▶  Continue Game",
                        subtitle = resumePuzzleTitle ?: "Resume your last puzzle",
                        isPrimary = true,
                        onClick = onContinueClicked
                    )
                }

                TitleActionButton(
                    title = "🎲  Play Random Puzzle",
                    subtitle = "Jump into a puzzle matching your filters",
                    isPrimary = !hasResumePuzzle,
                    onClick = onRandomClicked,
                    trailingIcon = onRandomFilterClicked?.let { onClickFilter ->
                        {
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(8.dp))
                                    .clickable { onClickFilter() }
                                    .padding(8.dp)
                            ) {
                                Text(text = "⚙️", fontSize = 18.sp)
                            }
                        }
                    }
                )

                TitleActionButton(
                    title = "📂  Puzzle Packs",
                    subtitle = "Browse Easy, Medium, Hard folders",
                    isPrimary = false,
                    onClick = onFoldersClicked
                )
            }
        }
    }
}

@Composable
private fun TitleActionButton(
    title: String,
    subtitle: String,
    isPrimary: Boolean,
    onClick: () -> Unit,
    trailingIcon: (@Composable () -> Unit)? = null
) {
    val colors = LocalSudokuColors.current

    val bg = if (isPrimary) {
        colors.cellSelectedBorder
    } else {
        colors.keypadButtonBackground
    }

    val textCol = if (isPrimary) {
        Color.White
    } else {
        colors.keypadButtonContent
    }

    val subTextCol = if (isPrimary) {
        Color.White.copy(alpha = 0.8f)
    } else {
        colors.keypadButtonContent.copy(alpha = 0.65f)
    }

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .background(bg)
            .clickable(onClick = onClick)
            .padding(horizontal = 20.dp, vertical = 16.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    fontSize = 17.sp,
                    fontWeight = FontWeight.Bold,
                    color = textCol
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = subtitle,
                    fontSize = 12.sp,
                    color = subTextCol
                )
            }
            if (trailingIcon != null) {
                trailingIcon()
            }
        }
    }
}
