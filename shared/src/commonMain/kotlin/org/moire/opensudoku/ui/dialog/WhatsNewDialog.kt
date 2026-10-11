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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import org.moire.opensudoku.OpenSudokuVersion
import org.moire.opensudoku.ui.theme.LocalSudokuColors
import org.moire.opensudoku.ui.theme.getContrastingContentColor

@Composable
fun WhatsNewDialog(
    onDismiss: () -> Unit
) {
    val colors = LocalSudokuColors.current
    val uriHandler = LocalUriHandler.current

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = colors.background,
        title = {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(
                    text = "📰",
                    fontSize = 22.sp
                )
                Text(
                    text = "What's New",
                    fontSize = 20.sp,
                    fontWeight = FontWeight.Bold,
                    color = colors.textGivenValue
                )
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(6.dp))
                        .background(colors.activeModeBackground.copy(alpha = 0.15f))
                        .padding(horizontal = 6.dp, vertical = 2.dp)
                ) {
                    Text(
                        text = "v${OpenSudokuVersion.VERSION_NAME}",
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        color = colors.activeModeBackground
                    )
                }
            }
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 420.dp)
                    .verticalScroll(rememberScrollState())
            ) {
                ReleaseNotesSection(
                    version = "5.0.0",
                    isLatest = true,
                    changes = listOf(
                        "Full native iOS platform support with Compose Multiplatform [Bart Uliasz]",
                        "Architectural migration of Android and iOS to a shared Kotlin Multiplatform (KMP) core [Bart Uliasz]",
                        "Unified SQLite database engine using SQLDelight with automatic schema migration [Bart Uliasz]",
                        "Redesigned virtual keypad matching Android 5×3 numpad layout with vector icons [Bart Uliasz]",
                        "Alternative input methods: Insert-on-tap (digit-first) and Pop-up dial [Bart Uliasz]",
                        "Primary and secondary pencil marks support with positional and corners-first modes [Bart Uliasz]",
                        "Native tactile haptics, completion sound chime, and non-modifiable clue dimming [Bart Uliasz]",
                        "Full suite of authentic light and dark color themes, including classic OpenSudoku teal palette [Bart Uliasz]",
                        "Interactive custom theme editor and cell background color tinting palette [Bart Uliasz]",
                        "Progressive hint stepping with multi-level strategy explanations [Rainer Popella, Bart Uliasz]",
                        "Difficulty rating details calculation with numeric rating score [Bart Uliasz, Rainer Popella]",
                        "SUID (Sudoku Unique ID) generator, validator, and clipboard copy/paste [Bart Uliasz]",
                        "Mistake counter, pause overlay mask, and checkpoint system [Bart Uliasz]",
                        "Background bulk puzzle folder importing with progress dialog and global duplicate prevention [Bart Uliasz]",
                        "Custom puzzle creation screen, solvability validation, and folder filtering/sorting [Bart Uliasz]",
                        "Native document picker, file association (.opensudoku, .sdm), and multi-format puzzle export [Bart Uliasz]",
                        "Comprehensive localization support across 25 languages [Bart Uliasz, Weblate contributors]"
                    )
                )

                Spacer(modifier = Modifier.height(16.dp))

                ReleaseNotesSection(
                    version = "4.11.3",
                    isLatest = false,
                    changes = listOf(
                        "Fix crash on 16 KB page size compatible devices [Bart Uliasz]"
                    )
                )

                Spacer(modifier = Modifier.height(16.dp))

                ReleaseNotesSection(
                    version = "4.11.2",
                    isLatest = false,
                    changes = listOf(
                        "Improvements to puzzle rating and strategy storage [Rainer Popella]",
                        "Translations updates [RainSlide]"
                    )
                )

                Spacer(modifier = Modifier.height(16.dp))

                ReleaseNotesSection(
                    version = "4.11.1",
                    isLatest = false,
                    changes = listOf(
                        "Edge-to-edge layout updates for Play Console requirements [Bart Uliasz]",
                        "Translations updates [Andreas Pettersson, Bart Uliasz, bittin, Muha Aliss, RainSlide]"
                    )
                )

                Spacer(modifier = Modifier.height(16.dp))

                ReleaseNotesSection(
                    version = "4.11.0",
                    isLatest = false,
                    changes = listOf(
                        "New \"Hint\" strategies: SDC (Sue de Coq) Type 1 and Type 2 [Rainer Popella]",
                        "New 'Sort puzzles by rating' feature [Rainer Popella]",
                        "Translations updates [Andreas Pettersson, Bart Uliasz, bittin, hamburger2048, Laur, Rainer Popella]"
                    )
                )

                Spacer(modifier = Modifier.height(16.dp))

                ReleaseNotesSection(
                    version = "4.10.0",
                    isLatest = false,
                    changes = listOf(
                        "New 'Validate pencil marks' feature to highlight clearly invalid marks [Bart Uliasz]",
                        "Fix multiple landscape visibility issues (board and keypad) [Bart Uliasz]",
                        "Improve edge-to-edge compliance and fix UI overlaps [Bart Uliasz]",
                        "Improve theme selection UI and primary color preview in custom themes [Bart Uliasz]",
                        "Fix App Not Responding issues during batch undo operations [Bart Uliasz]",
                        "Performance optimizations [Bart Uliasz]",
                        "Translations updates [Bart Uliasz, Michalis, hamburger2048]"
                    )
                )

                Spacer(modifier = Modifier.height(16.dp))

                ReleaseNotesSection(
                    version = "4.9.0",
                    isLatest = false,
                    changes = listOf(
                        "Experimental Puzzle Scanning feature improvements [Bart Uliasz]",
                        "New 'with mistakes' and 'with hints' filter options [Bart Uliasz]",
                        "Improved primary color selection for custom themes [Bart Uliasz]",
                        "Full edge-to-edge support for all major screens [Bart Uliasz]",
                        "Updated targetSdk to 37 [Bart Uliasz]",
                        "Translations updates [Bart Uliasz, Andreas Pettersson, hamburger2048]"
                    )
                )

                Spacer(modifier = Modifier.height(20.dp))

                Text(
                    text = "Full version of change log for previous versions is available in the CHANGELOG.md file online:",
                    fontSize = 12.sp,
                    color = colors.keypadButtonContent.copy(alpha = 0.7f),
                    lineHeight = 16.sp
                )

                Spacer(modifier = Modifier.height(6.dp))

                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(8.dp))
                        .background(colors.keypadButtonBackground)
                        .clickable {
                            uriHandler.openUri("https://gitlab.com/opensudoku/opensudoku/-/blob/master/CHANGELOG.md")
                        }
                        .padding(horizontal = 12.dp, vertical = 8.dp)
                ) {
                    Text(
                        text = "🌐  View Full Changelog Online",
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = colors.activeModeBackground
                    )
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text(
                    text = "OK",
                    fontWeight = FontWeight.Bold,
                    color = colors.activeModeBackground
                )
            }
        }
    )
}

@Composable
private fun ReleaseNotesSection(
    version: String,
    isLatest: Boolean,
    changes: List<String>
) {
    val colors = LocalSudokuColors.current

    Column(modifier = Modifier.fillMaxWidth()) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Text(
                text = version,
                fontSize = 15.sp,
                fontWeight = FontWeight.Bold,
                color = if (isLatest) colors.activeModeBackground else colors.textGivenValue
            )
            if (isLatest) {
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(4.dp))
                        .background(colors.activeModeBackground)
                        .padding(horizontal = 5.dp, vertical = 1.dp)
                ) {
                    Text(
                        text = "NEW",
                        fontSize = 9.sp,
                        fontWeight = FontWeight.ExtraBold,
                        color = getContrastingContentColor(colors.activeModeBackground)
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(6.dp))

        changes.forEach { change ->
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 2.dp),
                verticalAlignment = Alignment.Top
            ) {
                Text(
                    text = "•",
                    fontSize = 13.sp,
                    color = colors.keypadButtonContent.copy(alpha = 0.6f),
                    modifier = Modifier.width(14.dp)
                )
                Text(
                    text = change,
                    fontSize = 13.sp,
                    color = colors.keypadButtonContent,
                    lineHeight = 18.sp
                )
            }
        }
    }
}
