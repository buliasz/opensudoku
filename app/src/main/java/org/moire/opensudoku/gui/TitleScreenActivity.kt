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

import android.content.Intent
import android.os.Bundle
import android.view.Menu
import android.view.MenuItem
import android.view.View
import android.widget.Button
import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import androidx.preference.PreferenceManager
import org.moire.opensudoku.R
import org.moire.opensudoku.db.SudokuDatabase
import org.moire.opensudoku.game.SudokuGame
import org.moire.opensudoku.gui.Tag.PUZZLE_ID
import org.moire.opensudoku.gui.fragments.AboutDialogFragment
import org.moire.opensudoku.utils.OptionsMenuItem
import org.moire.opensudoku.utils.addAll

private var firstOnCreate: Boolean = true

@Suppress("HardCodedStringLiteral")
private const val SHOW_PUZZLE_LISTS_ON_STARTUP = "show_puzzle_lists_on_startup"

class TitleScreenActivity : ThemedActivity() {
	private lateinit var resumeButton: Button
	private lateinit var aboutDialog: AboutDialogFragment

	override fun onCreate(savedInstanceState: Bundle?) {
		super.onCreate(savedInstanceState)
		setContentView(R.layout.activity_title_screen)
		resumeButton = findViewById(R.id.resume_button)
		val puzzleListButton = findViewById<Button>(R.id.puzzle_lists_button)
		val settingsButton = findViewById<Button>(R.id.settings_button)
		setupResumeButton()
		puzzleListButton.setOnClickListener { startActivity(Intent(this, FolderListActivity::class.java)) }
		settingsButton.setOnClickListener { startActivity(Intent(this, GameSettingsActivity::class.java)) }
		aboutDialog = AboutDialogFragment()

		// check the preference to skip the title screen and launch the folder list activity directly
		if (firstOnCreate) {
			val gameSettings = PreferenceManager.getDefaultSharedPreferences(applicationContext)
			val showPuzzleFolderListOnStartup = gameSettings.getBoolean(SHOW_PUZZLE_LISTS_ON_STARTUP, false)
			if (showPuzzleFolderListOnStartup) {
				startActivity(Intent(this, FolderListActivity::class.java))
			} else { // show changelog on first run
				Changelog(this).showOnFirstRun()
			}
			firstOnCreate = false
		}
	}

	private fun canResume(sudokuGameID: Long): Boolean {
		val sudokuGame = SudokuDatabase(applicationContext, true).use { db ->
			db.getPuzzle(sudokuGameID) ?: return@canResume false
		}
		return sudokuGame.state != SudokuGame.GAME_STATE_COMPLETED
	}

	private fun setupResumeButton() {
		val gameSettings = PreferenceManager.getDefaultSharedPreferences(applicationContext)
		val puzzleID = gameSettings.getLong(MOST_RECENTLY_PLAYED_PUZZLE_ID, 0)
		if (canResume(puzzleID)) {
			resumeButton.visibility = View.VISIBLE
			resumeButton.setOnClickListener {
				val intentToPlay = Intent(this@TitleScreenActivity, SudokuPlayActivity::class.java)
				intentToPlay.putExtra(PUZZLE_ID, puzzleID)
				startActivity(intentToPlay)
			}
		} else {
			resumeButton.visibility = View.GONE
		}
	}

	override fun onCreateOptionsMenu(menu: Menu): Boolean {
		super.onCreateOptionsMenu(menu)
		menu.addAll(OptionsMenuItems.entries)
		return true
	}

	override fun onOptionsItemSelected(item: MenuItem): Boolean {
		when (item.itemId) {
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

	override fun onResume() {
		super.onResume()
		setupResumeButton()
	}

	companion object {
		enum class OptionsMenuItems(
			@StringRes override val titleRes: Int, @DrawableRes override val iconRes: Int, override val shortcutKey: Char
		) : OptionsMenuItem {
			SETTINGS(R.string.settings, R.drawable.ic_settings, 's'),
			ABOUT(R.string.about, R.drawable.ic_info, 'h');

			override val id = ordinal + Menu.FIRST
			override val isAction: Boolean = false
		}
	}
}
