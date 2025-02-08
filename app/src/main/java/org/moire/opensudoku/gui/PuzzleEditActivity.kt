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
import androidx.activity.viewModels
import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import org.moire.opensudoku.R
import org.moire.opensudoku.game.SudokuBoard
import org.moire.opensudoku.game.SudokuGame
import org.moire.opensudoku.gui.fragments.DialogParams
import org.moire.opensudoku.gui.fragments.SimpleDialog
import org.moire.opensudoku.gui.inputmethod.IMControlPanel
import org.moire.opensudoku.utils.OptionsMenuItem
import org.moire.opensudoku.utils.ThemeUtils
import org.moire.opensudoku.utils.addAll
import java.time.Instant
import kotlin.getValue

/**
 * Activity for editing content of puzzle.
 */
class PuzzleEditActivity : ThemedActivity() {
	val viewModel: DbKeeperViewModel by viewModels()

	private lateinit var rootLayout: ViewGroup
	private var originalValues: String = ""
	private var newPuzzle: SudokuGame? = null
	private var saveAndFinishDialog: SimpleDialog? = null
	private var saveDialog: SimpleDialog? = null
	private var board: SudokuBoard? = null

	override fun onCreate(savedInstanceState: Bundle?) {
		super.onCreate(savedInstanceState)

		setContentView(R.layout.sudoku_edit)
		rootLayout = findViewById(R.id.root_layout)
		val boardView = findViewById<SudokuBoardView>(R.id.board_view)
		viewModel.initDb(applicationContext, false) { db ->
			val intent = intent
			val action = intent.action
			val puzzleID: Long
			when (action) {
				Intent.ACTION_EDIT -> {
					// Requested to edit: set that state, and the data being edited.
					puzzleID = intent.getLongExtra(Tag.PUZZLE_ID, -1L)
					@Suppress("HardCodedStringLiteral") require(puzzleID >= 0L) { "Extra with key PUZZLE_ID is required." }
				}

				Intent.ACTION_INSERT -> {
					puzzleID = -1L
					intent.getStringExtra(Tag.CELL_COLLECTION)?.let { collectionStr ->
						val (newBoard, _) = SudokuBoard.deserialize(collectionStr, true)
						board = newBoard
					}
				}

				else -> {
					@Suppress("HardCodedStringLiteral") Log.e(javaClass.simpleName, "Unknown action, exiting.")
					finish()
					return@initDb
				}
			}

			newPuzzle = if (savedInstanceState != null) {
				SudokuGame.createEmptyGame(true).apply {
					restoreState(savedInstanceState)
				}
			} else {
				if (puzzleID != -1L) { // existing puzzle, read it from database
					db.getPuzzle(puzzleID, true)!!.apply {
						originalValues = board.originalValues
						reset()
					}
				} else {
					SudokuGame.createEmptyGame(true).apply {
						folderId = intent.getLongExtra(Tag.FOLDER_ID, -1L)
						@Suppress("HardCodedStringLiteral") require(folderId >= 0L) { "Extra with key FOLDER_ID is required." }
						this@PuzzleEditActivity.board?.let { board = it }
					}
				}
			}

			boardView.setGame(newPuzzle!!)
			val inputMethodsView = findViewById<IMControlPanel>(R.id.input_methods)
			inputMethodsView.initialize(boardView, newPuzzle!!, null)

			// only SelectOnTap input method will be enabled
			for (im in inputMethodsView.inputMethods) {
				im.isEnabled = false
			}

			inputMethodsView.imSelectOnTap.isEnabled = true
			inputMethodsView.activateInputMethod(IMControlPanel.INPUT_METHOD_SELECT_ON_TAP)
			onBackPressedDispatcher.addCallback(this, object : OnBackPressedCallback(true) {
				override fun handleOnBackPressed() {
					showSaveDialog(true)
				}
			})

			registerDialogsListeners()
			ThemeUtils.applyConfiguredThemeToSudokuBoardView(boardView, this@PuzzleEditActivity)
		}
	}

	override fun onDestroy() {
		super.onDestroy()
	}

	override fun onSaveInstanceState(outState: Bundle) {
		super.onSaveInstanceState(outState)
		newPuzzle?.saveState(outState)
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

		val clipboard = getSystemService(CLIPBOARD_SERVICE) as ClipboardManager
		if (!clipboard.hasPrimaryClip()) {
			// If the clipboard doesn't contain data, disable the paste menu item.
			menu.findItem(OptionsMenuItems.PASTE.id)?.isEnabled = false
		} else if (!(clipboard.primaryClipDescription!!.hasMimeType(ClipDescription.MIMETYPE_TEXT_PLAIN) || clipboard.primaryClipDescription!!.hasMimeType(
				ClipDescription.MIMETYPE_TEXT_HTML
			))
		) {
			// This disables the paste menu item, since the clipboard has data but it is not plain text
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
				when (newPuzzle!!.solutionCount) {
					1 -> {
						SimpleDialog().show(supportFragmentManager, R.string.puzzle_solvable)
					}

					0 -> {
						SimpleDialog().show(supportFragmentManager, R.string.puzzle_has_no_solution)
					}

					else -> {
						SimpleDialog().show(supportFragmentManager, R.string.puzzle_has_multiple_solutions)
					}
				}
				return true
			}

			OptionsMenuItems.SAVE.id -> {
				showSaveDialog(false)
				return true
			}

			OptionsMenuItems.DISCARD.id -> {
				finish()
				return true
			}
		}
		return super.onOptionsItemSelected(item)
	}

	fun isModified(): Boolean {
		val newPuzzle = newPuzzle ?: return false
		if (newPuzzle.board.isEmpty) {
			return false
		}
		if (newPuzzle.id < 0) {
			return true
		}
		val isOriginalModified = newPuzzle.board.originalValues != originalValues
		return isOriginalModified
	}

	private fun savePuzzle() {
		newPuzzle!!.reset()
		newPuzzle!!.created = Instant.now().toEpochMilli()
		if (newPuzzle!!.id < 0L) {
			newPuzzle!!.id = viewModel.db!!.insertPuzzle(newPuzzle!!)
			Toast.makeText(applicationContext, R.string.puzzle_created, Toast.LENGTH_SHORT).show()
		} else {
			viewModel.db!!.updatePuzzle(newPuzzle!!)
			Toast.makeText(applicationContext, R.string.puzzle_updated, Toast.LENGTH_SHORT).show()
		}

		originalValues = newPuzzle!!.board.originalValues
	}

	private fun registerDialogsListeners() {
		saveDialog = SimpleDialog(DialogParams().apply {
			resultKey = "PuzzleEditSaveDialog"
			positiveButtonString = R.string.save
		}).apply {
			registerPositiveButtonCallback(this@PuzzleEditActivity) {
				savePuzzle()
			}
		}

		saveAndFinishDialog = SimpleDialog(DialogParams().apply {
			resultKey = "PuzzleEditSaveAndFinish"
			positiveButtonString = R.string.save
			negativeButtonString = R.string.discard
		}).apply {
			registerPositiveButtonCallback(this@PuzzleEditActivity) {
				savePuzzle()
				finish()
			}
			registerNegativeButtonCallback(this@PuzzleEditActivity, ::finish)
		}
	}

	internal fun showSaveDialog(shouldFinish: Boolean) {
		if (!isModified()) {
			Toast.makeText(applicationContext, getString(R.string.puzzle_already_saved), Toast.LENGTH_SHORT).show()
			if (shouldFinish) finish()
			return
		}

		val dialog = (if (shouldFinish) saveAndFinishDialog else saveDialog)!!

		// check number of solutions
		val numberOfSolutions = newPuzzle!!.solutionCount
		if (numberOfSolutions == 0) {
			dialog.show(supportFragmentManager, applicationContext.getString(R.string.puzzle_has_no_solution) + "\n"
					+ applicationContext.getString(R.string.do_you_want_to_save_anyway)
			)
			return
		} else if (numberOfSolutions > 1) {
			dialog.show(supportFragmentManager, applicationContext.getString(R.string.puzzle_has_multiple_solutions) + "\n"
					+ applicationContext.getString(R.string.do_you_want_to_save_anyway)
			)
			return
		}

		// ask for confirmation if this new or modified puzzle already exists elsewhere
		val existingPuzzle = viewModel.db!!.findPuzzle(newPuzzle!!.board.originalValues, false)
		if (existingPuzzle != null) {
			dialog.show(supportFragmentManager, applicationContext.getString(
					R.string.puzzle_already_exists,
					viewModel.db!!.getFolderInfo(existingPuzzle.folderId)?.name
				) + "\n"
					+ applicationContext.getString(R.string.do_you_want_to_save_anyway))
			return
		}

		if (shouldFinish) {
			dialog.show(supportFragmentManager, R.string.do_you_want_to_save)
			return
		}

		// no dialog necessary, toast message will confirm the action
		savePuzzle()
	}

	/**
	 * Copies puzzle to primary clipboard in a plain text format (81 character string).
	 *
	 * @see SudokuBoard.serialize
	 */
	private fun copyToClipboard() {
		val cells = newPuzzle!!.board
		val serializedCells: String = cells.serialize(SudokuBoard.DATA_VERSION_PLAIN)
		val clipData = ClipData.newPlainText(getString(R.string.sudoku_puzzle), serializedCells)
		val clipboard = getSystemService(CLIPBOARD_SERVICE) as ClipboardManager
		clipboard.setPrimaryClip(clipData)
		Toast.makeText(applicationContext, R.string.copied_to_clipboard, Toast.LENGTH_SHORT).show()
	}

	/**
	 * Pastes puzzle from primary clipboard in any of the supported formats.
	 *
	 * @see SudokuBoard.serialize
	 */
	private fun pasteFromClipboard() {
		val clipboard = getSystemService(CLIPBOARD_SERVICE) as ClipboardManager
		if (!clipboard.hasPrimaryClip() || (
				clipboard.primaryClipDescription?.hasMimeType(ClipDescription.MIMETYPE_TEXT_PLAIN) != true &&
					clipboard.primaryClipDescription?.hasMimeType(ClipDescription.MIMETYPE_TEXT_HTML) != true
				)
		) {
			Toast.makeText(applicationContext, R.string.invalid_mime_type, Toast.LENGTH_LONG).show()
			return
		}

		val clipDataItem = clipboard.primaryClip!!.getItemAt(0)
		val clipDataText = clipDataItem.text.toString()
		val clipDataVersion = SudokuBoard.getDataVersion(clipDataText)
		if (clipDataVersion >= SudokuBoard.DATA_VERSION_PLAIN) {
			val board: SudokuBoard = try {
				val (board, _) = SudokuBoard.deserialize(clipDataText, true)
				board
			} catch (_: Exception) {
				Toast.makeText(applicationContext, R.string.invalid_puzzle_format, Toast.LENGTH_LONG).show()
				return
			}

			newPuzzle!!.board = board
			newPuzzle!!.board = board
			(rootLayout.getChildAt(0) as SudokuBoardView).board = board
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
