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

import android.content.ClipData
import android.content.ClipDescription
import android.content.ClipboardManager
import android.content.ComponentName
import android.content.Intent
import android.os.Bundle
import android.util.Log
import android.view.Menu
import android.view.MenuItem
import android.view.ViewGroup
import android.widget.Toast
import androidx.activity.OnBackPressedCallback
import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import org.moire.opensudoku.R
import org.moire.opensudoku.db.SudokuDatabase
import org.moire.opensudoku.game.CellCollection
import org.moire.opensudoku.game.SudokuGame
import org.moire.opensudoku.gui.fragments.SimpleDialog
import org.moire.opensudoku.gui.inputmethod.IMControlPanel
import org.moire.opensudoku.utils.OptionsMenuItem
import org.moire.opensudoku.utils.addAll
import java.time.Instant

/**
 * Activity for editing content of puzzle.
 */
class PuzzleEditActivity : ThemedActivity() {
	private var originalValues: String = ""
	private lateinit var mDatabase: SudokuDatabase
	private lateinit var newPuzzle: SudokuGame
	private lateinit var mRootLayout: ViewGroup
	private lateinit var mClipboard: ClipboardManager
	private var cellCollection: CellCollection? = null
	override fun onCreate(savedInstanceState: Bundle?) {
		super.onCreate(savedInstanceState)

		setContentView(R.layout.sudoku_edit)
		mRootLayout = findViewById(R.id.root_layout)
		val mBoard = findViewById<SudokuBoardView>(R.id.board_view)
		mDatabase = SudokuDatabase(applicationContext, false)
		val intent = intent
		val action = intent.action
		val mPuzzleID: Long
		when (action) {
			Intent.ACTION_EDIT -> {
				// Requested to edit: set that state, and the data being edited.
				mPuzzleID = intent.getLongExtra(Tag.PUZZLE_ID, -1L)
				require(mPuzzleID >= 0L) { "Extra with key PUZZLE_ID is required." }
			}

			Intent.ACTION_INSERT -> {
				mPuzzleID = -1L
				intent.getStringExtra(Tag.CELL_COLLECTION)?.let { collectionStr ->
					val (newCellCollection, _) = CellCollection.deserialize(collectionStr)
					cellCollection = newCellCollection
				}
			}

			else -> {
				// Whoops, unknown action!  Bail.
				Log.e(javaClass.simpleName, "Unknown action, exiting.")
				finish()
				return
			}
		}
		if (savedInstanceState != null) {
			newPuzzle = SudokuGame.createEmptyGame()
			newPuzzle.restoreState(savedInstanceState)
		} else {
			if (mPuzzleID != -1L) { // existing puzzle, read it from database
				newPuzzle = mDatabase.getPuzzle(mPuzzleID)!!
				originalValues = newPuzzle.mCells.originalValues
				newPuzzle.reset()
				newPuzzle.mCells.markAllCellsAsEditable()
			} else {
				newPuzzle = SudokuGame.createEmptyGame()
				newPuzzle.folderId = intent.getLongExtra(Tag.FOLDER_ID, -1L)
				require(newPuzzle.folderId >= 0L) { "Extra with key FOLDER_ID is required." }
				cellCollection?.let { newPuzzle.mCells = it }
			}
		}
		mBoard.setGame(newPuzzle)
		val mInputMethods = findViewById<IMControlPanel>(R.id.input_methods)
		mInputMethods.initialize(mBoard, newPuzzle, null)

		// only SelectOnTap input method will be enabled
		for (im in mInputMethods.inputMethods) {
			im.isEnabled = false
		}
		mInputMethods.imSelectOnTap.isEnabled = true
		mInputMethods.activateInputMethod(IMControlPanel.INPUT_METHOD_SELECT_ON_TAP)
		mClipboard = getSystemService(CLIPBOARD_SERVICE) as ClipboardManager
		onBackPressedDispatcher.addCallback(this, object : OnBackPressedCallback(true) {
			override fun handleOnBackPressed() {
				if (isModified()) showSaveDialogAndOrFinish(true) else finish()
			}
		})
	}

	override fun onDestroy() {
		super.onDestroy()
		mDatabase.close()
	}

	override fun onSaveInstanceState(outState: Bundle) {
		super.onSaveInstanceState(outState)
		newPuzzle.saveState(outState)
	}

	override fun onCreateOptionsMenu(menu: Menu): Boolean {
		menu.addAll(OptionsMenuItems.entries)

		// Generate any additional actions that can be performed on the
		// overall list.  In a normal install, there are no additional
		// actions found here, but this allows other applications to extend
		// our menu with their own actions.
		val intent = Intent(null, intent.data)
		intent.addCategory(Intent.CATEGORY_ALTERNATIVE)
		menu.addIntentOptions(
			Menu.CATEGORY_ALTERNATIVE, 0, 0, ComponentName(this, PuzzleEditActivity::class.java), null, intent, 0, null
		)
		return true
	}

	override fun onPrepareOptionsMenu(menu: Menu): Boolean {
		super.onPrepareOptionsMenu(menu)
		if (!mClipboard.hasPrimaryClip()) {
			// If the clipboard doesn't contain data, disable the paste menu item.
			menu.findItem(OptionsMenuItems.PASTE.id)?.isEnabled = false
		} else if (!(mClipboard.primaryClipDescription!!.hasMimeType(ClipDescription.MIMETYPE_TEXT_PLAIN) || mClipboard.primaryClipDescription!!.hasMimeType(
				ClipDescription.MIMETYPE_TEXT_HTML
			))
		) {
			// This disables the paste menu item, since the clipboard has data but it is not plain text
			Toast.makeText(applicationContext, mClipboard.primaryClipDescription!!.getMimeType(0), Toast.LENGTH_SHORT).show()
			menu.findItem(OptionsMenuItems.PASTE.id)?.isEnabled = false
		} else {
			// This enables the paste menu item, since the clipboard contains plain text.
			menu.findItem(OptionsMenuItems.PASTE.id)?.isEnabled = true
		}
		return true
	}

	override fun onOptionsItemSelected(item: MenuItem): Boolean {
		when (item.itemId) {
			OptionsMenuItems.COPY.id -> {
				copyToClipboard()
				return true
			}

			OptionsMenuItems.PASTE.id -> {
				pasteFromClipboard()
				return true
			}

			OptionsMenuItems.CHECK_VALIDITY.id -> {
				when (getNumberOfSolutions()) {
					1 -> {
						SimpleDialog(supportFragmentManager).show(R.string.puzzle_solvable)
					}

					0 -> {
						SimpleDialog(supportFragmentManager).show(R.string.puzzle_has_no_solution)
					}

					else -> {
						SimpleDialog(supportFragmentManager).show(R.string.puzzle_has_multiple_solutions)
					}
				}
				return true
			}

			OptionsMenuItems.SAVE.id -> {
				showSaveDialogAndOrFinish(false)
				return true
			}

			OptionsMenuItems.DISCARD.id -> {
				finish()
				return true
			}
		}
		return super.onOptionsItemSelected(item)
	}

	private fun getNumberOfSolutions(): Int {
		newPuzzle.mCells.markCellsWithValuesAsNotEditable()
		val numberOfSolutions = newPuzzle.solutionCount
		newPuzzle.mCells.markAllCellsAsEditable()
		return numberOfSolutions
	}

	fun isModified(): Boolean {
		if (newPuzzle.mCells.isEmpty) {
			return false
		}
		if (newPuzzle.id < 0) {
			return true
		}
		newPuzzle.mCells.markCellsWithValuesAsNotEditable()
		val isOriginalModified = newPuzzle.mCells.originalValues != originalValues
		newPuzzle.mCells.markAllCellsAsEditable()
		return isOriginalModified
	}

	private fun savePuzzle() {
		newPuzzle.mCells.markCellsWithValuesAsNotEditable()
		newPuzzle.reset()
		newPuzzle.created = Instant.now().toEpochMilli()
		if (newPuzzle.id < 0L) {
			mDatabase.insertPuzzle(newPuzzle)
			Toast.makeText(applicationContext, R.string.puzzle_inserted, Toast.LENGTH_SHORT).show()
		} else {
			mDatabase.updatePuzzle(newPuzzle)
			Toast.makeText(applicationContext, R.string.puzzle_updated, Toast.LENGTH_SHORT).show()
		}

		originalValues = newPuzzle.mCells.originalValues
	}

	internal fun showSaveDialogAndOrFinish(askAndFinish: Boolean) {
		val dialog = with(SimpleDialog(supportFragmentManager)) {
			positiveButtonString = R.string.save
			positiveButtonCallback = {
				savePuzzle()
				if (askAndFinish) {
					finish()
				} else {
					newPuzzle.mCells.markAllCellsAsEditable()
				}
			}
			if (askAndFinish) {
				negativeButtonString = R.string.discard
				negativeButtonCallback = ::finish
			}
			this
		}

		// check number of solutions
		val numberOfSolutions = getNumberOfSolutions()
		if (numberOfSolutions == 0) {
			dialog.show(
				applicationContext.getString(R.string.puzzle_has_no_solution) + "\n" + applicationContext.getString(R.string.do_you_want_to_save_anyway)
			)
			return
		} else if (numberOfSolutions > 1) {
			dialog.show(
				applicationContext.getString(R.string.puzzle_has_multiple_solutions) + "\n" + applicationContext.getString(R.string.do_you_want_to_save_anyway)
			)
			return
		}

		// check already existing puzzles
		val existingPuzzle = mDatabase.findPuzzle(newPuzzle.mCells)
		if (existingPuzzle != null) {
			dialog.show(
				applicationContext.getString(
					R.string.puzzle_already_exists,
					mDatabase.getFolderInfo(existingPuzzle.folderId)?.name
				) + "\n" + applicationContext.getString(R.string.do_you_want_to_save_anyway)
			)
			return
		}

		if (askAndFinish) {
			dialog.show(applicationContext.getString(R.string.press_ok_to_save))
			return
		}

		// no dialog necessary, save and finish is invoked
		dialog.positiveButtonCallback?.invoke()
	}

	/**
	 * Copies puzzle to primary clipboard in a plain text format (81 character string).
	 *
	 * @see CellCollection.serialize
	 */
	private fun copyToClipboard() {
		val cells = newPuzzle.mCells
		val serializedCells: String = cells.serialize(CellCollection.DATA_VERSION_PLAIN)
		val clipData = ClipData.newPlainText("Sudoku Puzzle", serializedCells)
		mClipboard.setPrimaryClip(clipData)
		Toast.makeText(applicationContext, R.string.copied_to_clipboard, Toast.LENGTH_SHORT).show()
	}

	/**
	 * Pastes puzzle from primary clipboard in any of the supported formats.
	 *
	 * @see CellCollection.serialize
	 */
	private fun pasteFromClipboard() {
		if (!mClipboard.hasPrimaryClip() || (
				mClipboard.primaryClipDescription?.hasMimeType(ClipDescription.MIMETYPE_TEXT_PLAIN) != true &&
					mClipboard.primaryClipDescription?.hasMimeType(ClipDescription.MIMETYPE_TEXT_HTML) != true
				)
		) {
			Toast.makeText(applicationContext, R.string.invalid_mime_type, Toast.LENGTH_LONG).show()
			return
		}

		val clipDataItem = mClipboard.primaryClip!!.getItemAt(0)
		val clipDataText = clipDataItem.text.toString()
		val clipDataVersion = CellCollection.getDataVersion(clipDataText)
		if (clipDataVersion >= CellCollection.DATA_VERSION_PLAIN) {
			val cells: CellCollection = try {
				val (cells, _) = CellCollection.deserialize(clipDataText)
				cells
			} catch (e: Exception) {
				Toast.makeText(applicationContext, R.string.invalid_puzzle_format, Toast.LENGTH_LONG).show()
				return
			}

			newPuzzle.mCells = cells
			(mRootLayout.getChildAt(0) as SudokuBoardView).cells = cells
			Toast.makeText(applicationContext, R.string.pasted_from_clipboard, Toast.LENGTH_SHORT).show()
		} else {
			Toast.makeText(applicationContext, R.string.invalid_puzzle_format, Toast.LENGTH_LONG).show()
		}
	}

	companion object {
		enum class OptionsMenuItems(
			@StringRes override val titleRes: Int, @DrawableRes override val iconRes: Int = 0, override val shortcutKey: Char = Char(0)
		) : OptionsMenuItem {
			COPY(android.R.string.copy),
			PASTE(android.R.string.paste),
			CHECK_VALIDITY(R.string.check_validity),
			SAVE(R.string.save, R.drawable.ic_save, 's'),
			DISCARD(R.string.discard, R.drawable.ic_close, 'd');

			override val id = ordinal + Menu.FIRST
			override val isAction: Boolean = false
		}
	}
}
