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

package org.moire.opensudoku.game.command

import org.moire.opensudoku.game.Cell
import org.moire.opensudoku.game.CellCollection
import org.moire.opensudoku.game.CellNote
import java.util.StringTokenizer

abstract class AbstractMultiNoteCommand : AbstractCellCommand() {
	protected var mCornerNotes: MutableList<NoteEntry> = ArrayList()
	protected var mCenterNotes: MutableList<NoteEntry> = ArrayList()
	override fun serialize(data: StringBuilder) {
		super.serialize(data)
		data.append(mCornerNotes.size).append("|")
		for (ne in mCornerNotes) {
			data.append(ne.rowIndex).append("|")
			data.append(ne.colIndex).append("|")
			ne.note.serialize(data)
		}
		data.append(mCenterNotes.size).append("|")
		for (ne in mCenterNotes) {
			data.append(ne.rowIndex).append("|")
			data.append(ne.colIndex).append("|")
			ne.note.serialize(data)
		}
	}

	override fun deserialize(data: StringTokenizer, dataVersion: Int) {
		super.deserialize(data, dataVersion)
		var notesSize = data.nextToken().toInt()
		for (i in 0..<notesSize) {
			val row = data.nextToken().toInt()
			val col = data.nextToken().toInt()
			mCornerNotes.add(NoteEntry(row, col, CellNote.deserialize(data.nextToken())))
		}

		// Might be no more tokens if deserializing data from before center notes existed.
		if (dataVersion < CellCollection.DATA_VERSION_4 || !data.hasMoreTokens()) {
			return
		}
		notesSize = data.nextToken().toInt()
		for (i in 0..<notesSize) {
			val row = data.nextToken().toInt()
			val col = data.nextToken().toInt()
			mCenterNotes.add(NoteEntry(row, col, CellNote.deserialize(data.nextToken())))
		}
	}

	override fun undo(): Cell? {
		for (noteEntry in mCornerNotes) {
			cells.getCell(noteEntry.rowIndex, noteEntry.colIndex).cornerNote = noteEntry.note
		}
		for (noteEntry in mCenterNotes) {
			cells.getCell(noteEntry.rowIndex, noteEntry.colIndex).centerNote = noteEntry.note
		}
		return null
	}

	protected fun saveOldNotes() {
		for (row in 0..<CellCollection.SUDOKU_SIZE) {
			for (col in 0..<CellCollection.SUDOKU_SIZE) {
				mCornerNotes.add(NoteEntry(row, col, cells.getCell(row, col).cornerNote))
				mCenterNotes.add(NoteEntry(row, col, cells.getCell(row, col).centerNote))
			}
		}
	}

	protected class NoteEntry(var rowIndex: Int, var colIndex: Int, var note: CellNote)
}
