/*
 * This file is part of Open Sudoku - an open-source Sudoku game.
 * Copyright (C) 2026 by Open Sudoku authors.
 *
 * This program is free software: you can redistribute it and/or modify it under the terms of the GNU General Public License as published by the
 * Free Software Foundation, either version 3 of the License, or (at your option) any later version.
 *
 * This program is distributed in the hope that it will be useful, but WITHOUT ANY WARRANTY; without even the implied warranty of MERCHANTABILITY or
 * FITNESS FOR A PARTICULAR PURPOSE.  See the GNU General Public License for more details.
 *
 * You should have received a copy of the GNU General Public License along with this program.  If not, see <https://www.gnu.org/licenses/>.
 */

package org.moire.opensudoku.settings

import android.content.Context
import androidx.preference.PreferenceManager
import com.russhwolf.settings.Settings
import com.russhwolf.settings.SharedPreferencesSettings

class AndroidSettingsFactory(private val context: Context) : SettingsFactory {
    override fun createSettings(): Settings {
        val sp = PreferenceManager.getDefaultSharedPreferences(context)
        if (sp.contains("selected_input_modes")) {
            try {
                val modes = sp.getStringSet("selected_input_modes", null)
                if (modes != null) {
                    sp.edit()
                        .putBoolean("im_popup", modes.contains("im_popup"))
                        .putBoolean("insert_on_tap", modes.contains("insert_on_tap"))
                        .putBoolean("select_on_tap", modes.contains("select_on_tap"))
                        .remove("selected_input_modes")
                        .apply()
                }
            } catch (_: Exception) {
            }
        }
        return SharedPreferencesSettings(sp)
    }
}
