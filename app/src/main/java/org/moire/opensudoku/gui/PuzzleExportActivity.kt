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

package org.moire.opensudoku.gui

import android.app.Activity
import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.text.format.DateFormat
import androidx.activity.result.contract.ActivityResultContracts
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.moire.opensudoku.R
import org.moire.opensudoku.db.SudokuDatabase
import org.moire.opensudoku.gui.exporting.FileExportTask
import org.moire.opensudoku.gui.exporting.FileExportTaskParams
import org.moire.opensudoku.gui.fragments.DialogParams
import org.moire.opensudoku.gui.fragments.SimpleDialog
import org.moire.opensudoku.utils.getFileName
import java.io.FileNotFoundException
import java.util.Date

class PuzzleExportActivity : ThemedActivity() {
	private lateinit var fileExportTask: FileExportTask
	private lateinit var exportParams: FileExportTaskParams
	private lateinit var finishDialog: SimpleDialog

	override fun onCreate(savedInstanceState: Bundle?) {
		super.onCreate(savedInstanceState)

		setContentView(R.layout.progress)
		setTitle(R.string.export)

		fileExportTask = FileExportTask()
		exportParams = FileExportTaskParams()
		@Suppress("HardCodedStringLiteral") require(intent.hasExtra(Tag.FOLDER_ID)) { "No 'FOLDER_ID' extra provided, exiting." }
		val folderId = intent.getLongExtra(Tag.FOLDER_ID, ALL_IDS)
		exportParams.folderId = folderId
		val puzzleId = intent.getLongExtra(Tag.PUZZLE_ID, ALL_IDS)
		exportParams.puzzleId = puzzleId
		@Suppress("HardCodedStringLiteral")
		val timestamp = DateFormat.format("yyyy-MM-dd_HH-mm-ss", Date()).toString()

		val fileName = if (folderId == ALL_IDS) {
			@Suppress("HardCodedStringLiteral") "all-folders-$timestamp"
		} else {
			val folderName = SudokuDatabase(applicationContext, true).use { database ->
				val folder = database.getFolderInfo(folderId)
				@Suppress("HardCodedStringLiteral") require(folder != null) { "Folder with id $folderId not found, exiting." }
				folder.name
			}
			if (puzzleId != ALL_IDS) "$folderName-$puzzleId-$timestamp" else "$folderName-$timestamp"
		}

		registerForActivityResult(ActivityResultContracts.StartActivityForResult()) { result ->
			if (result.resultCode == Activity.RESULT_OK) {
				result.data?.data?.let(::startExportToFileTask)
			} else if (result.resultCode == RESULT_CANCELED) {
				finish()
			}
		}.launch(
			@Suppress("HardCodedStringLiteral")
			Intent(Intent.ACTION_CREATE_DOCUMENT)
				.addCategory(Intent.CATEGORY_OPENABLE)
				.setType("application/x-opensudoku")
				.putExtra(Intent.EXTRA_TITLE, "$fileName.opensudoku")
		)

		registerDialogsListeners()
	}

	private fun registerDialogsListeners() {
		finishDialog = SimpleDialog(DialogParams().apply { resultKey = "PuzzleExportResult" })
		finishDialog.registerOnDismissCallback(this) { finish() }
	}

	private fun startExportToFileTask(uri: Uri) {
		fileExportTask.onExportFinishedListener = { result ->
			withContext(Dispatchers.Main) {
				if (result?.isSuccess == true) {
					finishDialog.show(supportFragmentManager, getString(R.string.puzzles_have_been_exported, result.filename))
				} else {
					finishDialog.show(supportFragmentManager, R.string.unknown_export_error)
				}
			}
		}
		try {
			exportParams.fileOutputStream = contentResolver.openOutputStream(uri)
			exportParams.filename = uri.getFileName(contentResolver)
		} catch (e: FileNotFoundException) {
			finishDialog.show(supportFragmentManager, R.string.unknown_export_error)
		}


		ProgressUpdater(applicationContext, findViewById(R.id.progress_bar)).apply {
			titleTextView = findViewById(R.id.progress_introduction)
			titleStringRes = R.string.exporting
			progressTextView = findViewById(R.id.progress_status_text)
			progressStringRes = R.string.exported_num
		}.use { progressUpdater ->
			CoroutineScope(Dispatchers.IO).launch {
				fileExportTask.exportToFile(this@PuzzleExportActivity, exportParams, progressUpdater)
			}
		}
	}

	companion object {
		const val ALL_IDS: Long = -1 // export all folders
	}
}

