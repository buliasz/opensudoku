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
import android.content.res.Configuration
import android.graphics.Color
import androidx.core.content.ContextCompat
import androidx.preference.PreferenceManager
import org.moire.opensudoku.gui.screen.puzzle_list.PuzzleListSorter
import org.moire.opensudoku.gui.Tag
import org.moire.opensudoku.gui.importing.ImportStrategyTypes
import androidx.core.content.edit
import org.moire.opensudoku.R
import org.moire.opensudoku.gui.fragments.UI_MODE_KEY
import org.moire.opensudoku.gui.inputmethod.InputMethod
import org.moire.opensudoku.utils.Colors

@Suppress("HardCodedStringLiteral")

const val MOST_RECENTLY_PLAYED_PUZZLE_ID = "most_recently_played_puzzle_id"

private const val DOUBLE_MARKS_ENABLED = "double_marks_enabled"
private const val HIGHLIGHT_WRONG_VALUES = "highlight_wrong_values_mode"
private const val HIGHLIGHT_TOUCHED_CELL = "highlight_touched_cell"
private const val HIGHLIGHT_COMPLETED_VALUES = "highlight_completed_values"
private const val SHOW_NUMBER_TOTALS = "show_number_totals"
private const val FILTER_STATE_NOT_STARTED = "filter" + SudokuGame.GAME_STATE_NOT_STARTED
private const val FILTER_STATE_PLAYING = "filter" + SudokuGame.GAME_STATE_PLAYING
private const val FILTER_STATE_SOLVED = "filter" + SudokuGame.GAME_STATE_COMPLETED
private const val RANDOM_ONLY_UNSOLVED = "random_only_unsolved"
private const val RANDOM_ONLY_WITH_MISTAKES = "random_only_with_mistakes"
private const val RANDOM_ONLY_WITH_HINTS = "random_only_with_hints"
private const val SORT_TYPE = "sort_type"
private const val SORT_ORDER = "sort_order"
private const val SHOW_TIME = "show_time"
private const val SHOW_MISTAKE_COUNTER = "show_mistake_counter"
private const val SHOW_PUZZLE_LISTS_ON_STARTUP = "show_puzzle_lists_on_startup"
private const val SCHEMA_VERSION = "schema_version"
private const val SCREEN_BORDER_SIZE = "screen_border_size"
private const val HIGHLIGHT_SIMILAR_CELLS = "highlight_similar_cells"
private const val FILL_IN_VALID_MARKS_ENABLED = "fill_in_marks_enabled"
private const val BELL_ENABLED = "bell_enabled"
private const val REMOVE_MARKS_ON_INPUT = "remove_marks_on_input"
private const val IM_MOVE_RIGHT_ON_INSERT = "im_move_right_on_insert_move_right"
private const val SELECTED_INPUT_MODES = "selected_input_modes"
private const val IM_POPUP = "im_popup"
private const val INSERT_ON_TAP = "insert_on_tap"
private const val BIDIRECTIONAL_SELECTION = "bidirectional_selection"
private const val HIGHLIGHT_SIMILAR = "highlight_similar"
private const val SELECT_ON_TAP = "select_on_tap"
private const val SHOW_HINTS = "show_hints"
const val LIGHT_THEME_KEY = "light_theme"
const val DARK_THEME_KEY = "dark_theme"
const val THEME_OPENSUDOKU = "opensudoku"
const val THEME_AMOLED = "amoled"
private const val HIGHLIGHT_SIMILAR_MARKS_MODE = "highlight_similar_marks_mode"
private const val VALUES = "values"
const val UI_MODE_SYSTEM = "system"
const val UI_MODE_LIGHT = "light"
const val UI_MODE_DARK = "dark"
private const val ACTIVE_INPUT_METHOD_INDEX = "active_input_method_index"
private const val LAST_GAME_SELECTED_ROW = "last_game_selected_row"
private const val LAST_GAME_SELECTED_COLUMN = "last_game_selected_column"
private const val INPUT_METHOD_SELECTED_NUMBER = "input_method_selected_number"
private const val INPUT_METHOD_EDIT_MODE = "input_method_edit_mode"

class GameSettings(val context: Context) {
    private val preferences = PreferenceManager.getDefaultSharedPreferences(context)
    val customLightColors = CustomColorsPreferences(true)
    val customDarkColors = CustomColorsPreferences(false)

    var schemaVersion
        get() = preferences.getInt(SCHEMA_VERSION, 20240205)
        set(value) = preferences.edit { putInt(SCHEMA_VERSION, value) }
    val screenBorderSize
        get() = preferences.getInt(SCREEN_BORDER_SIZE, 0)
    var sortType
        get() = preferences.getInt(SORT_TYPE, PuzzleListSorter.SORT_BY_CREATED)
        set(value) = preferences.edit { putInt(SORT_TYPE, value) }
    var lastGameSelectedRow
        get() = preferences.getInt(LAST_GAME_SELECTED_ROW, -1)
        set(value) = preferences.edit { putInt(LAST_GAME_SELECTED_ROW, value) }
    var lastGameSelectedColumn
        get() = preferences.getInt(LAST_GAME_SELECTED_COLUMN, -1)
        set(value) = preferences.edit { putInt(LAST_GAME_SELECTED_COLUMN, value) }
    var selectedInputMethod
        get() = preferences.getInt(ACTIVE_INPUT_METHOD_INDEX, -1)
        set(value) = preferences.edit { putInt(ACTIVE_INPUT_METHOD_INDEX, value) }
    var lastGameKeyboardSelectedNumber
        get() = preferences.getInt(INPUT_METHOD_SELECTED_NUMBER, 0)
        set(value) = preferences.edit { putInt(INPUT_METHOD_SELECTED_NUMBER, value) }
    var lastGameKeyboardEditMode
        get() = preferences.getInt(INPUT_METHOD_EDIT_MODE, InputMethod.MODE_EDIT_VALUE)
        set(value) = preferences.edit { putInt(INPUT_METHOD_EDIT_MODE, value) }

    // Long
    var lastGamePuzzleId: Long
		get() = preferences.getLong(MOST_RECENTLY_PLAYED_PUZZLE_ID, 0)
        set(value) {
            if (value != lastGamePuzzleId) {
                preferences.edit { putLong(MOST_RECENTLY_PLAYED_PUZZLE_ID, value) }
                lastGameSelectedRow = -1
                lastGameSelectedColumn = -1
                lastGameKeyboardEditMode = InputMethod.MODE_EDIT_VALUE
                lastGameKeyboardSelectedNumber = 0
            }
		}

    // Boolean
    val fillInMarksEnabled
        get() = preferences.getBoolean(FILL_IN_VALID_MARKS_ENABLED, false)
    var bellEnabled
        get() = preferences.getBoolean(BELL_ENABLED, false)
        set(value) = preferences.edit { putBoolean(BELL_ENABLED, value) }
    val highlightWrongValues
        get() = WrongValueHighlightMode.fromString(preferences.getString(HIGHLIGHT_WRONG_VALUES, ""))
    val isDoubleMarksEnabled
        get() = preferences.getBoolean(DOUBLE_MARKS_ENABLED, true)
    val highlightTouchedCell
        get() = preferences.getBoolean(HIGHLIGHT_TOUCHED_CELL, true)
    val isRemoveMarksOnInput
        get() = preferences.getBoolean(REMOVE_MARKS_ON_INPUT, true)
    val isShowTime
        get() = preferences.getBoolean(SHOW_TIME, true)
    val isShowMistakeCounter
        get() = preferences.getBoolean(SHOW_MISTAKE_COUNTER, true)
    val isHighlightCompletedValues
        get() = preferences.getBoolean(HIGHLIGHT_COMPLETED_VALUES, true)
    val isMoveCellSelectionOnPress
        get() = preferences.getBoolean(IM_MOVE_RIGHT_ON_INSERT, false)
    val selectedInputModes
        get() = preferences.getStringSet(SELECTED_INPUT_MODES, setOf(IM_POPUP, INSERT_ON_TAP, SELECT_ON_TAP))
    val isPopupEnabled
        get() = selectedInputModes?.contains(IM_POPUP) != false
    val isInsertOnTapEnabled
        get() = selectedInputModes?.contains(INSERT_ON_TAP) != false
    val isSelectOnTapEnabled
        get() = selectedInputModes?.contains(SELECT_ON_TAP) != false
    val isBidirectionalSelection
        get() = preferences.getBoolean(BIDIRECTIONAL_SELECTION, true)
    val isHighlightSimilar
        get() = preferences.getBoolean(HIGHLIGHT_SIMILAR, true)
    val isShowNumberTotals
        get() = preferences.getBoolean(SHOW_NUMBER_TOTALS, false)
    val doubleMarksEnabled
        get() = preferences.getBoolean(DOUBLE_MARKS_ENABLED, true)
    val isShowHints
        get() = preferences.getBoolean(SHOW_HINTS, true)

    // puzzle filter saved checkboxes states
    var isShowNotStarted
        get() = preferences.getBoolean(FILTER_STATE_NOT_STARTED, true)
        set(value) = preferences.edit { putBoolean(FILTER_STATE_NOT_STARTED, value) }
    var isShowPlaying
        get() = preferences.getBoolean(FILTER_STATE_PLAYING, true)
        set(value) = preferences.edit { putBoolean(FILTER_STATE_PLAYING, value) }
    var isShowCompleted
        get() = preferences.getBoolean(FILTER_STATE_SOLVED, true)
        set(value) = preferences.edit { putBoolean(FILTER_STATE_SOLVED, value) }

    // random puzzle filter saved checkboxes states
    var randomOnlyUnsolved
        get() = preferences.getBoolean(RANDOM_ONLY_UNSOLVED, true)
        set(value) = preferences.edit { putBoolean(RANDOM_ONLY_UNSOLVED, value) }
    var randomOnlyWithMistakes
        get() = preferences.getBoolean(RANDOM_ONLY_WITH_MISTAKES, false)
        set(value) = preferences.edit { putBoolean(RANDOM_ONLY_WITH_MISTAKES, value) }
    var randomOnlyWithHints
        get() = preferences.getBoolean(RANDOM_ONLY_WITH_HINTS, false)
        set(value) = preferences.edit { putBoolean(RANDOM_ONLY_WITH_HINTS, value) }

    var isSortAscending
        get() = preferences.getBoolean(SORT_ORDER, false)
        set(value) = preferences.edit { putBoolean(SORT_ORDER, value) }
    val isShowPuzzleListOnStartup
        get() = preferences.getBoolean(SHOW_PUZZLE_LISTS_ON_STARTUP, false)

    val theme: String
		get() {
            val currentUIMode = context.resources.configuration.uiMode and Configuration.UI_MODE_NIGHT_MASK
            return if (currentUIMode != Configuration.UI_MODE_NIGHT_YES) preferences.getString(LIGHT_THEME_KEY, THEME_OPENSUDOKU)!!
                else preferences.getString(DARK_THEME_KEY, THEME_AMOLED) ?: THEME_AMOLED
		}
    var uiMode
        get() = preferences.getString(UI_MODE_KEY, UI_MODE_SYSTEM)!!
        set(value) = preferences.edit { putString(UI_MODE_KEY, value) }

    // Custom types
    val importStrategy
        get() = ImportStrategyTypes.convertKey2Type(preferences.getString(Tag.IMPORT_STRATEGY, ""))

    val sameValueHighlightMode: SameValueHighlightMode
        get() {
            return if (preferences.getBoolean(HIGHLIGHT_SIMILAR_CELLS, true)) {
                SameValueHighlightMode.fromString(preferences.getString(HIGHLIGHT_SIMILAR_MARKS_MODE, VALUES))
            } else {
                SameValueHighlightMode.NONE
            }
        }

    fun registerOnSharedPreferenceChangeListener(function: SharedPreferences. OnSharedPreferenceChangeListener) {
        preferences.registerOnSharedPreferenceChangeListener(function)
    }

    fun unregisterOnSharedPreferenceChangeListener(function: SharedPreferences. OnSharedPreferenceChangeListener) {
        preferences.unregisterOnSharedPreferenceChangeListener(function)
    }

    fun customColors(isLightTheme: Boolean): CustomColorsPreferences {
        return if (isLightTheme) customLightColors else customDarkColors
    }

    inner class CustomColorsPreferences(val isLightTheme: Boolean) {
        var colorPrimary
            get() = preferences.getInt(Colors.PRIMARY.key(isLightTheme), Color.WHITE)
            set(value) = preferences.edit { putInt(Colors.PRIMARY.key(isLightTheme), value) }
        var colorAccent
            get() = preferences.getInt(Colors.ACCENT.key(isLightTheme), Color.WHITE)
            set(value) = preferences.edit { putInt(Colors.ACCENT.key(isLightTheme), value) }
        val colorLine
            get() = preferences.getInt(Colors.LINE.key(isLightTheme), ContextCompat.getColor(context, R.color.default_colorLine))
        val colorSectorLine
            get() = preferences.getInt(Colors.SECTOR_LINE.key(isLightTheme), ContextCompat.getColor(context, R.color.default_colorSectorLine))
        val colorValueText
            get() = preferences.getInt(Colors.VALUE_TEXT.key(isLightTheme), ContextCompat.getColor(context, R.color.default_colorValueText))
        val colorMarkText
            get() = preferences.getInt(Colors.MARKS_TEXT.key(isLightTheme), ContextCompat.getColor(context, R.color.default_colorMarksText))
        val colorBackground
            get() = preferences.getInt(Colors.BACKGROUND.key(isLightTheme), ContextCompat.getColor(context, R.color.default_colorBackground))
        val colorReadOnlyText
            get() = preferences.getInt(Colors.READ_ONLY_TEXT.key(isLightTheme), ContextCompat.getColor(context, R.color.default_colorReadOnlyText))
        val colorReadOnlyBackground
            get() = preferences.getInt(Colors.READ_ONLY_BACKGROUND.key(isLightTheme), ContextCompat.getColor(context, R.color.default_colorReadOnlyBackground))
        val colorTouchedText
            get() = preferences.getInt(Colors.TOUCHED_TEXT.key(isLightTheme), ContextCompat.getColor(context, R.color.default_colorTouchedText))
        val colorTouchedMarksText
            get() = preferences.getInt(Colors.TOUCHED_MARKS_TEXT.key(isLightTheme), ContextCompat.getColor(context, R.color.default_colorTouchedMarksText))
        val colorTouchedBackground
            get() = preferences.getInt(Colors.TOUCHED_BACKGROUND.key(isLightTheme), ContextCompat.getColor(context, R.color.default_colorTouchedBackground))
        val colorSelectedCellFrame
            get() = preferences.getInt(Colors.SELECTED_BACKGROUND.key(isLightTheme), ContextCompat.getColor(context, R.color.default_colorSelectedBackground))
        val colorHighlightedText
            get() = preferences.getInt(Colors.HIGHLIGHTED_TEXT.key(isLightTheme), ContextCompat.getColor(context, R.color.default_colorHighlightedText))
        val colorMarkHighlightedText
            get() = preferences.getInt(Colors.HIGHLIGHTED_MARKS_TEXT.key(isLightTheme), ContextCompat.getColor(context, R.color.default_colorHighlightedMarksText))
        val colorHighlightedBackground
            get() = preferences.getInt(Colors.HIGHLIGHTED_BACKGROUND.key(isLightTheme), ContextCompat.getColor(context, R.color.default_colorHighlightedBackground))
        val colorEvenCellsText
            get() = preferences.getInt(Colors.EVEN_TEXT.key(isLightTheme), ContextCompat.getColor(context, R.color.default_colorValueText))
        val colorEvenCellsMarksText
            get() = preferences.getInt(Colors.EVEN_MARKS_TEXT.key(isLightTheme), ContextCompat.getColor(context, R.color.default_colorValueText))
        val colorEvenCellsBackground
            get() = preferences.getInt(Colors.EVEN_BACKGROUND.key(isLightTheme), ContextCompat.getColor(context, R.color.default_colorBackground))
        val colorInvalidText
            get() = preferences.getInt(Colors.TEXT_ERROR.key(isLightTheme), ContextCompat.getColor(context, R.color.default_colorTextError))
        val colorInvalidBackground
            get() = preferences.getInt(Colors.BACKGROUND_ERROR.key(isLightTheme), ContextCompat.getColor(context, R.color.default_colorBackgroundError))
    }
}

enum class WrongValueHighlightMode {
    OFF,
    DIRECT,
    INDIRECT;

    companion object {
        fun fromString(string: String?): WrongValueHighlightMode {
            return when (string) {
                "off" -> OFF
                "direct" -> DIRECT
                else -> INDIRECT
            }
        }
    }
}

enum class SameValueHighlightMode {
    NONE,
    NUMBERS,
    NUMBERS_AND_MARK_VALUES,
    NUMBERS_AND_MARK_CELLS,
    HINTS_ONLY; // this is used only for temporarily highlighting cells related to displayed hint (not to be used after selecting the "Hint" button)

    companion object {
        fun fromString(string: String?): SameValueHighlightMode {
            return when (string) {
                "values" -> NUMBERS_AND_MARK_VALUES
                "cells" -> NUMBERS_AND_MARK_CELLS
                else -> NUMBERS
            }
        }
    }
}
