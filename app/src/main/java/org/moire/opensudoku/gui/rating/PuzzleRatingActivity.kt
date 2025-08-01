package org.moire.opensudoku.gui.rating

import android.net.Uri
import android.os.Bundle
import android.view.View
import android.widget.ProgressBar
import android.widget.TextView
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import kotlinx.coroutines.launch
import org.moire.opensudoku.R
import org.moire.opensudoku.db.ALL_IDS
import org.moire.opensudoku.gui.FolderTaskViewModel
import org.moire.opensudoku.gui.Tag
import org.moire.opensudoku.gui.ThemedActivity
import org.moire.opensudoku.gui.fragments.DialogParams
import org.moire.opensudoku.gui.fragments.SimpleDialog

class PuzzleRatingActivity : ThemedActivity() {
	private lateinit var ratingParams: RatingTaskParams
	private lateinit var finishDialog: SimpleDialog
	val viewModel: FolderTaskViewModel by viewModels()

	override fun onCreate(savedInstanceState: Bundle?) {
		super.onCreate(savedInstanceState)

		setContentView(R.layout.progress)
		setTitle(R.string.rating)

		registerDialogsListeners()

		singleRunPuzzleRating()
	}

	private fun singleRunPuzzleRating() {
		val progressBar = findViewById<ProgressBar>(R.id.progress_bar)
		val titleTextView = findViewById<TextView?>(R.id.progress_introduction)
		val progressTextView = findViewById<TextView?>(R.id.progress_status_text)
		val corruptedCountTextView = findViewById<TextView?>(R.id.corrupted_games_found)

println("singleRunPuzzleRating - 1") //TODO

		lifecycleScope.launch {
			repeatOnLifecycle(Lifecycle.State.STARTED) {
				viewModel.uiState.collect {
					titleTextView?.text = if (it.folderName != null) {
						getString(R.string.rating_puzzle_name, it.folderName)
					} else ""
					if (it.currentValue >= 0) {
						progressBar.isIndeterminate = false
						progressBar.max = it.maxValue
						progressBar.progress = it.currentValue
						progressTextView?.text = getString(R.string.exported_num, it.currentValue, it.maxValue)
					} else {
						progressBar.isIndeterminate = true
						if (it.maxValue > 0) {
							progressTextView?.text = getString(R.string.found_n_puzzles, it.maxValue)
						} else {
							progressTextView?.text = getString(R.string.checking_duplicates)
						}
					}
					if (it.corruptedCount > 0) {
						corruptedCountTextView?.apply {
							text = getString(R.string.corrupted_count, it.corruptedCount)
							visibility = View.VISIBLE
						}
					}
				}
			}
		}
		println("singleRunPuzzleRating - 2") //TODO

		lifecycleScope.launch {
			repeatOnLifecycle(Lifecycle.State.STARTED) {
				viewModel.taskFinished.collect {
					if (it.isFinished) {
						onRatingFinished(it.isSuccess, it.corruptedCount, it.message)
					}
				}
			}
		}
		println("singleRunPuzzleRating - 3") //TODO

		// get parameter puzzle_id
		if (!intent.hasExtra(Tag.PUZZLE_ID)) return
		ratingParams = RatingTaskParams()
		val puzzleId = intent.getLongExtra(Tag.PUZZLE_ID, ALL_IDS)
		ratingParams.puzzleId = puzzleId
		intent.removeExtra(Tag.PUZZLE_ID) // make sure rating will not execute again...

		println("singleRunPuzzleRating - 4") //TODO

		@Suppress("HardCodedStringLiteral")

		/*
		val fileSelection = registerForActivityResult(ActivityResultContracts.StartActivityForResult())
		{ result ->
			println("singleRunPuzzleRating - 4.1") //TODO
			if (result.resultCode == RESULT_OK) {
				println("singleRunPuzzleRating - 4.2") //TODO
				result.data?.data?.let(::startRatingTask)
			} else if (result.resultCode == RESULT_CANCELED) {
				println("singleRunPuzzleRating - 4.3") //TODO
				finish()
			}
		}
*/
		val ratingTask = RatingTask(ratingParams)
		viewModel.init(applicationContext, ratingTask)

		println("singleRunPuzzleRating - 5") //TODO

		/*
		viewModel.initDb(true) { db ->
			val fileName = if (folderId == ALL_IDS) {
				@Suppress("HardCodedStringLiteral") "all-folders-$timestamp"
			} else {
				val folderName = db.getFolderInfo(folderId).let { folder ->
					@Suppress("HardCodedStringLiteral") require(folder != null) { "Folder with id $folderId not found, exiting." }
					folder.name
				}
				if (puzzleId != ALL_IDS) "$folderName-$puzzleId-$timestamp" else "$folderName-$timestamp"
			}

			fileSelection.launch(
				@Suppress("HardCodedStringLiteral")
				Intent(Intent.ACTION_CREATE_DOCUMENT)
					.addCategory(Intent.CATEGORY_OPENABLE)
					.setType("application/x-opensudoku")
					.putExtra(Intent.EXTRA_TITLE, "$fileName.opensudoku")
			)
		}
		*/
	}

	private fun onRatingFinished(isSuccess: Boolean, corruptedCount: Int, resultMessage: String) {
		if (isSuccess == true) {
			if (corruptedCount > 0) {
				finishDialog.show(supportFragmentManager, getString(R.string.puzzles_have_been_exported_with_corrupted,corruptedCount))
			} else {
				finishDialog.show(supportFragmentManager, getString(R.string.puzzles_have_been_exported, resultMessage))
			}
		} else {
			finishDialog.show(supportFragmentManager, R.string.unknown_export_error)
		}
	}

	private fun registerDialogsListeners() {
		finishDialog = SimpleDialog(DialogParams().apply { resultKey = "PuzzleRatingResult" })
		finishDialog.registerOnDismissCallback(this) { finish() }
	}
}
