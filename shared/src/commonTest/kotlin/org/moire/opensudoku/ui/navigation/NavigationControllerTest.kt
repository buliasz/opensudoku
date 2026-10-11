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

import io.kotest.matchers.shouldBe
import kotlin.test.Test

class NavigationControllerTest {

    @Test
    fun testInitialScreen() {
        val nav = NavigationController(Screen.Title)
        nav.currentScreen shouldBe Screen.Title
    }

    @Test
    fun testNavigationStackPushAndPop() {
        val nav = NavigationController(Screen.Title)
        nav.navigateTo(Screen.FolderList)
        nav.currentScreen shouldBe Screen.FolderList

        nav.navigateTo(Screen.PuzzleList(1L, "Easy"))
        nav.currentScreen shouldBe Screen.PuzzleList(1L, "Easy")

        nav.navigateTo(Screen.Play(10L))
        nav.currentScreen shouldBe Screen.Play(10L)

        nav.popBackStack() shouldBe true
        nav.currentScreen shouldBe Screen.PuzzleList(1L, "Easy")

        nav.popBackStack() shouldBe true
        nav.currentScreen shouldBe Screen.FolderList

        nav.popBackStack() shouldBe true
        nav.currentScreen shouldBe Screen.Title

        // Cannot pop root
        nav.popBackStack() shouldBe false
        nav.currentScreen shouldBe Screen.Title
    }

    @Test
    fun testNavigateToRoot() {
        val nav = NavigationController(Screen.Title)
        nav.navigateTo(Screen.FolderList)
        nav.navigateTo(Screen.PuzzleList(2L, "Medium"))
        nav.navigateTo(Screen.Play(42L))

        nav.navigateToRoot()
        nav.currentScreen shouldBe Screen.Title
        nav.backStack.size shouldBe 1
    }

    @Test
    fun testPlayToSettingsAndBackStackPreservation() {
        val nav = NavigationController(Screen.Title)
        nav.navigateTo(Screen.PuzzleList(1L, "Easy"))
        nav.navigateTo(Screen.Play(10L))

        // On play screen
        nav.currentScreen shouldBe Screen.Play(10L)
        nav.backStack.any { it is Screen.Play } shouldBe true

        // Navigate to Settings from Play
        nav.navigateTo(Screen.Settings)
        nav.currentScreen shouldBe Screen.Settings
        nav.backStack.any { it is Screen.Play } shouldBe true

        // Navigate to CustomTheme from Settings
        nav.navigateTo(Screen.CustomTheme(isDark = false))
        nav.currentScreen shouldBe Screen.CustomTheme(isDark = false)
        nav.backStack.any { it is Screen.Play } shouldBe true

        // Back to Settings
        nav.popBackStack() shouldBe true
        nav.currentScreen shouldBe Screen.Settings
        nav.backStack.any { it is Screen.Play } shouldBe true

        // Back to Play
        nav.popBackStack() shouldBe true
        nav.currentScreen shouldBe Screen.Play(10L)
        nav.backStack.any { it is Screen.Play } shouldBe true

        // Exit Play screen back to PuzzleList
        nav.popBackStack() shouldBe true
        nav.currentScreen shouldBe Screen.PuzzleList(1L, "Easy")
        nav.backStack.none { it is Screen.Play } shouldBe true
    }
}
