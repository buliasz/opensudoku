package org.moire.opensudoku.gui

import android.content.Context
import androidx.lifecycle.ViewModel
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.moire.opensudoku.db.SudokuDatabase

open class DbKeeperViewModel : ViewModel() {
	var db: SudokuDatabase? = null

	fun initDb(context: Context, readOnly: Boolean, onInitFinished: (db: SudokuDatabase)->Unit) {
		if (db != null) {
			onInitFinished(db!!)
		} else {
			CoroutineScope(Dispatchers.IO).launch {
				db = SudokuDatabase(context, readOnly)
				withContext(Dispatchers.Main) {
					onInitFinished(db!!)
				}
			}
		}
	}

	override fun onCleared() {
		super.onCleared()
		db?.close()
	}
}
