/*
 * This file is part of Open Sudoku - an open-source Sudoku game.
 * Copyright (C) 2009-2025 by Open Sudoku authors.
 *
 * This program is free software: you can redistribute it and/or modify it under the terms of the GNU General Public License as published by the
 * Free Software Foundation, either version 3 of the License, or (at your option) any later version.
 *
 * This program is distributed in the hope that it will be useful, but WITHOUT ANY WARRANTY; without even the implied warranty of MERCHANTABILITY or
 * FITNESS FOR A PARTICULAR PURPOSE.  See the GNU General Public License for more details.
 *
 * You should have received a copy of the GNU General Public License along with this program.  If not, see <https://www.gnu.org/licenses/>.
 */

package org.moire.opensudoku.db

import android.provider.BaseColumns

const val DATABASE_NAME = "opensudoku"
const val DATABASE_VERSION: Int = 12
const val PUZZLES_TABLE_NAME = "puzzles"
const val FOLDERS_TABLE_NAME = "folders"
const val ALL_IDS: Long = -1 // all folders

object Column : BaseColumns {
	const val ID = BaseColumns._ID
	const val FOLDER_ID = "folder_id"
	const val CREATED = "created"
	const val STATE = "state"
	const val TIME = "time"
	const val MISTAKE_COUNTER = "mistake_counter"
	const val LAST_PLAYED = "last_played"
	const val ORIGINAL_VALUES = "original_values"
	const val CELLS_DATA = "cells_data"
	const val COMMAND_STACK = "command_stack"
	const val USER_NOTE = "user_note"
	const val NAME = "name"
}

object PuzzlesColumnIndex {
	const val ID = 0
	const val FOLDER_ID = 1
	const val CREATED = 2
	const val STATE = 3
	const val TIME = 4
	const val MISTAKE_COUNTER = 5
	const val LAST_PLAYED = 6
	const val ORIGINAL_VALUES = 7
	const val CELLS_DATA = 8
	const val COMMAND_STACK = 9
	const val USER_NOTE = 10
}
