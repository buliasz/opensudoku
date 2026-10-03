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

package org.moire.opensudoku.game

import io.kotest.matchers.booleans.shouldBeFalse
import io.kotest.matchers.booleans.shouldBeTrue
import io.kotest.matchers.shouldBe
import kotlin.test.Test

class SudokuBoardSerializationTest {

    @Test
    fun `should deserialize plain 81-character puzzle string`() {
        val puzzle = "530070000600195000098000060800060003400803001700020006060000280000419005000080079"
        val (board, version) = SudokuBoard.deserialize(puzzle, false)

        version shouldBe SudokuBoard.DATA_VERSION_PLAIN
        board.getCell(0, 0).value shouldBe 5
        board.getCell(0, 0).isEditable.shouldBeFalse()
        board.getCell(0, 2).value shouldBe 0
        board.getCell(0, 2).isEditable.shouldBeTrue()
    }

    @Test
    fun `should roundtrip serialize and deserialize version 5 board`() {
        val puzzle = "530070000600195000098000060800060003400803001700020006060000280000419005000080079"
        val board = SudokuBoard.fromString(puzzle, false)

        // Set values and marks on an editable cell
        val cell02 = board.getCell(0, 2)
        cell02.primaryMarks = cell02.primaryMarks.addNumber(1).addNumber(4)
        cell02.secondaryMarks = cell02.secondaryMarks.addNumber(2)
        cell02.color = 3

        val serialized = board.serialize()
        SudokuBoard.getDataVersion(serialized) shouldBe SudokuBoard.DATA_VERSION_5

        val (restoredBoard, version) = SudokuBoard.deserialize(serialized, false)
        version shouldBe SudokuBoard.DATA_VERSION_5

        val restoredCell02 = restoredBoard.getCell(0, 2)
        restoredCell02.value shouldBe 0
        restoredCell02.isEditable.shouldBeTrue()
        restoredCell02.primaryMarks.hasNumber(1).shouldBeTrue()
        restoredCell02.primaryMarks.hasNumber(4).shouldBeTrue()
        restoredCell02.secondaryMarks.hasNumber(2).shouldBeTrue()
        restoredCell02.color shouldBe 3

        val restoredCell00 = restoredBoard.getCell(0, 0)
        restoredCell00.value shouldBe 5
        restoredCell00.isEditable.shouldBeFalse()
    }

    @Test
    fun `should detect data versions correctly`() {
        val plain = "530070000600195000098000060800060003400803001700020006060000280000419005000080079"
        SudokuBoard.getDataVersion(plain) shouldBe SudokuBoard.DATA_VERSION_PLAIN
        SudokuBoard.getDataVersion(null) shouldBe -2
        SudokuBoard.getDataVersion("short") shouldBe -2
        SudokuBoard.getDataVersion("version: unknown\n...") shouldBe -2
    }
}
