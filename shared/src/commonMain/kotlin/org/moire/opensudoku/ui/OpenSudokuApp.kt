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

package org.moire.opensudoku.ui

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import org.moire.opensudoku.game.FolderInfo
import org.moire.opensudoku.game.SudokuBoard
import org.moire.opensudoku.game.SudokuGame
import org.moire.opensudoku.repository.SudokuRepository
import org.moire.opensudoku.settings.GameSettingsRepository
import org.moire.opensudoku.settings.THEME_AMOLED
import org.moire.opensudoku.settings.THEME_OPENSUDOKU
import org.moire.opensudoku.settings.UI_MODE_DARK
import org.moire.opensudoku.settings.UI_MODE_LIGHT
import org.moire.opensudoku.settings.UI_MODE_SYSTEM
import org.moire.opensudoku.ui.folder.FolderListScreen
import org.moire.opensudoku.ui.game.OpenSudokuPlayScreen
import org.moire.opensudoku.ui.game.SudokuGameState
import org.moire.opensudoku.ui.navigation.NavigationController
import org.moire.opensudoku.ui.navigation.Screen
import org.moire.opensudoku.ui.navigation.rememberNavigationController
import org.moire.opensudoku.ui.puzzle.PuzzleListScreen
import org.moire.opensudoku.ui.settings.AboutScreen
import org.moire.opensudoku.ui.settings.SettingsScreen
import org.moire.opensudoku.ui.theme.OpenSudokuTheme
import org.moire.opensudoku.ui.title.TitleScreen

private const val DEFAULT_PUZZLE = "052006000160900004049803620400000800083201590001000002097305240200009056000100970"

/**
 * Top-level root application Composable for OpenSudoku across all platforms.
 * Coordinates multi-screen navigation, database operations, and theme settings.
 */
@Composable
fun OpenSudokuApp(
    repository: SudokuRepository? = null,
    settingsRepository: GameSettingsRepository? = null,
    modifier: Modifier = Modifier,
    initialScreen: Screen = Screen.Title,
    darkTheme: Boolean = false
) {
    val navController = rememberNavigationController(initialScreen)
    var refreshTrigger by remember { mutableStateOf(0) }
    var settingsVersion by remember { mutableStateOf(0) }

    // Reactively resolve theme mode and active palette
    settingsVersion // read to trigger recomposition when settings change
    val systemDark = isSystemInDarkTheme()
    val uiMode = settingsRepository?.uiMode ?: UI_MODE_SYSTEM
    val isDark = when (uiMode) {
        UI_MODE_DARK -> true
        UI_MODE_LIGHT -> false
        else -> darkTheme || systemDark
    }

    val themeVariant = if (isDark) {
        settingsRepository?.darkTheme ?: THEME_AMOLED
    } else {
        settingsRepository?.theme ?: THEME_OPENSUDOKU
    }

    OpenSudokuTheme(darkTheme = isDark, themeVariant = themeVariant) {
        when (val screen = navController.currentScreen) {
            is Screen.Title -> {
                val lastPuzzleId = settingsRepository?.lastGamePuzzleId ?: 0L
                val hasResumePuzzle = lastPuzzleId > 0L && repository?.getPuzzle(lastPuzzleId) != null

                TitleScreen(
                    hasResumePuzzle = hasResumePuzzle,
                    resumePuzzleTitle = if (hasResumePuzzle) "Puzzle #$lastPuzzleId" else null,
                    onContinueClicked = {
                        val puzzleId = if (lastPuzzleId > 0L) lastPuzzleId else 1L
                        navController.navigateTo(Screen.Play(puzzleId))
                    },
                    onRandomClicked = {
                        val randomId = repository?.getRandomPuzzleId(
                            unsolved = true,
                            withMistakes = false,
                            withHints = false
                        ) ?: 1L
                        navController.navigateTo(Screen.Play(randomId))
                    },
                    onFoldersClicked = {
                        navController.navigateTo(Screen.FolderList)
                    },
                    onSettingsClicked = {
                        navController.navigateTo(Screen.Settings)
                    },
                    onAboutClicked = {
                        navController.navigateTo(Screen.About)
                    },
                    modifier = modifier
                )
            }

            is Screen.FolderList -> {
                val folders by produceState<List<FolderInfo>>(initialValue = emptyList(), repository, refreshTrigger) {
                    value = repository?.getFolderList(withCounts = true) ?: emptyList()
                }

                FolderListScreen(
                    folders = folders,
                    onFolderClicked = { folderId, folderName ->
                        navController.navigateTo(Screen.PuzzleList(folderId, folderName))
                    },
                    onAddFolder = { name ->
                        repository?.insertFolder(name)
                        refreshTrigger++
                    },
                    onRenameFolder = { folderId, newName ->
                        repository?.renameFolder(folderId, newName)
                        refreshTrigger++
                    },
                    onDeleteFolder = { folderId ->
                        repository?.deleteFolder(folderId)
                        refreshTrigger++
                    },
                    onResetFolder = { folderId ->
                        repository?.resetAllPuzzles(folderId)
                        refreshTrigger++
                    },
                    onNavigateBack = {
                        navController.popBackStack()
                    },
                    onSettingsClicked = {
                        navController.navigateTo(Screen.Settings)
                    },
                    modifier = modifier
                )
            }

            is Screen.PuzzleList -> {
                val puzzles by produceState<List<SudokuGame>>(initialValue = emptyList(), screen.folderId, repository, refreshTrigger) {
                    value = repository?.getPuzzlesForFolder(screen.folderId) ?: emptyList()
                }

                PuzzleListScreen(
                    folderName = screen.folderName,
                    puzzles = puzzles,
                    onPuzzleClicked = { puzzleId ->
                        navController.navigateTo(Screen.Play(puzzleId))
                    },
                    onResetPuzzle = { puzzleId ->
                        repository?.resetPuzzle(puzzleId)
                        refreshTrigger++
                    },
                    onDeletePuzzle = { puzzleId ->
                        repository?.deletePuzzle(puzzleId)
                        refreshTrigger++
                    },
                    onNavigateBack = {
                        navController.popBackStack()
                        refreshTrigger++
                    },
                    onSettingsClicked = {
                        navController.navigateTo(Screen.Settings)
                    },
                    modifier = modifier
                )
            }

            is Screen.Play -> {
                PlayScreenContainer(
                    puzzleId = screen.puzzleId,
                    repository = repository,
                    settingsRepository = settingsRepository,
                    onNavigateBack = {
                        navController.popBackStack()
                        refreshTrigger++
                    },
                    onSettingsClicked = {
                        navController.navigateTo(Screen.Settings)
                    },
                    modifier = modifier
                )
            }

            is Screen.Settings -> {
                SettingsScreen(
                    settingsRepository = settingsRepository,
                    onNavigateBack = {
                        navController.popBackStack()
                    },
                    onSettingsChanged = {
                        settingsVersion++
                    },
                    modifier = modifier
                )
            }

            is Screen.About -> {
                AboutScreen(
                    onNavigateBack = {
                        navController.popBackStack()
                    },
                    modifier = modifier
                )
            }
        }
    }
}

@Composable
private fun PlayScreenContainer(
    puzzleId: Long,
    repository: SudokuRepository?,
    settingsRepository: GameSettingsRepository?,
    onNavigateBack: () -> Unit,
    onSettingsClicked: () -> Unit,
    modifier: Modifier = Modifier
) {
    val gameState = remember(puzzleId, repository) {
        val game = repository?.getPuzzle(puzzleId, isEditMode = false) ?: run {
            val (board, _) = SudokuBoard.deserialize(DEFAULT_PUZZLE, false)
            SudokuGame(board)
        }
        SudokuGameState(game = game, title = "Puzzle #$puzzleId").apply {
            onStateChanged = {
                repository?.updatePuzzle(game)
            }
        }
    }

    // Persist as last played
    remember(puzzleId) {
        settingsRepository?.lastGamePuzzleId = puzzleId
    }

    val showTime = settingsRepository?.isShowTime ?: true
    val showMistakes = settingsRepository?.isShowMistakeCounter ?: true
    val showNumberTotals = settingsRepository?.isShowNumberTotals ?: false

    OpenSudokuPlayScreen(
        gameState = gameState,
        showTime = showTime,
        showMistakes = showMistakes,
        showNumberTotals = showNumberTotals,
        onNavigateBack = {
            // Save state on exit
            repository?.updatePuzzle(gameState.game)
            onNavigateBack()
        },
        onSettingsClicked = onSettingsClicked,
        modifier = modifier
    )
}
