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

@file:Suppress("HardCodedStringLiteral")

package org.moire.opensudoku.db

import android.content.ContentValues
import android.content.Context
import android.database.Cursor
import android.database.SQLException
import android.database.sqlite.SQLiteDatabase
import android.database.sqlite.SQLiteQueryBuilder
import android.util.Log
import org.moire.opensudoku.game.FolderInfo
import org.moire.opensudoku.game.SudokuBoard
import org.moire.opensudoku.game.SudokuGame
import org.moire.opensudoku.gui.PuzzleListFilter
import java.io.Closeable
import java.time.Instant
import java.util.LinkedList
import java.util.concurrent.Executors

/**
 * Wrapper around OpenSudoku's database.
 * Should not call the constructor from the application main thread as it may block it until DB is opened.
 * You have to close connection when you're done with the database.
 */
class SudokuDatabase(context: Context, readOnly: Boolean) : Closeable {
	private val openHelper: DatabaseHelper = DatabaseHelper(context)
	private val db: SQLiteDatabase = if (readOnly) openHelper.readableDatabase else openHelper.writableDatabase
	private val executorService = Executors.newSingleThreadExecutor()

	// FOLDER METHODS

	/**
	 * Returns list of puzzle folders.
	 */
	fun getFolderList(withCounts: Boolean = false): List<FolderInfo> {
		val qb = SQLiteQueryBuilder()
		val folderList: MutableList<FolderInfo> = LinkedList()
		qb.tables = FOLDERS_TABLE_NAME
		qb.query(db, FoldersColumn.cols, null, null, null, null, null).forEach { cursor ->
			val folderInfo = cursor.folderInfo
			if (withCounts) {
				folderInfo.apply { supplyCounts(this) }
			}
			folderList.add(folderInfo)
		}
		return folderList
	}

	fun getFolderListWithCountsAsync(loadedCallback: (List<FolderInfo>) -> Unit) {
		executorService.execute {
			try {
				val folderInfo = getFolderList(true)
				loadedCallback(folderInfo)
			} catch (e: Exception) {    // this is unimportant, we can log an error and continue
				Log.e(javaClass.simpleName, "Error occurred while loading folder list with info.", e)
			}
		}
	}

	/**
	 * Returns the folder info.
	 *
	 * @param folderId Primary key of folder.
	 */
	fun getFolderInfo(folderId: Long): FolderInfo? {
		with(SQLiteQueryBuilder()) {
			tables = FOLDERS_TABLE_NAME
			query(db, FoldersColumn.cols,  "${FoldersColumn.ID}=$folderId", null, null, null, null).use { cursor ->
				return@getFolderInfo if (cursor.moveToFirst()) cursor.folderInfo else null
			}
		}
	}

	/**
	 * Returns the folder info.
	 *
	 * @param folderName Name of the folder to get info.
	 */
	private fun getFolderInfo(folderName: String): FolderInfo? {
		with(SQLiteQueryBuilder()) {
			tables = FOLDERS_TABLE_NAME
			query(db, FoldersColumn.cols, "${FoldersColumn.NAME}=?", arrayOf(folderName), null, null, null).use { cursor ->
				return@getFolderInfo if (cursor.moveToFirst()) cursor.folderInfo else null
			}
		}
	}

	/**
	 * Returns the full folder info - this includes count of games in particular states.
	 *
	 * @param folderId Primary key of folder.
	 * @return folder info
	 */
	fun getFolderInfoWithCounts(folderId: Long): FolderInfo {
		return getFolderInfo(folderId)!!.apply { supplyCounts(this) }
	}

	private fun supplyCounts(folder: FolderInfo) {
		val q = "SELECT ${PuzzlesColumn.STATE}, COUNT(*) FROM $PUZZLES_TABLE_NAME WHERE ${PuzzlesColumn.FOLDER_ID} = ${folder.id} GROUP BY 1"
		db.rawQuery(q, null).use { cursor ->
			while (cursor.moveToNext()) {
				val state = cursor.getInt(0)
				val count = cursor.getInt(1)
				folder.puzzleCount += count
				if (state == SudokuGame.GAME_STATE_COMPLETED) {
					folder.solvedCount = count
				} else if (state == SudokuGame.GAME_STATE_PLAYING) {
					folder.playingCount = count
				}
			}
		}
	}

	fun getFolderInfoWithCountsAsync(folderId: Long, loadedCallback: (FolderInfo) -> Unit) {
		executorService.execute {
			try {
				val folderInfo = getFolderInfoWithCounts(folderId)
				loadedCallback(folderInfo)
			} catch (e: Exception) {    // this is unimportant, we can log an error and continue
				Log.e(javaClass.simpleName, "Error occurred while loading full folder info.", e)
			}
		}
	}

	/**
	 * Inserts new puzzle folder into the database.
	 *
	 * @param name    Name of the folder.
	 * @param createdOr0 Time of folder creation.
	 */
	fun insertFolder(name: String, createdOr0: Long): FolderInfo {
		val existingFolder = getFolderInfo(name)
		if (existingFolder != null) {
			return existingFolder
		}
		val created = if (createdOr0 > 0) createdOr0 else Instant.now().toEpochMilli()
		val values = ContentValues()
		values.put(FoldersColumn.CREATED.col, created)
		values.put(FoldersColumn.NAME.col, name)
		val rowId = db.insert(FOLDERS_TABLE_NAME, FoldersColumn.ID.col, values)
		if (rowId < 0) {
			throw SQLException("Failed to insert folder '$name'.")
		}
		return FolderInfo(rowId, name, created)
	}

	/**
	 * Renames existing folder.
	 *
	 * @param folderId Primary key of folder.
	 * @param name     New name for the folder.
	 */
	fun renameFolder(folderId: Long, name: String) {
		val values = ContentValues()
		values.put(FoldersColumn.NAME.col, name)
		db.update(FOLDERS_TABLE_NAME, values, "${FoldersColumn.ID}=$folderId", null)
	}

	/**
	 * Deletes given folder.
	 *
	 * @param folderId Primary key of folder.
	 */
	fun deleteFolder(folderId: Long) {
		// delete all puzzles in folder we are going to delete
		db.delete(PUZZLES_TABLE_NAME, "${PuzzlesColumn.FOLDER_ID}=$folderId", null)
		// delete the folder
		db.delete(FOLDERS_TABLE_NAME, "${FoldersColumn.ID}=$folderId", null)
	}

	// PUZZLE METHODS

	/**
	 * Deletes given puzzle from the database.
	 */
	fun deletePuzzle(puzzleID: Long) {
		db.delete(PUZZLES_TABLE_NAME, "${PuzzlesColumn.ID}=$puzzleID", null)
	}

	fun findPuzzle(originalValues: String, isEditMode: Boolean): SudokuGame? {
		SQLiteQueryBuilder().run {
			tables = PUZZLES_TABLE_NAME
			query(db, PuzzlesColumn.cols, "${PuzzlesColumn.ORIGINAL_VALUES}=?", arrayOf(originalValues), null, null, null)
				.use { cursor -> if (cursor.moveToFirst()) return@findPuzzle extractSudokuGameFromCursorRow(cursor, isEditMode) }
		}
		return null
	}

	/**
	 * Returns sudoku game object.
	 *
	 * @param gameID Primary key of folder.
	 */
	@Suppress("SameReturnValue")
	internal fun getPuzzle(gameID: Long, isEditMode: Boolean): SudokuGame? {
		SQLiteQueryBuilder().run {
			tables = PUZZLES_TABLE_NAME
			query(db, PuzzlesColumn.cols, "${PuzzlesColumn.ID}=$gameID", null, null, null, null)
				.use { cursor -> if (cursor.moveToFirst()) return@getPuzzle extractSudokuGameFromCursorRow(cursor, isEditMode) }
		}
		return null
	}

	/**
	 * Returns a random sudoku puzzle ID.
	 *
	 * @param unsolvedOnly Whether to return only unsolved puzzles (GAME_STATE_NOT_STARTED and GAME_STATE_PLAYING) or all puzzles including solved ones.
	 */
	@Suppress("SameReturnValue", "HardCodedStringLiteral")
	internal fun getRandomPuzzleID(unsolvedOnly: Boolean): Long? {
		val query = if (unsolvedOnly) {
			"SELECT ${PuzzlesColumn.ID} FROM $PUZZLES_TABLE_NAME WHERE ${PuzzlesColumn.STATE} != ${SudokuGame.GAME_STATE_COMPLETED} ORDER BY RANDOM() LIMIT 1"
		} else {
			"SELECT ${PuzzlesColumn.ID} FROM $PUZZLES_TABLE_NAME WHERE ORDER BY RANDOM() LIMIT 1"
		}

		db.rawQuery(query, null).use { cursor ->
			if (cursor.moveToFirst()) {
				return@getRandomPuzzleID cursor.getLong(0)
			}
		}
		return null
	}

	internal fun insertPuzzle(newGame: SudokuGame): Long {
		val rowId = db.insert(PUZZLES_TABLE_NAME, null, newGame.contentValues)
		if (rowId < 0) {
			throw SQLException("Failed to insert puzzle.")
		}
		return rowId
	}

	internal fun updatePuzzle(game: SudokuGame): Int = db.update(PUZZLES_TABLE_NAME, game.contentValues, "${PuzzlesColumn.ID}=${game.id}", null)

	internal fun resetAllPuzzles(folderID: Long) {
		val rowsCount = db.update(PUZZLES_TABLE_NAME, ContentValues().apply {
			putNull(PuzzlesColumn.CELLS_DATA.col)
			put(PuzzlesColumn.LAST_PLAYED.col, 0)
			put(PuzzlesColumn.STATE.col, SudokuGame.GAME_STATE_NOT_STARTED)
			put(PuzzlesColumn.MISTAKE_COUNTER.col, 0)
			put(PuzzlesColumn.TIME.col, 0)
			put(PuzzlesColumn.USER_NOTE.col, "")
			put(PuzzlesColumn.COMMAND_STACK.col, "")
		}, "${PuzzlesColumn.FOLDER_ID}=$folderID", null)

		if (rowsCount <= 0) {
			throw SQLException("Failed to update puzzles.")
		}
	}

	/**
	 * Returns list of sudoku game objects
	 *
	 * @param folderId Primary key of folder.
	 */
	internal fun getPuzzleListCursor(folderId: Long = 0L, filter: PuzzleListFilter? = null, sortOrder: String? = null): Cursor {
		val qb = SQLiteQueryBuilder()
		qb.tables = PUZZLES_TABLE_NAME
		if (folderId != 0L) {
			qb.appendWhere("${PuzzlesColumn.FOLDER_ID}=$folderId")
		}
		if (filter != null) {
			if (!filter.showStateCompleted) {
				qb.appendWhere(" and " + PuzzlesColumn.STATE + "!=" + SudokuGame.GAME_STATE_COMPLETED)
			}
			if (!filter.showStateNotStarted) {
				qb.appendWhere(" and " + PuzzlesColumn.STATE + "!=" + SudokuGame.GAME_STATE_NOT_STARTED)
			}
			if (!filter.showStatePlaying) {
				qb.appendWhere(" and " + PuzzlesColumn.STATE + "!=" + SudokuGame.GAME_STATE_PLAYING)
			}
		}
		return qb.query(db, PuzzlesColumn.cols, null, null, null, null, sortOrder)
	}

	fun folderExists(folderName: String): Boolean = getFolderInfo(folderName) != null

	override fun close() {
		executorService.shutdownNow()
		openHelper.close()
	}
}

internal fun extractSudokuGameFromCursorRow(cursor: Cursor, isEditMode: Boolean): SudokuGame? {
	return extractSudokuGameFromRawData(getRawGameData(cursor), isEditMode)
}

internal fun extractSudokuGameFromRawData(rawGameData: RawGameData?, isEditMode: Boolean): SudokuGame? {
	if (rawGameData == null) return null
	val (board, dataVersion) = SudokuBoard.deserialize(rawGameData.cellsData, isEditMode)
	return SudokuGame(board).apply {
		id = rawGameData.id
		created = rawGameData.created
		lastPlayed = rawGameData.lastPlayed
		state = rawGameData.state
		mistakeCounter = rawGameData.mistakeCounter
		playingDuration = rawGameData.playingDuration
		userNote = rawGameData.userNote
		folderId = rawGameData.folderId
		commandStack.deserialize(rawGameData.commandStack, dataVersion)
	}
}

internal fun getRawGameData(cursor: Cursor): RawGameData? {
	try {
		val cellsDataColumnIndex = if (cursor.isNull(PuzzlesColumn.CELLS_DATA.idx)) PuzzlesColumn.ORIGINAL_VALUES.idx else PuzzlesColumn.CELLS_DATA.idx
		val gameData = RawGameData(
			id = cursor.getLong(PuzzlesColumn.ID.idx),
			folderId = cursor.getLong(PuzzlesColumn.FOLDER_ID.idx),
			created = cursor.getLong(PuzzlesColumn.CREATED.idx),
			state = cursor.getInt(PuzzlesColumn.STATE.idx),
			playingDuration = cursor.getLong(PuzzlesColumn.TIME.idx),
			mistakeCounter = cursor.getInt(PuzzlesColumn.MISTAKE_COUNTER.idx),
			lastPlayed = cursor.getLong(PuzzlesColumn.LAST_PLAYED.idx),
			cellsData = cursor.getString(cellsDataColumnIndex),
			commandStack = cursor.getString(PuzzlesColumn.COMMAND_STACK.idx),
			userNote = cursor.getString(PuzzlesColumn.USER_NOTE.idx) ?: ""
		)
		return gameData
	} catch (e: Exception) {    // this shouldn't normally happen, db corrupted
		Log.e(DB_TAG, "Error extracting SudokuGame from cursor", e)
		return null
	}
}

internal fun Cursor.forEach(callback: ((Cursor) -> Unit)) {
	if (moveToFirst()) {
		while (!isAfterLast) {
			callback(this)
			moveToNext()
		}
	}
	close()
}

internal val Cursor.originalValues: String
	get() = getString(PuzzlesColumn.ORIGINAL_VALUES.idx)

internal val Cursor.gameId: Long
	get() = getLong(PuzzlesColumn.ID.idx)

internal val Cursor.folderId: Long
	get() = getLong(FoldersColumn.ID.idx)

internal val Cursor.name: String
	get() = getString(FoldersColumn.NAME.idx) ?: ""

internal val Cursor.gameCreated: Long
	get() = getLong(PuzzlesColumn.CREATED.idx)

internal val Cursor.folderCreated: Long
	get() = getLong(FoldersColumn.CREATED.idx)

internal val Cursor.folderInfo: FolderInfo
	get() = FolderInfo(folderId, name, folderCreated)

const val DB_TAG = "SudokuDatabase"
