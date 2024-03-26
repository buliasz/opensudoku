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

package org.moire.opensudoku.gui.fragments

import android.app.Dialog
import android.content.ClipData
import android.content.ClipboardManager
import android.content.DialogInterface
import android.os.Bundle
import android.widget.Toast
import androidx.appcompat.app.AlertDialog
import androidx.fragment.app.DialogFragment
import org.moire.opensudoku.R
import org.moire.opensudoku.db.SudokuDatabase
import org.moire.opensudoku.game.CellCollection

class CopyToClpDialogFragment(private val mDatabase: SudokuDatabase, private val mClipboard: ClipboardManager) : DialogFragment() {
	var puzzleID: Long = 0
	private var checkedItemIndex: Int = 0

	override fun onCreateDialog(savedInstanceState: Bundle?): Dialog {
		val builder = AlertDialog.Builder(requireActivity())
			.setTitle(R.string.copy_to_clp)
			.setSingleChoiceItems(R.array.puzzle_value_types, checkedItemIndex) { _: DialogInterface?, whichButton: Int ->
				checkedItemIndex = whichButton
			}
			.setPositiveButton(android.R.string.copy) { _: DialogInterface?, _: Int ->
				val serializedValues: String
				val puzzle = mDatabase.getPuzzle(puzzleID)!!
				val selectedItem = resources.getStringArray(R.array.puzzle_value_types)[checkedItemIndex]
				serializedValues = if (selectedItem == getString(R.string.puzzle_value_initial)) {
					puzzle.mCells.originalValues
				} else {
					puzzle.mCells.serialize(CellCollection.DATA_VERSION_PLAIN)
				}
				val clipData = ClipData.newPlainText("Sudoku Puzzle", serializedValues)
				mClipboard.setPrimaryClip(clipData)
				Toast.makeText(activity, R.string.copied_to_clipboard, Toast.LENGTH_SHORT).show()
			}
			.setNeutralButton(android.R.string.cancel) { _: DialogInterface?, _: Int -> }

		return builder.create()
	}
}
