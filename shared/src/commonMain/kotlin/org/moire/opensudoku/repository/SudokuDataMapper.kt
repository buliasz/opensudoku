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

package org.moire.opensudoku.repository

import org.moire.opensudoku.db.Folders
import org.moire.opensudoku.db.Puzzles
import org.moire.opensudoku.game.FolderInfo
import org.moire.opensudoku.game.SudokuBoard
import org.moire.opensudoku.game.SudokuGame
import org.moire.opensudoku.game.nextstep.StrategyIds

fun Folders.toFolderInfo(): FolderInfo {
    return FolderInfo(_id, name, created)
}

fun Puzzles.toSudokuGame(isEditMode: Boolean = false): SudokuGame {
    val serializedData = if (isEditMode) original_values else if (!cells_data.isNullOrEmpty()) cells_data else original_values
    val cmdStack = if (isEditMode) null else command_stack
    return SudokuGame(
        boardProvider = {
            try {
                SudokuBoard.deserialize(serializedData, isEditMode)
            } catch (_: Exception) {
                SudokuBoard.fromString(original_values, isEditMode) to SudokuBoard.DATA_VERSION_PLAIN
            }
        },
        serializedCommandStack = cmdStack,
        rawCellsData = if (isEditMode) null else cells_data,
        rawOriginalValues = original_values
    ).apply {
        id = this@toSudokuGame._id
        created = this@toSudokuGame.created
        lastPlayed = if (isEditMode) 0L else this@toSudokuGame.last_played
        state = if (isEditMode) SudokuGame.GAME_STATE_NOT_STARTED else this@toSudokuGame.state.toInt()
        mistakeCounter = if (isEditMode) 0 else (this@toSudokuGame.mistake_counter?.toInt() ?: 0)
        hintUsage = if (isEditMode) 0 else this@toSudokuGame.hint_usage?.toInt()
        playingDuration = if (isEditMode) 0L else this@toSudokuGame.time
        userNote = this@toSudokuGame.user_note ?: ""
        folderId = this@toSudokuGame.folder_id ?: 0L
        ratingVersion = this@toSudokuGame.rating_version.toInt()
        ratingLevel = this@toSudokuGame.rating_level.toInt()
        ratingValue = this@toSudokuGame.rating_value.toInt()
        ratingStrategies = ratingStrategiesDeserialize(this@toSudokuGame.rating_strategies.orEmpty())
        suid = this@toSudokuGame.suid
        solution = this@toSudokuGame.solution
        isSolverUsed = if (isEditMode) false else (this@toSudokuGame.is_solver_used != 0L)
    }
}

fun ratingStrategiesSerialize(ratingStrategies: Map<StrategyIds, Int>): String {
    val sb = StringBuilder()
    for (entry in ratingStrategies) {
        sb.append("S").append(entry.key.id).append("*").append(entry.value)
    }
    return sb.toString()
}

fun ratingStrategiesDeserialize(ratingStrategiesTxt: String): Map<StrategyIds, Int> {
    val ratingStrategies = mutableMapOf<StrategyIds, Int>()
    if (ratingStrategiesTxt.length < 4) return ratingStrategies
    for (mapEntry in ratingStrategiesTxt.split("S")) {
        val mapEntryElements = mapEntry.split("*")
        if (mapEntryElements.size == 2) {
            val strategy = StrategyIds.fromId(mapEntryElements.first().toIntOrNull() ?: -1)
            val count = mapEntryElements.last().toIntOrNull() ?: 0
            if (strategy != null && count > 0) {
                ratingStrategies[strategy] = count
            }
        }
    }
    return ratingStrategies
}
