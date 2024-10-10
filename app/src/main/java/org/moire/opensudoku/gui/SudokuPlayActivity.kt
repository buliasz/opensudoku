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
@file:Suppress("HardCodedStringLiteral")

package org.moire.opensudoku.gui

import android.content.ComponentName
import android.content.Intent
import android.media.AudioManager
import android.media.ToneGenerator
import android.os.Bundle
import android.os.Looper
import android.view.Menu
import android.view.MenuItem
import android.view.ViewGroup
import androidx.activity.result.ActivityResultLauncher
import androidx.activity.result.contract.ActivityResultContracts
import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import androidx.preference.PreferenceManager
import org.moire.opensudoku.R
import org.moire.opensudoku.db.SudokuDatabase
import org.moire.opensudoku.game.Cell
import org.moire.opensudoku.game.HintHighlight
import org.moire.opensudoku.game.HintLevels
import org.moire.opensudoku.game.NextStepHint
import org.moire.opensudoku.game.SudokuGame
import org.moire.opensudoku.gui.PuzzleListActivity.Companion.SHOW_MISTAKE_COUNTER
import org.moire.opensudoku.gui.PuzzleListActivity.Companion.SHOW_TIME
import org.moire.opensudoku.gui.SudokuBoardView.HighlightMode
import org.moire.opensudoku.gui.Tag.PUZZLE_ID
import org.moire.opensudoku.gui.fragments.DialogParams
import org.moire.opensudoku.gui.fragments.HintLevelDialogFragment
import org.moire.opensudoku.gui.fragments.NextStepHintDialogFragment
import org.moire.opensudoku.gui.fragments.SimpleDialog
import org.moire.opensudoku.gui.inputmethod.IMControlPanel
import org.moire.opensudoku.gui.inputmethod.IMControlPanelStatePersister
import org.moire.opensudoku.gui.inputmethod.IMInsertOnTap
import org.moire.opensudoku.gui.inputmethod.IMPopup
import org.moire.opensudoku.gui.inputmethod.IMSelectOnTap
import org.moire.opensudoku.utils.OptionsMenuItem
import org.moire.opensudoku.utils.ThemeUtils
import org.moire.opensudoku.utils.addAll

private const val DOUBLE_MARKS_ENABLED = "double_marks_enabled"
private const val HIGHLIGHT_DIRECTLY_WRONG_VALUES = "highlight_directly_wrong_values"
private const val HIGHLIGHT_INDIRECTLY_WRONG_VALUES = "highlight_indirectly_wrong_values"
private const val HIGHLIGHT_TOUCHED_CELL = "highlight_touched_cell"
private const val HIGHLIGHT_COMPLETED_VALUES = "highlight_completed_values"
private const val SHOW_NUMBER_TOTALS = "show_number_totals"

const val MOST_RECENTLY_PLAYED_PUZZLE_ID = "most_recently_played_puzzle_id"

class SudokuPlayActivity : ThemedActivity() {
	private var bellEnabled: Boolean = true
	private lateinit var settingsLauncher: ActivityResultLauncher<Intent>
	private lateinit var sudokuGame: SudokuGame
	private lateinit var database: SudokuDatabase
	private lateinit var rootLayout: ViewGroup
	private lateinit var sudokuBoard: SudokuBoardView
	private lateinit var optionsMenu: Menu
	private lateinit var imControlPanel: IMControlPanel
	private lateinit var imControlPanelStatePersister: IMControlPanelStatePersister
	private lateinit var imPopup: IMPopup
	private lateinit var imInsertOnTap: IMInsertOnTap
	private lateinit var imSelectOnTap: IMSelectOnTap
	private var isShowTime = true
	private var isShowMistakeCounter = true
	private var isHighlightCompletedValues = true
	private lateinit var gameTimer: GameTimer
	private val playingDurationFormatter = PlayingDurationFormat()
	private var fillInMarksEnabled = false
	private lateinit var hintsQueue: HintsQueue
	private lateinit var resetGameDialog: SimpleDialog
	private lateinit var clearAllMarksDialog: SimpleDialog
	private lateinit var undoToCheckpointDialog: SimpleDialog
	private lateinit var undoToBeforeMistakeDialog: SimpleDialog
	private lateinit var solvePuzzleDialog: SimpleDialog
	private lateinit var solveOneCellValue: SimpleDialog
	private lateinit var puzzleSolvedDialog: SimpleDialog

	/**
	 * Occurs when puzzle is solved.
	 */
	private val onSolvedListener = {
		if (isShowTime) {
			gameTimer.stop()
		}
		sudokuBoard.isReadOnlyPreview = true
		if (sudokuGame.usedSolver()) {
			sudokuGame.playingDuration = 0
			SimpleDialog().show(supportFragmentManager, R.string.used_solver)

		} else {
			var message =  this@SudokuPlayActivity.getString(R.string.congrats)
			if (isShowTime) {
				message += this@SudokuPlayActivity.getString(R.string.congrats_duration, playingDurationFormatter.format(sudokuGame.playingDuration))
			}
			if (isShowMistakeCounter) {
				message += this@SudokuPlayActivity.getString(
					R.string.congrats_mistakes,
					sudokuGame.mistakeCounter
				)
			}
			puzzleSolvedDialog.show(supportFragmentManager, message)
		}
	}

	/**
	 * Occurs when valid 9 entries of a digit are placed.
	 */
	private val onDigitFinishedListener: ((Int) -> Unit) = { digit ->
		if (isHighlightCompletedValues) {
			sudokuBoard.blinkValue(digit)
		}
		playTone(ToneGenerator.TONE_PROP_ACK)
	}

	private val onInvalidDigitEntryListener: (() -> Unit) = {
		playTone(ToneGenerator.TONE_SUP_ERROR)
	}

	private fun playTone(toneType: Int) {
		val audioService = getSystemService(AUDIO_SERVICE) as AudioManager
		if (bellEnabled && !audioService.isStreamMute(AudioManager.STREAM_MUSIC) && audioService.ringerMode == AudioManager.RINGER_MODE_NORMAL) {
			val volume = 100 * audioService.getStreamVolume(AudioManager.STREAM_MUSIC) / audioService.getStreamMaxVolume(AudioManager.STREAM_MUSIC)
			ToneGenerator(AudioManager.STREAM_MUSIC, volume).startTone(toneType, 300)
		}
	}

	private val onSelectedNumberChangedListener: (Int) -> Unit = {
		sudokuBoard.highlightedValue = it
		sudokuBoard.clearCellSelection()
	}

	public override fun onCreate(savedInstanceState: Bundle?) {
		super.onCreate(savedInstanceState)

		setContentView(R.layout.sudoku_play)
		rootLayout = findViewById(R.id.play_root_layout)
		sudokuBoard = findViewById(R.id.play_board_view)
		database = SudokuDatabase(applicationContext, false)
		hintsQueue = HintsQueue(this)
		gameTimer = GameTimer(this)

		// create sudoku game instance
		if (savedInstanceState == null) {
			// activity runs for the first time, read game from database
			val sudokuGameID = intent.getLongExtra(PUZZLE_ID, 0)
			sudokuGame = database.getPuzzle(sudokuGameID) ?: SudokuGame.createEmptyGame()
		} else {
			// activity has been running before, restore its state
			sudokuGame = SudokuGame.createEmptyGame()
			sudokuGame.restoreState(savedInstanceState)
			gameTimer.restoreState(savedInstanceState)
		}

		// save our most recently played puzzle
		val gameSettings = PreferenceManager.getDefaultSharedPreferences(applicationContext)
		val editor = gameSettings.edit()
		editor.putLong(MOST_RECENTLY_PLAYED_PUZZLE_ID, sudokuGame.id)
		editor.apply()
		if (sudokuGame.state == SudokuGame.GAME_STATE_NOT_STARTED) {
			sudokuGame.start()
		} else if (sudokuGame.state == SudokuGame.GAME_STATE_PLAYING) {
			sudokuGame.resume()
		}
		if (sudokuGame.state == SudokuGame.GAME_STATE_COMPLETED) {
			sudokuBoard.isReadOnlyPreview = true
		}
		sudokuBoard.setGame(sudokuGame)
		sudokuBoard.onReadonlyChangeListener = ::updateUndoButtonState
		sudokuGame.onHasUndoChangedListener = ::updateUndoButtonState
		sudokuGame.onPuzzleSolvedListener = onSolvedListener
		sudokuGame.onDigitFinishedManuallyListener = onDigitFinishedListener
		sudokuGame.onInvalidDigitEnteredListener = onInvalidDigitEntryListener
		hintsQueue.showOneTimeHint("welcome", R.string.welcome, R.string.first_run_hint)
		imControlPanel = findViewById(R.id.input_methods)
		imControlPanel.initialize(sudokuBoard, sudokuGame, hintsQueue)
		imControlPanelStatePersister = IMControlPanelStatePersister(this)
		imPopup = imControlPanel.imPopup
		imInsertOnTap = imControlPanel.imInsertOnTap
		imSelectOnTap = imControlPanel.imSelectOnTap
		if (!sudokuBoard.isReadOnlyPreview) selectCell(sudokuGame.lastCommandCell)

		settingsLauncher = registerForActivityResult(ActivityResultContracts.StartActivityForResult()) { restartActivity() }

		registerDialogsListeners()
	}

	private fun registerDialogsListeners() {
		resetGameDialog = SimpleDialog(DialogParams().apply {
			resultKey = "ResetGame"
			iconId = R.drawable.ic_restore
			messageId = R.string.restart_confirm
		}).apply { registerPositiveButtonCallback(this@SudokuPlayActivity, ::restartGame) }

		clearAllMarksDialog = SimpleDialog(DialogParams().apply {
			resultKey = "ClearAllMarks"
			iconId = R.drawable.ic_delete
			messageId = R.string.clear_all_marks_confirm
		}).apply { registerPositiveButtonCallback(this@SudokuPlayActivity, sudokuGame::clearAllMarksManual) }

		undoToCheckpointDialog = SimpleDialog(DialogParams().apply {
			resultKey = "UndoToCheckpoint"
			iconId = R.drawable.ic_undo
			messageId = R.string.undo_to_checkpoint_confirm
		}).apply {
			registerPositiveButtonCallback(this@SudokuPlayActivity) {
				sudokuGame.undoToCheckpoint()
				selectLastCommandCell()
			}
		}

		undoToBeforeMistakeDialog = SimpleDialog(DialogParams().apply {
			resultKey = "UndoToBeforeMistake"
			iconId = R.drawable.ic_undo
			messageId = R.string.undo_to_before_mistake_confirm
		}).apply {
			registerPositiveButtonCallback(this@SudokuPlayActivity) {
				sudokuGame.undoToBeforeMistake()
				selectLastCommandCell()
			}
		}

		solvePuzzleDialog = SimpleDialog(DialogParams().apply {
			resultKey = "SolvePuzzle"
			messageId = R.string.solve_puzzle_confirm
		}).apply {
			registerPositiveButtonCallback(this@SudokuPlayActivity) {
				val numberOfSolutions = sudokuGame.solve()
				if (numberOfSolutions == 0) {
					SimpleDialog().show(supportFragmentManager, R.string.puzzle_has_no_solution)
				} else if (numberOfSolutions > 1) {
					SimpleDialog().show(supportFragmentManager, R.string.puzzle_has_multiple_solutions)
				}
			}
		}

		solveOneCellValue = SimpleDialog(DialogParams().apply {
			resultKey = "SolveCell"
			messageId = R.string.hint_confirm
		}).apply {
			registerPositiveButtonCallback(this@SudokuPlayActivity) {
				val cell = sudokuBoard.selectedCell
				if (cell != null && cell.isEditable) {
					if (sudokuGame.solutionCount > 1) {
						SimpleDialog().show(supportFragmentManager, R.string.puzzle_has_multiple_solutions)
					} else if (sudokuGame.solutionCount < 1) {
						SimpleDialog().show(supportFragmentManager, R.string.puzzle_has_no_solution)
					} else {
						sudokuGame.solveCell(cell)
					}
				} else {
					SimpleDialog().show(supportFragmentManager, R.string.cannot_give_hint)
				}
			}
		}

		puzzleSolvedDialog = SimpleDialog(DialogParams().apply {
			resultKey = "PuzzleSolved"
			iconId = R.drawable.ic_info
			titleId = R.string.well_done
		}).apply { registerPositiveButtonCallback(this@SudokuPlayActivity, ::finish) }

		HintLevelDialogFragment.setListener(this) { checkedItemIndex ->
			val hintLevelTitle = resources.getStringArray(R.array.hint_level_title_list)[checkedItemIndex]
			val hintLevel = when(hintLevelTitle) {
				getString(R.string.hint_level_1_title) -> HintLevels.LEVEL1
				getString(R.string.hint_level_2_title) -> HintLevels.LEVEL2
				getString(R.string.hint_level_3_title) -> HintLevels.LEVEL3
				getString(R.string.hint_level_4_title) -> HintLevels.LEVEL4
				else -> {HintLevels.LEVEL4}
			}
			val nextStepHint = NextStepHint(applicationContext, sudokuGame.board, hintLevel)
			val (nextStepMsgList, cellsToHighlight) = nextStepHint.getNextStepHint()
			val savedHighlightMode = enableHighlightAndSelectFirst(cellsToHighlight)
			val dialog = NextStepHintDialogFragment()
			val message = nextStepMsgList[0]
			// if (hintLevel != HintLevels.LEVEL4) message += "\n\n($hintLevelTitle)"
			dialog.show(supportFragmentManager, message) { disableHighlight(cellsToHighlight, savedHighlightMode) }
		}

	}

	private fun updateUndoButtonState() {
		optionsMenu.findItem(OptionsMenuItems.UNDO_ACTION.id)?.isEnabled = !sudokuBoard.isReadOnlyPreview && sudokuGame.hasSomethingToUndo()
	}

	override fun onResume() {
		super.onResume()

		// read game settings
		val gameSettings = PreferenceManager.getDefaultSharedPreferences(applicationContext)
		val screenPadding = gameSettings.getInt("screen_border_size", 0)
		rootLayout.setPadding(screenPadding, screenPadding, screenPadding, screenPadding)
		fillInMarksEnabled = gameSettings.getBoolean("fill_in_marks_enabled", false)
		bellEnabled = gameSettings.getBoolean("bell_enabled", true)
		val theme = gameSettings.getString("theme", "opensudoku")
		if (theme == "custom" || theme == "custom_light") {
			ThemeUtils.applyCustomThemeToSudokuBoardViewFromSharedPreferences(this, sudokuBoard)
		} else {
			sudokuBoard.setAllColorsFromThemedContext(this)
		}
		sudokuBoard.highlightDirectlyWrongValues = gameSettings.getBoolean(HIGHLIGHT_DIRECTLY_WRONG_VALUES, true)
		val checkIndirectErrors = gameSettings.getBoolean(HIGHLIGHT_INDIRECTLY_WRONG_VALUES, true)
		sudokuBoard.highlightIndirectlyWrongValues = checkIndirectErrors
		sudokuBoard.isDoubleMarksEnabled = gameSettings.getBoolean(DOUBLE_MARKS_ENABLED, true)
		sudokuBoard.highlightTouchedCell = gameSettings.getBoolean(HIGHLIGHT_TOUCHED_CELL, true)
		val highlightSimilarCells = gameSettings.getBoolean("highlight_similar_cells", true)
		val highlightSimilarMarks = gameSettings.getString("highlight_similar_marks_mode", "values")
		if (highlightSimilarCells) {
			sudokuBoard.highlightMode = when (highlightSimilarMarks) {
				"values" -> HighlightMode.NUMBERS_AND_MARK_VALUES
				"cells" -> HighlightMode.NUMBERS_AND_MARK_CELLS
				else -> HighlightMode.NUMBERS
			}
		} else {
			sudokuBoard.highlightMode = HighlightMode.NONE
		}
		sudokuGame.isRemoveMarksOnEntry = gameSettings.getBoolean("remove_marks_on_input", true)
		sudokuGame.isCheckIndirectErrors = checkIndirectErrors
		isShowTime = gameSettings.getBoolean(SHOW_TIME, true)
		isShowMistakeCounter = gameSettings.getBoolean(SHOW_MISTAKE_COUNTER, true)
		isHighlightCompletedValues = gameSettings.getBoolean(HIGHLIGHT_COMPLETED_VALUES, true)

		if (sudokuGame.state == SudokuGame.GAME_STATE_PLAYING) {
			sudokuGame.resume()
			if (isShowTime) gameTimer.start()
		}
		val moveCellSelectionOnPress = gameSettings.getBoolean("im_move_right_on_insert_move_right", false)
		sudokuBoard.moveCellSelectionOnPress = moveCellSelectionOnPress

		imPopup.isEnabled = gameSettings.getBoolean("im_popup", true)

		imInsertOnTap.isEnabled = gameSettings.getBoolean("insert_on_tap", true)
		imInsertOnTap.bidirectionalSelection = gameSettings.getBoolean("bidirectional_selection", true)
		imInsertOnTap.highlightSimilar = gameSettings.getBoolean("highlight_similar", true)
		imInsertOnTap.onSelectedNumberChangedListener = onSelectedNumberChangedListener

		imSelectOnTap.isEnabled = gameSettings.getBoolean("select_on_tap", true)
		imSelectOnTap.isMoveCellSelectionOnPress = moveCellSelectionOnPress

		imControlPanel.showDigitCount = gameSettings.getBoolean(SHOW_NUMBER_TOTALS, false)
		imControlPanel.highlightCompletedValues = isHighlightCompletedValues
		imControlPanel.isDoubleMarksEnabled = gameSettings.getBoolean(DOUBLE_MARKS_ENABLED, true)
		imControlPanel.activateFirstInputMethod() // make sure that some input method is activated
		imControlPanelStatePersister.restoreState(imControlPanel)
		if (!sudokuBoard.isReadOnlyPreview) {
			sudokuBoard.invokeOnCellSelected()
		}
		updateTime()
	}

	override fun onPause() {
		super.onPause()

		// we will save game to the database as we might not be able to get back
		database.updatePuzzle(sudokuGame)
		gameTimer.stop()
		imControlPanel.pause()
		imControlPanelStatePersister.saveState(imControlPanel)
	}

	override fun onDestroy() {
		super.onDestroy()
		database.close()
	}

	override fun onSaveInstanceState(outState: Bundle) {
		super.onSaveInstanceState(outState)
		gameTimer.stop()
		if (sudokuGame.state == SudokuGame.GAME_STATE_PLAYING) {
			sudokuGame.pause()
		}
		sudokuGame.saveState(outState)
		gameTimer.saveState(outState)
	}

	override fun onCreateOptionsMenu(menu: Menu): Boolean {
		super.onCreateOptionsMenu(menu)
		optionsMenu = menu

		menu.addAll(OptionsMenuItems.entries)
		updateUndoButtonState()
		optionsMenu.findItem(OptionsMenuItems.SOUND_ACTION.id)?.setIcon(if (bellEnabled) R.drawable.ic_sound_on else R.drawable.ic_sound_off)
		optionsMenu.findItem(OptionsMenuItems.FILL_IN_MAIN_MARKS.id)?.isVisible = fillInMarksEnabled

		// Generate any additional actions that can be performed on the
		// overall list.  In a normal install, there are no additional
		// actions found here, but this allows other applications to extend
		// our menu with their own actions.
		val intent = Intent(null, intent.data)
		intent.addCategory(Intent.CATEGORY_ALTERNATIVE)
		menu.addIntentOptions(
			Menu.CATEGORY_ALTERNATIVE, 0, 0, ComponentName(this, SudokuPlayActivity::class.java), null, intent, 0, null
		)
		return true
	}

	override fun onPrepareOptionsMenu(menu: Menu): Boolean {
		super.onPrepareOptionsMenu(menu)
		val isPlaying = (sudokuGame.state == SudokuGame.GAME_STATE_PLAYING)
		menu.findItem(OptionsMenuItems.FILL_IN_MAIN_MARKS_WITH_ALL_VALUES.id)?.isEnabled = isPlaying
		menu.findItem(OptionsMenuItems.CLEAR_ALL_MARKS.id)?.isEnabled = isPlaying
		menu.findItem(OptionsMenuItems.FILL_IN_MAIN_MARKS.id)?.isEnabled = isPlaying && fillInMarksEnabled
		menu.findItem(OptionsMenuItems.SET_CHECKPOINT.id)?.isEnabled = isPlaying
		menu.findItem(OptionsMenuItems.UNDO_TO_CHECKPOINT.id)?.isEnabled = isPlaying && sudokuGame.hasUndoCheckpoint()
		menu.findItem(OptionsMenuItems.UNDO_TO_BEFORE_MISTAKE.id)?.isEnabled = isPlaying
		menu.findItem(OptionsMenuItems.HINT.id)?.isEnabled = isPlaying
		menu.findItem(OptionsMenuItems.SOLVE_CELL.id)?.isEnabled = isPlaying
		menu.findItem(OptionsMenuItems.SOLVE_PUZZLE.id)?.isEnabled = isPlaying
		return true
	}

	override fun onOptionsItemSelected(item: MenuItem): Boolean {
		when (item.itemId) {
			OptionsMenuItems.RESET.id -> {
				resetGameDialog.show(supportFragmentManager)
				return true
			}

			OptionsMenuItems.CLEAR_ALL_MARKS.id -> {
				clearAllMarksDialog.show(supportFragmentManager)
				return true
			}

			OptionsMenuItems.FILL_IN_MAIN_MARKS.id -> {
				sudokuGame.fillInMarksManual()
				return true
			}

			OptionsMenuItems.FILL_IN_MAIN_MARKS_WITH_ALL_VALUES.id -> {
				sudokuGame.fillInMarksWithAllValuesManual()
				return true
			}

			OptionsMenuItems.UNDO_ACTION.id -> {
				val undoneCell = sudokuGame.undo()
				selectCell(undoneCell)
				return true
			}

			OptionsMenuItems.SOUND_ACTION.id -> {
				bellEnabled = !bellEnabled
				val gameSettings = PreferenceManager.getDefaultSharedPreferences(applicationContext)
				val editor = gameSettings.edit()
				editor.putBoolean("bell_enabled", bellEnabled)
				editor.apply()
				item.setIcon(if (bellEnabled) R.drawable.ic_sound_on else R.drawable.ic_sound_off)
				return true
			}

			OptionsMenuItems.SETTINGS.id -> {
				settingsLauncher.launch(Intent(this, GameSettingsActivity::class.java))
				return true
			}

			OptionsMenuItems.HELP.id -> {
				hintsQueue.showHint(R.string.help, R.string.help_text)
				return true
			}

			OptionsMenuItems.SET_CHECKPOINT.id -> {
				sudokuGame.setUndoCheckpoint()
				return true
			}

			OptionsMenuItems.UNDO_TO_CHECKPOINT.id -> {
				undoToCheckpointDialog.show(supportFragmentManager)
				return true
			}

			OptionsMenuItems.UNDO_TO_BEFORE_MISTAKE.id -> {
				if (sudokuGame.solutionCount > 1) {
					SimpleDialog().show(supportFragmentManager, R.string.puzzle_has_multiple_solutions)
				} else if (sudokuGame.solutionCount < 1) {
					SimpleDialog().show(supportFragmentManager, R.string.puzzle_has_no_solution)
				} else if (!sudokuGame.board.hasMistakes) {
					SimpleDialog().show(supportFragmentManager, R.string.no_mistakes_found)
				} else {
					undoToBeforeMistakeDialog.show(supportFragmentManager)
				}
				return true
			}

			OptionsMenuItems.SOLVE_PUZZLE.id -> {
				solvePuzzleDialog.show(supportFragmentManager)
				return true
			}

			OptionsMenuItems.SOLVE_CELL.id -> {
				solveOneCellValue.show(supportFragmentManager)
				return true
			}

			OptionsMenuItems.HINT.id -> {
				HintLevelDialogFragment().show(supportFragmentManager, OptionsMenuItems.HINT.name)
				return true
			}

		}
		return super.onOptionsItemSelected(item)
	}

	private fun enableHighlightAndSelectFirst(cellsToHighlight: Map<HintHighlight, List<Cell>>): HighlightMode {
		val savedHighlightMode = sudokuBoard.highlightMode
		sudokuBoard.highlightMode = HighlightMode.HINTS_ONLY

		cellsToHighlight[HintHighlight.TARGET]?.firstOrNull()?.let(::selectCell)
		cellsToHighlight.forEach { (highlight, cellList) -> cellList.forEach { it.hintHighlight = highlight } }

		return savedHighlightMode
	}

	private fun disableHighlight(cellsToHighlight: Map<HintHighlight, List<Cell>>, newHighlightMode: HighlightMode) {
		cellsToHighlight.forEach { (_, cellList) -> cellList.forEach { it.hintHighlight = HintHighlight.NONE } }
		sudokuBoard.highlightMode = newHighlightMode
	}

	private fun restartGame() {
		// Restart game
		sudokuGame.reset()
		sudokuGame.start()
		sudokuBoard.isReadOnlyPreview = false
		if (isShowTime) {
			gameTimer.start()
		}
		optionsMenu.findItem(OptionsMenuItems.SOLVE_PUZZLE.id)?.isEnabled = true
		optionsMenu.findItem(OptionsMenuItems.SOLVE_CELL.id)?.isEnabled = true
		optionsMenu.findItem(OptionsMenuItems.HINT.id)?.isEnabled = true
		updateUndoButtonState()
	}

	/**
	 * Restarts whole activity.
	 */
	private fun restartActivity() {
		startActivity(intent)
		finish()
	}

	private fun selectLastCommandCell() {
		sudokuGame.lastCommandCell.let(::selectCell)
	}

	private fun selectCell(cell: Cell?) {
		if (cell != null) {
			sudokuBoard.moveCellSelectionTo(cell.rowIndex, cell.columnIndex)
		}
	}

	/**
	 * Update the time of game-play.
	 */
	fun updateTime() {
		if (isShowTime) {
			title = playingDurationFormatter.format(sudokuGame.playingDuration)
		} else {
			setTitle(R.string.app_name)
		}
	}

	companion object {
		enum class OptionsMenuItems(
			@StringRes override val titleRes: Int,
			@DrawableRes override val iconRes: Int = 0,
			override val shortcutKey: Char = Char(0),
			override val isAction: Boolean = false
		) : OptionsMenuItem {
			SOUND_ACTION(R.string.sound, R.drawable.ic_sound_off, Char(0), true),
			UNDO_ACTION(R.string.undo, R.drawable.ic_undo, Char(0), true),
			FILL_IN_MAIN_MARKS(R.string.fill_in_marks, R.drawable.ic_edit),
			FILL_IN_MAIN_MARKS_WITH_ALL_VALUES(R.string.fill_all_marks, R.drawable.ic_edit),
			CLEAR_ALL_MARKS(R.string.clear_all_marks, R.drawable.ic_delete),
			SET_CHECKPOINT(R.string.set_checkpoint),
			UNDO_TO_CHECKPOINT(R.string.undo_to_checkpoint),
			UNDO_TO_BEFORE_MISTAKE(R.string.undo_to_before_mistake),
			HINT(R.string.hint),
			SOLVE_CELL(R.string.solve_cell),
			SOLVE_PUZZLE(R.string.solve_puzzle),
			RESET(R.string.restart, R.drawable.ic_restore, 'r'),
			SETTINGS(R.string.settings, R.drawable.ic_settings, 's'),
			HELP(R.string.help, R.drawable.ic_help, 'h');

			override val id = ordinal + Menu.FIRST
		}

		// This class implements the game clock.  All it does is update the status each tick.
		private class GameTimer(private val sudokuPlayActivity: SudokuPlayActivity) : Timer(1000, Looper.getMainLooper()) {
			override fun step(): Boolean {
				sudokuPlayActivity.updateTime()
				return false // Run until explicitly stopped.
			}
		}
	}
}
