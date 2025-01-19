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

import android.content.ActivityNotFoundException
import android.content.ComponentName
import android.content.DialogInterface
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Bundle
import android.view.Menu
import android.view.MenuItem
import android.view.View
import android.widget.Toast
import androidx.activity.result.ActivityResultLauncher
import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import androidx.appcompat.app.AlertDialog
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.moire.opensudoku.R
import org.moire.opensudoku.db.SudokuDatabase
import org.moire.opensudoku.gui.fragments.AboutDialogFragment
import org.moire.opensudoku.gui.fragments.AddFolderDialogFragment
import org.moire.opensudoku.gui.fragments.DeleteFolderDialogFragment
import org.moire.opensudoku.gui.fragments.RenameFolderDialogFragment
import org.moire.opensudoku.gui.fragments.RenameFolderDialogFragment.Companion.renameFolderID
import org.moire.opensudoku.gui.fragments.RenameFolderDialogFragment.Companion.renameFolderName
import org.moire.opensudoku.gui.fragments.SimpleDialog
import org.moire.opensudoku.utils.ContextMenuItem
import org.moire.opensudoku.utils.OptionsMenuItem
import org.moire.opensudoku.utils.addAll
import java.time.Instant

const val storagePermissionCode = 1

/**
 * List of puzzle's folder. This activity also serves as root activity of application.
 */
class FolderListActivity : ThemedActivity() {

	private lateinit var importLauncher: ActivityResultLauncher<Intent>
	private lateinit var aboutDialog: AboutDialogFragment
	private lateinit var adapter: FolderListRecyclerAdapter
	private lateinit var database: SudokuDatabase
	private lateinit var recyclerView: RecyclerView
	private lateinit var menu: Menu

	override fun onCreate(savedInstanceState: Bundle?) {
		super.onCreate(savedInstanceState)
		setContentView(R.layout.folder_list)
		setTitle(R.string.folders)
		setDefaultKeyMode(DEFAULT_KEYS_SHORTCUT)
		findViewById<View>(R.id.get_more_puzzles_from_os1).setOnClickListener { openWebpage("https://opensudoku.moire.org/") }
		findViewById<View>(R.id.get_more_puzzles_from_sepb).setOnClickListener { openWebpage("https://github.com/grantm/sudoku-exchange-puzzle-bank") }
		findViewById<View>(R.id.get_more_puzzles_from_sudocue).setOnClickListener { openWebpage("https://www.sudocue.net/download.php") }
		database = SudokuDatabase(applicationContext, true)
		adapter = FolderListRecyclerAdapter(this, database.getFolderList()) { id: Long ->
			val i = Intent(applicationContext, PuzzleListActivity::class.java)
			i.putExtra(Tag.FOLDER_ID, id)
			startActivity(i)
		}

		recyclerView = findViewById(R.id.folder_list_recycler)
		recyclerView.adapter = adapter
		recyclerView.layoutManager = LinearLayoutManager(this)
		registerForContextMenu(recyclerView)

		aboutDialog = AboutDialogFragment()
		AddFolderDialogFragment.setListener(this) { newFolderName ->
			database.insertFolder(newFolderName, 0)
			updateList()
		}
		DeleteFolderDialogFragment.setListener(this) {
			database.deleteFolder(DeleteFolderDialogFragment.deleteFolderID)
			updateList()
		}
		RenameFolderDialogFragment.setListener(this) { newName ->
			if (database.folderExists(newName)) {
				SimpleDialog().show(supportFragmentManager, R.string.folder_already_exists)
			} else {
				database.renameFolder(renameFolderID, newName)
				updateList()
			}
		}
		importLauncher = PuzzleImportActivity.register(this)

		// show changelog on first run (case when auto folder opening is enabled and a new app version was released)
		Changelog(this).showOnFirstRun()
	}

	private fun openWebpage(url: String) {
		val webpage = Uri.parse(url)
		try {
			startActivity(Intent(Intent.ACTION_VIEW, webpage))
		} catch (_: ActivityNotFoundException) {
			val hintClosed = DialogInterface.OnClickListener { _: DialogInterface?, _: Int -> }
			AlertDialog.Builder(this)
				.setIcon(R.drawable.ic_error)
				.setTitle(R.string.error)
				.setMessage(getString(R.string.cannot_start_web_activity_please_open_the_webpage_manually, webpage))
				.setPositiveButton(R.string.close, hintClosed)
				.create()
				.show()
		}
	}

	override fun onStart() {
		super.onStart()
		updateList()
	}

	override fun onResume() {
		super.onResume()
		updateList()
	}

	override fun onDestroy() {
		super.onDestroy()
		database.close()
	}

	override fun onCreateOptionsMenu(menu: Menu): Boolean {
		super.onCreateOptionsMenu(menu)

		menu.addAll(OptionsMenuItems.entries)

		// Generate any additional actions that can be performed on the
		// overall list.  In a normal install, there are no additional
		// actions found here, but this allows other applications to extend
		// our menu with their own actions.
		val intent = Intent(null, intent.data)
		intent.addCategory(Intent.CATEGORY_ALTERNATIVE)
		menu.addIntentOptions(
			Menu.CATEGORY_ALTERNATIVE, 0, 0, ComponentName(this, FolderListActivity::class.java), null, intent, 0, null
		)
		this.menu = menu
		return true
	}

	override fun onContextItemSelected(item: MenuItem): Boolean {
		when (item.itemId) {
			ContextMenuItems.EXPORT.id -> {
				startActivity(
					Intent(this, PuzzleExportActivity::class.java)
						.putExtra(Tag.FOLDER_ID, adapter.selectedFolderId)
				)
				return true
			}

			ContextMenuItems.RENAME.id -> {
				renameFolderID = adapter.selectedFolderId
				renameFolderName = database.getFolderInfo(renameFolderID)?.name ?: return false
				RenameFolderDialogFragment().show(supportFragmentManager, "")
				return true
			}

			ContextMenuItems.DELETE.id -> {
				DeleteFolderDialogFragment.deleteFolderID = adapter.selectedFolderId
				DeleteFolderDialogFragment.folderName = database.getFolderInfo(adapter.selectedFolderId)?.name ?: return false
				DeleteFolderDialogFragment().show(supportFragmentManager, "")
				return true
			}
		}
		return false
	}

	override fun onOptionsItemSelected(item: MenuItem): Boolean {
		when (item.itemId) {
			OptionsMenuItems.ADD.id -> {
				AddFolderDialogFragment().show(supportFragmentManager, "")
				return true
			}

			OptionsMenuItems.IMPORT.id -> {
				importLauncher.launch(Intent(Intent.ACTION_OPEN_DOCUMENT).addCategory(Intent.CATEGORY_OPENABLE).setType("*/*"))
				return true
			}

			OptionsMenuItems.EXPORT_ALL.id -> {
				startActivity(
					Intent(this, PuzzleExportActivity::class.java).putExtra(Tag.FOLDER_ID, PuzzleExportActivity.ALL_IDS)
				)
				return true
			}

			OptionsMenuItems.SETTINGS.id -> {
				startActivity(Intent(this, GameSettingsActivity::class.java))
				return true
			}

			OptionsMenuItems.ABOUT.id -> {
				aboutDialog.show(supportFragmentManager, "AboutDialog")
				return true
			}
		}
		return super.onOptionsItemSelected(item)
	}

	override fun onRequestPermissionsResult(requestCode: Int, permissions: Array<String>, grantResults: IntArray) {
		if (requestCode == storagePermissionCode) {
			if (grantResults.isNotEmpty() && grantResults[0] == PackageManager.PERMISSION_GRANTED) {
				onOptionsItemSelected(menu.findItem(OptionsMenuItems.IMPORT.id))
			} else {
				Toast.makeText(this, getString(R.string.permission_denied), Toast.LENGTH_SHORT).show()
			}
		}
		super.onRequestPermissionsResult(requestCode, permissions, grantResults)
	}

	private fun updateList() {
		CoroutineScope(Dispatchers.IO).launch {
			val result = database.getFolderList(true)
			withContext(Dispatchers.Main) {
				adapter.updateFoldersList(result)
			}
		}
	}

	companion object {
		enum class ContextMenuItems(@StringRes override val titleRes: Int) : ContextMenuItem {
			EXPORT(R.string.export_folder),
			RENAME(R.string.rename_folder),
			DELETE(R.string.delete_folder);

			override val id = ordinal + Menu.FIRST
		}

		enum class OptionsMenuItems(
			@StringRes override val titleRes: Int, @DrawableRes override val iconRes: Int, override val shortcutKey: Char
		) : OptionsMenuItem {
			ADD(R.string.add_folder, R.drawable.ic_add, 'a'),
			EXPORT_ALL(R.string.export_all_folders, R.drawable.ic_share, 'e'),
			IMPORT(R.string.import_title, R.drawable.ic_baseline_download, 'i'),
			SETTINGS(R.string.settings, R.drawable.ic_settings, 's'),
			ABOUT(R.string.about, R.drawable.ic_info, 'b');

			override val id = ordinal + Menu.FIRST
			override val isAction: Boolean = false
		}
	}
}
