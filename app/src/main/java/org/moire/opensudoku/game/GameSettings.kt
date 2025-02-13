/*
 * This file is part of Open Sudoku - an open-source Sudoku game.
 * Copyright (C) 2025-2025 by Open Sudoku authors.
 *
 * This program is free software: you can redistribute it and/or modify it under the terms of the GNU General Public License as published by the
 * Free Software Foundation, either version 3 of the License, or (at your option) any later version.
 *
 * This program is distributed in the hope that it will be useful, but WITHOUT ANY WARRANTY; without even the implied warranty of MERCHANTABILITY or
 * FITNESS FOR A PARTICULAR PURPOSE.  See the GNU General Public License for more details.
 *
 * You should have received a copy of the GNU General Public License along with this program.  If not, see <https://www.gnu.org/licenses/>.
 */

package org.moire.opensudoku.game

import android.content.Context
import android.content.SharedPreferences
import android.graphics.Color
import androidx.preference.PreferenceManager
import org.moire.opensudoku.gui.PuzzleListSorter
import org.moire.opensudoku.gui.SudokuBoardView.HighlightMode
import org.moire.opensudoku.gui.Tag
import org.moire.opensudoku.gui.importing.ImportStrategyTypes
import org.moire.opensudoku.utils.CustomTheme

@Suppress("HardCodedStringLiteral")

const val MOST_RECENTLY_PLAYED_PUZZLE_ID = "most_recently_played_puzzle_id"

private const val DOUBLE_MARKS_ENABLED = "double_marks_enabled"
private const val HIGHLIGHT_DIRECTLY_WRONG_VALUES = "highlight_directly_wrong_values"
private const val HIGHLIGHT_INDIRECTLY_WRONG_VALUES = "highlight_indirectly_wrong_values"
private const val HIGHLIGHT_TOUCHED_CELL = "highlight_touched_cell"
private const val HIGHLIGHT_COMPLETED_VALUES = "highlight_completed_values"
private const val SHOW_NUMBER_TOTALS = "show_number_totals"
private const val FILTER_STATE_NOT_STARTED = "filter" + SudokuGame.GAME_STATE_NOT_STARTED
private const val FILTER_STATE_PLAYING = "filter" + SudokuGame.GAME_STATE_PLAYING
private const val FILTER_STATE_SOLVED = "filter" + SudokuGame.GAME_STATE_COMPLETED
private const val SORT_TYPE = "sort_type"
private const val SORT_ORDER = "sort_order"
private const val SHOW_TIME = "show_time"
private const val SHOW_MISTAKE_COUNTER = "show_mistake_counter"
private const val SHOW_PUZZLE_LISTS_ON_STARTUP = "show_puzzle_lists_on_startup"
private const val SCHEMA_VERSION = "schema_version"
private const val SCREEN_BORDER_SIZE = "screen_border_size"
private const val HIGHLIGHT_SIMILAR_CELLS = "highlight_similar_cells"
private const val FILL_IN_MARKS_ENABLED = "fill_in_marks_enabled"
private const val BELL_ENABLED = "bell_enabled"
private const val REMOVE_MARKS_ON_INPUT = "remove_marks_on_input"
private const val IM_MOVE_RIGHT_ON_INSERT = "im_move_right_on_insert_move_right"
private const val IM_POPUP = "im_popup"
private const val INSERT_ON_TAP = "insert_on_tap"
private const val BIDIRECTIONAL_SELECTION = "bidirectional_selection"
private const val HIGHLIGHT_SIMILAR = "highlight_similar"
private const val SELECT_ON_TAP = "select_on_tap"
private const val SHOW_HINTS = "show_hints"
private const val THEME = "theme"
private const val OPENSUDOKU = "opensudoku"
private const val HIGHLIGHT_SIMILAR_MARKS_MODE = "highlight_similar_marks_mode"
private const val VALUES = "values"
private const val CUSTOM_THEME_UI_MODE = "custom_theme_ui_mode"
private const val SYSTEM = "system"

class GameSettings(applicationContext: Context) {
    private val preferences = PreferenceManager.getDefaultSharedPreferences(applicationContext)

    // Int
    var schemaVersion: Int
        get() {
            return preferences.getInt(SCHEMA_VERSION, 20240205)
        }
        set(value) {
            preferences.edit().putInt(SCHEMA_VERSION, value).apply()
        }
    val screenBorderSize: Int
        get() {
            return preferences.getInt(SCREEN_BORDER_SIZE, 0)
        }
    var sortType: Int
        get() {
            return preferences.getInt(SORT_TYPE, PuzzleListSorter.SORT_BY_CREATED)
        }
        set(value) {
            preferences.edit().putInt(SORT_TYPE, value).apply()
        }
    var colorPrimary: Int
        get() {
            return preferences.getInt(CustomTheme.COLOR_PRIMARY, Color.WHITE)
        }
        set(value) {
            preferences.edit().putInt(CustomTheme.COLOR_PRIMARY, value).apply()
        }
    var colorAccent: Int
        get() {
            return preferences.getInt(CustomTheme.COLOR_ACCENT, Color.WHITE)
        }
        set(value) {
            preferences.edit().putInt(CustomTheme.COLOR_ACCENT, value).apply()
        }

    // Long
    var recentlyPlayedPuzzleId: Long
        get() {
            return preferences.getLong(MOST_RECENTLY_PLAYED_PUZZLE_ID, 0)
        }
        set(value) {
            preferences.edit().putLong(MOST_RECENTLY_PLAYED_PUZZLE_ID, value).apply()
        }

    // Boolean
    val fillInMarksEnabled: Boolean
        get() {
            return preferences.getBoolean(FILL_IN_MARKS_ENABLED, false)
        }
    var bellEnabled: Boolean
        get() {
            return preferences.getBoolean(BELL_ENABLED, false)
        }
        set(value) {
            preferences.edit().putBoolean(BELL_ENABLED, value).apply()
        }
    val highlightDirectlyWrongValues: Boolean
        get() {
            return preferences.getBoolean(HIGHLIGHT_DIRECTLY_WRONG_VALUES, true)
        }
    val highlightIndirectlyWrongValues: Boolean
        get() {
            return preferences.getBoolean(HIGHLIGHT_INDIRECTLY_WRONG_VALUES, true)
        }
    val isDoubleMarksEnabled: Boolean
        get() {
            return preferences.getBoolean(DOUBLE_MARKS_ENABLED, true)
        }
    val highlightTouchedCell: Boolean
        get() {
            return preferences.getBoolean(HIGHLIGHT_TOUCHED_CELL, true)
        }
    val isRemoveMarksOnInput: Boolean
        get() {
            return preferences.getBoolean(REMOVE_MARKS_ON_INPUT, true)
        }
    val isShowTime: Boolean
        get() {
            return preferences.getBoolean(SHOW_TIME, true)
        }
    val isShowMistakeCounter: Boolean
        get() {
            return preferences.getBoolean(SHOW_MISTAKE_COUNTER, true)
        }
    val isHighlightCompletedValues: Boolean
        get() {
            return preferences.getBoolean(HIGHLIGHT_COMPLETED_VALUES, true)
        }
    val isMoveCellSelectionOnPress: Boolean
        get() {
            return preferences.getBoolean(IM_MOVE_RIGHT_ON_INSERT, false)
        }
    val isPopupEnabled: Boolean
        get() {
            return preferences.getBoolean(IM_POPUP, true)
        }
    val isInsertOnTapEnabled: Boolean
        get() {
            return preferences.getBoolean(INSERT_ON_TAP, true)
        }
    val isBidirectionalSelection: Boolean
        get() {
            return preferences.getBoolean(BIDIRECTIONAL_SELECTION, true)
        }
    val isHighlightSimilar: Boolean
        get() {
            return preferences.getBoolean(HIGHLIGHT_SIMILAR, true)
        }
    val isSelectOnTap: Boolean
        get() {
            return preferences.getBoolean(SELECT_ON_TAP, true)
        }
    val isShowNumberTotals: Boolean
        get() {
            return preferences.getBoolean(SHOW_NUMBER_TOTALS, false)
        }
    val doubleMarksEnabled: Boolean
        get() {
            return preferences.getBoolean(DOUBLE_MARKS_ENABLED, true)
        }
    val isShowHints: Boolean
        get() {
            return preferences.getBoolean(SHOW_HINTS, true)
        }
    var isShowNotStarted: Boolean
        get() {
            return preferences.getBoolean(FILTER_STATE_NOT_STARTED, true)
        }
        set(value) {
            preferences.edit().putBoolean(FILTER_STATE_NOT_STARTED, value).apply()
        }
    var isShowPlaying: Boolean
        get() {
            return preferences.getBoolean(FILTER_STATE_PLAYING, true)
        }
        set(value) {
            preferences.edit().putBoolean(FILTER_STATE_PLAYING, value).apply()
        }
    var isShowCompleted: Boolean
        get() {
            return preferences.getBoolean(FILTER_STATE_SOLVED, true)
        }
        set(value) {
            preferences.edit().putBoolean(FILTER_STATE_SOLVED, value).apply()
        }
    var isSortAscending: Boolean
        get() {
            return preferences.getBoolean(SORT_ORDER, false)
        }
        set(value) {
            preferences.edit().putBoolean(SORT_ORDER, value).apply()
        }
    var isShowPuzzleListOnStartup: Boolean
        get() {
            return preferences.getBoolean(SHOW_PUZZLE_LISTS_ON_STARTUP, false)
        }
        set(value) {
            preferences.edit().putBoolean(SHOW_PUZZLE_LISTS_ON_STARTUP, value).apply()
        }

    // String
    val theme: String
        get() {
            return preferences.getString(THEME, OPENSUDOKU) ?: OPENSUDOKU
        }
    var uiMode: String
        get() {
            return preferences.getString(CUSTOM_THEME_UI_MODE, SYSTEM) ?: SYSTEM
        }
        set(value) {
            preferences.edit().putString(CUSTOM_THEME_UI_MODE, value).apply()
        }

    // Custom types
    val importStrategy: ImportStrategyTypes
        get() {
            val importStrategyMode = preferences.getString(Tag.IMPORT_STRATEGY, "")
            return ImportStrategyTypes.convertKey2Type(importStrategyMode)
        }

    val highlightMode: HighlightMode
        get() {
            return if (preferences.getBoolean(HIGHLIGHT_SIMILAR_CELLS, true)) {
                when (preferences.getString(HIGHLIGHT_SIMILAR_MARKS_MODE, VALUES)) {
                    "values" -> HighlightMode.NUMBERS_AND_MARK_VALUES
                    "cells" -> HighlightMode.NUMBERS_AND_MARK_CELLS
                    else -> HighlightMode.NUMBERS
                }
            } else {
                HighlightMode.NONE
            }
        }

    fun registerOnSharedPreferenceChangeListener(function: SharedPreferences. OnSharedPreferenceChangeListener) {
        preferences.registerOnSharedPreferenceChangeListener(function)
    }

    fun unregisterOnSharedPreferenceChangeListener(function: SharedPreferences. OnSharedPreferenceChangeListener) {
        preferences.unregisterOnSharedPreferenceChangeListener(function)
    }
}
