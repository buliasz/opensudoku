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
import android.content.DialogInterface
import android.os.Bundle
import android.view.Gravity
import android.view.WindowManager
import androidx.appcompat.app.AlertDialog
import androidx.fragment.app.DialogFragment
import androidx.fragment.app.FragmentManager
import org.moire.opensudoku.R


class NextStepHintDialogFragment : DialogFragment() {
	override fun onCreateDialog(savedInstanceState: Bundle?): Dialog {
		val builder = AlertDialog.Builder(requireActivity())
		builder.setTitle(R.string.hint)
		if (message != null) {
			builder.setMessage(message)
		}
		builder.setPositiveButton(android.R.string.ok) { _: DialogInterface?, _: Int -> }
		return builder.create()
	}

	override fun onStart() {
		super.onStart()
		val window = dialog!!.window
		val layoutParams = window!!.attributes
		layoutParams.gravity = Gravity.BOTTOM
		layoutParams.flags = layoutParams.flags and WindowManager.LayoutParams.FLAG_DIM_BEHIND.inv()
		window.attributes = layoutParams
	}

	override fun onDismiss(dialog: DialogInterface) {
		super.onDismiss(dialog)
		onDismissCallback?.invoke()
	}

	fun show(manager: FragmentManager, newMessage: String, onDismiss: (() -> Unit)) {
		message = newMessage
		onDismissCallback = onDismiss
		show(manager, this.javaClass.simpleName)
	}

	companion object {
		var onDismissCallback: (() -> Unit)? = null
		var message: String? = null
	}
}
