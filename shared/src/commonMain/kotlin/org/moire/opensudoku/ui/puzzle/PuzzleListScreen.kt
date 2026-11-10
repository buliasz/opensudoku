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
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Scaffold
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.delay
import org.moire.opensudoku.game.SudokuGame
import org.moire.opensudoku.game.io.ParsedPuzzle
import org.moire.opensudoku.game.io.SudokuImportExport
import org.moire.opensudoku.game.nextstep.DefaultStringResolver
import org.moire.opensudoku.ui.dialog.PuzzleDetailsDialog
import org.moire.opensudoku.game.nextstep.StrategyIds
import org.moire.opensudoku.game.nextstep.StrategyLevelIds
import org.moire.opensudoku.gui.settings.PuzzleSortOption
import org.moire.opensudoku.gui.settings.PuzzleStatusFilter
import org.moire.opensudoku.ui.common.OpenSudokuTopBar
import org.moire.opensudoku.ui.dialog.CopyToClipboardDialog
import org.moire.opensudoku.ui.dialog.EditUserNoteDialog
import org.moire.opensudoku.ui.dialog.PuzzleRatingDialog
import org.moire.opensudoku.ui.theme.LocalSudokuColors
import org.moire.opensudoku.ui.theme.getContrastingContentColor

@Composable
fun PuzzleListScreen(
    folderName: String,
    puzzles: List<SudokuGame>,
    isLoading: Boolean = false,
    initialSortOption: PuzzleSortOption = PuzzleSortOption.NUMBER_ASC,
    onSortOptionChanged: (PuzzleSortOption) -> Unit = {},
    initialStatusFilter: PuzzleStatusFilter = PuzzleStatusFilter.ALL,
    onStatusFilterChanged: (PuzzleStatusFilter) -> Unit = {},
    initialFilterWithMistakes: Boolean = false,
    onFilterWithMistakesChanged: (Boolean) -> Unit = {},
    initialFilterWithHints: Boolean = false,
    onFilterWithHintsChanged: (Boolean) -> Unit = {},
    showTime: Boolean = true,
    showMistakes: Boolean = true,
    onPuzzleClicked: (Long) -> Unit,
    onCreatePuzzle: () -> Unit = {},
    onEditPuzzle: (Long) -> Unit = {},
    onResetPuzzle: (Long) -> Unit = {},
    onDeletePuzzle: (Long) -> Unit = {},
    onExportFolder: () -> Unit = {},
    onExportPuzzle: (SudokuGame) -> Unit = {},
    onImportPuzzles: () -> Unit = {},
    onCopyPuzzle: (SudokuGame) -> Unit = {},
    onUpdatePuzzleRating: ((puzzleId: Long, level: Int, value: Int, strategies: Map<StrategyIds, Int>) -> Unit)? = null,
    onUpdatePuzzleSuid: ((puzzleId: Long, suid: String) -> Unit)? = null,
    onUpdateUserNote: ((puzzleId: Long, note: String) -> Unit)? = null,
    onResetFolder: (() -> Unit)? = null,
    onImportParsedPuzzles: ((List<ParsedPuzzle>) -> Unit)? = null,
    onScanPuzzle: (() -> Unit)? = null,
    onNavigateBack: () -> Unit,
    onSettingsClicked: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = LocalSudokuColors.current
    val clipboardManager = LocalClipboardManager.current

    var statusFilter by remember(initialStatusFilter) { mutableStateOf(initialStatusFilter) }
    var filterWithMistakes by remember(initialFilterWithMistakes) { mutableStateOf(initialFilterWithMistakes) }
    var filterWithHints by remember(initialFilterWithHints) { mutableStateOf(initialFilterWithHints) }

    var sortOption by remember(initialSortOption) { mutableStateOf(initialSortOption) }
    var showSortMenu by remember { mutableStateOf(false) }
    var showTopOptionsMenu by remember { mutableStateOf(false) }

    // Dialog & Feedback states
    var detailsPuzzle by remember { mutableStateOf<SudokuGame?>(null) }
    var resettingPuzzle by remember { mutableStateOf<SudokuGame?>(null) }
    var deletingPuzzle by remember { mutableStateOf<SudokuGame?>(null) }
    var ratingPuzzle by remember { mutableStateOf<SudokuGame?>(null) }
    var editingNotePuzzle by remember { mutableStateOf<SudokuGame?>(null) }
    var copyingPuzzle by remember { mutableStateOf<SudokuGame?>(null) }
    var showResetFolderDialog by remember { mutableStateOf(false) }
    var pasteAlertDialogMessage by remember { mutableStateOf<String?>(null) }
    var bannerMessage by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(bannerMessage) {
        if (bannerMessage != null) {
            delay(2000L)
            bannerMessage = null
        }
    }

    // Counts for filter chips
    val notStartedCount = remember(puzzles) { puzzles.count { it.state == SudokuGame.GAME_STATE_NOT_STARTED } }
    val playingCount = remember(puzzles) { puzzles.count { it.state == SudokuGame.GAME_STATE_PLAYING } }
    val solvedCount = remember(puzzles) { puzzles.count { it.state == SudokuGame.GAME_STATE_COMPLETED } }

    val filteredAndSortedPuzzles = remember(puzzles, statusFilter, filterWithMistakes, filterWithHints, sortOption) {
        val filtered = puzzles.filter { game ->
            val matchesStatus = when (statusFilter) {
                PuzzleStatusFilter.ALL -> true
                PuzzleStatusFilter.NOT_STARTED -> game.state == SudokuGame.GAME_STATE_NOT_STARTED
                PuzzleStatusFilter.PLAYING -> game.state == SudokuGame.GAME_STATE_PLAYING
                PuzzleStatusFilter.SOLVED -> game.state == SudokuGame.GAME_STATE_COMPLETED
            }
            val matchesMistakes = !filterWithMistakes || (game.mistakeCounter ?: 0) > 0
            val matchesHints = !filterWithHints || (game.hintUsage ?: 0) > 0
            matchesStatus && matchesMistakes && matchesHints
        }

        when (sortOption) {
            PuzzleSortOption.NUMBER_ASC -> filtered.sortedBy { it.id }
            PuzzleSortOption.NUMBER_DESC -> filtered.sortedByDescending { it.id }
            PuzzleSortOption.CREATED_ASC -> filtered.sortedBy { it.created }
            PuzzleSortOption.CREATED_DESC -> filtered.sortedByDescending { it.created }
            PuzzleSortOption.TIME_ASC -> filtered.sortedBy { it.playingDuration }
            PuzzleSortOption.TIME_DESC -> filtered.sortedByDescending { it.playingDuration }
            PuzzleSortOption.STATUS_SOLVED_FIRST -> filtered.sortedWith(
                compareByDescending<SudokuGame> { it.state == SudokuGame.GAME_STATE_COMPLETED }
                    .thenByDescending { it.state == SudokuGame.GAME_STATE_PLAYING }
                    .thenBy { it.id }
            )
            PuzzleSortOption.STATUS_UNSOLVED_FIRST -> filtered.sortedWith(
                compareBy<SudokuGame> { it.state == SudokuGame.GAME_STATE_COMPLETED }
                    .thenByDescending { it.state == SudokuGame.GAME_STATE_PLAYING }
                    .thenBy { it.id }
            )
            PuzzleSortOption.LAST_PLAYED_DESC -> filtered.sortedByDescending { it.lastPlayed }
            PuzzleSortOption.LAST_PLAYED_ASC -> filtered.sortedBy { it.lastPlayed }
            PuzzleSortOption.RATING_DESC -> filtered.sortedWith(
                compareByDescending<SudokuGame> { it.ratingLevel }
                    .thenByDescending { it.ratingValue }
                    .thenBy { it.id }
            )
            PuzzleSortOption.RATING_ASC -> filtered.sortedWith(
                compareBy<SudokuGame> { it.ratingLevel }
                    .thenBy { it.ratingValue }
                    .thenBy { it.id }
            )
        }
    }

    Scaffold(
        modifier = modifier.fillMaxSize(),
        containerColor = colors.background,
        topBar = {
            OpenSudokuTopBar(
                title = folderName,
                onNavigateBack = onNavigateBack,
                actions = {
                    Box {
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(8.dp))
                                .clickable { showSortMenu = true }
                                .padding(horizontal = 8.dp, vertical = 6.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(text = "⇅", fontSize = 18.sp, color = colors.keypadButtonContent)
                        }

                        DropdownMenu(
                            expanded = showSortMenu,
                            onDismissRequest = { showSortMenu = false }
                        ) {
                            DropdownMenuItem(
                                text = { Text("Puzzle # (Ascending)") },
                                onClick = {
                                    sortOption = PuzzleSortOption.NUMBER_ASC
                                    onSortOptionChanged(PuzzleSortOption.NUMBER_ASC)
                                    showSortMenu = false
                                }
                            )
                            DropdownMenuItem(
                                text = { Text("Puzzle # (Descending)") },
                                onClick = {
                                    sortOption = PuzzleSortOption.NUMBER_DESC
                                    onSortOptionChanged(PuzzleSortOption.NUMBER_DESC)
                                    showSortMenu = false
                                }
                            )
                            DropdownMenuItem(
                                text = { Text("Playing Time (Fastest)") },
                                onClick = {
                                    sortOption = PuzzleSortOption.TIME_ASC
                                    onSortOptionChanged(PuzzleSortOption.TIME_ASC)
                                    showSortMenu = false
                                }
                            )
                            DropdownMenuItem(
                                text = { Text("Playing Time (Longest)") },
                                onClick = {
                                    sortOption = PuzzleSortOption.TIME_DESC
                                    onSortOptionChanged(PuzzleSortOption.TIME_DESC)
                                    showSortMenu = false
                                }
                            )
                            DropdownMenuItem(
                                text = { Text("Recently Played") },
                                onClick = {
                                    sortOption = PuzzleSortOption.LAST_PLAYED_DESC
                                    onSortOptionChanged(PuzzleSortOption.LAST_PLAYED_DESC)
                                    showSortMenu = false
                                }
                            )
                            DropdownMenuItem(
                                text = { Text("Difficulty Rating (Highest First)") },
                                onClick = {
                                    sortOption = PuzzleSortOption.RATING_DESC
                                    onSortOptionChanged(PuzzleSortOption.RATING_DESC)
                                    showSortMenu = false
                                }
                            )
                            DropdownMenuItem(
                                text = { Text("Difficulty Rating (Lowest First)") },
                                onClick = {
                                    sortOption = PuzzleSortOption.RATING_ASC
                                    onSortOptionChanged(PuzzleSortOption.RATING_ASC)
                                    showSortMenu = false
                                }
                            )
                            DropdownMenuItem(
                                text = { Text("Solved Puzzles First") },
                                onClick = {
                                    sortOption = PuzzleSortOption.STATUS_SOLVED_FIRST
                                    onSortOptionChanged(PuzzleSortOption.STATUS_SOLVED_FIRST)
                                    showSortMenu = false
                                }
                            )
                            DropdownMenuItem(
                                text = { Text("Unsolved Puzzles First") },
                                onClick = {
                                    sortOption = PuzzleSortOption.STATUS_UNSOLVED_FIRST
                                    onSortOptionChanged(PuzzleSortOption.STATUS_UNSOLVED_FIRST)
                                    showSortMenu = false
                                }
                            )
                        }
                    }

                    // New Puzzle Button
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(8.dp))
                            .clickable { onCreatePuzzle() }
                            .padding(horizontal = 8.dp, vertical = 6.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(text = "＋", fontSize = 20.sp, fontWeight = FontWeight.Bold, color = colors.activeModeBackground)
                    }

                    // Settings Button
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(8.dp))
                            .clickable { onSettingsClicked() }
                            .padding(horizontal = 8.dp, vertical = 6.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = "⚙️",
                            fontSize = 18.sp
                        )
                    }

                    // Overflow Menu (Import / Export)
                    Box {
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(8.dp))
                                .clickable { showTopOptionsMenu = true }
                                .padding(horizontal = 8.dp, vertical = 6.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(text = "⋮", fontSize = 20.sp, fontWeight = FontWeight.Bold, color = colors.keypadButtonContent)
                        }

                        DropdownMenu(
                            expanded = showTopOptionsMenu,
                            onDismissRequest = { showTopOptionsMenu = false }
                        ) {
                            DropdownMenuItem(
                                text = { Text("📋  Paste Puzzle") },
                                onClick = {
                                    showTopOptionsMenu = false
                                    val clipText = clipboardManager.getText()?.text.orEmpty().trim()
                                    if (clipText.isEmpty()) {
                                        pasteAlertDialogMessage = "Clipboard is empty. Copy an 81-character puzzle string, SUID, or OpenSudoku puzzle to paste here."
                                    } else {
                                        val parsed = SudokuImportExport.parse(clipText)
                                        if (parsed.isEmpty()) {
                                            pasteAlertDialogMessage = "The clipboard does not contain a recognized puzzle string, SUID, or OpenSudoku format."
                                        } else {
                                            onImportParsedPuzzles?.invoke(parsed)
                                            bannerMessage = "✓ Pasted ${parsed.size} puzzle${if (parsed.size > 1) "s" else ""} from clipboard"
                                        }
                                    }
                                }
                            )
                            DropdownMenuItem(
                                text = { Text("📥  Import Puzzles") },
                                onClick = {
                                    showTopOptionsMenu = false
                                    onImportPuzzles()
                                }
                            )
                            if (onScanPuzzle != null) {
                                DropdownMenuItem(
                                    text = { Text("📷  Scan Puzzle") },
                                    onClick = {
                                        showTopOptionsMenu = false
                                        onScanPuzzle()
                                    }
                                )
                            }
                            DropdownMenuItem(
                                text = { Text("📤  Export Folder Puzzles") },
                                onClick = {
                                    showTopOptionsMenu = false
                                    onExportFolder()
                                }
                            )
                            HorizontalDivider(modifier = Modifier.padding(vertical = 4.dp))
                            DropdownMenuItem(
                                text = { Text("🔄  Reset All Puzzles", color = Color(0xFFD32F2F)) },
                                onClick = {
                                    showTopOptionsMenu = false
                                    showResetFolderDialog = true
                                }
                            )
                        }
                    }
                }
            )
        }
    ) { paddingValues ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues)
        ) {
            // Temporary feedback banner chip
            bannerMessage?.let { msg ->
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 4.dp, bottom = 2.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Box(
                        modifier = Modifier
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
            if (!isLoading) {
                // Horizontal Filter Chips Row
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState())
                        .padding(horizontal = 16.dp, vertical = 6.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    StatusChip(
                        label = "All (${puzzles.size})",
                        selected = statusFilter == PuzzleStatusFilter.ALL,
                        onClick = {
                            statusFilter = PuzzleStatusFilter.ALL
                            onStatusFilterChanged(PuzzleStatusFilter.ALL)
                        }
                    )
                    StatusChip(
                        label = "Not Started ($notStartedCount)",
                        selected = statusFilter == PuzzleStatusFilter.NOT_STARTED,
                        onClick = {
                            statusFilter = PuzzleStatusFilter.NOT_STARTED
                            onStatusFilterChanged(PuzzleStatusFilter.NOT_STARTED)
                        }
                    )
                    StatusChip(
                        label = "Playing ($playingCount)",
                        selected = statusFilter == PuzzleStatusFilter.PLAYING,
                        onClick = {
                            statusFilter = PuzzleStatusFilter.PLAYING
                            onStatusFilterChanged(PuzzleStatusFilter.PLAYING)
                        }
                    )
                    StatusChip(
                        label = "Solved ($solvedCount)",
                        selected = statusFilter == PuzzleStatusFilter.SOLVED,
                        onClick = {
                            statusFilter = PuzzleStatusFilter.SOLVED
                            onStatusFilterChanged(PuzzleStatusFilter.SOLVED)
                        }
                    )

                    // Optional refine toggles
                    StatusChip(
                        label = "With Mistakes",
                        selected = filterWithMistakes,
                        onClick = {
                            val next = !filterWithMistakes
                            filterWithMistakes = next
                            onFilterWithMistakesChanged(next)
                        }
                    )
                    StatusChip(
                        label = "With Hints",
                        selected = filterWithHints,
                        onClick = {
                            val next = !filterWithHints
                            filterWithHints = next
                            onFilterWithHintsChanged(next)
                        }
                    )
                }
            }

            if (isLoading) {
                Box(
                    modifier = Modifier.fillMaxSize(),
                    contentAlignment = Alignment.Center
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        CircularProgressIndicator(
                            color = colors.activeModeBackground
                        )
                        Text(
                            text = "Loading puzzles...",
                            fontSize = 14.sp,
                            color = colors.keypadButtonContent.copy(alpha = 0.7f)
                        )
                    }
                }
            } else if (filteredAndSortedPuzzles.isEmpty()) {
                Box(
                    modifier = Modifier.fillMaxSize(),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = if (puzzles.isEmpty()) "No puzzles in this folder." else "No puzzles match the current filter.",
                        color = colors.keypadButtonContent.copy(alpha = 0.6f),
                        fontSize = 15.sp
                    )
                }
            } else {
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    items(filteredAndSortedPuzzles, key = { it.id }) { game ->
                        PuzzleRow(
                            game = game,
                            showTime = showTime,
                            showMistakes = showMistakes,
                            onClick = { onPuzzleClicked(game.id) },
                            onShowDetails = { detailsPuzzle = game },
                            onEdit = { onEditPuzzle(game.id) },
                            onEditNote = { editingNotePuzzle = game },
                            onExport = { onExportPuzzle(game) },
                            onCopy = { copyingPuzzle = game },
                            onRate = { ratingPuzzle = game },
                            onReset = { resettingPuzzle = game },
                            onDelete = { deletingPuzzle = game }
                        )
                    }
                }
            }
        }
    }

    // --- DIALOGS ---

    // Puzzle Details Dialog
    detailsPuzzle?.let { game ->
        PuzzleDetailsDialog(
            game = game,
            folderName = folderName,
            title = "Puzzle #${game.id}",
            elapsedSeconds = game.playingDuration / 1000L,
            isActivelyPlaying = false,
            onDismiss = { detailsPuzzle = null },
            onEditNote = {
                detailsPuzzle = null
                editingNotePuzzle = game
            }
        )
    }

    // Edit User Note Dialog
    editingNotePuzzle?.let { game ->
        EditUserNoteDialog(
            initialNote = game.userNote,
            puzzleTitle = "Puzzle #${game.id}",
            onDismiss = { editingNotePuzzle = null },
            onSave = { newNote ->
                game.userNote = newNote
                onUpdateUserNote?.invoke(game.id, newNote)
                editingNotePuzzle = null
                bannerMessage = "✓ Note updated"
            }
        )
    }

    // Reset All Puzzles in Folder Confirmation Dialog
    if (showResetFolderDialog) {
        AlertDialog(
            onDismissRequest = { showResetFolderDialog = false },
            title = { Text("Reset Folder Progress") },
            text = {
                Text("Are you sure you want to reset all puzzles in '$folderName'? All completion records, pencil marks, and ongoing timers will be cleared.")
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        onResetFolder?.invoke()
                        showResetFolderDialog = false
                        bannerMessage = "✓ All puzzles in folder reset"
                    }
                ) {
                    Text("Reset All", color = Color(0xFFD32F2F))
                }
            },
            dismissButton = {
                TextButton(onClick = { showResetFolderDialog = false }) {
                    Text("Cancel")
                }
            }
        )
    }

    // Paste Alert Dialog
    pasteAlertDialogMessage?.let { msg ->
        AlertDialog(
            onDismissRequest = { pasteAlertDialogMessage = null },
            title = { Text("Paste Puzzle") },
            text = { Text(msg) },
            confirmButton = {
                TextButton(onClick = { pasteAlertDialogMessage = null }) {
                    Text("OK")
                }
            }
        )
    }

    // Reset Puzzle Confirmation Dialog
    resettingPuzzle?.let { game ->
        AlertDialog(
            onDismissRequest = { resettingPuzzle = null },
            title = { Text("Reset Puzzle #${game.id}") },
            text = {
                Text("Are you sure you want to reset this puzzle? All entered values, pencil marks, and elapsed play time will be cleared.")
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        onResetPuzzle(game.id)
                        resettingPuzzle = null
                    }
                ) {
                    Text("Reset", color = Color(0xFFD32F2F))
                }
            },
            dismissButton = {
                TextButton(onClick = { resettingPuzzle = null }) {
                    Text("Cancel")
                }
            }
        )
    }

    // Delete Puzzle Confirmation Dialog
    deletingPuzzle?.let { game ->
        AlertDialog(
            onDismissRequest = { deletingPuzzle = null },
            title = { Text("Delete Puzzle #${game.id}") },
            text = {
                Text("Are you sure you want to delete this puzzle from '$folderName'? This action cannot be undone.")
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        onDeletePuzzle(game.id)
                        deletingPuzzle = null
                    }
                ) {
                    Text("Delete", color = Color(0xFFD32F2F))
                }
            },
            dismissButton = {
                TextButton(onClick = { deletingPuzzle = null }) {
                    Text("Cancel")
                }
            }
        )
    }

    // Puzzle Rating Dialog
    ratingPuzzle?.let { game ->
        PuzzleRatingDialog(
            game = game,
            onDismiss = { ratingPuzzle = null },
            onApplyRating = { level, value, strategies ->
                onUpdatePuzzleRating?.invoke(game.id, level, value, strategies)
                ratingPuzzle = null
            }
        )
    }

    // Copy to Clipboard Dialog
    copyingPuzzle?.let { game ->
        CopyToClipboardDialog(
            game = game,
            onDismiss = { copyingPuzzle = null },
            onCopied = { msg ->
                copyingPuzzle = null
                bannerMessage = msg
            },
            onUpdatePuzzleSuid = onUpdatePuzzleSuid
        )
    }
}

@Composable
private fun StatusChip(
    label: String,
    selected: Boolean,
    onClick: () -> Unit
) {
    val colors = LocalSudokuColors.current

    FilterChip(
        selected = selected,
        onClick = onClick,
        label = {
            Text(
                text = label,
                fontSize = 12.sp,
                fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal
            )
        },
        colors = FilterChipDefaults.filterChipColors(
            containerColor = colors.keypadButtonBackground,
            labelColor = colors.textGivenValue,
            selectedContainerColor = colors.activeModeBackground,
            selectedLabelColor = getContrastingContentColor(colors.activeModeBackground)
        ),
        shape = RoundedCornerShape(16.dp)
    )
}

@Composable
private fun PuzzleRow(
    game: SudokuGame,
    showTime: Boolean = true,
    showMistakes: Boolean = true,
    onClick: () -> Unit,
    onShowDetails: () -> Unit = {},
    onEdit: () -> Unit = {},
    onEditNote: () -> Unit = {},
    onExport: () -> Unit = {},
    onCopy: () -> Unit = {},
    onRate: () -> Unit = {},
    onReset: () -> Unit,
    onDelete: () -> Unit
) {
    val colors = LocalSudokuColors.current
    var showMenu by remember { mutableStateOf(false) }

    val totalSeconds = game.playingDuration / 1000L
    val minutes = totalSeconds / 60
    val seconds = totalSeconds % 60
    val timeFormatted = "${minutes.toString().padStart(2, '0')}:${seconds.toString().padStart(2, '0')}"

    val (badgeText, badgeBg, badgeTextColor) = when (game.state) {
        SudokuGame.GAME_STATE_COMPLETED -> {
            val text = if (game.usedSolver()) "⚡ Solved (Solver)" else if (showTime) "✓ Solved ($timeFormatted)" else "✓ Solved"
            Triple(text, Color(0xFF2E7D32), Color.White)
        }
        SudokuGame.GAME_STATE_PLAYING -> {
            val text = if (game.usedSolver()) "⚡ Playing (Solver)" else if (showTime) "⏱ $timeFormatted" else "Playing"
            Triple(text, colors.activeModeBackground, getContrastingContentColor(colors.activeModeBackground))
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
            .padding(start = 16.dp, end = 8.dp, top = 12.dp, bottom = 12.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "Puzzle #${game.id}",
                    fontSize = 16.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = colors.textGivenValue
                )

                if (game.ratingLevel > 0) {
                    val levelEnum = StrategyLevelIds.getStrategyLevel(game.ratingLevel)
                    val levelColor = when (levelEnum) {
                        StrategyLevelIds.BASIC -> Color(0xFF2E7D32)
                        StrategyLevelIds.INTERMEDIATE -> Color(0xFF1976D2)
                        StrategyLevelIds.ADVANCED -> Color(0xFFE65100)
                        StrategyLevelIds.MASTER -> Color(0xFF6A1B9A)
                        else -> colors.activeModeBackground
                    }
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = "⭐ ${levelEnum.getStrategyLevelName(DefaultStringResolver)} (${game.ratingValue})",
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Medium,
                        color = levelColor
                    )
                }

                if (game.userNote.isNotBlank()) {
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = "📝 ${game.userNote}",
                        fontSize = 11.sp,
                        color = colors.keypadButtonContent.copy(alpha = 0.85f),
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                if (showMistakes && ((game.mistakeCounter ?: 0) > 0 || (game.hintUsage ?: 0) > 0)) {
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = "Mistakes: ${game.mistakeCounter ?: 0}  •  Hints: ${game.hintUsage ?: 0}",
                        fontSize = 11.sp,
                        color = colors.keypadButtonContent.copy(alpha = 0.6f)
                    )
                }
            }

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                // Status Badge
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

                // Context overflow button
                Box {
                    Box(
                        modifier = Modifier
                            .size(32.dp)
                            .clip(RoundedCornerShape(6.dp))
                            .clickable { showMenu = true },
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = "⋮",
                            fontSize = 18.sp,
                            fontWeight = FontWeight.Bold,
                            color = colors.keypadButtonContent.copy(alpha = 0.7f)
                        )
                    }

                    DropdownMenu(
                        expanded = showMenu,
                        onDismissRequest = { showMenu = false },
                        modifier = Modifier.heightIn(max = 320.dp)
                    ) {
                        DropdownMenuItem(
                            text = { Text("ℹ️  Puzzle Details") },
                            onClick = {
                                showMenu = false
                                onShowDetails()
                            }
                        )
                        DropdownMenuItem(
                            text = { Text("⭐  Difficulty Rating Details") },
                            onClick = {
                                showMenu = false
                                onRate()
                            }
                        )
                        DropdownMenuItem(
                            text = { Text("📝  Edit Note") },
                            onClick = {
                                showMenu = false
                                onEditNote()
                            }
                        )
                        DropdownMenuItem(
                            text = { Text("✏️  Edit Puzzle") },
                            onClick = {
                                showMenu = false
                                onEdit()
                            }
                        )
                        DropdownMenuItem(
                            text = { Text("📤  Export to File") },
                            onClick = {
                                showMenu = false
                                onExport()
                            }
                        )
                        DropdownMenuItem(
                            text = { Text("📋  Copy to Clipboard") },
                            onClick = {
                                showMenu = false
                                onCopy()
                            }
                        )
                        if (game.state != SudokuGame.GAME_STATE_NOT_STARTED) {
                            DropdownMenuItem(
                                text = { Text("🔄  Reset Puzzle") },
                                onClick = {
                                    showMenu = false
                                    onReset()
                                }
                            )
                        }
                        DropdownMenuItem(
                            text = { Text("🗑️  Delete Puzzle", color = Color(0xFFD32F2F)) },
                            onClick = {
                                showMenu = false
                                onDelete()
                            }
                        )
                    }
                }
            }
        }
    }
}
