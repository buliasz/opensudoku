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

import android.app.AlertDialog
import android.app.Dialog
import android.content.Context
import android.content.DialogInterface
import android.content.SharedPreferences
import android.content.SharedPreferences.OnSharedPreferenceChangeListener
import android.content.res.Configuration
import android.graphics.Color
import android.os.Bundle
import android.view.ContextThemeWrapper
import android.view.LayoutInflater
import android.view.Menu
import android.view.MenuInflater
import android.view.MenuItem
import android.view.View
import android.view.ViewGroup
import android.widget.LinearLayout
import androidx.annotation.ColorInt
import androidx.annotation.Keep
import androidx.appcompat.app.AppCompatDelegate
import androidx.core.graphics.ColorUtils
import androidx.core.view.MenuHost
import androidx.core.view.MenuProvider
import androidx.lifecycle.Lifecycle
import androidx.preference.ListPreference
import androidx.preference.Preference
import androidx.preference.PreferenceFragmentCompat
import androidx.preference.PreferenceManager
import net.margaritov.preference.colorpicker.ColorPickerDialog
import net.margaritov.preference.colorpicker.ColorPickerPreference
import org.moire.opensudoku.R
import org.moire.opensudoku.game.Cell
import org.moire.opensudoku.gui.SudokuBoardView
import org.moire.opensudoku.gui.SudokuBoardView.HighlightMode
import org.moire.opensudoku.utils.CustomTheme
import org.moire.opensudoku.utils.ThemeUtils

/**
 * Preview and set a custom app theme.
 */
@Keep
class CustomThemeFragment : PreferenceFragmentCompat(), OnSharedPreferenceChangeListener, MenuProvider {
	private lateinit var mBoard: SudokuBoardView
	private var mCopyFromExistingThemeDialog: Dialog? = null
	private var mSharedPreferences: SharedPreferences? = null

	override fun onCreatePreferences(savedInstanceState: Bundle?, rootKey: String?) {
		setPreferencesFromResource(R.xml.preferences_custom_theme, rootKey)
		val sharedPreferences = PreferenceManager.getDefaultSharedPreferences(requireContext())
		val themeCode = sharedPreferences.getString("theme", "custom")
		mSharedPreferences = sharedPreferences

		val uiModePref = findPreference<ListPreference>("custom_theme_ui_mode")
		if (themeCode == "custom") {
			uiModePref!!.value = "dark"
		}
		if (themeCode == "custom_light") {
			uiModePref!!.value = "light"
		}
	}

	override fun onCreateView(inflater: LayoutInflater, container: ViewGroup?, savedInstanceState: Bundle?): View {
		// Customise the view to include the game board preview. Do this by inflating the
		// default view and the desired view (as a ViewGroup), and then adding the default view
		// to the view group.
		val defaultView = super.onCreateView(inflater, container, savedInstanceState)
		val viewGroup = inflater.inflate(R.layout.preference_custom_theme, container, false) as ViewGroup
		viewGroup.addView(defaultView)

		// The normal preferences layout (i.e., the layout that defaultView is using) forces the
		// width to match the parent. In landscape mode this shrinks the width of the board to 0.
		//
		// To fix, wait until after initialView has been added to viewGroup (so the layout params
		// are the correct type), then override the width and weight to take up 50% of the screen.
		if (resources.configuration.orientation == Configuration.ORIENTATION_LANDSCAPE) {
			val layoutParams = defaultView.layoutParams as LinearLayout.LayoutParams
			layoutParams.width = 0
			layoutParams.weight = 1f
			defaultView.layoutParams = layoutParams
		}
		requireActivity().setTitle(R.string.screen_custom_theme)
		return viewGroup
	}

	override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
		super.onViewCreated(view, savedInstanceState)
		mBoard = view.findViewById(R.id.board_view)
		prepareGamePreviewView(mBoard)
		val menuHost: MenuHost = requireActivity()
		menuHost.addMenuProvider(this, viewLifecycleOwner, Lifecycle.State.RESUMED)
	}

	private fun prepareGamePreviewView(board: SudokuBoardView) {
		val highlightSimilarCells = mSharedPreferences!!.getBoolean("highlight_similar_cells", true)
		val highlightSimilarMarks = mSharedPreferences!!.getString("highlight_similar_marks_mode", "values")
		if (highlightSimilarCells) {
			board.highlightSimilarCells = when (highlightSimilarMarks) {
				"values" -> HighlightMode.NUMBERS_AND_MARK_VALUES
				"cells" -> HighlightMode.NUMBERS_AND_MARK_CELLS
				else -> HighlightMode.NUMBERS
			}
		}
		board.onCellSelectedListener = { cell: Cell? -> board.mHighlightedValue = cell?.value ?: 0 }
		ThemeUtils.prepareBoardPreviewView(board)
		updateThemePreview()
	}

	private fun updateThemePreview() {
		val themeName = mSharedPreferences!!.getString("theme", "opensudoku")
		ThemeUtils.applyThemeToSudokuBoardViewFromContext(themeName!!, mBoard, requireContext())
	}

	override fun onCreateMenu(menu: Menu, menuInflater: MenuInflater) {
		menuInflater.inflate(R.menu.custom_theme, menu)
	}

	override fun onMenuItemSelected(menuItem: MenuItem): Boolean {
		return when (menuItem.itemId) {
			R.id.copy_from_theme -> {
				showCopyFromExistingThemeDialog()
				true
			}

			R.id.create_from_color -> {
				showCreateFromSingleColorDialog()
				true
			}

			else -> false
		}
	}

	private fun showCopyFromExistingThemeDialog() {
		val builder = AlertDialog.Builder(context)
		builder.setTitle(R.string.select_theme)
		builder.setNegativeButton(android.R.string.cancel, null)
		val themeNames = requireContext().resources.getStringArray(R.array.theme_names)
		val themeNamesWithoutCustomTheme = themeNames.copyOfRange(0, themeNames.size - 1)
		builder.setItems(themeNamesWithoutCustomTheme) { _: DialogInterface?, which: Int ->
			copyFromExistingThemeIndex(which)
			mCopyFromExistingThemeDialog?.dismiss()
		}
		val copyFromExistingThemeDialog = builder.create()
		copyFromExistingThemeDialog.setOnDismissListener { mCopyFromExistingThemeDialog = null }
		copyFromExistingThemeDialog.show()
		mCopyFromExistingThemeDialog = copyFromExistingThemeDialog
	}

	private fun showCreateFromSingleColorDialog() {
		val colorDialog = ColorPickerDialog(context, mSharedPreferences!!.getInt(CustomTheme.COLOR_PRIMARY, Color.WHITE), "XXX")
		colorDialog.alphaSliderVisible = false
		colorDialog.hexValueEnabled = true
		colorDialog.setOnColorChangedListener(::createCustomThemeFromSingleColor)
		colorDialog.show()
	}

	private fun copyFromExistingThemeIndex(which: Int) {
		val context = requireContext()
		val themeCode = context.resources.getStringArray(R.array.theme_codes)[which]

		// Copy attributes that correspond to the light or dark context for the theme by preparing
		// a ConfigurationContext that uses the appropriate UI mode.
		val isDarkTheme = ThemeUtils.isDarkTheme(themeCode)
		val configContext: Context
		if (isDarkTheme) {
			val config = context.resources.configuration
			config.uiMode = Configuration.UI_MODE_NIGHT_YES or (config.uiMode and Configuration.UI_MODE_NIGHT_MASK.inv())
			configContext = context.createConfigurationContext(config)
		} else {
			val config = context.resources.configuration
			config.uiMode = Configuration.UI_MODE_NIGHT_NO or (config.uiMode and Configuration.UI_MODE_NIGHT_MASK.inv())
			configContext = context.createConfigurationContext(config)
		}
		val themeWrapper = ContextThemeWrapper(configContext, ThemeUtils.getThemeResourceIdFromString(themeCode))
		val sharedPreferences = PreferenceManager.getDefaultSharedPreferences(context)
		val editor = sharedPreferences.edit()
		if (isDarkTheme) {
			editor.putString("custom_theme_ui_mode", "dark")
		} else {
			editor.putString("custom_theme_ui_mode", "light")
		}
		editor.apply()

		// Copy these attributes from a theme...
		val attributes = intArrayOf(
			androidx.appcompat.R.attr.colorPrimary,
			androidx.appcompat.R.attr.colorPrimaryDark,
			R.attr.colorLine,
			R.attr.colorSectorLine,
			R.attr.colorText,
			R.attr.colorMarksText,
			R.attr.colorBackground,
			R.attr.colorReadOnlyText,
			R.attr.colorReadOnlyBackground,
			R.attr.colorTouchedText,
			R.attr.colorTouchedMarksText,  // *
			R.attr.colorTouchedBackground,
			R.attr.colorSelectedBackground,
			R.attr.colorHighlightedText,
			R.attr.colorHighlightedMarksText,  // *
			R.attr.colorHighlightedBackground,
			R.attr.colorInvalidText,
			R.attr.colorInvalidBackground,
			R.attr.colorEvenText,
			R.attr.colorEvenMarksText,
			R.attr.colorEvenBackground
		)

		// ... and set them as the value of these preferences. The 'attributes' and 'preferenceKeys'
		// arrays must be the same length, and the same order (i.e., the attribute at index 0 must
		// contain the value for the preference at index 0, and so on).
		val preferenceKeys = arrayOf(
			CustomTheme.COLOR_PRIMARY,
			CustomTheme.COLOR_ACCENT,
			CustomTheme.COLOR_LINE,
			CustomTheme.COLOR_SECTOR_LINE,
			CustomTheme.COLOR_TEXT,
			CustomTheme.COLOR_MARKS_TEXT,
			CustomTheme.COLOR_BACKGROUND,
			CustomTheme.COLOR_READ_ONLY_TEXT,
			CustomTheme.COLOR_READ_ONLY_BACKGROUND,
			CustomTheme.COLOR_TOUCHED_TEXT,
			CustomTheme.COLOR_TOUCHED_MARKS_TEXT,
			CustomTheme.COLOR_TOUCHED_BACKGROUND,
			CustomTheme.COLOR_SELECTED_BACKGROUND,
			CustomTheme.COLOR_HIGHLIGHTED_TEXT,
			CustomTheme.COLOR_HIGHLIGHTED_MARKS_TEXT,
			CustomTheme.COLOR_HIGHLIGHTED_BACKGROUND,
			CustomTheme.COLOR_TEXT_ERROR,
			CustomTheme.COLOR_BACKGROUND_ERROR,
			CustomTheme.COLOR_EVEN_TEXT,
			CustomTheme.COLOR_EVEN_MARKS_TEXT,
			CustomTheme.COLOR_EVEN_BACKGROUND,
		)
		assert(attributes.size == preferenceKeys.size)
		val themeColors = themeWrapper.theme.obtainStyledAttributes(attributes)
		for (i in attributes.indices) {
			(findPreference<Preference>(preferenceKeys[i]) as ColorPickerPreference?)!!.onColorChanged(themeColors.getColor(i, Color.GRAY))
		}
		themeColors.recycle()
	}

	private fun createCustomThemeFromSingleColor(@ColorInt colorPrimary: Int) {
		val whiteContrast = ColorUtils.calculateContrast(colorPrimary, Color.WHITE)
		val blackContrast = ColorUtils.calculateContrast(colorPrimary, Color.BLACK)
		val isLightTheme = whiteContrast < blackContrast
		val colorAsHSL = FloatArray(3)
		ColorUtils.colorToHSL(colorPrimary, colorAsHSL)
		var tempHSL = colorAsHSL.clone()
		tempHSL[0] = (colorAsHSL[0] + 180f) % 360.0f
		val colorAccent = ColorUtils.HSLToColor(tempHSL)
		tempHSL = colorAsHSL.clone()
		tempHSL[2] += if (isLightTheme) -0.1f else 0.1f
		val colorPrimaryDark = ColorUtils.HSLToColor(tempHSL)
		val colorText = if (isLightTheme) Color.BLACK else Color.WHITE
		val colorBackground = if (isLightTheme) Color.WHITE else Color.BLACK
		(findPreference<Preference>(CustomTheme.COLOR_LINE) as ColorPickerPreference?)!!.onColorChanged(colorPrimaryDark)
		(findPreference<Preference>(CustomTheme.COLOR_SECTOR_LINE) as ColorPickerPreference?)!!.onColorChanged(colorPrimaryDark)
		(findPreference<Preference>(CustomTheme.COLOR_TEXT) as ColorPickerPreference?)!!.onColorChanged(colorText)
		(findPreference<Preference>(CustomTheme.COLOR_MARKS_TEXT) as ColorPickerPreference?)!!.onColorChanged(colorText)
		(findPreference<Preference>(CustomTheme.COLOR_BACKGROUND) as ColorPickerPreference?)!!.onColorChanged(colorBackground)
		val colorReadOnlyText = colorOn(colorPrimary)
		(findPreference<Preference>(CustomTheme.COLOR_READ_ONLY_TEXT) as ColorPickerPreference?)!!.onColorChanged(colorReadOnlyText)
		(findPreference<Preference>(CustomTheme.COLOR_READ_ONLY_BACKGROUND) as ColorPickerPreference?)!!.onColorChanged(colorPrimary)
		val colorTouchedText = colorOn(colorAccent)
		(findPreference<Preference>(CustomTheme.COLOR_TOUCHED_TEXT) as ColorPickerPreference?)!!.onColorChanged(colorTouchedText)
		(findPreference<Preference>(CustomTheme.COLOR_TOUCHED_MARKS_TEXT) as ColorPickerPreference?)!!.onColorChanged(colorTouchedText)
		(findPreference<Preference>(CustomTheme.COLOR_TOUCHED_BACKGROUND) as ColorPickerPreference?)!!.onColorChanged(colorAccent)
		(findPreference<Preference>(CustomTheme.COLOR_SELECTED_BACKGROUND) as ColorPickerPreference?)!!.onColorChanged(colorPrimaryDark)
		val colorHighlightedText = colorOn(colorPrimary)
		(findPreference<Preference>(CustomTheme.COLOR_HIGHLIGHTED_TEXT) as ColorPickerPreference?)!!.onColorChanged(colorHighlightedText)
		(findPreference<Preference>(CustomTheme.COLOR_HIGHLIGHTED_MARKS_TEXT) as ColorPickerPreference?)!!.onColorChanged(colorHighlightedText)
		(findPreference<Preference>(CustomTheme.COLOR_HIGHLIGHTED_BACKGROUND) as ColorPickerPreference?)!!.onColorChanged(colorPrimary)
		(findPreference<Preference>(CustomTheme.COLOR_EVEN_TEXT) as ColorPickerPreference?)!!.onColorChanged(colorText)
		(findPreference<Preference>(CustomTheme.COLOR_EVEN_MARKS_TEXT) as ColorPickerPreference?)!!.onColorChanged(colorText)
		// Default to transparent
		(findPreference<Preference>(CustomTheme.COLOR_EVEN_BACKGROUND) as ColorPickerPreference?)!!.onColorChanged(colorBackground)
		(findPreference<Preference>(CustomTheme.COLOR_PRIMARY) as ColorPickerPreference?)!!.onColorChanged(colorPrimary)
		(findPreference<Preference>(CustomTheme.COLOR_ACCENT) as ColorPickerPreference?)!!.onColorChanged(colorAccent)
	}

	/**
	 * @param background background color
	 * @return a color suitable for using "on" the given background color.
	 */
	@ColorInt
	private fun colorOn(@ColorInt background: Int): Int {
		val whiteContrast = ColorUtils.calculateContrast(Color.WHITE, background)
		val blackContrast = ColorUtils.calculateContrast(Color.BLACK, background)
		return if (whiteContrast >= blackContrast) Color.WHITE else Color.BLACK
	}

	override fun onSharedPreferenceChanged(sharedPreferences: SharedPreferences, key: String?) {
		if (key == "theme") {
			// This is the theme changing when custom_theme_ui_mode changes, and can be ignored.
			return
		}
		if (key == "custom_theme_ui_mode") {
			setThemeCodeFromUiMode(sharedPreferences)
			val mode = sharedPreferences.getString("custom_theme_ui_mode", "system")
			ThemeUtils.sTimestampOfLastThemeUpdate = System.currentTimeMillis()
			if (mode == "light") {
				val editor = sharedPreferences.edit()
				editor.putString("theme", "custom_light")
				editor.apply()
				AppCompatDelegate.setDefaultNightMode(AppCompatDelegate.MODE_NIGHT_NO)
				return
			}
			if (mode == "dark") {
				val editor = sharedPreferences.edit()
				editor.putString("theme", "custom")
				editor.apply()
				AppCompatDelegate.setDefaultNightMode(AppCompatDelegate.MODE_NIGHT_YES)
				return
			}
			AppCompatDelegate.setDefaultNightMode(AppCompatDelegate.MODE_NIGHT_FOLLOW_SYSTEM)
			return
		}
		if (key!!.contains("custom_theme_color")) {
			quantizeCustomAppColorPreferences()
		}
		updateThemePreview()
		ThemeUtils.sTimestampOfLastThemeUpdate = System.currentTimeMillis()
	}

	/**
	 * Edits the "theme" preference to "custom" or "custom_light" based on the value of
	 * "custom_theme_ui_mode" and applies the change.
	 *
	 * @param sharedPreferences shared preferences to edit
	 */
	private fun setThemeCodeFromUiMode(sharedPreferences: SharedPreferences) {
		val mode = sharedPreferences.getString("custom_theme_ui_mode", "system")
		val editor = sharedPreferences.edit()
		if (mode == "light") {
			editor.putString("theme", "custom_light")
		}
		if (mode == "dark") {
			editor.putString("theme", "custom")
		}
		editor.apply()
		ThemeUtils.sTimestampOfLastThemeUpdate = System.currentTimeMillis()
	}

	private fun quantizeCustomAppColorPreferences() {
		val settingsEditor = mSharedPreferences!!.edit()
		settingsEditor.putInt(
			CustomTheme.COLOR_PRIMARY, ThemeUtils.findClosestMaterialColor(mSharedPreferences!!.getInt(CustomTheme.COLOR_PRIMARY, Color.GRAY))
		)
		settingsEditor.putInt(
			CustomTheme.COLOR_ACCENT, ThemeUtils.findClosestMaterialColor(mSharedPreferences!!.getInt(CustomTheme.COLOR_ACCENT, Color.WHITE))
		)
		settingsEditor.apply()
	}

	override fun onResume() {
		super.onResume()
		mSharedPreferences!!.registerOnSharedPreferenceChangeListener(this)
	}

	override fun onPause() {
		super.onPause()
		mSharedPreferences!!.unregisterOnSharedPreferenceChangeListener(this)
	}
}
