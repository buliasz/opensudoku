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

import android.content.Context
import android.content.DialogInterface
import android.content.SharedPreferences
import androidx.appcompat.app.AlertDialog
import androidx.preference.PreferenceManager
import org.moire.opensudoku.R
import java.util.LinkedList
import java.util.Queue

class HintsQueue(private val context: Context) {
	private val messages: Queue<Message>
	private val hintDialog: AlertDialog
	private val prefs: SharedPreferences = context.getSharedPreferences(PREF_FILE_NAME, Context.MODE_PRIVATE)
	private var oneTimeHintsEnabled: Boolean

	init {
		val gameSettings = PreferenceManager.getDefaultSharedPreferences(context)
		gameSettings.registerOnSharedPreferenceChangeListener { sharedPreferences: SharedPreferences, key: String? ->
			if (key == "show_hints") {
				oneTimeHintsEnabled = sharedPreferences.getBoolean("show_hints", true)
			}
		}
		oneTimeHintsEnabled = gameSettings.getBoolean("show_hints", true)

		//processQueue();
		val hintClosed = DialogInterface.OnClickListener { _: DialogInterface?, _: Int -> }
		hintDialog = AlertDialog.Builder(context)
			.setIcon(R.drawable.ic_info)
			.setTitle(R.string.hint)
			.setMessage("")
			.setPositiveButton(R.string.close, hintClosed)
			.create()
		hintDialog.setOnDismissListener { processQueue() }
		messages = LinkedList()
	}

	private fun addHint(hint: Message) {
		synchronized(messages) { messages.add(hint) }
		synchronized(hintDialog) {
			if (!hintDialog.isShowing) {
				processQueue()
			}
		}
	}

	private fun processQueue() {
		showHintDialog(synchronized(messages) { messages.poll() ?: return@processQueue })
	}

	private fun showHintDialog(hint: Message) {
		synchronized(hintDialog) {
			hintDialog.setTitle(context.getString(hint.titleResID))
			hintDialog.setMessage(context.getText(hint.messageResID))
			hintDialog.show()
		}
	}

	fun showHint(titleResID: Int, messageResID: Int) {
		val hint = Message()
		hint.titleResID = titleResID
		hint.messageResID = messageResID
		//hint.args = args;
		addHint(hint)
	}

	fun showOneTimeHint(key: String, titleResID: Int, messageResID: Int) {
		if (oneTimeHintsEnabled) {

			val hintKey = "hint_$key"
			if (!prefs.getBoolean(hintKey, false)) {
				showHint(titleResID, messageResID)
				val editor = prefs.edit()
				editor.putBoolean(hintKey, true)
				editor.apply()
			}
		}
	}

	private class Message {
		var titleResID = 0
		var messageResID = 0 //Object[] args;
	}

	companion object {
		private const val PREF_FILE_NAME = "hints"
	}
}
