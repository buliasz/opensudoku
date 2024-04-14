/*
 * This file is part of Open Sudoku - an open-source Sudoku game.
 * Copyright (C) 2009-2024 by original authors.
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

import android.content.ClipboardManager
import android.content.ComponentName
import android.content.Intent
import android.os.Bundle
import android.util.Log
import android.view.KeyEvent
import android.view.LayoutInflater
import android.view.Menu
import android.view.MenuItem
import android.view.View
import android.widget.TextView
import androidx.activity.result.ActivityResultLauncher
import androidx.activity.result.contract.ActivityResultContracts
import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import androidx.preference.PreferenceManager
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import org.moire.opensudoku.R
import org.moire.opensudoku.db.SudokuDatabase
import org.moire.opensudoku.game.SudokuGame
import org.moire.opensudoku.gui.fragments.CopyToClpDialogFragment
import org.moire.opensudoku.gui.fragments.DeletePuzzleDialogFragment
import org.moire.opensudoku.gui.fragments.EditUserNoteDialogFragment
import org.moire.opensudoku.gui.fragments.FilterDialogFragment
import org.moire.opensudoku.gui.fragments.ResetAllDialogFragment
import org.moire.opensudoku.gui.fragments.ResetPuzzleDialogFragment
import org.moire.opensudoku.gui.fragments.SortDialogFragment
import org.moire.opensudoku.utils.ContextMenuItem
import org.moire.opensudoku.utils.OptionsMenuItem
import org.moire.opensudoku.utils.addAll

private const val DeletePuzzleID = "DeletePuzzleID"
private const val ResetPuzzleID = "ResetPuzzleID"
private const val EditUserNotePuzzleID = "EditUserNotePuzzleID"
private const val CopyToClpPuzzleID = "CopyToClpPuzzleID"

class PuzzleListActivity : ThemedActivity() {
	private lateinit var mScanActivityResult: ActivityResultLauncher<Intent>
	private lateinit var editUserNoteDialog: EditUserNoteDialogFragment
	private lateinit var resetPuzzleDialog: ResetPuzzleDialogFragment
	private lateinit var deletePuzzleDialog: DeletePuzzleDialogFragment
	private lateinit var filterDialog: FilterDialogFragment
	private lateinit var sortDialog: SortDialogFragment
	private lateinit var resetAllDialog: ResetAllDialogFragment
	private lateinit var copyToClpDialog: CopyToClpDialogFragment
	private var mFolderID: Long = 0

	// input parameters for dialogs
	private lateinit var mListFilter: PuzzleListFilter
	private lateinit var mListSorter: PuzzleListSorter

	private lateinit var mFilterStatus: TextView
	private lateinit var recyclerView: RecyclerView
	private lateinit var mAdapter: PuzzleListRecyclerAdapter

	private lateinit var mDatabase: SudokuDatabase
	private lateinit var mFolderDetailLoader: FolderDetailLoader
	private lateinit var mClipboard: ClipboardManager

	override fun onCreate(savedInstanceState: Bundle?) {
		super.onCreate(savedInstanceState)
		setContentView(R.layout.sudoku_list)
		mFilterStatus = findViewById(R.id.filter_status)
		setDefaultKeyMode(DEFAULT_KEYS_SHORTCUT)
		mDatabase = SudokuDatabase(applicationContext, true)
		mFolderDetailLoader = FolderDetailLoader(applicationContext)
		val intent = intent

		mFolderID = if (intent.hasExtra(Tag.FOLDER_ID)) {
			intent.getLongExtra(Tag.FOLDER_ID, 0)
		} else {
			Log.d(javaClass.simpleName, "No '${Tag.FOLDER_ID}' extra provided, exiting.")
			finish()
			return
		}

		val settings = PreferenceManager.getDefaultSharedPreferences(applicationContext)
		with(PuzzleListFilter(applicationContext)) {
			showStateNotStarted = settings.getBoolean(FILTER_STATE_NOT_STARTED, true)
			showStatePlaying = settings.getBoolean(FILTER_STATE_PLAYING, true)
			showStateCompleted = settings.getBoolean(FILTER_STATE_SOLVED, true)
			mListFilter = this
		}

		with(PuzzleListSorter()) {
			sortType = settings.getInt(SORT_TYPE, PuzzleListSorter.SORT_BY_CREATED)
			isAscending = (settings.getBoolean(SORT_ORDER, false))
			mListSorter = this
		}

		updateTitle()
		updateFilterStatus()

		val puzzlesCursor = mDatabase.getPuzzleListCursor(mFolderID, mListFilter, mListSorter.sortOrder)
		mAdapter = PuzzleListRecyclerAdapter(this, puzzlesCursor, ::playSudoku)
		mClipboard = getSystemService(CLIPBOARD_SERVICE) as ClipboardManager

		recyclerView = findViewById(R.id.puzzle_list_recycler)
		recyclerView.adapter = mAdapter
		recyclerView.layoutManager = LinearLayoutManager(this)
		registerForContextMenu(recyclerView)

		resetPuzzleDialog = ResetPuzzleDialogFragment(mDatabase, ::updateList)
		deletePuzzleDialog = DeletePuzzleDialogFragment(mDatabase, settings, ::updateList)
		filterDialog = FilterDialogFragment(mListFilter, settings, ::updateList)
		sortDialog = SortDialogFragment(mListSorter, settings, ::updateList)
		resetAllDialog = ResetAllDialogFragment(mDatabase, mFolderID, ::updateList)
		copyToClpDialog = CopyToClpDialogFragment(mDatabase, mClipboard)

		val factory = LayoutInflater.from(this)
		editUserNoteDialog = EditUserNoteDialogFragment(factory, mDatabase, ::updateList)

		mScanActivityResult = registerForActivityResult(ActivityResultContracts.StartActivityForResult()) { result ->
			if (result.resultCode == RESULT_OK && result.data?.getStringExtra(Tag.CELL_COLLECTION) != null) {
				startActivity(
					Intent(this, PuzzleEditActivity::class.java)
						.setAction(Intent.ACTION_INSERT)
						.putExtra(Tag.FOLDER_ID, mFolderID)
						.putExtra(Tag.CELL_COLLECTION, result.data?.getStringExtra(Tag.CELL_COLLECTION))
				)
			}
		}
	}

	override fun onDestroy() {
		super.onDestroy()
		mDatabase.close()
		mFolderDetailLoader.close()
		mAdapter.close()
	}

	override fun onSaveInstanceState(outState: Bundle) {
		super.onSaveInstanceState(outState)
		outState.putLong(DeletePuzzleID, deletePuzzleDialog.puzzleID)
		outState.putLong(ResetPuzzleID, resetPuzzleDialog.puzzleID)
		outState.putLong(EditUserNotePuzzleID, editUserNoteDialog.puzzleId)
		outState.putLong(CopyToClpPuzzleID, copyToClpDialog.puzzleID)
	}

	override fun onRestoreInstanceState(state: Bundle) {
		super.onRestoreInstanceState(state)
		deletePuzzleDialog.puzzleID = state.getLong(DeletePuzzleID)
		resetPuzzleDialog.puzzleID = state.getLong(ResetPuzzleID)
		editUserNoteDialog.puzzleId = state.getLong(EditUserNotePuzzleID)
		copyToClpDialog.puzzleID = state.getLong(CopyToClpPuzzleID)
	}

	override fun onResume() {
		super.onResume()
		updateTitle()
		updateList()
	}

	override fun onKeyDown(keyCode: Int, event: KeyEvent): Boolean {
		// if there is no activity in history and back button was pressed, go
		// to FolderListActivity, which is the root activity.
		if (isTaskRoot && keyCode == KeyEvent.KEYCODE_BACK) {
			startActivity(Intent(this, FolderListActivity::class.java))
			finish()
			return true
		}
		return super.onKeyDown(keyCode, event)
	}

	override fun onCreateOptionsMenu(menu: Menu): Boolean {
		super.onCreateOptionsMenu(menu)

		menu.addAll(OptionsMenuItems.entries)

		// Generate any additional actions that can be performed on the
		// overall list. In a normal install, there are no additional
		// actions found here, but this allows other applications to extend
		// our menu with their own actions.
		val intent = Intent(null, intent.data)
		intent.addCategory(Intent.CATEGORY_ALTERNATIVE)
		menu.addIntentOptions(
			Menu.CATEGORY_ALTERNATIVE, 0, 0,
			ComponentName(this, PuzzleListActivity::class.java), null,
			intent, 0, null
		)
		return true
	}

	override fun onContextItemSelected(item: MenuItem): Boolean {
		when (item.itemId) {
			ContextMenuItems.EDIT.id -> {
				val i = Intent(this, PuzzleEditActivity::class.java)
				i.setAction(Intent.ACTION_EDIT)
				i.putExtra(Tag.PUZZLE_ID, mAdapter.selectedGameId)
				startActivity(i)
				return true
			}

			ContextMenuItems.DELETE.id -> {
				deletePuzzleDialog.puzzleID = mAdapter.selectedGameId
				deletePuzzleDialog.show(supportFragmentManager, ContextMenuItems.DELETE.name)
				return true
			}

			ContextMenuItems.EDIT_USER_NOTE.id -> {
				editUserNoteDialog.puzzleId = mAdapter.selectedGameId
				editUserNoteDialog.currentValue = mDatabase.getPuzzle(editUserNoteDialog.puzzleId)!!.userNote
				editUserNoteDialog.show(supportFragmentManager, ContextMenuItems.EDIT_USER_NOTE.name)
				return true
			}

			ContextMenuItems.RESET.id -> {
				resetPuzzleDialog.puzzleID = mAdapter.selectedGameId
				resetPuzzleDialog.show(supportFragmentManager, ContextMenuItems.RESET.name)
				return true
			}

			ContextMenuItems.EXPORT_GAME.id -> {
				startActivity(
					Intent(this, PuzzleExportActivity::class.java)
						.putExtra(Tag.FOLDER_ID, mFolderID)
						.putExtra(Tag.PUZZLE_ID, mAdapter.selectedGameId),
				)
				return true
			}

			ContextMenuItems.COPY_TO_CLP.id -> {
				copyToClpDialog.puzzleID = mAdapter.selectedGameId
				copyToClpDialog.show(supportFragmentManager, ContextMenuItems.COPY_TO_CLP.name)
				return true
			}
		}
		return false
	}

	override fun onOptionsItemSelected(item: MenuItem): Boolean {
		when (item.itemId) {
			OptionsMenuItems.INSERT.id -> { // Launch activity to insert a new item
				startActivity(
					Intent(this, PuzzleEditActivity::class.java)
						.setAction(Intent.ACTION_INSERT)
						.putExtra(Tag.FOLDER_ID, mFolderID)    // we need to know folder in which the new puzzle will be stored
				)
				return true
			}

			OptionsMenuItems.SCAN.id -> { // Launch activity to insert a new item
				mScanActivityResult.launch(
					Intent(this, SudokuScanActivity::class.java)
						.setAction(Intent.ACTION_INSERT)
						.putExtra(Tag.FOLDER_ID, mFolderID)    // we need to know folder in which the new puzzle will be stored
				)
				return true
			}

			OptionsMenuItems.SETTINGS.id -> {
				startActivity(Intent(this, GameSettingsActivity::class.java))
				return true
			}

			OptionsMenuItems.FILTER.id -> {
				filterDialog.show(supportFragmentManager, "FilterDialog")
				return true
			}

			OptionsMenuItems.SORT.id -> {
				sortDialog.show(supportFragmentManager, "SortDialog")
				return true
			}

			OptionsMenuItems.RESET_ALL.id -> {
				resetAllDialog.show(supportFragmentManager, "ResetAllDialog")
				return true
			}

			OptionsMenuItems.EXPORT_FOLDER.id -> {
				startActivity(
					Intent(this, PuzzleExportActivity::class.java)
						.putExtra(Tag.FOLDER_ID, mFolderID)
				)
				return true
			}
		}
		return super.onOptionsItemSelected(item)
	}

	/**
	 * Updates whole list.
	 */
	private fun updateList() {
		updateTitle()
		updateFilterStatus()
		mAdapter.updateGameList(mDatabase.getPuzzleListCursor(mFolderID, mListFilter, mListSorter.sortOrder))
	}

	private fun updateFilterStatus() {
		if (mListFilter.showStateCompleted && mListFilter.showStateNotStarted && mListFilter.showStatePlaying) {
			mFilterStatus.visibility = View.GONE
		} else {
			mFilterStatus.text = getString(R.string.filter_active, mListFilter)
			mFilterStatus.visibility = View.VISIBLE
		}
	}

	private fun updateTitle() {
		val folder = mDatabase.getFolderInfo(mFolderID)
		title = folder?.name ?: ""
		mFolderDetailLoader.loadDetailAsync(mFolderID) { folderInfo ->
			runOnUiThread { title = folderInfo.name + ": " + folderInfo.getDetail(applicationContext) }
		}
	}

	private fun playSudoku(puzzleID: Long) {
		val i = Intent(this@PuzzleListActivity, SudokuPlayActivity::class.java)
		i.putExtra(Tag.PUZZLE_ID, puzzleID)
		startActivity(i)
	}

	companion object {
		const val FILTER_STATE_NOT_STARTED = "filter" + SudokuGame.GAME_STATE_NOT_STARTED
		const val FILTER_STATE_PLAYING = "filter" + SudokuGame.GAME_STATE_PLAYING
		const val FILTER_STATE_SOLVED = "filter" + SudokuGame.GAME_STATE_COMPLETED
		const val SORT_TYPE = "sort_type"
		const val SORT_ORDER = "sort_order"

		enum class OptionsMenuItems(
			@StringRes override val titleRes: Int, @DrawableRes override val iconRes: Int, override val shortcutKey: Char
		) : OptionsMenuItem {
			SORT(R.string.sort, R.drawable.ic_sort, 's'),
			FILTER(R.string.filter, R.drawable.ic_view, 'f'),
			INSERT(R.string.add_puzzle, R.drawable.ic_add, 'i'),
			SCAN(R.string.scan_puzzle, R.drawable.ic_baseline_photo_camera, 'c'),
			RESET_ALL(R.string.reset_all_puzzles, R.drawable.ic_eraser, 'r'),
			EXPORT_FOLDER(R.string.export_folder, R.drawable.ic_share, 'e'),
			SETTINGS(R.string.settings, R.drawable.ic_settings, 'o');

			override val id = ordinal + Menu.FIRST
			override val isAction: Boolean = false
		}
	}

	enum class ContextMenuItems(@StringRes override val titleRes: Int) : ContextMenuItem {
		EDIT(R.string.edit_puzzle),
		DELETE(R.string.delete_puzzle),
		RESET(R.string.reset_puzzle),
		EDIT_USER_NOTE(R.string.edit_note),
		EXPORT_GAME(R.string.export),
		COPY_TO_CLP(R.string.copy_to_clp);

		override val id = ordinal + Menu.FIRST
	}
}
