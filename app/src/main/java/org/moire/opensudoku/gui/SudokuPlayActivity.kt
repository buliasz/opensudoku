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
import android.util.Log
import android.view.Menu
import android.view.MenuItem
import android.view.ViewGroup
import android.widget.Toast
import androidx.activity.result.ActivityResultLauncher
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import org.moire.opensudoku.R
import org.moire.opensudoku.game.Cell
import org.moire.opensudoku.game.GameSettings
import org.moire.opensudoku.game.HintHighlight
import org.moire.opensudoku.game.NextStepHint
import org.moire.opensudoku.game.SudokuGame
import org.moire.opensudoku.game.nextstep.HintLevels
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
import org.moire.opensudoku.utils.getSerializableUniversal
import java.io.Serializable
import kotlin.collections.component1
import kotlin.collections.component2
import kotlin.getValue

class SudokuPlayActivity : ThemedActivity() {
	val viewModel: DbKeeperViewModel by viewModels()
	var isInitialized = false
    private lateinit var settingsLauncher: ActivityResultLauncher<Intent>
	private lateinit var sudokuGame: SudokuGame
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
	private var highlightedCells: HighlightedCells? = null
	private var isAudioAvailable: Boolean? = null

	private var bellEnabled: Boolean = true
		set(newValue) {
			if (newValue == true && isAudioAvailable == null) {
				isAudioAvailable = false
				if (getSystemService(AUDIO_SERVICE) != null) {
					try {
						if (ToneGenerator(AudioManager.STREAM_MUSIC, ToneGenerator.MIN_VOLUME).audioSessionId != 0) isAudioAvailable = true
					} catch (_: RuntimeException) { // some devices do not support TG and throw RuntimeException from the constructor
					}
				}
			}
			if (isAudioAvailable == false) {
				Toast.makeText(applicationContext, R.string.audio_service_is_not_available, Toast.LENGTH_LONG).show()
				field = false
			} else {
				field = newValue
			}
		}

	public override fun onCreate(savedInstanceState: Bundle?) {
		super.onCreate(savedInstanceState)

		setContentView(R.layout.sudoku_play)
		rootLayout = findViewById(R.id.play_root_layout)
		sudokuBoard = findViewById(R.id.play_board_view)
		hintsQueue = HintsQueue(this)
		gameTimer = GameTimer(this)

		settingsLauncher = registerForActivityResult(ActivityResultContracts.StartActivityForResult()) { restartActivity() }

		viewModel.initDb(applicationContext, false) { db ->
			// create sudoku game instance
			if (savedInstanceState == null) {
				// activity runs for the first time, read game from database
				val sudokuGameID = intent.getLongExtra(PUZZLE_ID, 0)
				db.getPuzzle(sudokuGameID, false).apply {
					if (this == null) {
						Toast.makeText(applicationContext, getString(R.string.error_could_not_find_puzzle_in_database), Toast.LENGTH_LONG).show()
						Log.e(javaClass.simpleName, "Puzzle ID $sudokuGameID not found in the database")
						finish()
						return@initDb
					}
					sudokuGame = this
				}
			} else {
				// activity has been running before, restore its state
				sudokuGame = SudokuGame.createEmptyGame(false)
				sudokuGame.restoreState(savedInstanceState)
				gameTimer.restoreState(savedInstanceState)
			}

			// save our most recently played puzzle
			GameSettings(applicationContext).recentlyPlayedPuzzleId = sudokuGame.id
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
			sudokuGame.onPuzzleSolvedListener = ::onSolvedListener
			sudokuGame.onDigitFinishedManuallyListener = ::onDigitFinishedListener
			sudokuGame.onInvalidDigitEnteredListener = ::onInvalidDigitEntryListener
			hintsQueue.showOneTimeHint("welcome", R.string.welcome, R.string.first_run_hint)
			imControlPanel = findViewById(R.id.input_methods)
			imControlPanel.initialize(sudokuBoard, sudokuGame, hintsQueue)
			imControlPanelStatePersister = IMControlPanelStatePersister(this)
			imPopup = imControlPanel.imPopup
			imInsertOnTap = imControlPanel.imInsertOnTap
			imSelectOnTap = imControlPanel.imSelectOnTap
			if (!sudokuBoard.isReadOnlyPreview) selectCell(sudokuGame.lastCommandCell)

			registerDialogsListeners()
			isInitialized = true
			updateView()
		}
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
					SimpleDialog().show(supportFragmentManager, R.string.you_cant_modify_this_cell)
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
			val (message, cellsToHighlight) = nextStepHint.getNextStepHint()
			highlightCellsAndSelectFirst(cellsToHighlight)
			NextStepHintDialogFragment().showMessage(supportFragmentManager, message)
		}
		NextStepHintDialogFragment.onDismissCallback = ::disableHighlight
	}

	private fun updateUndoButtonState() {
		optionsMenu.findItem(OptionsMenuItems.UNDO_ACTION.id)?.isEnabled = !sudokuBoard.isReadOnlyPreview && sudokuGame.hasSomethingToUndo()
	}

	override fun onResume() {
		super.onResume()
		if (isInitialized) updateView()
	}

	fun updateView() {
		// read game settings
		val settings = GameSettings(applicationContext)
		val screenPadding = settings.screenBorderSize
		rootLayout.setPadding(screenPadding, screenPadding, screenPadding, screenPadding)
		fillInMarksEnabled = settings.fillInMarksEnabled
		bellEnabled = settings.bellEnabled
		ThemeUtils.applyConfiguredThemeToSudokuBoardView(sudokuBoard, this)
		sudokuBoard.highlightDirectlyWrongValues = settings.highlightDirectlyWrongValues
		val checkIndirectErrors = settings.highlightIndirectlyWrongValues
		sudokuBoard.highlightIndirectlyWrongValues = checkIndirectErrors
		sudokuBoard.isDoubleMarksEnabled = settings.isDoubleMarksEnabled
		sudokuBoard.highlightTouchedCell = settings.highlightTouchedCell
		sudokuBoard.highlightMode = settings.highlightMode
		sudokuGame.isRemoveMarksOnEntry = settings.isRemoveMarksOnInput
		sudokuGame.isCheckIndirectErrors = checkIndirectErrors
		isShowTime = settings.isShowTime
		isShowMistakeCounter = settings.isShowMistakeCounter
		isHighlightCompletedValues = settings.isHighlightCompletedValues

		if (sudokuGame.state == SudokuGame.GAME_STATE_PLAYING) {
			sudokuGame.resume()
			if (isShowTime) gameTimer.start()
		}
		val moveCellSelectionOnPress = settings.isMoveCellSelectionOnPress
		sudokuBoard.moveCellSelectionOnPress = moveCellSelectionOnPress

		imPopup.isEnabled = settings.isPopupEnabled

		imInsertOnTap.isEnabled = settings.isInsertOnTapEnabled
		imInsertOnTap.bidirectionalSelection = settings.isBidirectionalSelection
		imInsertOnTap.highlightSimilar = settings.isHighlightSimilar
		imInsertOnTap.onSelectedNumberChangedListener = ::onSelectedNumberChangedListener

		imSelectOnTap.isEnabled = settings.isSelectOnTap
		imSelectOnTap.isMoveCellSelectionOnPress = moveCellSelectionOnPress

		imControlPanel.showDigitCount = settings.isShowNumberTotals
		imControlPanel.highlightCompletedValues = isHighlightCompletedValues
		imControlPanel.isDoubleMarksEnabled = settings.doubleMarksEnabled
		imControlPanel.activateFirstInputMethod() // make sure that some input method is activated
		imControlPanelStatePersister.restoreState(imControlPanel)
		if (!sudokuBoard.isReadOnlyPreview) {
			sudokuBoard.invokeOnCellSelected()
		}
		updateTime()
		highlightedCells?.let {  highlightCellsAndSelectFirst(it.cellsLocations) }
	}

	override fun onPause() {
		super.onPause()
		if (!isInitialized) return

		// we will save game to the database as we might not be able to get back
		viewModel.db!!.updatePuzzle(sudokuGame)
		gameTimer.stop()
		imControlPanel.pause()
		imControlPanelStatePersister.saveState(imControlPanel)
	}

	override fun onSaveInstanceState(outState: Bundle) {
		super.onSaveInstanceState(outState)
		if (!isInitialized) return

		gameTimer.stop()
		if (sudokuGame.state == SudokuGame.GAME_STATE_PLAYING) {
			sudokuGame.pause()
		}
		sudokuGame.saveState(outState)
		gameTimer.saveState(outState)
		outState.putSerializable("highlighted_cells", highlightedCells)
	}

	override fun onRestoreInstanceState(savedInstanceState: Bundle) {
		super.onRestoreInstanceState(savedInstanceState)
		highlightedCells = savedInstanceState.getSerializableUniversal<HighlightedCells>("highlighted_cells")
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
		if (!isInitialized) return false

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
				GameSettings(applicationContext).bellEnabled = bellEnabled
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

	private fun highlightCellsAndSelectFirst(cellsToHighlight: Map<HintHighlight, List<Pair<Int, Int>>>) {
		sudokuBoard.highlightMode = HighlightMode.HINTS_ONLY

		sudokuBoard.clearCellSelection()
		cellsToHighlight[HintHighlight.TARGET]?.firstOrNull()?.let { sudokuBoard.moveCellSelectionTo(it.first, it.second) }
		cellsToHighlight.forEach { (highlight, cellList) -> cellList.forEach {
			sudokuBoard.board.getCell(it.first, it.second).hintHighlight = highlight // cell object could be recreated in the meantime
		} }

		highlightedCells = HighlightedCells(cellsToHighlight)
	}

	private fun disableHighlight() {
		val configuredHighlightMode = GameSettings(applicationContext).highlightMode
		highlightedCells?.let {
			it.cellsLocations.forEach { (_, cellList) -> cellList.forEach {
				sudokuBoard.board.getCell(it.first, it.second).hintHighlight = HintHighlight.NONE // cell object could be recreated in the meantime
			} }
			sudokuBoard.highlightMode = configuredHighlightMode
		}
		highlightedCells = null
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

	private fun playTone(toneType: Int) {
		if (!bellEnabled) {
			return
		}
		val audioService = getSystemService(AUDIO_SERVICE)
		if (audioService is AudioManager && !audioService.isStreamMute(AudioManager.STREAM_MUSIC) && audioService.ringerMode == AudioManager.RINGER_MODE_NORMAL) {
			val volume = 100 * audioService.getStreamVolume(AudioManager.STREAM_MUSIC) / audioService.getStreamMaxVolume(AudioManager.STREAM_MUSIC)
			ToneGenerator(AudioManager.STREAM_MUSIC, volume).startTone(toneType, 300)
		}
	}

	/**
	 * Occurs when puzzle is solved.
	 */
	private fun onSolvedListener() {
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
	private fun onDigitFinishedListener(digit: Int) {
		if (isHighlightCompletedValues) {
			sudokuBoard.blinkValue(digit)
		}
		playTone(ToneGenerator.TONE_PROP_ACK)
	}

	private fun onInvalidDigitEntryListener() {
		playTone(ToneGenerator.TONE_SUP_ERROR)
	}

	private fun onSelectedNumberChangedListener(value: Int) {
		sudokuBoard.highlightedValue = value
		sudokuBoard.clearCellSelection()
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

class HighlightedCells(val cellsLocations: Map<HintHighlight, List<Pair<Int, Int>>>) : Serializable
