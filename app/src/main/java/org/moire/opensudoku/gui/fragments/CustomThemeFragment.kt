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

package org.moire.opensudoku.gui.fragments

import android.app.AlertDialog
import android.app.Dialog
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
import androidx.core.graphics.ColorUtils
import androidx.core.view.MenuHost
import androidx.core.view.MenuProvider
import androidx.lifecycle.Lifecycle
import androidx.preference.PreferenceFragmentCompat
import androidx.preference.PreferenceGroup
import net.margaritov.preference.colorpicker.ColorPickerDialog
import net.margaritov.preference.colorpicker.ColorPickerPreference
import org.moire.opensudoku.R
import org.moire.opensudoku.game.Cell
import org.moire.opensudoku.game.GameSettings
import org.moire.opensudoku.game.GameSettings.ThemeUtil
import org.moire.opensudoku.gui.SudokuBoardView
import org.moire.opensudoku.utils.Colors
import org.moire.opensudoku.utils.ThemeUtils

/**
 * Preview and set a custom app theme.
 */

class CustomDarkThemeFragment : CustomThemeFragment(false)
class CustomLightThemeFragment : CustomThemeFragment(true)

private const val COLOR_PREFERENCE_PREFIX_LIGHT = "custom_light_theme_color"
private const val COLOR_PREFERENCE_PREFIX_DARK = "custom_dark_theme_color"

@Keep
open class CustomThemeFragment(val isLightTheme: Boolean) : PreferenceFragmentCompat(), OnSharedPreferenceChangeListener, MenuProvider {
	private lateinit var board: SudokuBoardView
	private var copyFromExistingThemeDialog: Dialog? = null
	private var settings: GameSettings? = null
	private val theme = if (isLightTheme) THEME_CUSTOM_LIGHT else THEME_CUSTOM_DARK
	private lateinit var defaultTheme: ThemeUtil

	override fun onCreatePreferences(savedInstanceState: Bundle?, rootKey: String?) {
		setPreferencesFromResource(if (isLightTheme) R.xml.preferences_custom_theme_light else R.xml.preferences_custom_theme_dark, rootKey)
		setDefaultColorsIfNotSaved(preferenceScreen)
		settings = GameSettings(requireContext())
	}

	private fun setDefaultColorsIfNotSaved(preferenceGroup: PreferenceGroup) {
		val prefix = if (isLightTheme) COLOR_PREFERENCE_PREFIX_LIGHT else COLOR_PREFERENCE_PREFIX_DARK
		defaultTheme = ThemeUtil(requireContext(), if (isLightTheme) R.style.AppTheme_OpenSudoku else R.style.AppTheme_AMOLED)
		for (i in 0 until preferenceGroup.preferenceCount) {
			val preference = preferenceGroup.getPreference(i)
			if (preference is PreferenceGroup) {
				setDefaultColorsIfNotSaved(preference) // Recurse
				continue
			}
			if (preference.key != null && preference.key.startsWith(prefix)) {
				require(preference is ColorPickerPreference)
				val colorValue = preference.sharedPreferences!!.getInt(
					preference.key,
					getDefaultColor(preference.key.drop(prefix.length))
				)
				preference.onColorChanged(colorValue)
			}
		}
	}

	private fun getDefaultColor(colorKey: String): Int {
		val color = Colors.fromSuffix(colorKey)
		return defaultTheme.getColor(color.attr)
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
		requireActivity().setTitle(if (isLightTheme) R.string.light_theme_colors_title else R.string.dark_theme_colors_title)
		return viewGroup
	}

	override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
		super.onViewCreated(view, savedInstanceState)
		board = view.findViewById(R.id.board_view)
		prepareGamePreviewView(board)
		val menuHost: MenuHost = requireActivity()
		menuHost.addMenuProvider(this, viewLifecycleOwner, Lifecycle.State.RESUMED)
	}

	private fun prepareGamePreviewView(board: SudokuBoardView) {
		board.sameValueHighlightMode = settings!!.sameValueHighlightMode
		board.onSelectedCellUpdate = { cell: Cell? -> board.highlightedValue = cell?.value ?: 0 }
		ThemeUtils.prepareBoardPreviewView(board)
		updateThemePreview()
	}

	private fun updateThemePreview() {
		ThemeUtils.applyThemeToSudokuBoardViewFromContext(theme, board, requireContext())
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
		val builder = AlertDialog.Builder(requireActivity())
		builder.setTitle(R.string.select_theme)
		builder.setNegativeButton(android.R.string.cancel, null)
		val themeNames = requireContext().resources.getStringArray(if (isLightTheme) R.array.light_theme_names else R.array.dark_theme_names)
		val themeNamesWithoutCustomTheme = themeNames.copyOfRange(0, themeNames.size - 1)
		builder.setItems(themeNamesWithoutCustomTheme) { _: DialogInterface?, which: Int ->
			copyFromExistingThemeIndex(which)
			copyFromExistingThemeDialog?.dismiss()
		}
		val copyFromExistingThemeDialog = builder.create()
		copyFromExistingThemeDialog.setOnDismissListener { this.copyFromExistingThemeDialog = null }
		copyFromExistingThemeDialog.show()
		this.copyFromExistingThemeDialog = copyFromExistingThemeDialog
	}

	private fun showCreateFromSingleColorDialog() {
		val colorDialog = ColorPickerDialog(context, settings!!.customColors(isLightTheme).colorPrimary, "Choose the base color")
		colorDialog.alphaSliderVisible = false
		colorDialog.hexValueEnabled = true
		colorDialog.setOnColorChangedListener(::createCustomThemeFromSingleColor)
		colorDialog.show()
	}

	private fun copyFromExistingThemeIndex(which: Int) {
		val context = requireContext()
		val themeCode = context.resources.getStringArray(if (isLightTheme) R.array.light_theme_codes else R.array.dark_theme_codes)[which]
		val themeWrapper = ContextThemeWrapper(context, ThemeUtils.getThemeResourceIdFromString(themeCode))

		// Copy these attributes from a theme...
		val attributes = Colors.entries.map { it.attr }.toIntArray()

		// ... and set them as the value of these preferences
		val preferenceKeys = Colors.entries.map { it.key(isLightTheme) }.toTypedArray()

		val themeColors = themeWrapper.theme.obtainStyledAttributes(attributes)
		for (i in attributes.indices) {
			findPreference<ColorPickerPreference>(preferenceKeys[i])!!.onColorChanged(themeColors.getColor(i, Color.GRAY))
		}
		themeColors.recycle()
	}

	private fun createCustomThemeFromSingleColor(@ColorInt colorPrimary: Int) {
		val colorAsHSL = FloatArray(3)
		ColorUtils.colorToHSL(colorPrimary, colorAsHSL)
		var tempHSL = colorAsHSL.clone()
		tempHSL[0] = (colorAsHSL[0] + 300f) % 360.0f
		val colorAccent = ColorUtils.HSLToColor(tempHSL)
		tempHSL = colorAsHSL.clone()
		tempHSL[2] += if (isLightTheme) -0.1f else 0.1f
		val colorPrimaryDark = ColorUtils.HSLToColor(tempHSL)
		val colorValueText = if (isLightTheme) Color.BLACK else Color.WHITE
		val colorBackground = if (isLightTheme) Color.WHITE else Color.BLACK
		findPreference<ColorPickerPreference>(Colors.LINE.key(isLightTheme))!!.onColorChanged(colorPrimaryDark)
		findPreference<ColorPickerPreference>(Colors.SECTOR_LINE.key(isLightTheme))!!.onColorChanged(colorPrimaryDark)
		findPreference<ColorPickerPreference>(Colors.VALUE_TEXT.key(isLightTheme))!!.onColorChanged(colorValueText)
		findPreference<ColorPickerPreference>(Colors.MARKS_TEXT.key(isLightTheme))!!.onColorChanged(colorValueText)
		findPreference<ColorPickerPreference>(Colors.BACKGROUND.key(isLightTheme))!!.onColorChanged(colorBackground)
		val colorGivenValueText = colorOn(colorPrimary)
		findPreference<ColorPickerPreference>(Colors.GIVEN_VALUE_TEXT.key(isLightTheme))!!.onColorChanged(colorGivenValueText)
		findPreference<ColorPickerPreference>(Colors.GIVEN_VALUE_BACKGROUND.key(isLightTheme))!!.onColorChanged(colorPrimary)
		val colorTouchedText = colorOn(colorAccent)
		findPreference<ColorPickerPreference>(Colors.TOUCHED_TEXT.key(isLightTheme))!!.onColorChanged(colorTouchedText)
		findPreference<ColorPickerPreference>(Colors.TOUCHED_MARKS_TEXT.key(isLightTheme))!!.onColorChanged(colorTouchedText)
		findPreference<ColorPickerPreference>(Colors.TOUCHED_BACKGROUND.key(isLightTheme))!!.onColorChanged(colorAccent)
		findPreference<ColorPickerPreference>(Colors.SELECTED_BACKGROUND.key(isLightTheme))!!.onColorChanged(colorPrimaryDark)
		val colorHighlightedText = colorOn(colorPrimary)
		findPreference<ColorPickerPreference>(Colors.HIGHLIGHTED_TEXT.key(isLightTheme))!!.onColorChanged(colorHighlightedText)
		findPreference<ColorPickerPreference>(Colors.HIGHLIGHTED_BACKGROUND.key(isLightTheme))!!.onColorChanged(colorPrimary)
		findPreference<ColorPickerPreference>(Colors.HIGHLIGHTED_MARKS_TEXT.key(isLightTheme))!!.onColorChanged(colorHighlightedText)
		findPreference<ColorPickerPreference>(Colors.HIGHLIGHTED_MARKS_BACKGROUND.key(isLightTheme))!!.onColorChanged(colorPrimary)
		findPreference<ColorPickerPreference>(Colors.EVEN_TEXT.key(isLightTheme))!!.onColorChanged(colorValueText)
		findPreference<ColorPickerPreference>(Colors.EVEN_MARKS_TEXT.key(isLightTheme))!!.onColorChanged(colorValueText)
		findPreference<ColorPickerPreference>(Colors.EVEN_BACKGROUND.key(isLightTheme))!!.onColorChanged(Color.TRANSPARENT)
		findPreference<ColorPickerPreference>(Colors.EVEN_GIVEN_VALUE_TEXT.key(isLightTheme))!!.onColorChanged(Color.TRANSPARENT)
		findPreference<ColorPickerPreference>(Colors.EVEN_GIVEN_VALUE_BACKGROUND.key(isLightTheme))!!.onColorChanged(Color.TRANSPARENT)
		findPreference<ColorPickerPreference>(Colors.PRIMARY.key(isLightTheme))!!.onColorChanged(colorPrimary)
		findPreference<ColorPickerPreference>(Colors.ACCENT.key(isLightTheme))!!.onColorChanged(colorAccent)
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
		if (key!!.contains("_theme_color")) {
			quantizeCustomAppColorPreferences()
		}
		updateThemePreview()
		ThemeUtils.sTimestampOfLastThemeUpdate = System.currentTimeMillis()
	}

	private fun quantizeCustomAppColorPreferences() {
		settings!!.customColors(isLightTheme).colorPrimary = ThemeUtils.findClosestMaterialColor(settings!!.customColors(isLightTheme).colorPrimary)
		settings!!.customColors(isLightTheme).colorAccent = ThemeUtils.findClosestMaterialColor(settings!!.customColors(isLightTheme).colorAccent)
	}

	override fun onResume() {
		super.onResume()
		settings!!.registerOnSharedPreferenceChangeListener(this)
	}

	override fun onPause() {
		super.onPause()
		settings!!.unregisterOnSharedPreferenceChangeListener(this)
	}
}
