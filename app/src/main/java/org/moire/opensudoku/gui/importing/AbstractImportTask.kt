/*
 * This file is part of Open Sudoku - an open-source Sudoku game.
 * Copyright (C) 2009-2023 by original authors.
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU General Public License as published by
 * the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 *
 * This program is distributed in the hope that it will be useful,
 * but WITHOUT ANY WARRANTY; without even the implied warranty of
 * MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE.  See the
 * GNU General Public License for more details.
 *
 * You should have received a copy of the GNU General Public License
 * along with this program.  If not, see <https://www.gnu.org/licenses/>.
 */

package org.moire.opensudoku.gui.importing

import android.content.Context
import androidx.fragment.app.FragmentManager
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.moire.opensudoku.R
import org.moire.opensudoku.db.SudokuDatabase
import org.moire.opensudoku.game.FolderInfo
import org.moire.opensudoku.gui.ProgressUpdater
import org.moire.opensudoku.gui.fragments.SimpleDialog
import java.time.Instant
import kotlin.reflect.KFunction2

/**
 * To add support for new import source, do following:
 *
 * 1) Subclass this class. Any input parameters specific for your import should be put in constructor of your class.
 * 2) In [.processImport] method process your data source (parse file or maybe download data from some other source) and save puzzles by calling [.importFolder]
 * and [.importGame] methods. Note that `importFolder` must be called first, otherwise `importGame` doesn't know where to put puzzles.
 * 3) Add code to [org.moire.opensudoku.gui.PuzzleImportActivity] which creates instance of your new class and passes it input parameters.
 */
abstract class AbstractImportTask {
	private lateinit var context: Context
	protected lateinit var database: SudokuDatabase
	private lateinit var folder: FolderInfo // currently processed folder
	private var foldersUsed = HashSet<String>() // count of processed folders
	protected lateinit var importError: String
	protected var importedCount = 0
	protected var duplicatesCount = 0
	protected var updatedCount = 0
	lateinit var progressUpdate: ProgressUpdater
		private set

	suspend fun importFromFile(
		context: Context,
		onImportFinished: KFunction2<Boolean, Long, Unit>,
		supportFragmentManager: FragmentManager,
		progressUpdate: ProgressUpdater
	) {
		this.context = context
		this.progressUpdate = progressUpdate
		var isSuccess = false
		withContext(Dispatchers.IO) {
			try {
				isSuccess = processImportInternal()
			} catch (e: Exception) {
				importError = context.getString(R.string.unknown_import_error)
			}
			withContext(Dispatchers.Main) {
				onPostExecute(isSuccess, onImportFinished, supportFragmentManager)
			}
		}
	}

	private fun onPostExecute(
		isSuccess: Boolean,
		onImportFinished: KFunction2<Boolean, Long, Unit>,
		supportFragmentManager: FragmentManager
	) {
		var resultMessage = ""
		if (isSuccess) {
			if (foldersUsed.size > 0) resultMessage += context.getString(R.string.puzzles_saved, foldersUsed.joinToString(", "))
			if (importedCount > 0) resultMessage += "\n" + context.resources.getQuantityString(R.plurals.imported_new_puzzles_count, importedCount, importedCount)
			if (duplicatesCount > 0) resultMessage += "\n" + context.resources.getQuantityString(R.plurals.skipped_already_existing_puzzles_count, duplicatesCount, duplicatesCount)
			if (updatedCount > 0) resultMessage += "\n" + context.resources.getQuantityString(R.plurals.updated_existing_puzzles_with_saved_in_progress_games_count, updatedCount, updatedCount)
		} else {
			resultMessage = importError
		}

		val folderId = if (foldersUsed.size == 1) folder.id else -1
		with(SimpleDialog()) {
			titleId = R.string.import_title
			message = resultMessage
			onDismiss = { onImportFinished(isSuccess, folderId) }
			show(supportFragmentManager)
		}
	}

	private suspend fun processImportInternal(): Boolean {
		SudokuDatabase(context, false).use { database ->
			try {
				this.database = database
				processImport(context)  // let subclass handle the import
			} catch (e: Exception) {
				importError = context.getString(R.string.invalid_format)
			}
		}

		if (importedCount + duplicatesCount + updatedCount == 0) {
			importError = context.getString(R.string.no_puzzles_found)
			return false
		}

		return true
	}

	/**
	 * Subclasses should do all import work in this method.
	 */
	protected abstract suspend fun processImport(context: Context)

	class ImportFolderInfo(val name: String, val createdEpoch: Long = 0) {
		var id: Long = 0
		var isCreated = false
	}

	/**
	 * Gets or creates folder to append new puzzles to it.
	 *
	 * @return folder ID
	 */
	protected fun ensureFolder(folderInfo: ImportFolderInfo): Long {
		if (folderInfo.isCreated) {
			return folderInfo.id
		}
		folder = database.insertFolder(folderInfo.name, if (folderInfo.createdEpoch > 0) folderInfo.createdEpoch else Instant.now().toEpochMilli())
		foldersUsed.add(folder.name)
		folderInfo.id = folder.id
		folderInfo.isCreated = true

		return folderInfo.id
	}
}
