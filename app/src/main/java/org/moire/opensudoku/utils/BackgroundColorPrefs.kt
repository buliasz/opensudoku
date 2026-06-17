/*
 * This file is part of Open Sudoku - an open-source Sudoku game.
 * Copyright (C) 2009-2025 by Open Sudoku authors.
 *
 * This program is free software: you can redistribute it and/or modify it under the terms of the GNU General Public License as published by the
 * Free Software Foundation, either version 3 of the License, or (at your option) any later version.
 *
 * This program is distributed in the hope that it will be useful, but WITHOUT ANY WARRANTY; without even the implied warranty of MERCHANTABILITY or
 * FITNESS FOR A PARTICULAR PURPOSE.  See the GNU General Public License for more details.
 *
 * You should have received a copy of the GNU General Public License along with this program.  If not, see <https://www.gnu.org/licenses/>.
 */
package org.moire.opensudoku.utils

import android.content.Context
import androidx.core.graphics.ColorUtils

object BackgroundColorPrefs {

	private const val PREFS = "settings_background_colors"
	private val keys = (1..9).map { "color_$it" }

	private val defaultHues = floatArrayOf(
		0f,   // Red
		30f,  // Orange
		60f,  // Yellow
		120f, // Green
		180f, // Cyan
		210f, // Light Blue
		240f, // Blue
		280f, // Purple
		320f  // Pink
	)

	fun getKey(index: Int) = keys[index - 1]

	fun getColor(context: Context, index: Int): Int {
		val prefs = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
		val key = getKey(index)
		if (prefs.contains(key)) {
			return prefs.getInt(key, 0)
		}
		return getDefaultColor(context, index)
	}

	fun setColor(context: Context, index: Int, color: Int) {
		val prefs = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
		prefs.edit().putInt(getKey(index), color).apply()
	}

	fun resetColors(context: Context) {
		val prefs = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
		val editor = prefs.edit()
		keys.forEach { editor.remove(it) }
		editor.apply()
	}

	private fun getDefaultColor(context: Context, index: Int): Int {
		val backgroundColor = ThemeUtils.getContextThemeColor(context, com.google.android.material.R.attr.colorSurface)
		val isDark = ColorUtils.calculateLuminance(backgroundColor) < 0.5

		val hue = defaultHues[index - 1]
		return if (isDark) {
			// For dark themes: darker, more saturated colors
			ColorUtils.HSLToColor(floatArrayOf(hue, 0.6f, 0.2f))
		} else {
			// For light themes: very light, pastel colors
			ColorUtils.HSLToColor(floatArrayOf(hue, 0.4f, 0.9f))
		}
	}
}
