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

package org.moire.opensudoku

import android.app.Activity
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.provider.OpenableColumns
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import org.moire.opensudoku.db.AndroidDatabaseDriverFactory
import org.moire.opensudoku.db.OpenSudokuDatabase
import org.moire.opensudoku.gui.Tag
import org.moire.opensudoku.gui.screen.SudokuScanActivity
import org.moire.opensudoku.repository.DatabaseSeeder
import org.moire.opensudoku.repository.SqlDelightSudokuRepository
import org.moire.opensudoku.settings.AndroidSettingsFactory
import org.moire.opensudoku.settings.GameSettingsRepository
import org.moire.opensudoku.ui.OpenSudokuApp

class MainActivity : ComponentActivity() {

	private var pendingScanCallback: ((String) -> Unit)? = null

	private val scanLauncher = registerForActivityResult(
		ActivityResultContracts.StartActivityForResult()
	) { result ->
		if (result.resultCode == Activity.RESULT_OK) {
			val cellCollection = result.data?.getStringExtra(Tag.CELL_COLLECTION)
			if (!cellCollection.isNullOrEmpty()) {
				pendingScanCallback?.invoke(cellCollection)
			}
		}
		pendingScanCallback = null
	}

	override fun onCreate(savedInstanceState: Bundle?) {
		super.onCreate(savedInstanceState)
		enableEdgeToEdge()

		setContent {
			val context = LocalContext.current
			val database = remember {
				val driver = AndroidDatabaseDriverFactory(context).createDriver()
				val db = OpenSudokuDatabase(driver)
				DatabaseSeeder.seedIfEmpty(db)
				db
			}
			val repository = remember(database) {
				SqlDelightSudokuRepository(database)
			}
			val settingsRepository = remember(context) {
				val settings = AndroidSettingsFactory(context).createSettings()
				GameSettingsRepository(settings)
			}

			var externalFileContent by remember { mutableStateOf<String?>(null) }
			var externalFileName by remember { mutableStateOf<String?>(null) }

			LaunchedEffect(intent) {
				handleImportIntent(intent) { content, name ->
					externalFileContent = content
					externalFileName = name
				}
			}

			OpenSudokuApp(
				repository = repository,
				settingsRepository = settingsRepository,
				onScanPuzzle = { folderId, onScanned ->
					pendingScanCallback = onScanned
					val scanIntent = Intent(this@MainActivity, SudokuScanActivity::class.java).apply {
						putExtra(Tag.FOLDER_ID, folderId)
					}
					scanLauncher.launch(scanIntent)
				},
				externalFileContent = externalFileContent,
				externalFileName = externalFileName,
				onExternalFileImported = {
					externalFileContent = null
					externalFileName = null
				}
			)
		}
	}

	override fun onNewIntent(intent: Intent) {
		super.onNewIntent(intent)
		setIntent(intent)
	}

	private fun handleImportIntent(
		incomingIntent: Intent?,
		onContent: (content: String, fileName: String?) -> Unit
	) {
		if (incomingIntent == null) return
		val action = incomingIntent.action
		val isView = action == Intent.ACTION_VIEW
		val isSend = action == Intent.ACTION_SEND
		if (!isView && !isSend) return

		val uri: Uri? = incomingIntent.data
			?: if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
				incomingIntent.getParcelableExtra(Intent.EXTRA_STREAM, Uri::class.java)
			} else {
				@Suppress("DEPRECATION")
				incomingIntent.getParcelableExtra(Intent.EXTRA_STREAM)
			}

		var fileName: String? = null
		val textContent = if (uri != null) {
			try {
				val cursor = contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)
				cursor?.use {
					if (it.moveToFirst()) {
						val index = it.getColumnIndex(OpenableColumns.DISPLAY_NAME)
						if (index >= 0) {
							fileName = it.getString(index)
						}
					}
				}
				if (fileName == null) {
					fileName = uri.lastPathSegment
				}
				contentResolver.openInputStream(uri)?.use { it.reader().readText() }
			} catch (_: Exception) {
				null
			}
		} else {
			incomingIntent.getStringExtra(Intent.EXTRA_TEXT)
		}

		if (!textContent.isNullOrBlank()) {
			onContent(textContent, fileName)
		}
	}
}
