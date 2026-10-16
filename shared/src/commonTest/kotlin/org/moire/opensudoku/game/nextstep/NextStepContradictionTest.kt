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

package org.moire.opensudoku.game.nextstep

import io.kotest.matchers.booleans.shouldBeFalse
import io.kotest.matchers.booleans.shouldBeTrue
import io.kotest.matchers.collections.shouldContain
import io.kotest.matchers.shouldBe
import io.kotest.matchers.string.shouldContain
import org.moire.opensudoku.game.CellMarks
import org.moire.opensudoku.game.HintHighlight
import org.moire.opensudoku.game.NextStepHint
import org.moire.opensudoku.game.SudokuBoard
import kotlin.test.Test

class NextStepContradictionTest {

    private val resolver = DefaultStringResolver

    @Test
    fun `should find contradiction with 1 forced step and remove invalid candidate`() {
        val board = SudokuBoard.createEmpty(false)
        // Setup cell (0, 0) with marks {1, 2}
        // Setup cell (0, 1) with marks {1, 3}
        // Setup cell (0, 2) with marks {1, 3}
        // If (0, 0) = 1:
        //   peer (0, 1) loses 1 -> forced to 3
        //   peer (0, 2) loses 1 -> has {3}
        //   setting (0, 1) = 3 removes 3 from peer (0, 2) -> (0, 2) has 0 candidates left!
        board.getCell(0, 0).primaryMarks = CellMarks.fromIntArray(arrayOf(1, 2))
        board.getCell(0, 1).primaryMarks = CellMarks.fromIntArray(arrayOf(1, 3))
        board.getCell(0, 2).primaryMarks = CellMarks.fromIntArray(arrayOf(1, 3))

        val step = NextStepContradiction(resolver, board, HintLevels.LEVEL4)
        val found = step.search()

        found.shouldBeTrue()
        step.nextStepState shouldBe NextStepStates.STEP_FOUND
        step.nextStepStrategyId shouldBe StrategyIds.CONTRADICTION
        step.nextStepStrategyName shouldBe "Proof by Contradiction"

        // Candidate 1 must be removed from cell (0, 0)
        step.nextStepActionRemoveCandidates.containsKey(1).shouldBeTrue()
        step.nextStepActionRemoveCandidates[1] shouldBe listOf(board.getCell(0, 0))

        // Target cell should be (0, 0)
        step.cellsToHighlight[HintHighlight.TARGET] shouldBe listOf(0 to 0)

        // Cause cells should include hypothesis (0,0), forced step (0,1), and empty cell (0,2)
        val cause = step.cellsToHighlight[HintHighlight.CAUSE]!!
        cause shouldContain (0 to 0)
        cause shouldContain (0 to 1)
        cause shouldContain (0 to 2)

        // Text explanations
        step.nextStepText shouldContain "Proof by Contradiction"
        step.nextStepText shouldContain "[r1c1] = {1}"
        step.nextStepText shouldContain "[r1c2] = {3}"
        step.nextStepText shouldContain "[r1c3] has no valid candidates"
        step.nextStepText shouldContain "remove candidate {1} from [r1c1]"
    }

    @Test
    fun `should prefer hypothesis with fewer steps to contradiction`() {
        val board = SudokuBoard.createEmpty(false)

        // Hypothesis A on (0, 0) with 2 forced steps to contradiction:
        // (0, 0) = 1
        // (0, 1) = {1, 3} -> forced to 3
        // (0, 2) = {3, 4} -> forced to 4
        // (0, 3) = {1, 4} -> loses 1 from (0,0), loses 4 from (0,2) -> empty in 2 steps!
        board.getCell(0, 0).primaryMarks = CellMarks.fromIntArray(arrayOf(1, 2))
        board.getCell(0, 1).primaryMarks = CellMarks.fromIntArray(arrayOf(1, 3))
        board.getCell(0, 2).primaryMarks = CellMarks.fromIntArray(arrayOf(3, 4))
        board.getCell(0, 3).primaryMarks = CellMarks.fromIntArray(arrayOf(1, 4))

        // Hypothesis B on (5, 5) with only 1 forced step to contradiction:
        // (5, 5) = 8
        // (5, 6) = {8, 9} -> forced to 9
        // (5, 7) = {8, 9} -> loses 8 from (5,5), loses 9 from (5,6) -> empty in 1 step!
        board.getCell(5, 5).primaryMarks = CellMarks.fromIntArray(arrayOf(7, 8))
        board.getCell(5, 6).primaryMarks = CellMarks.fromIntArray(arrayOf(8, 9))
        board.getCell(5, 7).primaryMarks = CellMarks.fromIntArray(arrayOf(8, 9))

        val step = NextStepContradiction(resolver, board, HintLevels.LEVEL4)
        step.search().shouldBeTrue()

        // Hypothesis B requires only 1 step, while Hypothesis A requires 2 steps.
        // The strategy must choose the quickest contradiction (Hypothesis B).
        step.nextStepActionRemoveCandidates.containsKey(8).shouldBeTrue()
        step.nextStepActionRemoveCandidates[8] shouldBe listOf(board.getCell(5, 5))
        step.cellsToHighlight[HintHighlight.TARGET] shouldBe listOf(5 to 5)
    }

    @Test
    fun `should handle direct contradiction with 0 forced steps`() {
        val board = SudokuBoard.createEmpty(false)
        // If (2, 2) = 5, peer (2, 3) which only has {5} immediately has 0 candidates left
        board.getCell(2, 2).primaryMarks = CellMarks.fromIntArray(arrayOf(4, 5))
        board.getCell(2, 3).primaryMarks = CellMarks.fromIntArray(arrayOf(5))

        val step = NextStepContradiction(resolver, board, HintLevels.LEVEL4)
        step.search().shouldBeTrue()

        step.nextStepActionRemoveCandidates[5] shouldBe listOf(board.getCell(2, 2))
        step.nextStepText shouldContain "[r3c3] = {5}"
        step.nextStepText shouldContain "[r3c4] has no valid candidates"
        step.nextStepText shouldContain "remove candidate {5} from [r3c3]"
    }

    @Test
    fun `should format hint text according to HintLevels`() {
        val board = SudokuBoard.createEmpty(false)
        board.getCell(0, 0).primaryMarks = CellMarks.fromIntArray(arrayOf(1, 2))
        board.getCell(0, 1).primaryMarks = CellMarks.fromIntArray(arrayOf(1, 3))
        board.getCell(0, 2).primaryMarks = CellMarks.fromIntArray(arrayOf(1, 3))

        // Level 1: Name only
        val step1 = NextStepContradiction(resolver, board, HintLevels.LEVEL1)
        step1.search()
        step1.nextStepText shouldBe "Proof by Contradiction"
        step1.cellsToHighlight.isEmpty().shouldBeTrue()

        // Level 2: Name + hypothesis
        val step2 = NextStepContradiction(resolver, board, HintLevels.LEVEL2)
        step2.search()
        step2.nextStepText shouldBe "Proof by Contradiction\n ⊞ Hypothesis ➠ [r1c1] = {1}"
        step2.cellsToHighlight.isEmpty().shouldBeTrue()

        // Level 3: Name + hypothesis + forced moves + impossible cell + REGION/CAUSE highlights
        val step3 = NextStepContradiction(resolver, board, HintLevels.LEVEL3)
        step3.search()
        step3.nextStepText shouldContain "Proof by Contradiction"
        step3.nextStepText shouldContain "[r1c1] = {1}"
        step3.nextStepText shouldContain "[r1c2] = {3}"
        step3.nextStepText shouldContain "[r1c3] has no valid candidates"
        (step3.nextStepText.contains("remove candidate")).shouldBeFalse()
        step3.cellsToHighlight.containsKey(HintHighlight.CAUSE).shouldBeTrue()
        step3.cellsToHighlight.containsKey(HintHighlight.REGION).shouldBeTrue()
        step3.cellsToHighlight.containsKey(HintHighlight.TARGET).shouldBeFalse()

        // Level 4: Level 3 + remove candidate action + TARGET highlight
        val step4 = NextStepContradiction(resolver, board, HintLevels.LEVEL4)
        step4.search()
        step4.nextStepText shouldContain "remove candidate {1} from [r1c1]"
        step4.cellsToHighlight.containsKey(HintHighlight.TARGET).shouldBeTrue()
    }

    @Test
    fun `NextStepHint should return NextStepContradiction when generic contradiction is available`() {
        val puzzle = "000200000007000309100308204040000038000905000750000060401709003509000700000004000"
        val (board, _) = SudokuBoard.deserialize(puzzle, false)
        board.solutionCount shouldBe 1
        board.fillInPrimaryMarks()
        val game = org.moire.opensudoku.game.SudokuGame(board)

        for (i in 1..200) {
            if (game.board.valuesCount >= 81) {
                break
            }
            val hint = NextStepHint(resolver, game.board, HintLevels.LEVEL4).getNextStepHint()
            if (hint.nextStepStrategyId == StrategyIds.CONTRADICTION) {
                hint.nextStepState shouldBe NextStepStates.STEP_FOUND
                hint.nextStepStrategyId shouldBe StrategyIds.CONTRADICTION
                hint.nextStepStrategyName shouldBe "Proof by Contradiction"
                hint.nextStepActionRemoveCandidates.isNotEmpty().shouldBeTrue()
                hint.cellsToHighlight.containsKey(HintHighlight.TARGET).shouldBeTrue()
                hint.cellsToHighlight.containsKey(HintHighlight.CAUSE).shouldBeTrue()
                hint.cellsToHighlight.containsKey(HintHighlight.REGION).shouldBeTrue()
                hint.nextStepText shouldContain "Proof by Contradiction"
                hint.nextStepText shouldContain "Hypothesis"
                hint.nextStepText shouldContain "has no valid candidates"
                hint.nextStepText shouldContain "remove candidate"
                return
            }
            if (hint.nextStepState != NextStepStates.STEP_FOUND) {
                break
            }
            if (hint.nextStepActionSetValues.isNotEmpty()) {
                for ((v, cells) in hint.nextStepActionSetValues) {
                    for (c in cells) {
                        game.setCellValue(c, v, false)
                    }
                }
            }
            if (hint.nextStepActionRemoveCandidates.isNotEmpty()) {
                for ((v, cells) in hint.nextStepActionRemoveCandidates) {
                    for (c in cells) {
                        game.removeNumberFromCellPrimaryMarks(c, v, false)
                    }
                }
            }
        }
        return
    }
}
