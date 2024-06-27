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
import android.net.Uri
import android.text.format.DateFormat
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.moire.opensudoku.R
import org.moire.opensudoku.db.SudokuInvalidFormatException
import org.moire.opensudoku.db.forEach
import org.moire.opensudoku.db.originalValues
import org.moire.opensudoku.utils.getFileName
import java.io.BufferedReader
import java.io.InputStreamReader
import java.net.URL
import java.util.Date

/**
 * Handles import of Sudoku Exchange "Puzzle Bank" files (see https://github.com/grantm/sudoku-exchange-puzzle-bank)
 */
val SepbRegex = """\s*\w+\s+(?<cellValues>\d{81})\s+\d+.\d+\s*""".toRegex()

class SepbImportTask(private val mUri: Uri) : AbstractImportTask() {
	@Throws(SudokuInvalidFormatException::class)
	override suspend fun processImport(context: Context) {
		val folderName = mUri.getFileName(context.contentResolver)
			?: "${context.getString(R.string.import_title)} ${DateFormat.format("yyyy-MM-dd HH:mm:ss", Date())}"
		val folderInfo = ImportFolderInfo(folderName)
		val isr: InputStreamReader = if (mUri.scheme == "content") {
			val contentResolver = context.contentResolver
			InputStreamReader(contentResolver.openInputStream(mUri))
		} else {
			val url = URL("$mUri")
			InputStreamReader(withContext(Dispatchers.IO) {
				url.openStream()
			})
		}

		val newPuzzles = HashSet<String>()
		BufferedReader(isr).useLines { lineSequence ->
			lineSequence.forEach { inputLine ->
				SepbRegex.find(inputLine)?.also { newPuzzles.add(it.groups["cellValues"]?.value!!) }
				mProgressUpdate.maxValue = newPuzzles.size
			}
		}

		// skip existing puzzles and count duplicates
		mDatabase.getPuzzleListCursor().forEach { c -> if (newPuzzles.remove(c.originalValues)) duplicatesCount += 1 }

		mProgressUpdate.currentValue = 0
		mProgressUpdate.maxValue = newPuzzles.size
		for (values in newPuzzles) {
			mProgressUpdate.currentValue += 1
			mDatabase.insertPuzzle(values, ensureFolder(folderInfo))
			importedCount += 1
		}
	}
}
