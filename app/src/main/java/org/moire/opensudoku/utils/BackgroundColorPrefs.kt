package org.moire.opensudoku.utils

import android.content.Context

object BackgroundColorPrefs {

		private const val PREFS = "settings_background_colors"
		private val keys = (1..9).map { "color_$it" }
		private const val DEFAULT_COLOR = 0xFF6200EE.toInt() // default accent

		fun getKey(index: Int) = keys[index - 1]

		fun getColor(context: Context, index: Int): Int {
			val prefs = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
			return prefs.getInt(getKey(index), DEFAULT_COLOR)
		}

		fun setColor(context: Context, index: Int, color: Int) {
			val prefs = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
			prefs.edit().putInt(getKey(index), color).apply()
		}
	}


