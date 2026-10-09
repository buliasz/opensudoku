/*
 * This file is part of Open Sudoku - an open-source Sudoku game.
 * Copyright (C) 2026 by Open Sudoku authors.
 *
 * This program is free software: you can redistribute it and/or modify it under the terms of the GNU General Public License as published by the
 * Free Software Foundation, either version 3 of the License, or (at your option) any later version.
 *
 * This program is distributed in the hope that it will be useful, but WITHOUT ANY WARRANTY; without even the implied warranty of MERCHANTABILITY or
 * FITNESS FOR A PARTICULAR PURPOSE.  See the GNU General Public License for more details.
 */

package org.moire.opensudoku.game.io

import io.kotest.matchers.collections.shouldHaveSize
import io.kotest.matchers.shouldBe
import io.kotest.matchers.string.shouldContain
import org.moire.opensudoku.game.SudokuBoard
import org.moire.opensudoku.game.SudokuGame
import kotlin.test.Test

class SudokuImportExportTest {

    private val sampleSdm1 = "003020600900305001001806400008102900700000008006708200002609500800203009005010300"
    private val sampleSdm2 = "200080300060070084030500209000105408000000000402706000301007040720040060004010003"

    @Test
    fun parseSingleLineSdm() {
        val puzzles = SudokuImportExport.parse(sampleSdm1)
        puzzles shouldHaveSize 1
        puzzles[0].board.originalValues shouldBe sampleSdm1
    }

    @Test
    fun parseMultiLineSdm() {
        val sdm = "$sampleSdm1\n$sampleSdm2\n"
        val puzzles = SudokuImportExport.parse(sdm)
        puzzles shouldHaveSize 2
        puzzles[0].board.originalValues shouldBe sampleSdm1
        puzzles[1].board.originalValues shouldBe sampleSdm2
    }

    @Test
    fun parseSdmWithDots() {
        val dotSdm = sampleSdm1.replace('0', '.')
        val puzzles = SudokuImportExport.parse(dotSdm)
        puzzles shouldHaveSize 1
        puzzles[0].board.originalValues shouldBe sampleSdm1
    }

    @Test
    fun exportAndImportXml() {
        val (board, _) = SudokuBoard.deserialize(sampleSdm1, false)
        val game = SudokuGame(board).apply {
            folderId = 42L
            userNote = "Test Note & Special <Chars>"
            mistakeCounter = 3
        }

        val xml = SudokuImportExport.exportToXml("Challenging Puzzles", listOf(game))
        xml shouldContain "<opensudoku version=\"3\">"
        xml shouldContain "name=\"Challenging Puzzles\""
        xml shouldContain "user_note=\"Test Note &amp; Special &lt;Chars&gt;\""

        val parsed = SudokuImportExport.parse(xml)
        parsed shouldHaveSize 1
        parsed[0].folderName shouldBe "Challenging Puzzles"
        parsed[0].userNote shouldBe "Test Note & Special <Chars>"
        parsed[0].board.originalValues shouldBe sampleSdm1
    }

    @Test
    fun exportToSdmFormat() {
        val (board1, _) = SudokuBoard.deserialize(sampleSdm1, false)
        val (board2, _) = SudokuBoard.deserialize(sampleSdm2, false)
        val games = listOf(SudokuGame(board1), SudokuGame(board2))

        val sdm = SudokuImportExport.exportToSdm(games)
        sdm shouldBe "$sampleSdm1\n$sampleSdm2"
    }

    @Test
    fun exportSinglePuzzleTest() {
        val (board, _) = SudokuBoard.deserialize(sampleSdm1, false)
        val game = SudokuGame(board)
        SudokuImportExport.exportSinglePuzzle(game) shouldBe sampleSdm1
    }

    @Test
    fun exportSinglePuzzleToXmlTest() {
        val (board, _) = SudokuBoard.deserialize(sampleSdm1, false)
        val game = SudokuGame(board).apply {
            id = 7L
            userNote = "Single puzzle export note"
            ratingLevel = 1
            ratingValue = 15
        }
        val xml = SudokuImportExport.exportToXml("Medium Puzzles", game)
        xml shouldContain "<opensudoku version=\"3\">"
        xml shouldContain "name=\"Medium Puzzles\""
        xml shouldContain "user_note=\"Single puzzle export note\""

        val parsed = SudokuImportExport.parse(xml)
        parsed shouldHaveSize 1
        parsed[0].folderName shouldBe "Medium Puzzles"
        parsed[0].userNote shouldBe "Single puzzle export note"
        parsed[0].board.originalValues shouldBe sampleSdm1
    }

    @Test
    fun parseEmptyOrInvalidText() {
        SudokuImportExport.parse("") shouldHaveSize 0
        SudokuImportExport.parse("   ") shouldHaveSize 0
        SudokuImportExport.parse("short string") shouldHaveSize 0
    }

    @Test
    fun exportAllToXmlTest() {
        val (board1, _) = SudokuBoard.deserialize(sampleSdm1, false)
        val (board2, _) = SudokuBoard.deserialize(sampleSdm2, false)

        val folder1 = org.moire.opensudoku.game.FolderInfo(id = 1L, name = "Folder A", created = 1000L)
        val folder2 = org.moire.opensudoku.game.FolderInfo(id = 2L, name = "Folder B", created = 2000L)

        val game1 = SudokuGame(board1).apply { userNote = "Note 1" }
        val game2 = SudokuGame(board2).apply { userNote = "Note 2" }

        val backupXml = SudokuImportExport.exportAllToXml(
            listOf(
                folder1 to listOf(game1),
                folder2 to listOf(game2)
            )
        )

        backupXml.contains("""<folder name="Folder A"""") shouldBe true
        backupXml.contains("""<folder name="Folder B"""") shouldBe true

        // Verify roundtrip parsing
        val parsed = SudokuImportExport.parse(backupXml)
        parsed shouldHaveSize 2
        parsed[0].folderName shouldBe "Folder A"
        parsed[0].userNote shouldBe "Note 1"
        parsed[1].folderName shouldBe "Folder B"
        parsed[1].userNote shouldBe "Note 2"
    }

    @Test
    fun parseSepbFormat() {
        val sepbLine = "00015097c6c3 083020090000800100029300008000098700070000060006740000300006980002005000010030540  7.2\n" +
                "0001d2888928 200050006010000090600801003007090600000703000900080002100000005060902010003060200  7.1"
        val puzzles = SudokuImportExport.parse(sepbLine)
        puzzles shouldHaveSize 2
        puzzles[0].originalValues shouldBe "083020090000800100029300008000098700070000060006740000300006980002005000010030540"
        puzzles[0].userNote shouldBe "#00015097c6c3"
        puzzles[0].ratingValue shouldBe 72
        puzzles[1].originalValues shouldBe "200050006010000090600801003007090600000703000900080002100000005060902010003060200"
        puzzles[1].userNote shouldBe "#0001d2888928"
        puzzles[1].ratingValue shouldBe 71
    }
}
