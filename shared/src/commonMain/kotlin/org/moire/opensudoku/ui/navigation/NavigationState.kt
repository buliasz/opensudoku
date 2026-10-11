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

package org.moire.opensudoku.ui.navigation

import androidx.compose.runtime.Composable
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.remember

/**
 * Available screen destinations in OpenSudoku.
 */
sealed interface Screen {
    data object Title : Screen
    data object FolderList : Screen
    data class PuzzleList(val folderId: Long, val folderName: String) : Screen
    data class Play(val puzzleId: Long) : Screen
    data object Settings : Screen
    data object About : Screen
    data class Edit(val puzzleId: Long? = null, val folderId: Long? = null, val initialValues: String? = null) : Screen
    data class CustomTheme(val isDark: Boolean) : Screen
}

/**
 * Simple, type-safe stack-based navigation controller for Compose Multiplatform.
 */
class NavigationController(initialScreen: Screen = Screen.Title) {
    val backStack = mutableStateListOf<Screen>(initialScreen)

    val currentScreen: Screen
        get() = backStack.lastOrNull() ?: Screen.Title

    fun navigateTo(screen: Screen) {
        backStack.add(screen)
    }

    fun popBackStack(): Boolean {
        if (backStack.size > 1) {
            backStack.removeAt(backStack.size - 1)
            return true
        }
        return false
    }

    fun navigateToRoot() {
        while (backStack.size > 1) {
            backStack.removeAt(backStack.size - 1)
        }
    }
}

@Composable
fun rememberNavigationController(initialScreen: Screen = Screen.Title): NavigationController {
    return remember { NavigationController(initialScreen) }
}
