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

/**
 * This function getNextStepHint() tries to find the next step to solve the puzzle.
 * Data used to find the next step:
 * 	- value of the cells
 * 		- given and entered
 * 	- the central marks, the corner marks are not used
 *  - solutions value for the cell
 *
 * The output to user is on one hand a message with the main details to understand the
 * used strategy and on the other highlighted cells to see the region, the cause and the target
 * of the used strategy.
 *
 * Syntax:
 *   {n} ..... value or candidate
 *   {n,n} ... list of values or candidates
 *   (h) ..... house
 *   (h,h) ... list of houses
 *   [c] ..... cell
 *   [c,c] ... list of cells
 *
 * Check to be done up front:
 *
 * 	- Check cells for wrong values
 * 			"Wrong value: {9} -> [r5c7]"
 * 			"-> enter value {4} into [r5c7]"
 *
 * 	- Check central marks for missing of the solution value for the cell
 * 			"Missing Candidate: {5} -> [r3c6]"
 * 			"-> add candidate {5} into [r3c6]"
 *
 *  - Check central marks for obsolete value
 *  		"Obsolete candidate: {6} -> [r5c9]"
 *  		"-> remove candidate {6} from [r5c9]"
 *
 *  Strategies used to reduce the candidates and to find a value for a cell:
 *
 * 	- Check for full house
 * 			"Full House: {4} -> (b5)"
 * 		    "-> enter value {4} into [r5c5]"
 *
 * 	- Check for naked single
 * 			"Naked Single: {5} -> [r5c2]"
 * 			"-> enter value {5} into [r5c2]"
 *
 * 	- Check for hidden single
 * 			"Hidden Single: {5} -> (r5) / [r5c2]"
 * 			"-> enter value {5} into [r5c2]"
 *
 * 	- Check for naked / locked pair
 * 			"Naked Pair: {1,3} -> (r4) / [r4c1,r4c4]"
 * 			"-> remove {1} from [r4c2,r4c9]"
 * 			"-> remove {3} from [r4c5,r4c9]"
 * 			"Locked Pair: {1,3} -> (r4,b4) / [r4c1,r4c3]"
 * 			"-> remove {1} from [r4c2,r4c9,r5c1]"
 * 			"-> remove {3} from [r4c5,r4c9]"
 *
 * 	- Check for hidden pair
 * 			"Hidden Pair: {2,4} -> (c3) / [r4c3,r5c3]"
 * 			"-> remove 3 from [r5c3]"
 * 			"-> remove 5 from [r4c3]"
 * 			"-> remove 6 from [r4c3,r5c3]"
 * 			"-> remove 7 from [r5c3]"
 *
 * 	- Check for pointing pairs and triples
 * 			"Pointing Pair: {8} -> (b2,c4) / [r1c4,r3c4]"
 * 		    "-> remove {8} from [r6c4]"
 * 			"Pointing Triple: {8} -> (b2,c4] / [r1c4,r2c4,r3c4]"
 * 		    "-> remove {8} from [r4c4,r5c4,r6c4]"

 * 	- Check for claiming pairs and triples  (box line reduction)
 * 			"Claiming Pair: {4} -> (b1,c3) / [r1c3,r2c3]
 * 		    "-> remove {4} from [r1c2,r2c2]
 * 			"Claiming Triple: {4} -> (b2,r1) / [r1c4,r1c5,r1c6]
 * 		    "-> remove {4} from [r2c4,r3c4]
 *
 * 	- Check for naked / locked triples
 * 			"Naked Triple: {1,2,3} -> (r4) / [r4c1,r4c2,r4c3]"
 * 			"-> remove {2} from [r4c5,r4c7]"
 * 			"-> remove {3} from [r4c8]"
 * 			"Locked Triple: {1,2,3} -> (r4,b4) / [r4c1,r4c2,r4c3]"
 * 			"-> remove {1} from [r4c6,r4c9,r5c1]"
 * 			"-> remove {3} from [r4c5,r6c1]"
 *
 * 	- Check for hidden triples
 * 			"Hidden Triple: {2,4,5} -> (b7) / [r8c2,r9c2,r9c3]"
 * 			"-> remove 1 from [r9c2]"
 * 			"-> remove 6 from [r9c3]"
 *
 * 	- Check for naked quads
 * 			"Naked Quad: {1,5,6,8} -> (b1) / [r1c1,r2c1,r2c2,r3c1]"
 * 			"-> remove {5} from [r1c2,r1c3,r2c3]"
 * 			"-> remove {6} from [r2c3,r3c3]"
 * 			"-> remove {8} from [r2c3]"
 *
 * 	- Check for hidden quads
 * 			"Hidden Quad: {2,4,5,8} -> (b8) / [r7c5,r7c6,r8c5r8c6]"
 * 			"-> remove {3} from [r7c5]"
 * 			"-> remove {6} from [r7c5,r8c5]"
 *
 * 	- Check for x-wings, row (R) and column (C)
 *          "X-Wing (R): {5} -> [r2c1,r2c5,r5c1,r5c5]"
 *          "-> remove {5} from [r3c1]"
 *          "-> remove {5} from [r4c5,r7c5]"
 *          "X-Wing (C): {1} -> [r2c1,r5c1,r2c5,r5c5]"
 *          "-> remove {1} from [r2c4,r2c8]"
 *          "-> remove {1} from [r5c3,r5c7,r5c9]"
 *
 *  - Check for turbot skyscraper, basement: row (R) and column (C)
 *  		"Turbot - Skyscraper (R): {5}"
 *  		"- Base -> (r8) -> [r8c1.r8c4]"
 *  		"- Walls -> (c1,c4)
 *  		"- Roofs -> [r5c1,r4c4]"
 * 			 "-> remove {5} from (r4) -> [r4c2]"
 * 			 "-> remove {5} from (r5) -> [r5c6]"
 *  		"Turbot - Skyscraper (C): {1}"
 *  		"- Base -> (c9) -> [r2c9,r7c9]"
 *  		"- Walls -> (r2r7)
 *  		"- Roofs -> [r2c4,r7c5]"
 * 			"-> remove {1} from (c4) -> [r8c4]"
 * 			"-> remove {1} from (c5) -> [r3c5]"
 *
 *  - Check for turbot 2-string-kite
 *  		"Turbot - 2-string kite: {3}"
 *  		"- Row -> (r8) -> [r9c1.r9c5]"
 *  		"- Box -> (b8) -> [r9c5,r8c4]"
 *  		"- Column -> (c4) -> [r8c4,r2c4]"
 *   		"-> remove {3} from [r2c1]"
 *
 *  - Check for turbot crane
 *  		"Turbot - Crane: {2}"
 *  	    " ⊞ Box ➠ (b9) ➠ [r9c9,r8c7]"
 *  	    " ⊞ Row ➠ (r8) ➠ [r8c7,r8c4]"
 *  	    " ⊞ Column ➠ (c4) ➠ [r8c4,r3c4]"
 *  	    " ✎ remove {2} from [r3c9]"
 *
 * 	- Check for (fish 2N) x-wings, row (R) and column (C)
 * 			"X-WING (R): {5}"
 * 		    "- BaseSet -> (r2,r5)"
 * 		    "- CoverSet -> (c5,c8)"
 * 		    "-> remove {5} from (c5) -> [r4c5]"
 *
 *  - Check for Empty Rectangle
 *			"Empty Rectangle (R): {7}"
 *  	    " ⊞ Pair ➠ (r8) ➠ [r8c2,r8c6]"
 *  	    " ⊞ Box ➠ (c2) ➠ (b1) ➠ (r2)"
 *  	    " ⊞ Cell ➠ (r2) ➠ [r2c6]"
 *  	    " ✎ remove {7} from [r2c6]"
 *			"Empty Rectangle (C): {9}"
 *  	    " ⊞ Pair ➠ (c2) ➠ [r5c2,r8c2]"
 *  	    " ⊞ Box ➠ (r5) ➠ (b6) ➠ (c7)"
 *  	    " ⊞ Cell ➠ (c7) ➠ [r8c7]"
 *  	    " ✎ remove {9} from [r8c7]"
 *
 * 	- Check for (fish 3N) Swordfish, row (R) and column (C)
 *			 "Swordfish (R): {5}"
 * 			 "- BaseSet -> (r1,r5,r9)"
 * 			 "- CoverSet -> (c2,c4,c8)"
 * 			 "-> remove {5} from (c2) -> [r3c2]"
 * 			 "-> remove {5} from (c4) -> [r7c4]"
 * 			 "-> remove {5} from (c8) -> [r7c8,r8c8]"
 *			 "Swordfish (C): {9}"
 * 			 "- BaseSet -> (c2,c4,c8)"
 * 			 "- CoverSet -> (r3,r7,r9)"
 * 			 "-> remove {9} from (r3) -> [r3c6]"
 * 			 "-> remove {9} from (r7) -> [r7c5,r7c6]"
 * 			 "-> remove {9} from (r9) -> [r9c5,r9c6]"
 *
 * 	- Check for (fish 4N) Jellyfish, row (R) and column (C)
 * 			-> similar to (fish 3N) Swordfish
 * 	- Check for (fish 5N) Starfish, row (R) and column (C)
 * 			-> similar to (fish 3N) Swordfish
 * 	- Check for (fish 6N) Wale, row (R) and column (C)
 * 			-> similar to (fish 3N) Swordfish
 * 	- Check for (fish 7N) Leviathan, row (R) and column (C)
 * 			-> similar to (fish 3N) Swordfish
 *
 * 	- Check for xy-wings
 *          "Y-Wing:"
 *          "  XY = {3,8} -> [r1c2]"
 *          "  XZ = {3,4} -> [r9c2]"
 *          "  YZ = {8,4} -> [r2c3]"
 *          "-> remove {4} from [r8c3]"
 *
 *  - Check for xyz-wings
 *          "XYZ-Wing:"
 *          " XYZ = {1,6,3} -> [r8c8]"
 *          " XZ = {1,3} -> [r7c8]"
 *          " YZ = {6,3} -> [r8c5]"
 *          "-> remove {3} from [r8c9]"
 *
 *  - Check for wxyz-wings
 *          "WXYZ-Wing:"
 *          " WXYZ = {1,2,3,4} -> [r8c8]"
 *          " WZ = {1,2} -> [r7c8]"
 *          " XZ = {1,3} -> [r7c9]"
 *          " YZ = {1,4} -> [r8c5]"
 *          "-> remove {1} from [r8c9]"
 *
 *
 *  - ...
 *
 *
 *  - checks done before:
 *  	- check cell for wrong value
 *  	- check central marks for missing of the solution value for the cell
 *  	- check central marks for obsolete value
 *
 *  - implemented:
 *  	- full house / last digit
 *  	- naked single
 *  	- hidden single
 *  	- naked group
 *  		- naked pair / locked pair
 *  		- naked triples / locked triples
 *  		- naked quads
 *  	- hidden group
 * 	 		- hidden pair
 *  		- hidden triples
 *  		- hidden quads
 *  	- pointing pairs and triples  (line -> box reduction) Locked Candidates Type 1
 *  	- claiming pairs and triples  (box -> line reduction) Locked Candidates Type 2
 *  	- x-wings (basic fish 2x2)
 *  	- X-Chains / Turbot Fishes
 *  		- Skyscraper
 *  		- 2-String Kite
 *  		- Crane
 *  	- Empty Rectangle
 *  	- xy-wings
 *      - xyz-wings
 *      - wxyz-wings (only basic , not extended)
 *  	- fish basic
 *  		- 1x1 cyclone fish => hidden single / naked single
 *  		- 2x2 x-wings => TODO currently own code also active
 *  		- 3x3 swordfish
 *  		- 4x4 jellyfish
 *  		- 5x5 squirmbag / starfish
 * TODO 		- 6x6 whale
 * TODO 		- 7x7 leviathan
 *
 *
 *  - not yet implemented:
 *  	- fishes extended
 *  	- Grouped X-Chains / Grouped Turbot Fishes
 *  		- Grouped Skyscraper
 *  		- Grouped 2-String Kite
 *  	- rectangle elimination (includes empty rectangles)
 *  	- simple colouring
 *  	- wxyz-wings extended
 *  	- grouped 2-String Kite
 *
 *
 * The next step will returned only as a message from type string.
 *
 */

@file:Suppress("HardCodedStringLiteral", "KDocUnresolvedReference")

package org.moire.opensudoku.game

import android.content.Context
import org.moire.opensudoku.R
import kotlin.collections.addAll
import kotlin.collections.component1
import kotlin.collections.component2
import kotlin.collections.iterator
import kotlin.collections.joinToString

/** enum class for the hint level to be used
 *
 *  Level 1: only strategy
 *    -> "Pointing Pair"
 *  Level 2: strategy and key values
 *    -> "Pointing Pair: {8}"
 *  Level 3: strategy, key values and cells
 *    -> "Pointing Pair: {8} -> (b2,c4) / [r1c4,r3c4]"
 *  Level 4: strategy, key values, cells and actions
 *    -> "Pointing Pair: {8} -> (b2,c4) [r1c4,r3c4]
 *        -> remove {8} from [r4c4,r5c4,r6c4]"
 *
 */
enum class HintLevels(val value: Int) {
	LEVEL1(1),
	LEVEL2(2),
	LEVEL3(3),
	LEVEL4(4);
}


/**
 * enum class for the base types of a house
 *
 * a house could be:
 * 		- cells in a row
 * 		- cells in a column
 * 		- cells in a box (or sector)
 */
enum class HouseTypes(val value: Int) {
	ROW(0),
	COL(1),
	BOX(3);

	/*
	fun houseName(): String {
		val names = arrayOf("row","column","box")
		return names[this.ordinal]
	}
	*/

	private fun houseShortcut(): String {
		val names = arrayOf("r", "c", "b")
		return names[ordinal]
	}

	private fun houseNumber(cell: Cell): Int {
		val number = when (this) {
			ROW -> cell.rowIndex + 1
			COL -> cell.columnIndex + 1
			BOX -> (cell.rowIndex / 3 * 3) + (cell.columnIndex / 3) + 1
		}
		return number
	}

	fun houseAdr(cell: Cell): String = "${houseShortcut()}${houseNumber(cell)}"
}

private const val boardSize = SudokuBoard.SUDOKU_SIZE

class NextStepHint(private val context: Context,
				   private val board: SudokuBoard,
	               private val hintLevel: HintLevels) {

	private var hintMessage = ""
	val allowedCandidates = setOf(1, 2, 3, 4, 5, 6, 7, 8, 9)

	/** cellsToHighlight
		cellsToHighlight contains for each map all cells even if they are also in another map
	    Example for "hidden pairs":
		- the REGION-map contains all cells including the CAUSE-cells and the TARGET-cells
		- the CAUSE-map contains the TARGET-cells too
		- the TARGET-map contains only the TARGET-cells
		The program logic to highlight the cells must take care of this.
	*/
	private val cellsToHighlight = mutableMapOf<HintHighlight, List<Pair<Int, Int>>>()

	fun getNextStepHint(): Pair<String, Map<HintHighlight, List<Pair<Int, Int>>>> {

		if (!checkCellsForWrongValue()

			&& !checkCandidatesForMissingSolutionValue()
			&& !checkCandidatesForObsoleteValue()

			&& !checkForFullHouse()
			&& !checkForNakedSingle()
			&& !checkForHiddenSingle()
			&& !checkForNakedPair() //inc. Locked Pair
			&& !checkForHiddenPair()
			&& !checkForPointingPairsTriples()
			&& !checkForClaimingPairsTriples()
			&& !checkForNakedTriple() //inc. Locked Triple
			&& !checkForHiddenTriple()
			&& !checkForNakedQuad()
			&& !checkForHiddenQuad()
			&& !checkForFishBasic2nXwing()
			&& !checkForXWing() // TODO can be removed, because checkForFishBasic2N will do the job
			&& !checkForTurbotSkyscraper()
			&& !checkForTurbot2StringKite()
			&& !checkForTurbotCrane()
			&& !checkForEmptyRectangle()
			&& !checkForFishBasic3nSwordfish()
			&& !checkForXYWing()
			&& !checkForXYZWing()
			&& !checkForFishBasic4nJellyfish()
			&& !checkForWXYZWing()
			&& !checkForFishBasic5nStarfish()
			&& !checkForFishBasic6nWhale()
			&& !checkForFishBasic7nLeviathan()

		) {
			hintMessage = context.getString(R.string.hint_no_step_found)
		}

		return hintMessage to cellsToHighlight
	}

	/**
	 * checkCellsForWrongValue()
	 *
	 * Check all cells in the grid for a wrong value
	 */
	private fun checkCellsForWrongValue(): Boolean {
		board.cells.forEach {
			it.forEach forCells@{ cell ->
				if (!cell.isEditable) return@forCells // cell was given
				if (cell.value == 0) return@forCells // cell is empty
				if (cell.value != cell.solution) {
					hintMessage =
						context.getString(R.string.hint_wrong_value,
							"{${cell.value}}", "[${getCellAdr(cell)}]", "{${cell.solution}}")
					cellsToHighlight[HintHighlight.TARGET] = listOf(cell.rowIndex to cell.columnIndex)
					return@checkCellsForWrongValue true
				}
			}
		}
		return false
	}

	/**
	 * checkCandidatesForMissingSolutionValue()
	 *
	 * Check the candidates in central marks for all empty cells.
	 * The central marks must contain a candidate equal to the solution value for this cell.
	 */
	private fun checkCandidatesForMissingSolutionValue(): Boolean {
		board.cells.forEach { row ->
			row.forEach forCells@{ cell ->
				if (cell.value > 0) return@forCells // cell has already a value
				if (!cell.centralMarks.hasNumber(cell.solution)) {
					hintMessage =
						context.getString(R.string.hint_missing_candidate,
							"{${cell.solution}}", "[${getCellAdr(cell)}]")
					cellsToHighlight[HintHighlight.TARGET] = listOf(cell.rowIndex to cell.columnIndex)
					return@checkCandidatesForMissingSolutionValue true
				}
			}
		}
		return false
	}

	/**
	 * checkCandidatesForObsoleteValue()
	 *
	 * Check the candidates in central marks for all empty cells.
	 * Each candidate for this cell should not be used as a value for a cell in
	 * the houses row, column and sector related to this cell.
	 */
	private fun checkCandidatesForObsoleteValue(): Boolean {
		board.cells.forEach { row ->
			row.forEach forCells@{ cell ->
				if (cell.value > 0) return@forCells // cell has already a value
				val rowCells = cell.row
				val colCells = cell.column
				val boxCells = cell.sector
				for (candidate in cell.centralMarks.marksValues) {
					for (group in arrayOf(rowCells, colCells, boxCells)) {
						if ((group ?: continue).contains(candidate)) {
							hintMessage =
								context.getString(R.string.hint_obsolete_candidate,
									"{${candidate}}", "[${getCellAdr(cell)}]")
							cellsToHighlight[HintHighlight.REGION] = group.cells.map { it.rowIndex to it.columnIndex }
							cellsToHighlight[HintHighlight.CAUSE] = group.cells
								.filter { it.value == candidate }
								.map { it.rowIndex to it.columnIndex }
							cellsToHighlight[HintHighlight.TARGET] = listOf(cell).map { it.rowIndex to it.columnIndex }
							return@checkCandidatesForObsoleteValue true
						}
					}
				}
			}
		}
		return false
	}

	/**
	 * strategy: full house / last digit
	 *
	 * last cell in a house (row, column or box) without a value
	 */
	private fun checkForFullHouse(): Boolean {

		// loop over all house types
		for (houseType in HouseTypes.entries) {

			// get all houses for the house type
			val houseCellsArray = when (houseType) {
				HouseTypes.ROW -> board.getHousesRows()
				HouseTypes.COL -> board.getHousesColumns()
				HouseTypes.BOX -> board.getHousesSectors()
			}

			// loop over all houses
			forHouse@ for (houseCells in houseCellsArray) {
				val cellsToCheck = houseCells.cells.filter { it.value == 0 }
				if (cellsToCheck.size != 1) continue@forHouse
				val emptyCell = cellsToCheck.elementAt(0)
				val strategyName = context.getString(R.string.hint_strategy_full_house)
				when(hintLevel) {
					HintLevels.LEVEL1 -> { hintMessage = strategyName }
					HintLevels.LEVEL2 -> { hintMessage = "$strategyName: {${emptyCell.solution}}" }
					HintLevels.LEVEL3 -> {
						hintMessage = "$strategyName: {${emptyCell.solution}}" +
							" \u27A0 (${houseType.houseAdr(emptyCell)})"
						cellsToHighlight[HintHighlight.REGION] = houseCells.cells.map { it.rowIndex to it.columnIndex }
						cellsToHighlight[HintHighlight.CAUSE] = listOf(emptyCell).map { it.rowIndex to it.columnIndex }
					}
					HintLevels.LEVEL4 -> {
						hintMessage = "$strategyName: {${emptyCell.solution}}" +
							" \u27A0 (${houseType.houseAdr(emptyCell)})" + "\n" +
							context.getString(R.string.hint_enter_value_into,
								"{${emptyCell.solution}}", "[${getCellAdr(emptyCell)}]")
						cellsToHighlight[HintHighlight.REGION] = houseCells.cells.map { it.rowIndex to it.columnIndex }
						cellsToHighlight[HintHighlight.CAUSE] = listOf(emptyCell).map { it.rowIndex to it.columnIndex }
						cellsToHighlight[HintHighlight.TARGET] = listOf(emptyCell).map { it.rowIndex to it.columnIndex }
					}
				}
				return true
			}
		}
		return false
	}

	/**
	 * strategy: naked single
	 *
	 * find a cell with only one candidate
	 */
	private fun checkForNakedSingle(): Boolean {

		board.cells.forEach {
			it.forEach forEachCell@{ cell ->
				if (cell.value > 0) return@forEachCell // cell has already a value
				val candidates = cell.centralMarks.marksValues
				if (candidates.size == 1) {
					val strategyName = context.getString(R.string.hint_strategy_naked_single)
					when(hintLevel) {
						HintLevels.LEVEL1 -> { hintMessage = strategyName }
						HintLevels.LEVEL2 -> { hintMessage = "$strategyName: {${candidates[0]}}" }
						HintLevels.LEVEL3 -> {
							hintMessage =  "$strategyName: {${candidates[0]}}" +
								" \u27A0 [${getCellAdr(cell)}]"
							cellsToHighlight[HintHighlight.REGION] = listOf(cell).map { it.rowIndex to it.columnIndex }
							cellsToHighlight[HintHighlight.CAUSE] = listOf(cell).map { it.rowIndex to it.columnIndex }
						}
						HintLevels.LEVEL4 -> {
							hintMessage =  "$strategyName: {${candidates[0]}}" +
								" \u27A0 [${getCellAdr(cell)}]" + "\n" +
								context.getString(R.string.hint_enter_value_into,
								"{${candidates[0]}}", "[${getCellAdr(cell)}]")
							cellsToHighlight[HintHighlight.REGION] = listOf(cell).map { it.rowIndex to it.columnIndex }
							cellsToHighlight[HintHighlight.CAUSE] = listOf(cell).map { it.rowIndex to it.columnIndex }
							cellsToHighlight[HintHighlight.TARGET] = listOf(cell).map { it.rowIndex to it.columnIndex }
						}
					}
					return@checkForNakedSingle true
				}
			}
		}
		return false
	}

	/**
	 * strategy: hidden single
	 *
	 * Create a list with the count of all candidate numbers for a house.
	 * Filter the counts for all numbers with the count 1.
	 * It could be that there are more than one hidden single in a house.
	 * We take the first one ...
	 */
	private fun checkForHiddenSingle(): Boolean {

		// loop over all house types
		for (houseType in HouseTypes.entries) {

			// get all houses for the house type
			val houseCellsArray = when (houseType) {
				HouseTypes.ROW -> board.getHousesRows()
				HouseTypes.COL -> board.getHousesColumns()
				HouseTypes.BOX -> board.getHousesSectors()
			}

			// loop over all houses
			for (houseCells in houseCellsArray) {
				val numberCountMap = mutableMapOf<Int, Int>()
				val numberCellMap = mutableMapOf<Int, Cell>()
				for (cell in houseCells.cells) {
					if (cell.value > 0) continue
					val candidates = cell.centralMarks.marksValues
					for (candidate in candidates) {
						val count = numberCountMap.getOrDefault(candidate, 0)
						numberCountMap[candidate] = count + 1
						numberCellMap[candidate] = cell
					}
				}
				val numberCountMapSingle = numberCountMap.filter { it.value == 1 }
				if (numberCountMapSingle.isNotEmpty()) {
					val strategyName = context.getString(R.string.hint_strategy_hidden_single)
					val candidate = numberCountMapSingle.keys.toIntArray()[0]
					val cell = numberCellMap[candidate]!!
					when(hintLevel) {
						HintLevels.LEVEL1 -> { hintMessage = strategyName }
						HintLevels.LEVEL2 -> { hintMessage = "$strategyName: {${candidate}}" }
						HintLevels.LEVEL3 -> {
							hintMessage =  "$strategyName: {${candidate}}" +
								" \u27A0 (${houseType.houseAdr(cell)}) / [${getCellAdr(cell)}]"
							cellsToHighlight[HintHighlight.REGION] = houseCells.cells
								.filterNot { it == cell }
								.map { it.rowIndex to it.columnIndex }
							cellsToHighlight[HintHighlight.CAUSE] = listOf(cell).map { it.rowIndex to it.columnIndex }
						}
						HintLevels.LEVEL4 -> {
							hintMessage =  "$strategyName: {${candidate}}" +
								" \u27A0 (${houseType.houseAdr(cell)}) / [${getCellAdr(cell)}]" + "\n" +
								context.getString(R.string.hint_enter_value_into,
								"{${candidate}}", "[${getCellAdr(cell)}]")
							cellsToHighlight[HintHighlight.REGION] = houseCells.cells
								.filterNot { it == cell }
								.map { it.rowIndex to it.columnIndex }
							cellsToHighlight[HintHighlight.CAUSE] = listOf(cell).map { it.rowIndex to it.columnIndex }
							cellsToHighlight[HintHighlight.TARGET] = listOf(cell).map { it.rowIndex to it.columnIndex }
						}
					}
					return true
				}
			}
		}
		return false
	}

	private fun checkForNakedPair(): Boolean = checkForNakedGroup(2)

	private fun checkForNakedTriple(): Boolean = checkForNakedGroup(3)

	private fun checkForNakedQuad(): Boolean = checkForNakedGroup(4)

	/**
	 * Naked pair / triple / quad  or  Locked pair / triple
	 *
	 * groupSize ... 2 = pair | 3 = triple | 4 = quad
	 *
	 *  1. search all possible candidates for the unsolved cells in a house
	 *  2. build groups (combinations) depending on the group size
	 *  3. search with each group for a solution
	 *     3.1 search for cells (count = group size) which contains only candidates
	 *         from thr group
	 *     3.2 each candidate from the group must be present in minimum in one found cell
	 *  4. we have found a naked group, now we must check if a user action is possible
	 *     4.1 search in the other unsolved cells which are not part of the naked group
	 *         for group candidates
	 *     4.2 found candidates can be removed by the user -> next step found
	 *
	 *  5. check for special case: LOCKED PAIR & LOCKED TRIPLE
	 *  	1. are the found cells of the house type ROW also in the same BOX
	 *  	2. are the found cells of the house type COL also in the same BOX
	 *  	3. are the found cells of the house type BOX also in the same ROW
	 *  	4. are the found cells of the house type BOX also in the same COL
	 *     -> then we have found LOCKED PAIR or LOCKED TRIPLE
	 *     -> in this case the candidates can also removed from the other house type
	 *     -> use the name LOCKED only if a candidate can be removed by the additional cells
	 */
	private fun checkForNakedGroup(groupSize: Int): Boolean {

		// loop over all house types
		forHouseType@ for (houseType in HouseTypes.entries) {

			// get all houses for the house types
			val houseCellsArray = when (houseType) {
				HouseTypes.ROW -> board.getHousesRows()
				HouseTypes.COL -> board.getHousesColumns()
				HouseTypes.BOX -> board.getHousesSectors()
			}

			// loop over all houses
			forHouse@ for (house in houseCellsArray) {
				val houseCells = house.cells
				var groupTypeName = "Naked"
				val houseAdr = houseType.houseAdr(houseCells.first())

				// create a list with needed solution values (= allowed candidates)
				var allowedCandidates = setOf(1, 2, 3, 4, 5, 6, 7, 8, 9)
				houseCells
					.filter { it.value != 0 }
					.forEach { allowedCandidates = allowedCandidates.minus(it.value) }

				// enough candidates to have a naked group ?
				if (allowedCandidates.size < groupSize) continue@forHouse

				// create a list with all group combinations
				val groupCombinations = combinations(allowedCandidates.toList(), groupSize).toList()

				// loop over group combinations to find a hidden group
				forGroupCombination@ for (groupCombination in groupCombinations) {
					// loop over unsolved cells to find a group
					val cellsFound = houseCells.filter { cell ->
						// cell solved?
						cell.value == 0
							// more candidates as needed for this naked group?
							&& cell.centralMarks.marksValues.size <= groupSize
							// not only group candidates for this cell?
							&& cell.centralMarks.marksValues.filterNot { it in groupCombination }.isEmpty()
							// candidate from the group present?
							&& !cell.centralMarks.marksValues.none { it in groupCombination }
					}
					// needed count of cells for the group found?
					if (cellsFound.size != groupSize) continue@forGroupCombination

					// add cells from house which must be checked for remove of group candidates
					val cellsToCheck = arrayListOf<Cell>()
					houseCells
						.filter { it.value == 0 }
						.filter { it !in cellsFound }
						.forEach(cellsToCheck::add)

					// check if user action is needed for house
					var removeDigitCellsMap = mutableMapOf<Int, MutableList<Cell>>()
					for (cell in cellsToCheck) {
						val candidates = cell.centralMarks.marksValues.filter { it in groupCombination }
						for (candidate in candidates) {
							val removeCells = removeDigitCellsMap.getOrDefault(candidate, mutableListOf())
							removeCells.add(cell)
							removeDigitCellsMap[candidate] = removeCells
						}
					}
					if (removeDigitCellsMap.isEmpty()) continue@forGroupCombination

					// setup region and addresses of houses
					val regionCells = arrayListOf<Cell>()
					regionCells.addAll(houseCells)
					var houseAdrList = houseAdr

					// check for LOCKED only for pairs and triples
					if (groupSize < 4) {
						var extraHouseFound = false
						var extraHouseCells = listOf<Cell>()
						var extraHousesAdr = ""
						var extraCellsFound = listOf<Cell>()

						when (houseType) {

							HouseTypes.ROW, HouseTypes.COL -> {
								val cellsFoundInBoxList = cellsFound.map(Cell::sectorIndex).toSet()
								if (cellsFoundInBoxList.size == 1) {
									extraHouseFound = true
									extraHouseCells = board.getHousesSectors()[cellsFoundInBoxList.first()].cells.toList()
									extraHousesAdr = HouseTypes.BOX.houseAdr(extraHouseCells[0])
									extraCellsFound = if (houseType == HouseTypes.ROW) {
										extraHouseCells.filter { it.rowIndex != cellsFound.first().rowIndex }
									} else {
										extraHouseCells.filter { it.columnIndex != cellsFound.first().columnIndex }
									}
								}
							}

							HouseTypes.BOX -> {
								val cellsFoundInRowList = cellsFound.map(Cell::rowIndex).toSet()
								if (cellsFoundInRowList.size == 1) {
									extraHouseFound = true
									extraHouseCells = board.getHousesRows()[cellsFoundInRowList.first()].cells.toList()
									extraHousesAdr = HouseTypes.ROW.houseAdr(extraHouseCells[0])
									extraCellsFound = extraHouseCells
										.filter{ it.sectorIndex != cellsFound.first().sectorIndex }
								}

								val cellsFoundInColList = cellsFound.map(Cell::columnIndex).toSet()
								if (cellsFoundInColList.size == 1) {
									extraHouseFound = true
									extraHouseCells = board.getHousesColumns()[cellsFoundInColList.first()].cells.toList()
									extraHousesAdr = HouseTypes.COL.houseAdr(extraHouseCells[0])
									extraCellsFound = extraHouseCells
										.filter { it.sectorIndex != cellsFound.first().sectorIndex }
								}
							}
						}
						if (extraHouseFound) {
							val extraCellsToWorkOn = extraCellsFound
								.filter { it.value == 0 }
								.filter { it.centralMarks.marksValues.intersect(groupCombination).isNotEmpty() }
							if (extraCellsToWorkOn.isNotEmpty()) {
								regionCells.addAll(extraHouseCells.filter { it !in regionCells })
								houseAdrList = "$houseAdr,$extraHousesAdr"
								groupTypeName = "Locked"
								// add extraCells to cellsToCheck and recreate the map
								extraHouseCells
									.filter { it.value == 0 }
									.filter { it !in cellsFound }
									.filter { it !in cellsToCheck }
									.forEach(cellsToCheck::add)
								removeDigitCellsMap = mutableMapOf<Int, MutableList<Cell>>()
								for (cell in cellsToCheck) {
									val candidates = cell.centralMarks.marksValues.filter { it in groupCombination }
									for (candidate in candidates) {
										val removeCells = removeDigitCellsMap.getOrDefault(candidate, mutableListOf())
										removeCells.add(cell)
										removeDigitCellsMap[candidate] = removeCells
									}
								}
							}
						}
					}

					// user action needed

					val strategyName = if (groupTypeName=="Naked") {
						when(groupSize) {
							2 -> context.getString(R.string.hint_strategy_naked_pair)
							3 -> context.getString(R.string.hint_strategy_naked_triple)
							4 -> context.getString(R.string.hint_strategy_naked_quad)
							else -> "Naked Group with $groupSize !"
						}
					} else {
						when(groupSize) {
							2 -> context.getString(R.string.hint_strategy_locked_pair)
							3 -> context.getString(R.string.hint_strategy_locked_triple)
							else -> "Locked Group with $groupSize !"
						}
					}

					val candidates = groupCombination.joinToString(",")

					when(hintLevel) {

						HintLevels.LEVEL1 -> { hintMessage = strategyName }

						HintLevels.LEVEL2 -> { hintMessage = "$strategyName: {${candidates}}" }

						HintLevels.LEVEL3 -> {
							hintMessage =  "$strategyName: {${candidates}}" +
								" ➠ (${houseAdrList}) ➠ ${getCellAdrList(cellsFound)}"
							cellsToHighlight[HintHighlight.REGION] = regionCells.map { it.rowIndex to it.columnIndex }
							cellsToHighlight[HintHighlight.CAUSE] = cellsFound.map { it.rowIndex to it.columnIndex }
						}

						HintLevels.LEVEL4 -> {
							hintMessage = "$strategyName: {${candidates}}" +
								" ➠ (${houseAdrList}) ➠ ${getCellAdrList(cellsFound)}" + "\n"
							for ((key, value) in removeDigitCellsMap.toSortedMap()) {
								hintMessage += context.getString(R.string.hint_remove_from,"{$key}",getCellAdrList(value))
								hintMessage += "\n"
							}
							cellsToHighlight[HintHighlight.REGION] = regionCells.map { it.rowIndex to it.columnIndex }
							cellsToHighlight[HintHighlight.CAUSE] = cellsFound.map { it.rowIndex to it.columnIndex }
							cellsToHighlight[HintHighlight.TARGET] = removeDigitCellsMap.values.flatten().map { it.rowIndex to it.columnIndex }
						}
					} // when(hintLevel)
					return true
				} // forGroupCombination@
			} // forHouse@
		} // forHouseType@
		return false
	}

	private fun checkForHiddenPair(): Boolean = checkForHiddenGroup(2)

	private fun checkForHiddenTriple(): Boolean = checkForHiddenGroup(3)

	private fun checkForHiddenQuad(): Boolean = checkForHiddenGroup(4)

	private fun checkForHiddenGroup(groupSize: Int): Boolean {

		/** Hidden pair / triple / quad
		 * If there are 2/3/4 cells in a house (in a row, column, or box) in which 2/3/4 candidates
		 * do not appear anywhere outside of those cells in the same house, those candidates
		 * must be inserted into those 2/3/4 cells. These cell should contain also other candidates.
		 * These other candidates can therefore be deleted from these two cells.
		 *
		 *  groupSize ... 2 = pair | 3 = triple | 4 = quad
		 */

		val strategyName =
			when(groupSize) {
				2 -> context.getString(R.string.hint_strategy_hidden_pair)
				3 -> context.getString(R.string.hint_strategy_hidden_triple)
				4 -> context.getString(R.string.hint_strategy_hidden_quad)
				else -> "Hidden Group with a size of $groupSize !"
			}

		// loop over all house types
		for (houseType in HouseTypes.entries) {

			// get all houses for the house types
			val houseCellsArray = when (houseType) {
				HouseTypes.ROW -> board.getHousesRows()
				HouseTypes.COL -> board.getHousesColumns()
				HouseTypes.BOX -> board.getHousesSectors()
			}

			// loop over all houses
			forHouse@ for (houseCells in houseCellsArray) {

				// create a list with needed solution values (= allowed candidates)
				var allowedCandidates = setOf(1, 2, 3, 4, 5, 6, 7, 8, 9)
				houseCells.cells
					.filter { it.value != 0 }
					.forEach { allowedCandidates = allowedCandidates.minus(it.value) }

				// enough candidates to have a hidden group ?
				if (allowedCandidates.size <= groupSize) continue@forHouse

				// create a list with all group combinations
				val groupCombinations = combinations(allowedCandidates.toList(), groupSize).toList()

				// loop over group combinations to find a hidden group
				forGroupCombination@ for (groupCombination in groupCombinations) {
					// loop over unsolved cells in a house
					// search for each number in the group the cells with such a candidate
					val numberCellsMap = mutableMapOf<Int, MutableList<Cell>>()
					for (cell in houseCells.cells) {
						if (cell.value != 0) continue // cell solved
						for (number in groupCombination) {
							if (cell.centralMarks.hasNumber(number)) {
								val numberCells = numberCellsMap.getOrDefault(number, mutableListOf())
								numberCells.add(cell)
								numberCellsMap[number] = numberCells
								// a number should not be in more cells than group size
								if (numberCells.size > groupSize) continue@forGroupCombination
							}
						}
					}

					// create a list of the cells found
					val cellsFound = numberCellsMap.values.flatten().toSet().toList()

					// the count of cells found must be equal to the group size
					if (cellsFound.size != groupSize) continue@forGroupCombination

					// get actions
					var removeCellsMap = mutableMapOf<Int, MutableList<Cell>>()
					for (cell in cellsFound) {
						val candidates = cell.centralMarks.marksValues.filter { it !in groupCombination }
						for (candidate in candidates) {
							val removeCells = removeCellsMap.getOrDefault(candidate, mutableListOf())
							removeCells.add(cell)
							removeCellsMap[candidate] = removeCells
						}
					}

					removeCellsMap = removeCellsMap.toSortedMap()

					if (removeCellsMap.isNotEmpty()) {
						// User can remove candidates
						val msgValues = "{${groupCombination.joinToString(",")}}"
						val msgCells = "(${houseType.houseAdr(houseCells.cells[0])}) / ${getCellAdrList(cellsFound)}"
						when (hintLevel) {
							HintLevels.LEVEL1 -> { hintMessage = strategyName }
							HintLevels.LEVEL2 -> { hintMessage = "$strategyName: $msgValues" }
							HintLevels.LEVEL3 -> {
								hintMessage =  "$strategyName: $msgValues \u27A0 $msgCells"
								cellsToHighlight[HintHighlight.REGION] = houseCells.cells.map { it.rowIndex to it.columnIndex }
								cellsToHighlight[HintHighlight.CAUSE] = cellsFound.map { it.rowIndex to it.columnIndex }
							}
							HintLevels.LEVEL4 -> {
								hintMessage = "$strategyName: $msgValues \u27A0 $msgCells\n"
								removeCellsMap.forEach { (number, cells) ->
									hintMessage += context.getString(R.string.hint_remove_from,"{$number}",getCellAdrList(cells))
									hintMessage += "\n"
								}
								cellsToHighlight[HintHighlight.REGION] = houseCells.cells.map { it.rowIndex to it.columnIndex }
								cellsToHighlight[HintHighlight.CAUSE] = cellsFound.map { it.rowIndex to it.columnIndex }
								cellsToHighlight[HintHighlight.TARGET] = removeCellsMap.values.flatten().map { it.rowIndex to it.columnIndex }
							}
						}
						return true
					}
				}
			}
		}
		return false
	}

	private fun checkForPointingPairsTriples(): Boolean {

		/** Intersection Removal - Pointing Pair/Triple (BOX->LINE Interaction)
		 *  Check if an candidate number exits in a box only in one row or column.
		 *  If this is the case, these means that this candidate number will
		 *  block the row or column outside of the box.
		 *  You can delete all candidate with this number from the cells of
		 *  the row or column outside of the box.
		 */

		var strategyName = "Pointing Pair/Triple"

		// get all houses from type BOX
		val houseType = HouseTypes.BOX
		val houseCellsArray = board.getHousesSectors()

		// loop over all houses in the house type
		forHouse@ for (houseCells in houseCellsArray) {
			val regionCells = arrayListOf<Cell>()
			regionCells.addAll(houseCells.cells)

			// loop over all cells in the house and create a number-cell-map
			var numberCellsMap = mutableMapOf<Int, MutableList<Cell>>()
			forCellInHouse@ for (cell in houseCells.cells) {
				if (cell.value > 0) continue // already solved
				val marksValues = cell.centralMarks.marksValues
				for (number in marksValues) {
					val numberCells =
						numberCellsMap.getOrDefault(number, mutableListOf())
					numberCells.add(cell)
					numberCellsMap[number] = numberCells
				}
			}
			if (numberCellsMap.isEmpty()) continue@forHouse // all cells are solved
			// filter list by count < 4 and sort to make it easier for the user ...
			numberCellsMap = numberCellsMap
				.filter { it.value.size in listOf(2, 3) } as MutableMap<Int, MutableList<Cell>>
			if (numberCellsMap.isEmpty()) continue@forHouse // no cells found
			numberCellsMap = numberCellsMap
				.toSortedMap()
				.toList()
				.sortedBy { (_, value) -> value.size }
				.toMap() as MutableMap<Int, MutableList<Cell>>

			// loop over number sorted by count (single,pair,triple)
			for ((number, cells) in numberCellsMap) {
				strategyName = when (cells.size) {
					2 -> context.getString(R.string.hint_strategy_pointing_pair)
					3 -> context.getString(R.string.hint_strategy_pointing_triple)
					else-> "Pointing Group with size ${cells.size}"
				}
				// all cells in the same row?
				if (cells.map(Cell::rowIndex).toSet().size == 1) {
					val cellsToWorkOn = cells[0].row!!.cells
						.filter { it !in cells }
						.filter { it.value == 0 }
						.filter { it.centralMarks.hasNumber(number) }
					if (cellsToWorkOn.isNotEmpty()) {cells.size
						regionCells.addAll(cells[0].row!!.cells)
						val msgValues = "{$number}"
						val msgCells = "(${houseType.houseAdr(cells[0])},${HouseTypes.ROW.houseAdr(cells[0])}) / ${getCellAdrList(cells)}"
						when (hintLevel) {
							HintLevels.LEVEL1 -> { hintMessage = strategyName }
							HintLevels.LEVEL2 -> { hintMessage = "$strategyName: $msgValues" }
							HintLevels.LEVEL3 -> {
								hintMessage = "$strategyName: $msgValues \u27A0 $msgCells"
								cellsToHighlight[HintHighlight.REGION] = regionCells.map { it.rowIndex to it.columnIndex }
								cellsToHighlight[HintHighlight.CAUSE] = cells.map { it.rowIndex to it.columnIndex }
							}
							HintLevels.LEVEL4 -> {
								hintMessage = "$strategyName: $msgValues \u27A0 $msgCells\n"
								hintMessage += context.getString(R.string.hint_remove_from,"{$number}",getCellAdrList(cellsToWorkOn))
								cellsToHighlight[HintHighlight.REGION] = regionCells.map { it.rowIndex to it.columnIndex }
								cellsToHighlight[HintHighlight.CAUSE] = cells.map { it.rowIndex to it.columnIndex }
								cellsToHighlight[HintHighlight.TARGET] = cellsToWorkOn.map { it.rowIndex to it.columnIndex }
							}
						}
						return true
					}
				}
				// all cells in the same column?
				if (cells.map(Cell::columnIndex).toSet().size == 1) {
					val cellsToWorkOn = cells[0].column!!.cells
						.filter { it !in cells }
						.filter { it.value == 0 }
						.filter { it.centralMarks.hasNumber(number) }
					if (cellsToWorkOn.isNotEmpty()) {
						regionCells.addAll(cells[0].column!!.cells)
						val msgValues = "{$number}"
						val msgCells = "(${houseType.houseAdr(cells[0])},${HouseTypes.COL.houseAdr(cells[0])}) / ${getCellAdrList(cells)}"
						when (hintLevel) {
							HintLevels.LEVEL1 -> { hintMessage = strategyName }
							HintLevels.LEVEL2 -> { hintMessage = "$strategyName: $msgValues" }
							HintLevels.LEVEL3 -> {
								hintMessage = "$strategyName: $msgValues \u27A0 $msgCells"
								cellsToHighlight[HintHighlight.REGION] = regionCells.map { it.rowIndex to it.columnIndex }
								cellsToHighlight[HintHighlight.CAUSE] = cells.map { it.rowIndex to it.columnIndex }
							}
							HintLevels.LEVEL4 -> {
								hintMessage = "$strategyName: $msgValues \u27A0 $msgCells\n"
								hintMessage += context.getString(R.string.hint_remove_from,"{$number}",getCellAdrList(cellsToWorkOn))
								cellsToHighlight[HintHighlight.REGION] = regionCells.map { it.rowIndex to it.columnIndex }
								cellsToHighlight[HintHighlight.CAUSE] = cells.map { it.rowIndex to it.columnIndex }
								cellsToHighlight[HintHighlight.TARGET] = cellsToWorkOn.map { it.rowIndex to it.columnIndex }
							}
						}
						return true
					}
				}
			}
		}
		return false
	}

	private fun checkForClaimingPairsTriples(): Boolean {

		/** Intersection Removal - Claiming Pair/Triple (LINE->BOX Interaction)
		 *
		 * Check if an candidate number exits in an row or column only in one box.
		 * If this is the case, these means that this candidate number will
		 * at the end in this box only in this row or column.
		 * You can delete all candidate with this number from the cells
		 * from all other rows or columns inside of the box.
		 *
		 */

		var strategyName = "Claiming Pair/Triple"

		// loop over all house types , not BOX
		forHouseType@ for (houseType in HouseTypes.entries) {

			// get all houses for the house types
			val houseCellsArray = when (houseType) {
				HouseTypes.ROW -> board.getHousesRows()
				HouseTypes.COL -> board.getHousesColumns()
				HouseTypes.BOX ->
					//mCells.getHousesSectors()
					continue@forHouseType
			}

			// loop over all houses in the house type
			forHouse@ for (houseCells in houseCellsArray) {
				val regionCells = arrayListOf<Cell>()
				regionCells.addAll(houseCells.cells)

				// loop over all cells in the house and create a number-cell-map
				var numberCellsMap = mutableMapOf<Int, MutableList<Cell>>()
				forCellInHouse@ for (cell in houseCells.cells) {
					if (cell.value > 0) continue // already solved
					val marksValues = cell.centralMarks.marksValues
					for (number in marksValues) {
						val numberCells =
							numberCellsMap.getOrDefault(number, mutableListOf())
						numberCells.add(cell)
						numberCellsMap[number] = numberCells
					}
				}
				if (numberCellsMap.isEmpty()) continue@forHouse // all cells are solved

				// filter list by count < 4 and sort to make it easier for the user ...
				numberCellsMap = numberCellsMap
					.filter { it.value.size in listOf(2, 3) } as MutableMap<Int, MutableList<Cell>>
				if (numberCellsMap.isEmpty()) continue@forHouse // no cells found
				numberCellsMap = numberCellsMap
					.toSortedMap()
					.toList()
					.sortedBy { (_, value) -> value.size }
					.toMap() as MutableMap<Int, MutableList<Cell>>

				// loop over number sorted by count (single,pair,triple)
				forCount@ for ((number, cells) in numberCellsMap) {

					// all cells in the same box?
					val cellBoxes = cells.map { it.sectorIndex }.toSet()
					if (cellBoxes.size == 1) {
						val boxCells = cells[0].sector!!.cells.toList()
						val cellsToWorkOn = boxCells
							.filter { it !in cells }
							.filter { it.value == 0 }
							.filter { it.centralMarks.hasNumber(number) }
						strategyName = when (cells.size) {
							2 -> context.getString(R.string.hint_strategy_claiming_pair)
							3 -> context.getString(R.string.hint_strategy_claiming_triple)
							else-> "Claiming Group with size ${cells.size}"
						}
						if (cellsToWorkOn.isNotEmpty()) {
							regionCells.addAll(cells[0].sector!!.cells)
							val msgValues = "{$number}"
							val msgCells = "(${HouseTypes.BOX.houseAdr(cells[0])},${houseType.houseAdr(cells[0])}) / ${getCellAdrList(cells)}"
							when (hintLevel) {
								HintLevels.LEVEL1 -> { hintMessage = strategyName }
								HintLevels.LEVEL2 -> { hintMessage = "$strategyName: $msgValues" }
								HintLevels.LEVEL3 -> {
									hintMessage = "$strategyName: $msgValues \u27A0 $msgCells"
									cellsToHighlight[HintHighlight.REGION] = regionCells.map { it.rowIndex to it.columnIndex }
									cellsToHighlight[HintHighlight.CAUSE] = cells.map { it.rowIndex to it.columnIndex }
								}
								HintLevels.LEVEL4 -> {
									hintMessage = "$strategyName: $msgValues \u27A0 $msgCells\n"
									hintMessage += context.getString(R.string.hint_remove_from,"{$number}",getCellAdrList(cellsToWorkOn))
									cellsToHighlight[HintHighlight.REGION] = regionCells.map { it.rowIndex to it.columnIndex }
									cellsToHighlight[HintHighlight.CAUSE] = cells.map { it.rowIndex to it.columnIndex }
									cellsToHighlight[HintHighlight.TARGET] = cellsToWorkOn.map { it.rowIndex to it.columnIndex }
								}
							}
							return true
						}
					}
				}
			}
		}
		return false
	}

	private fun checkForXWing(): Boolean {

		/** X-Wing
		 *
		 * We have an X-Wing:
		 *   - one candidate
		 *     - are on two rows (columns)
		 *       - in two cells
		 *         - and the cells are on the same columns (rows) in both rows (columns)
		 * In this case all the candidate can be removed from the other cells in both columns (rows).
		 *
		 * For the implementation I use baseSet for the lines with the two cells and
		 * coverSet for the lines were extra value can be removed. A switch will control if we
		 * are working on a row_x-wing or column_x-wing. So we need only one set of code for both
		 * x-wing orientations.
		 */

		var strategyName = "X-Wing (R/C)"
		val cells = board.cells
		var rowWing = true // rowWing vs. colWing

		fun getCell(baseSetLine: Int, coverSetLine: Int): Cell {
			return if (rowWing)
				cells[baseSetLine][coverSetLine]
			else
				cells[coverSetLine][baseSetLine]
		}

		forLineWing@ for (lineWing in listOf("ROW", "COL")) {
			strategyName = context.getString(R.string.hint_strategy_x_wing)
			if (lineWing == "ROW") {
				rowWing = true
				strategyName += " (R)"
			} else {
				rowWing = false
				strategyName += " (C)"
			}

			forCandidate@ for (candidate in 1..9) {

				forBaseSetLineOne@ for (baseSetLineOne in 0..<boardSize) {
					// search in baseSetLineOne for cells with the candidate
					val coverSetLineList = mutableListOf<Int>()
					for (coverSetLine in 0..<boardSize) {
						val cell = getCell(baseSetLineOne, coverSetLine)
						if (cell.value > 0) continue // cell has already a value -> next coverSetLine
						if (cell.centralMarks.hasNumber(candidate)) coverSetLineList.add(coverSetLine)
					}
					if (coverSetLineList.size != 2) continue@forBaseSetLineOne
					// baseSetLineOne has only two cells with this candidate
					forBaseSetLineTwo@ for (baseSetLineTwo in (baseSetLineOne + 1)..<boardSize) {
						// check if the candidate is present in the right coverSetLine position
						for (coverSetLine in coverSetLineList) {
							val cell = getCell(baseSetLineTwo, coverSetLine)
							if (cell.value > 0) continue@forBaseSetLineTwo // cell has already a value -> next baseSetLineTwo
							if (!cell.centralMarks.hasNumber(candidate)) continue@forBaseSetLineTwo
						}
						// check if there a additional candidates in the baseSetLineTwo
						for (coverSetLine in 0..<boardSize) {
							if (coverSetLine in coverSetLineList) continue
							val cell = getCell(baseSetLineTwo, coverSetLine)
							if (cell.value > 0) continue // cell has already a value -> next coverSetLine
							if (cell.centralMarks.hasNumber(candidate)) continue@forBaseSetLineTwo
						}
						// baseSetLineTwo found
						val wingCells = mutableListOf<Cell>()
						wingCells.add(getCell(baseSetLineOne, coverSetLineList[0]))
						wingCells.add(getCell(baseSetLineOne, coverSetLineList[1]))
						wingCells.add(getCell(baseSetLineTwo, coverSetLineList[0]))
						wingCells.add(getCell(baseSetLineTwo, coverSetLineList[1]))
						// baseSetLineOne and baseSetLineTwo = x-wing found -> check if action is needed
						val cellsToWorkOn = mutableMapOf<Int, MutableList<Cell>>()
						for (coverSetLine in coverSetLineList) {
							for (baseSetLine in 0..<boardSize) {
								if (baseSetLine == baseSetLineOne) continue
								if (baseSetLine == baseSetLineTwo) continue
								val cell = getCell(baseSetLine, coverSetLine)
								if (cell.value > 0) continue
								if (!cell.centralMarks.hasNumber(candidate)) continue

								val coverSetLineCells = cellsToWorkOn.getOrDefault(coverSetLine, mutableListOf())
								coverSetLineCells.add(cell)
								cellsToWorkOn[coverSetLine] = coverSetLineCells
							}
						}
						if (cellsToWorkOn.isEmpty()) continue@forBaseSetLineTwo
						val baseCells = hashSetOf<Cell>()
						wingCells.forEach {
							baseCells.addAll(it.row?.cells.orEmpty())
							baseCells.addAll(it.column?.cells.orEmpty())
						}
						val msgValues = "{$candidate}"
						val msgCells = getCellAdrList(wingCells)
						when (hintLevel) {
							HintLevels.LEVEL1 -> { hintMessage = strategyName }
							HintLevels.LEVEL2 -> { hintMessage = "$strategyName: $msgValues" }
							HintLevels.LEVEL3 -> {
								hintMessage = "$strategyName: $msgValues \u27A0 $msgCells"
								cellsToHighlight[HintHighlight.REGION] = baseCells.map { it.rowIndex to it.columnIndex }
								cellsToHighlight[HintHighlight.CAUSE] = wingCells.map { it.rowIndex to it.columnIndex }
							}
							HintLevels.LEVEL4 -> {
								hintMessage = "$strategyName: $msgValues \u27A0 $msgCells\n"
								cellsToWorkOn.forEach { entry ->
									hintMessage += context.getString(R.string.hint_remove_from,"{$candidate}",getCellAdrList(entry.value))
									hintMessage += "\n"
								}
								cellsToHighlight[HintHighlight.REGION] = baseCells.map { it.rowIndex to it.columnIndex }
								cellsToHighlight[HintHighlight.CAUSE] = wingCells.map { it.rowIndex to it.columnIndex }
								cellsToHighlight[HintHighlight.TARGET] = cellsToWorkOn.values.flatten().map { it.rowIndex to it.columnIndex }
							}
						}
						hintMessage += "\nPlease send us this puzzle to optimize the strategy X-WING!"
						return true
					}
				}
			}
		}
		return false
	}

	private fun checkForXYWing(): Boolean {

		/** XY-Wing
		 *
		 * the central cell is named 'pivot' or 'hinge'
		 * thw wing cells are named 'pincer' or 'wing'
		 *
		 * all cell must have two candidate
		 *
		 * the pivot cell contains the candidates X and Y
		 *
		 * the wing cells contains the candidates
		 * 		- wingA: X and Z
		 * 		- wingB: Y and Z
		 *
		 * Steps:
		 * 	- create a list with all cells with two candidates
		 * 	- loop over the list for the pivot cell
		 * 	- search in the list the wing cell A with candidate X
		 * 	- get candidate Z from wing cell A
		 * 	- search in the list the wing cell B with candidate Y and Z
		 * 	- create a list with cells which are seen by wing cell A and B
		 * 	- filter the list, not pivot, not wings, must contain candidate `false`
		 * 	- if list is not empty then we have found an y-wing with work to do
		 *
		 */

		val strategyName = context.getString(R.string.hint_strategy_xy_wing)
		val cells = board.cells

		// create a list with all cells with two candidates
		val cellsWithTwoCandidates = mutableListOf<Cell>()
		cells.forEach { row ->
			row.forEach { cell ->
				if (cell.value == 0 && cell.centralMarks.marksValues.size == 2) {
					cellsWithTwoCandidates.add(cell)
				}
			}
		}

		// if more then 2 cell found start with search for an y-wing
		var candidateX: Int
		var candidateY: Int
		var candidateZ: Int
		if (cellsWithTwoCandidates.size > 2) {
			for (pivotCell in cellsWithTwoCandidates) {
				candidateX = pivotCell.centralMarks.marksValues[0]
				candidateY = pivotCell.centralMarks.marksValues[1]
				// search for first pincer cell with A
				forWingCellX@ for (wingCellX in cellsWithTwoCandidates) {
					if (wingCellX == pivotCell) continue@forWingCellX
					if (!(wingCellX.centralMarks.hasNumber(candidateX))) continue@forWingCellX
					if (wingCellX.centralMarks.hasNumber(candidateY)) continue@forWingCellX
					// check if wing X is visible for pivot
					if (!((pivotCell.rowIndex == wingCellX.rowIndex) ||
							(pivotCell.columnIndex == wingCellX.columnIndex) ||
							(pivotCell.sectorIndex == wingCellX.sectorIndex))
					) continue@forWingCellX
					candidateZ = (wingCellX.centralMarks.marksValues.filter { it != candidateX })[0]
					// search for the second wing cell with X and Z
					forWingCellY@ for (wingCellY in cellsWithTwoCandidates) {
						if (wingCellY == pivotCell) continue@forWingCellY
						if (wingCellY == wingCellX) continue@forWingCellY
						if (!(wingCellY.centralMarks.hasNumber(candidateY))) continue@forWingCellY
						if (!(wingCellY.centralMarks.hasNumber(candidateZ))) continue@forWingCellY
						// check if wing Y is visible for pivot
						if (!((pivotCell.rowIndex == wingCellY.rowIndex) ||
								(pivotCell.columnIndex == wingCellY.columnIndex) ||
								(pivotCell.sectorIndex == wingCellY.sectorIndex))
						) continue@forWingCellX
						// Y-Wing found
						// search for cells to work on for Z witch can be removed
						var visibleCells = mutableListOf<Cell>()
						var visibleCellsWingX = mutableListOf<Cell>()
						visibleCellsWingX.addAll(wingCellX.row!!.cells.toList())
						visibleCellsWingX.addAll(wingCellX.column!!.cells.toList())
						visibleCellsWingX.addAll(wingCellX.sector!!.cells.toList())
						visibleCells.addAll(visibleCellsWingX)
						visibleCellsWingX = visibleCellsWingX
							.filterNot { it in listOf(wingCellX, wingCellY) }
							.filter { it.value < 1 }
							.filter { it.centralMarks.hasNumber(candidateZ) }
							.toSet()
							.toMutableList()
						var visibleCellsWingY = mutableListOf<Cell>()
						visibleCellsWingY.addAll(wingCellY.row!!.cells.toList())
						visibleCellsWingY.addAll(wingCellY.column!!.cells.toList())
						visibleCellsWingY.addAll(wingCellY.sector!!.cells.toList())
						visibleCells = visibleCells.intersect(visibleCellsWingY).toMutableList()
						visibleCellsWingY = visibleCellsWingY
							.filterNot { it in listOf(wingCellX, wingCellY) }
							.filter { it.value < 1 }
							.filter { it.centralMarks.hasNumber(candidateZ) }
							.toSet()
							.toMutableList()
						// create one list from visibleCellsWingX and visibleCellsWingY
						val cellsToWorkOn = visibleCellsWingX.intersect(visibleCellsWingY).toList()
						if (cellsToWorkOn.isEmpty()) continue@forWingCellY
						// we have found an y-wing with work to do
						val candidatesPivot = "{$candidateX,$candidateY}"
						val candidatesWingX = "{$candidateX,$candidateZ}"
						val candidatesWingY = "{$candidateY,$candidateZ}"
						when (hintLevel) {
							HintLevels.LEVEL1 -> { hintMessage = strategyName }
							HintLevels.LEVEL2 -> { hintMessage = "$strategyName: $candidatesPivot ➠ ($candidatesWingX,$candidatesWingY)" }
							HintLevels.LEVEL3 -> {
								hintMessage = "$strategyName:\n" +
									"  XY = $candidatesPivot ➠ [${getCellAdr(pivotCell)}]\n" +
									"  XZ = $candidatesWingX ➠ [${getCellAdr(wingCellX)}]\n" +
									"  YZ = $candidatesWingY ➠ [${getCellAdr(wingCellY)}]\n"
								cellsToHighlight[HintHighlight.REGION] = visibleCells.map { it.rowIndex to it.columnIndex }
								cellsToHighlight[HintHighlight.CAUSE] = listOf(wingCellY, wingCellX, pivotCell).map { it.rowIndex to it.columnIndex }
							}
							HintLevels.LEVEL4 -> {
								hintMessage = "$strategyName:\n" +
									"  XY = $candidatesPivot ➠ [${getCellAdr(pivotCell)}]\n" +
									"  XZ = $candidatesWingX ➠ [${getCellAdr(wingCellX)}]\n" +
									"  YZ = $candidatesWingY ➠ [${getCellAdr(wingCellY)}]\n" +
									context.getString(R.string.hint_remove_from,"{$candidateZ}",getCellAdrList(cellsToWorkOn))
								cellsToHighlight[HintHighlight.REGION] = visibleCells.map { it.rowIndex to it.columnIndex }
								cellsToHighlight[HintHighlight.CAUSE] = listOf(wingCellY, wingCellX, pivotCell).map { it.rowIndex to it.columnIndex }
								cellsToHighlight[HintHighlight.TARGET] = cellsToWorkOn.map { it.rowIndex to it.columnIndex }
							}
						}
						return true
					}
				}
			}
		}
		return false
	}


	private fun checkForXYZWing(): Boolean {

		/** XYZ-Wing
		 *
		 * the central cell is named 'pivot' or 'hinge'
		 * the wing cells are named 'pincer' or 'wing'
		 *
		 * the pivot cell contains the candidates X,Y and Z
		 *
		 * the wing cells contains the candidates
		 * 		- wingX: X and Z
		 * 		- wingY: Y and Z
		 *
		 * the pivot cell must see wingX and wingY cells
		 *
		 * there is no need for the wingX cell to see the wingY cell and vice versa
		 *
		 * the candidate Z can be removed from all cells seen by the pivot, wingX and wingY cell.
		 * except the pivot, wingX and wingY cell
		 *
		 * optimization:
		 *
		 * If both cells, wingX and wingY, are outside the box of the pivot cell there is
		 * no common visible cell from which a candidate Z could be removed
		 *
		 * One wing cell must be in the box of the pivot cell and
		 * the other wing cell is on the row or column of the pivot cell
		 *
		 */

		val strategyName = context.getString(R.string.hint_strategy_xyz_wing)
		val cells = board.cells

		// loop over all cells with three candidates
		cells.forEach { row ->
			row.forEach forCells@{ boardCell ->
				if (boardCell.value > 0) return@forCells // cell has already a value
				if (boardCell.centralMarks.marksValues.size != 3) return@forCells // not 3 candidates
				// cell with 3 candidates found
				val pivotCell = boardCell
				// search in the box of the pivot cell for possible wing cells
				val wingXCells = mutableListOf<Cell>()
				forCellInPivotBox@ for (boxCell in pivotCell.sector!!.cells) {
					if (boxCell.value > 0)
						continue@forCellInPivotBox // cell has already a value
					if (boxCell.centralMarks.marksValues.size != 2)
						continue@forCellInPivotBox // not 2 candidates
					if (! (pivotCell.centralMarks.marksValues.containsAll(boxCell.centralMarks.marksValues)))
						continue@forCellInPivotBox // both marks of cell not in pivotCell
					wingXCells.add(boxCell)
				}
				if (wingXCells.isEmpty())
					return@forCells // no possible wingX cell found

				// search in the row and column of the pivot cell for possible wing cells
				val wingYCells = mutableListOf<Cell>()
				forCellInPivotRow@ for (rowCell in pivotCell.row!!.cells) {
					if (rowCell.value > 0)
						continue@forCellInPivotRow // cell has already a value
					if (pivotCell.sectorIndex == rowCell.sectorIndex)
						continue@forCellInPivotRow // cell in pivot box
					if (rowCell.centralMarks.marksValues.size != 2)
						continue@forCellInPivotRow // not 2 candidates
					if (! (pivotCell.centralMarks.marksValues.containsAll(rowCell.centralMarks.marksValues)))
						continue@forCellInPivotRow // both marks of cell not in pivotCell
					wingYCells.add(rowCell)
				}
				forCellInPivotCol@ for (colCell in pivotCell.column!!.cells) {
					if (colCell.value > 0)
						continue@forCellInPivotCol // cell has already a value
					if (pivotCell.sectorIndex == colCell.sectorIndex)
						continue@forCellInPivotCol // cell in pivot box
					if (colCell.centralMarks.marksValues.size != 2)
						continue@forCellInPivotCol // not 2 candidates
					if (! (pivotCell.centralMarks.marksValues.containsAll(colCell.centralMarks.marksValues)))
						continue@forCellInPivotCol // both marks of cell not in pivotCell
					wingYCells.add(colCell)
				}
				if (wingYCells.isEmpty())
					return@forCells // no possible wingY cell found

				// loop over wingXCells
				forWingXCell@ for (wingXCell in wingXCells) {
					// compute Y candidate
					val candidateY = pivotCell.centralMarks.marksValues
						.toSet().subtract(wingXCell.centralMarks.marksValues.toSet()).first()
					// loop over possible Z candidates
					forCandidateZ@ for (candidateZ in wingXCell.centralMarks.marksValues) {
						val candidatesYZ = setOf(candidateY, candidateZ)
						forWingYCell@ for (wingYCell in wingYCells) {
							if (wingYCell.centralMarks.marksValues.toSet() != candidatesYZ) continue@forWingYCell
							// check for actions
							var visibleCellsPivot = mutableListOf<Cell>()
							visibleCellsPivot.addAll(pivotCell.row!!.cells.toList())
							visibleCellsPivot.addAll(pivotCell.column!!.cells.toList())
							visibleCellsPivot.addAll(pivotCell.sector!!.cells.toList())
							var visibleCellsWingX = mutableListOf<Cell>()
							visibleCellsWingX.addAll(wingXCell.row!!.cells.toList())
							visibleCellsWingX.addAll(wingXCell.column!!.cells.toList())
							visibleCellsWingX.addAll(wingXCell.sector!!.cells.toList())
							var visibleCellsWingY = mutableListOf<Cell>()
							visibleCellsWingY.addAll(wingYCell.row!!.cells.toList())
							visibleCellsWingY.addAll(wingYCell.column!!.cells.toList())
							visibleCellsWingY.addAll(wingYCell.sector!!.cells.toList())
							val visibleCells = visibleCellsPivot
								.intersect(visibleCellsWingX)
								.intersect(visibleCellsWingY)
								.toSet().toList()
							val cellsToWorkOn = visibleCellsPivot
								.intersect(visibleCellsWingX)
								.intersect(visibleCellsWingY)
								.filterNot { it in listOf(pivotCell, wingXCell, wingYCell) }
								.filter { it.value < 1 }
								.filter { it.centralMarks.hasNumber(candidateZ) }
								.toSet().toList()
							if (cellsToWorkOn.isEmpty()) continue@forWingYCell
							// found cells where Z can be removed
							val candidateX = pivotCell.centralMarks.marksValues
								.toSet().subtract(wingYCell.centralMarks.marksValues.toSet()).first()
							val candidatesPivot = "{$candidateX,$candidateY,$candidateZ}"
							val candidatesWingX = "{$candidateX,$candidateZ}"
							val candidatesWingY = "{$candidateY,$candidateZ}"
							when (hintLevel) {
								HintLevels.LEVEL1 -> { hintMessage = strategyName }
								HintLevels.LEVEL2 -> { hintMessage = "$strategyName: $candidatesPivot ➠ ($candidatesWingX,$candidatesWingY)" }
								HintLevels.LEVEL3 -> {
									hintMessage = "$strategyName:\n" +
										"  XYZ = $candidatesPivot ➠ [${getCellAdr(pivotCell)}]\n" +
										"  XZ = $candidatesWingX ➠ [${getCellAdr(wingXCell)}]\n" +
										"  YZ = $candidatesWingY ➠ [${getCellAdr(wingYCell)}]\n"
									cellsToHighlight[HintHighlight.REGION] = visibleCells.map { it.rowIndex to it.columnIndex }
									cellsToHighlight[HintHighlight.CAUSE] = listOf(wingXCell, wingYCell, pivotCell).map { it.rowIndex to it.columnIndex }
								}
								HintLevels.LEVEL4 -> {
									hintMessage = "$strategyName:\n" +
										"  XYZ = $candidatesPivot ➠ [${getCellAdr(pivotCell)}]\n" +
										"  XZ = $candidatesWingX ➠ [${getCellAdr(wingXCell)}]\n" +
										"  YZ = $candidatesWingY ➠ [${getCellAdr(wingYCell)}]\n" +
										context.getString(R.string.hint_remove_from,"{$candidateZ}",getCellAdrList(cellsToWorkOn))
									cellsToHighlight[HintHighlight.REGION] = visibleCells.map { it.rowIndex to it.columnIndex }
									cellsToHighlight[HintHighlight.CAUSE] = listOf(wingXCell, wingYCell, pivotCell).map { it.rowIndex to it.columnIndex }
									cellsToHighlight[HintHighlight.TARGET] = cellsToWorkOn.map { it.rowIndex to it.columnIndex }
								}
							}
							return true
						}
					}
				}
			}
		}
		return false
	}


	private fun checkForWXYZWing(): Boolean {

		/** WXYZ-Wing (basic, not extended)
	 	 *
	     *  - The WXYZ-Wing is an extension of the XYZ-Wing, using one cell and candidate more.
		 *  - The WXYZ-Wing consists of a group of 4 cells.
		 *
		 *  - The one central cell is named 'pivot' or 'hinge'.
		 *  - The three wing cells are named 'pincer' or 'wing'.
		 *
		 *  - The 4 cells are located in an region consisting of box and row or box and column.
		 *      - The pivot cell is in an box
		 *      - The wing cells are in the same box and
		 *         - in the row with the pivot cell
		 *         OR
		 *         - in the column with the pivot cell
		 *         - WZ is always in the box
		 *  - The pivot cell must have 4 candidates and the wing cells must have 2 candidates each.
		 *  - Each cell must share 1 candidate (Z) with the other cells.
		 *  - In total there are only 4 candidates (WXYZ) in the 4 cells.
		 *
		 *  - Are the 4 cells only in the box, we have a Naked Quad!
		 *    So, only max 3 cells in the box.
		 *
		 *  - The pivot cell must see all wing cells.
		 * 	- There is no need for the wing cells to see each other wing cell.
		 *
		 *  - In all cells seen by the 4 cells the one shared candidate (Z) can be removed.
		 *  - The candidate Z can be removed from all cells seen by the pivot and wing cells,
		 * 	  except the pivot and wing cell.
		 *
		 *  - The pivot cell contains the candidates W,X,Y and Z.
		 * 	- The wing cells contains the candidates
		 * 		- wingW: W and Z
		 * 		- wingX: X and Z
		 * 		- wingY: Y and Z
		 *
		 */

		val strategyName = context.getString(R.string.hint_strategy_wxyz_wing)
		val cells = board.cells

		val pivotCells = mutableListOf<Cell>()
		cells.forEach { row ->
			row.forEach forCells@{ cell ->
				if (cell.value > 0) return@forCells // cell has already a value
				if (cell.centralMarks.marksValues.size != 4) return@forCells // not 4 candidates
				pivotCells.add(cell)
			}
		}

		// loop over all possible pivot cells
		forPivotCells@ for (pivotCell in pivotCells) {

			// search in the box of the pivot cell for possible wing cells
			val wingCellsBox = mutableListOf<Cell>()
			forCellInPivotBox@ for (wingCell in pivotCell.sector!!.cells) {
				if (wingCell.value > 0)
					continue@forCellInPivotBox // cell has already a value
				if (wingCell.centralMarks.marksValues.size != 2)
					continue@forCellInPivotBox // not 2 candidates
				if (! (pivotCell.centralMarks.marksValues.containsAll(wingCell.centralMarks.marksValues)))
					continue@forCellInPivotBox // both marks of cell not in pivotCell
				wingCellsBox.add(wingCell)
			}
			if (wingCellsBox.isEmpty() or (wingCellsBox.size > 3))
				continue@forPivotCells // no possible wing cell or to much cells found

			// search in the row of the pivot cell for possible wing cells
			val wingCellsRow = mutableListOf<Cell>()
			forCellInPivotRow@ for (rowCell in pivotCell.row!!.cells) {
				if (rowCell.value > 0)
					continue@forCellInPivotRow // cell has already a value
				if (pivotCell.sectorIndex == rowCell.sectorIndex)
					continue@forCellInPivotRow // cell in pivot box
				if (rowCell.centralMarks.marksValues.size != 2)
					continue@forCellInPivotRow // not 2 candidates
				if (!(pivotCell.centralMarks.marksValues.containsAll(rowCell.centralMarks.marksValues)))
					continue@forCellInPivotRow // both marks of cell not in pivotCell
				wingCellsRow.add(rowCell)
			}

			// search in the column of the pivot cell for possible wing cells
			val wingCellsCol = mutableListOf<Cell>()
			forCellInPivotCol@ for (colCell in pivotCell.column!!.cells) {
				if (colCell.value > 0)
					continue@forCellInPivotCol // cell has already a value
				if (pivotCell.sectorIndex == colCell.sectorIndex)
					continue@forCellInPivotCol // cell in pivot box
				if (colCell.centralMarks.marksValues.size != 2)
					continue@forCellInPivotCol // not 2 candidates
				if (!(pivotCell.centralMarks.marksValues.containsAll(colCell.centralMarks.marksValues)))
					continue@forCellInPivotCol // both marks of cell not in pivotCell
				wingCellsCol.add(colCell)
			}

			// loop over possible wing cell W, should be in the pivot box
			forWingCellW@ for (wingCellW in wingCellsBox) {
				forCandidateZ@ for (candidateZ in wingCellW.centralMarks.marksValues) {
					// wingCellW
					// candidateZ
					val candidateW = wingCellW.centralMarks.marksValues
						.filter{ it != candidateZ }.first()

					// cellList for wingX, could be in the box or row/column
					val wingCellsRowBoxX = (wingCellsRow + wingCellsBox)
						.toSet().toList()
						.filter { it != pivotCell}
						.filter { it != wingCellW}
						.filter { candidateZ in it.centralMarks.marksValues}
						.filterNot { candidateW in it.centralMarks.marksValues}
					val wingCellsColBoxX = (wingCellsCol + wingCellsBox)
						.toSet().toList()
						.filter { it != pivotCell}
						.filter { it != wingCellW}
						.filter { candidateZ in it.centralMarks.marksValues}
						.filterNot { candidateW in it.centralMarks.marksValues}
					val wingCellsMapX =
						mapOf<HouseTypes, List<Cell>>(
							HouseTypes.ROW to wingCellsRowBoxX,
							HouseTypes.COL to wingCellsColBoxX
						)

					forListInWingCellsLists@ for (entry in wingCellsMapX.iterator()) {
						val wingCellsHouseType = entry.key
						var wingCellsX = entry.value
						if (wingCellsX.isEmpty())
							continue@forListInWingCellsLists
						if (wingCellsX.size < 2)
							continue@forListInWingCellsLists // we need cells for X and Y

						// loop over cells for Wing X
						forWingCellX@ for (wingCellX in wingCellsX) {
							// wingCellW, candidateZ, candidateW, wingCellX
							val candidateX = wingCellX.centralMarks.marksValues
								.filter{ it != candidateZ }.first()

							val wingCellsY = wingCellsX
								.filter { it != wingCellX}
								.filterNot { candidateX in it.centralMarks.marksValues}
							if (wingCellsY.isEmpty())
								continue@forWingCellX // we need a for cell Y

							// loop over cells for Wing Y
							forWingCellY@ for (wingCellY in wingCellsY) {
								// wingCellW, candidateZ, candidateW, wingCellX, candidateX, wingCellY
								val candidateY = wingCellY.centralMarks.marksValues
									.filter{ it != candidateZ }.first()

								// pivot and wings W,X,Y found with common Z
								val groupCells = listOf(pivotCell, wingCellW, wingCellX, wingCellY)

								// check for cells where Z can be removed
								val cellsToWorkOn = getCellsSeenByCells(groupCells)
									.filterNot { it in groupCells }
									.filter { it.value < 1 }
									.filter { it.centralMarks.hasNumber(candidateZ) }
									.toSet().toList()
								if (cellsToWorkOn.isEmpty()) continue@forWingCellY

								// found cells where Z can be removed

								//var regionCells = listOf<Cell>()
								var regionCells = if (wingCellsHouseType  == HouseTypes.ROW) {
									(pivotCell.sector!!.cells + pivotCell.row!!.cells).toSet()
										.toList()
								} else {
									(pivotCell.sector!!.cells + pivotCell.column!!.cells).toSet()
										.toList()
								}

								// Cells with there candidates in 'right' order
								var candidatesPivot = getCellMarks(listOf(candidateW,candidateX,candidateY,candidateZ))
								var candidatesWingW = getCellMarks(listOf(candidateW,candidateZ))
								var candidatesWingX = getCellMarks(listOf(candidateX,candidateZ))
								var candidatesWingY = getCellMarks(listOf(candidateY,candidateZ))

								when (hintLevel) {
									HintLevels.LEVEL1 -> {
										hintMessage = strategyName
									}

									HintLevels.LEVEL2 -> {
										hintMessage =
											"$strategyName: $candidatesPivot ➠ ($candidatesWingW,$candidatesWingX,$candidatesWingY)"
									}

									HintLevels.LEVEL3 -> {
										hintMessage = "$strategyName:\n" +
											"  WXYZ = $candidatesPivot ➠ [${getCellAdr(pivotCell)}]\n" +
											"  WZ = $candidatesWingW ➠ [${getCellAdr(wingCellW)}]\n" +
											"  XZ = $candidatesWingX ➠ [${getCellAdr(wingCellX)}]\n" +
											"  YZ = $candidatesWingY ➠ [${getCellAdr(wingCellY)}]\n"
										cellsToHighlight[HintHighlight.REGION] =
											regionCells.map { it.rowIndex to it.columnIndex }
										cellsToHighlight[HintHighlight.CAUSE] =
											groupCells.map { it.rowIndex to it.columnIndex }
									}

									HintLevels.LEVEL4 -> {
										hintMessage = "$strategyName:\n" +
											"  WXYZ = $candidatesPivot ➠ [${getCellAdr(pivotCell)}]\n" +
											"  WZ = $candidatesWingW ➠ [${getCellAdr(wingCellW)}]\n" +
											"  XZ = $candidatesWingX ➠ [${getCellAdr(wingCellX)}]\n" +
											"  YZ = $candidatesWingY ➠ [${getCellAdr(wingCellY)}]\n" +
											context.getString(
												R.string.hint_remove_from,
												"{$candidateZ}",
												getCellAdrList(cellsToWorkOn)
											)
										cellsToHighlight[HintHighlight.REGION] =
											regionCells.map { it.rowIndex to it.columnIndex }
										cellsToHighlight[HintHighlight.CAUSE] =
											groupCells.map { it.rowIndex to it.columnIndex }
										cellsToHighlight[HintHighlight.TARGET] =
											cellsToWorkOn.map { it.rowIndex to it.columnIndex }
									}
								}
								return true
							} // forWingCellY@
						} // forWingCellX@
					} // forListInWingCellsLists@
				} // forCandidateZ@
			} // forWingCellW@
		} // forPivotCells@
		return false
	}

	// fish basic

	private fun checkForFishBasic2nXwing(): Boolean = checkForFishBasic(2)
	private fun checkForFishBasic3nSwordfish(): Boolean = checkForFishBasic(3)
	private fun checkForFishBasic4nJellyfish(): Boolean = checkForFishBasic(4)
	private fun checkForFishBasic5nStarfish(): Boolean = checkForFishBasic(5)
	private fun checkForFishBasic6nWhale(): Boolean = checkForFishBasic(6)
	private fun checkForFishBasic7nLeviathan(): Boolean = checkForFishBasic(7)

	private fun checkForFishBasic(fishSize: Int): Boolean {

		/** fish basic - size 1 to 7
		 *
		 *  1n ... cyclone fish => use hidden single / naked single
		 *  2n ... x-wing
		 *  3n ... swordfish
		 *  4n ... jellyfish
		 *  5n ... squirmbag or starfish
		 *  6n ... whale
		 *  7n ... leviathan
		 *
		 *  ! The fish size 1 is not part of this strategy. it is already implemented
		 *  ! as Hidden Single and Naked Single.
		 *
		 * - the focus in this strategy is to work with one digit (candidate) X
		 *   	- X is a valid digit for a cell
		 * - the strategy in two orientations:
		 * 		- vertical
		 * 		- horizontal
		 * - basis is a grid of rows and columns ,
		 *   with nodes as cells with the candidate X with the dimension N
		 * - orientation: horizontal
		 * 		- the base set contains N rows
		 * 		- the cover set contains N columns
		 * 		- each row in the base set should contain:
		 * 			- in minimum 2 cells with the candidate X
		 * 			- in maximum N cells with the candidate X
		 * 		- based on the rows in the base set you will get columns for the cover set
		 * 		- the cover set should contain exactly N columns
		 * 		- each column in the cover set contains:
		 * 			- cells as part of the grid (intersection with the rows)
		 * 				- in minimum 2 cells with the candidate X
		 * 				- in maximum N cells with the candidate X
		 * 			- cells not part of the grid:
		 * 				- in minimum one cells with the candidate X,
		 * 			      which can be removed as part of the strategy
		 * TODO: check if the minimum of 2 is correct for all fish sizes!
		 * - orientation: vertical
		 * 	... change rows with columns and columns with rows
		 * 	... same rules
		 *
		 */

		if (fishSize !in listOf(2,3,4,5,6,7)) { return false } // allowed sizes

		val baseStrategyName =
			when(fishSize) {
				2 -> context.getString(R.string.hint_strategy_fish_basic_2n)
				3 -> context.getString(R.string.hint_strategy_fish_basic_3n)
				4 -> context.getString(R.string.hint_strategy_fish_basic_4n)
				5 -> context.getString(R.string.hint_strategy_fish_basic_5n)
				6 -> context.getString(R.string.hint_strategy_fish_basic_6n)
				7 -> context.getString(R.string.hint_strategy_fish_basic_7n)
				else -> "Fish (basic) with a size of $fishSize !"
			}
		var strategyName = baseStrategyName

		var orientationRow = false

		fun getHousesForBaseSet(): Array<CellGroup> {
			return if (orientationRow)
				board.getHousesRows()
			else
				board.getHousesColumns()
		}

		fun getHousesForCoverSet(): Array<CellGroup> {
			return if (orientationRow)
				board.getHousesColumns()
			else
				board.getHousesRows()
		}

		// loop over orientations Horizontal/Vertical
		forOrientation@ for (orientation in listOf(HouseTypes.ROW, HouseTypes.COL)) {
			if (orientation == HouseTypes.ROW) {
				orientationRow = true
				strategyName = "$baseStrategyName (R)"
			} else {
				orientationRow = false
				strategyName = "$baseStrategyName (C)"
			}
			// loop over all possible candidates
			forCandidateX@ for (candidateX in allowedCandidates) {

				var houses = getHousesForBaseSet()

				// get possible coverSetLines
				var baseSetLines: ArrayList<List<Cell>> = ArrayList()
				var cntLinesWithX = 0
				for (house in houses) {
					var lineCells = house.cells.toList()
					lineCells = lineCells
						.filter { cell -> cell.value == 0 }
						.filter { cell -> candidateX in cell.centralMarks.marksValues }
					if ( lineCells.isNotEmpty() ) cntLinesWithX += 1
					if ( lineCells.size > 1 && lineCells.size <= fishSize ) baseSetLines.add(lineCells)
				}

				if ( cntLinesWithX <= fishSize) continue@forCandidateX // not enough lines with X
				if ( baseSetLines.size < fishSize) continue@forCandidateX // not enough base lines

				// create a list with all combinations of the lines
				val baseSets = combinations(baseSetLines,fishSize)

				// loop over the combinations
				forBaseSet@ for (baseSet in baseSets) {
					val baseSetCells = baseSet.flatMap { it }
					val baseSetLineCellsMap = baseSetCells
						.groupBy { if (orientationRow) it.rowIndex else it.columnIndex }
						.toSortedMap()
					val baseSetLineIndexList = baseSetLineCellsMap.keys.toList()
					val coverSetLineCellsMap = baseSetCells
						.groupBy { if (orientationRow) it.columnIndex else it.rowIndex }
						.toSortedMap()
					val coverSetLineIndexList = coverSetLineCellsMap.keys.toList()

					// only coverSets with fishSize lines are valid
					if ( coverSetLineIndexList.size != fishSize ) continue@forBaseSet

					// each coverSetLine should contain in minimum 2 cells
					for ((_,v) in coverSetLineCellsMap.iterator()) {
						if ( v.size < 2) continue@forBaseSet
					}

					// create list with cells where X can be removed
					var cellsToRemoveX = mutableListOf<Cell>()
					val coverSetHouses = getHousesForCoverSet()
					for (lineIndex in coverSetLineIndexList) {
						var cells = coverSetHouses[lineIndex].cells.toList()
						cells = cells
							.filter { cell -> cell.value == 0 }
							.filter { cell -> candidateX in cell.centralMarks.marksValues }
							.filter { cell -> cell !in baseSetCells }
						cellsToRemoveX.addAll(cells)
					}
					if ( cellsToRemoveX.isEmpty() ) continue@forBaseSet
					val cellsToRemoveXLineMap = cellsToRemoveX
						.groupBy { if (orientationRow) it.columnIndex else it.rowIndex }
						.toSortedMap()

					// *** fish found ***

					var regionCells = mutableListOf<Cell>()
					for (k in baseSetLineCellsMap.keys)
						if (orientationRow)
							regionCells.addAll(board.getHousesRows()[k].cells)
						else
							regionCells.addAll(board.getHousesColumns()[k].cells)
					for (k in coverSetLineCellsMap.keys)
						if (orientationRow)
							regionCells.addAll(board.getHousesColumns()[k].cells)
						else
							regionCells.addAll(board.getHousesRows()[k].cells)
					regionCells = regionCells.toSet().toList() as MutableList

					when (hintLevel) {
						HintLevels.LEVEL1 -> {
							hintMessage = strategyName
						}

						HintLevels.LEVEL2 -> {
							hintMessage =
								"$strategyName: {$candidateX}"
						}

						HintLevels.LEVEL3 -> {
							hintMessage = "$strategyName: {$candidateX}\n"
							hintMessage += context.getString(
								R.string.hint_strategy_fish_basic_base_set,
								( baseSetLineIndexList
									.map { n ->  if (orientationRow) "r${n+1}" else "c${n+1}" }
									.joinToString(",", "(", ")") )
								) + "\n"
							hintMessage += context.getString(
								R.string.hint_strategy_fish_basic_cover_set,
								( coverSetLineIndexList
									.map { n ->  if (orientationRow) "c${n+1}" else "r${n+1}" }
									.joinToString(",", "(", ")") )
							) + "\n"

							cellsToHighlight[HintHighlight.REGION] =
								regionCells.map { it.rowIndex to it.columnIndex }
							cellsToHighlight[HintHighlight.CAUSE] =
								baseSetCells.map { it.rowIndex to it.columnIndex }
						}

						HintLevels.LEVEL4 -> {
							hintMessage = "$strategyName: {$candidateX}\n"
							hintMessage += context.getString(
								R.string.hint_strategy_fish_basic_base_set,
								( baseSetLineIndexList
									.map { n ->  if (orientationRow) "r${n+1}" else "c${n+1}" }
									.joinToString(",", "(", ")") )
							) + "\n"
							hintMessage += context.getString(
								R.string.hint_strategy_fish_basic_cover_set,
								( coverSetLineIndexList
									.map { n ->  if (orientationRow) "c${n+1}" else "r${n+1}" }
									.joinToString(",", "(", ")") )
							) + "\n"
							for ((k,v) in cellsToRemoveXLineMap) {
								hintMessage += context.getString(
									R.string.hint_remove_from,
									"{$candidateX}",
									(if (orientationRow) "(c${k+1})" else "(r${k+1})") +
										" ➠ " + getCellAdrList(v)
									) + "\n"
							}
							cellsToHighlight[HintHighlight.REGION] =
								regionCells.map { it.rowIndex to it.columnIndex }
							cellsToHighlight[HintHighlight.CAUSE] =
								baseSetCells.map { it.rowIndex to it.columnIndex }
							cellsToHighlight[HintHighlight.TARGET] =
								cellsToRemoveX.map { it.rowIndex to it.columnIndex }
						}
					}
					if (fishSize > 4) // TODO remove after testing the strategy for fishSize 5,6,7
						hintMessage += "\nPlease send us this puzzle to optimize the strategy $strategyName !"
					return true
				} // forBaseSet@
			} // forCandidateX@
		} // forOrientation@
		return false
	}

	// skyscraper

	private fun checkForTurbotSkyscraper(): Boolean {

		/** turbot - skyscraper
		 *
		 * The skyscraper can have two(+two) orientations:
		 * 		- base line is ROW
		 * 			- walls up or down
		 * 		- base line is COLUMN
		 * 			- walls right or left
		 *
		 * In both cases the strategy is the same!
		 *
		 * names:
		 *   roof                r2
		 *   roof     r1      X  w
		 *            w          w
		 *   wall     w1         w2
		 *            w          w
		 *   base   . b1 . . . . b2 . .
		 *
		 *  - common candidate X , in cell b1/b2/r1/r2
		 *
		 *  - one base line
		 *  	- only one line
		 *  	- includes cell b1 and b2
		 *  	- can include the candidate X more than 2 times
		 *
		 *  - two wall lines
		 *  	- one line for each pair of base cell and roof cell
		 *  	- in each line we have the candidate X only 2 times, in the base cell and the roof cell
		 *  	- the roof cells must be in the same chute, 3 boxes, parallel to the base line
		 *  	- the roof cells can not be in the same line, because this is an "X-Wing"
		 *  	- the pair of base cell and roof cell should not be in one box, because this is an
		 *  	  "Locked Candidates Type II"
		 *  	- the roof cells should be in the same chute (chute parallel to the base line),
		 *        if not, they do not have common cells where X can be removed
		 *
		 *  - links between cells:
		 *    r1 <strong> b1 <weak> b2 <strong> r2
		 *
		 * 	- region with obsolete candidates X
		 * 		- cells seen by both roof cells (excluding roof cells)
		 * 			- max. 4 possible cells if roof cells not in the same box
		 * 			- max. 3 possible cells if roof cells in the same box
		 * 		    - 0 cells if they are not in the same chute
		 */

		val baseStrategyName = context.getString(R.string.hint_strategy_turbot_skyscraper)
		var strategyName = baseStrategyName
		var baseInRow = true

		// loop over orientations Horizontal/Vertical
		forOrientation@ for (orientation in listOf(HouseTypes.ROW, HouseTypes.COL)) {
			if (orientation == HouseTypes.ROW) {
				baseInRow = true
				strategyName = "$baseStrategyName (R)"
			} else {
				baseInRow = false
				strategyName = "$baseStrategyName (C)"
			}

			// loop over all possible candidates
			forCandidateX@ for (candidateX in allowedCandidates) {
				// get all possible wall lines
				var wallLines: ArrayList<List<Cell>> = ArrayList()
				var cntLinesWithX = 0
				val houses = if (baseInRow)
									board.getHousesColumns()
								else
									board.getHousesRows()
				for (house in houses) {
					var lineCells = house.cells.toList()
					lineCells = lineCells
						.filter { cell -> cell.value == 0 }
						.filter { cell -> candidateX in cell.centralMarks.marksValues }
					if ( lineCells.isNotEmpty() ) cntLinesWithX += 1
					if ( lineCells.size != 2 ) continue // strong link needed
					if ( (lineCells.map{cell -> cell.sectorIndex}.toSet().size) == 1 ) continue // in the same box
					wallLines.add(lineCells)
				}
				if (cntLinesWithX < 3) continue@forCandidateX // in minimum 3 lines with X needed
				if (wallLines.size < 2) continue@forCandidateX // in minimum 2 wallLines needed

				// wallLines found, construct the skyscraper
				forWallLine1@ for ( i in 0..<(wallLines.size-1)) {
					val wallLine1 = wallLines[i]
					forWallLine2@ for ( j in (i+1)..<wallLines.size ) {
						val wallLine2 = wallLines[j]
						// search base and roof cells
						var b1 = Cell()
						var b2 = Cell()
						var r1 = Cell()
						var r2 = Cell()
						var cellsOK = false
						forBC@ for (bc in 0..1) {
							for (rc in 0 .. 1) {
								b1 = wallLine1[bc]
								r1 = wallLine1.filterNot { it == b1 }.first()
								b2 = wallLine2[rc]
								r2 = wallLine2.filterNot { it == b2 }.first()
								if (baseInRow) {
									// b1 and b2 must be in the same baseline
									if (b1.rowIndex != b2.rowIndex) continue
									// r1 and r2 must not be in the same baseline
									if (r1.rowIndex == r2.rowIndex) continue
									// r1 and r2 should be in the same chute
									if (r1.sectorIndex/3 != r2.sectorIndex/3) continue
								}
								else {
									// b1 and b2 must be in the same baseline
									if (b1.columnIndex != b2.columnIndex) continue
									// r1 and r2 must not be in the same baseline
									if (r1.columnIndex == r2.columnIndex) continue
									// r1 and r2 should be in the same chute
									if (r1.sectorIndex%3 != r2.sectorIndex%3) continue
								}
								cellsOK = true
								break@forBC
							}
						}
						if (!cellsOK) continue@forWallLine2

						// search for cells with removable candidate X
						// cells seen by r1 and r2, without r1 and r2
						val cellsToRemoveX = getCellsSeenByCells(listOf(r1,r2))
							.filter { cell -> cell != r1 }
							.filter { cell -> cell != r2 }
							.filter { cell -> cell.value == 0 }
							.filter { cell -> cell.centralMarks.hasNumber(candidateX) }
						if (cellsToRemoveX.isEmpty()) continue@forWallLine2

						// skyscraper with action found

						var regionCells = mutableListOf<Cell>()
						if (baseInRow) {
							var mm = setOf(0,8)
							mm = listOf(b1,b2).map{ it.columnIndex }.toSortedSet()
							regionCells.addAll(b1.row!!.cells
								.filter { it.columnIndex >= mm.min() }
								.filter { it.columnIndex <= mm.max() }
							)
							mm = listOf(b1,r1).map{ it.rowIndex }.toSortedSet()
							regionCells.addAll(r1.column!!.cells
								.filter { it.rowIndex >= mm.min() }
								.filter { it.rowIndex <= mm.max() }
							)
							mm = listOf(b2,r2).map{ it.rowIndex }.toSortedSet()
							regionCells.addAll(r2.column!!.cells
								.filter { it.rowIndex >= mm.min() }
								.filter { it.rowIndex <= mm.max() }
							)
						} else {
							var mm = setOf(0,8)
							mm = listOf(b1,b2).map{ it.rowIndex }.toSortedSet()
							regionCells.addAll(b1.column!!.cells
								.filter { it.rowIndex >= mm.min() }
								.filter { it.rowIndex <= mm.max() }
							)
							mm = listOf(b1,r1).map{ it.columnIndex }.toSortedSet()
							regionCells.addAll(r1.row!!.cells
								.filter { it.columnIndex >= mm.min() }
								.filter { it.columnIndex <= mm.max() }
							)
							mm = listOf(b2,r2).map{ it.columnIndex }.toSortedSet()
							regionCells.addAll(r2.row!!.cells
								.filter { it.columnIndex >= mm.min() }
								.filter { it.columnIndex <= mm.max() }
							)
						}
						regionCells = regionCells.toSet().toList() as MutableList

						val cellsToRemoveXLineMap = cellsToRemoveX
							.groupBy { if (baseInRow) "(r${it.rowIndex+1})" else "(c${it.columnIndex+1})" }
							.toSortedMap()

						when (hintLevel) {
							HintLevels.LEVEL1 -> {
								hintMessage = strategyName
							}

							HintLevels.LEVEL2 -> {
								hintMessage =
									"$strategyName: {$candidateX}"
							}

							HintLevels.LEVEL3 -> {
								hintMessage = "$strategyName: {$candidateX}\n"
								hintMessage += context.getString(
									R.string.hint_strategy_turbot_skyscraper_base,
									  if (baseInRow) "(r${b1.rowIndex+1})" else "(c${b1.columnIndex+1})",
									  getCellAdrList(listOf(b1,b2))
								) + "\n"
								hintMessage += context.getString(
									R.string.hint_strategy_turbot_skyscraper_walls,
									if (baseInRow)
										"(c${r1.columnIndex+1},c${r2.columnIndex+1})"
									else
										"(r${r1.rowIndex+1},r${r2.rowIndex+1})",
								) + "\n"
								hintMessage += context.getString(
									R.string.hint_strategy_turbot_skyscraper_roofs,
									getCellAdrList(listOf(r1,r2))
								) + "\n"
								cellsToHighlight[HintHighlight.REGION] =
									regionCells.map { it.rowIndex to it.columnIndex }
								cellsToHighlight[HintHighlight.CAUSE] =
									listOf(b1,b2,r1,r2).map { it.rowIndex to it.columnIndex }
							}

							HintLevels.LEVEL4 -> {
								hintMessage = "$strategyName: {$candidateX}\n"
								hintMessage += context.getString(
									R.string.hint_strategy_turbot_skyscraper_base,
									if (baseInRow) "(r${b1.rowIndex+1})" else "(c${b1.columnIndex+1})",
									getCellAdrList(listOf(b1,b2))
								) + "\n"
								hintMessage += context.getString(
									R.string.hint_strategy_turbot_skyscraper_walls,
									if (baseInRow)
										"(c${r1.columnIndex+1},c${r2.columnIndex+1})"
									else
										"(r${r1.rowIndex+1},r${r2.rowIndex+1})",
								) + "\n"
								hintMessage += context.getString(
									R.string.hint_strategy_turbot_skyscraper_roofs,
									getCellAdrList(listOf(r1,r2))
								) + "\n"
								for ((k,v) in cellsToRemoveXLineMap) {
									hintMessage += context.getString(
										R.string.hint_remove_from,
										"{$candidateX}",
										"$k ➠ ${getCellAdrList(v)}"
									) + "\n"
								}
								cellsToHighlight[HintHighlight.REGION] =
									regionCells.map { it.rowIndex to it.columnIndex }
								cellsToHighlight[HintHighlight.CAUSE] =
									listOf(b1,b2,r1,r2).map { it.rowIndex to it.columnIndex }
								cellsToHighlight[HintHighlight.TARGET] =
									cellsToRemoveX.map { it.rowIndex to it.columnIndex }
							}
						}
						return true
					} // forWallLine2@
				} // forWallLine1@
			} // forCandidateX@
		} // forOrientation@
		return false
	}

	// Turbot - 2-String Kite

	private fun checkForTurbot2StringKite(): Boolean {

		/*** turbot - 2-string kite
		 *
		 * 	- single candidate elimination
		 * 	- chain of strong link - weak link - strong link
		 * 		- the weak link joins twos cells in one box containing the candidate
		 * 		- one strong link joins one of the cells in the box with another cell in the row
		 * 	    - the other strong link joins the other cells in the box with another cell in the row
		 * 	- candidate can be removed from cells seen by the endpoint cells
		 *
		 * 	conditions:
		 * 		- the box B should contain two cells BR and BC with the candidate X
		 * 			- the cells BR and BC should be in different rows and cols
		 * 		- the row R should contain only two cells BR,OR with the candidate X
		 * 			- one cell BR in the box and the other cell OR outside the box
		 * 		- the column C should contain only two cells BC,OC with the candidate X
		 * 			- one cell BC in the box and the other cell OC outside the box
		 * 		- there is only one cell XX seen by the cells OR and OC where the candidate X
		 * 	      can be removed
		 *
		 */

		val strategyName = context.getString(R.string.hint_strategy_turbot_2_string_kite)

		// loop over all possible candidates
		forCandidateX@ for (candidateX in allowedCandidates) {
			// loop over all rows
			forRow@ for (row in board.getHousesRows()) {
				val rowCells = row.cells
					.filter { cell -> cell.value == 0 }
					.filter { cell -> candidateX in cell.centralMarks.marksValues }
					.toList()
				if (rowCells.size != 2) continue@forRow // only 2 cells for the strong link
				if (rowCells[0].sectorIndex == rowCells[1].sectorIndex) continue@forRow // not in the same box
				forCol@ for (col in board.getHousesColumns()) {
					val colCells = col.cells
						.filter { cell -> cell.value == 0 }
						.filter { cell -> candidateX in cell.centralMarks.marksValues }
						.toList()
					if (colCells.size != 2) continue@forCol // only 2 cells for the strong link
					if (colCells[0].sectorIndex == colCells[1].sectorIndex) continue@forCol // not in the same box
					if (rowCells.intersect(colCells).toList().isNotEmpty()) continue@forCol // no common cells
					// search for cells in box and outside
					var cellBR = Cell()
					var cellBC = Cell()
					var cellOR = Cell()
					var cellOC = Cell()
					var cellsOK = false
					forBR@ for (br in 0..1) {
						for (bc in 0 .. 1) {
							cellBR = rowCells[br]
							cellOR = rowCells.filterNot { it == cellBR }.first()
							cellBC = colCells[bc]
							cellOC = colCells.filterNot { it == cellBC }.first()
							// cellBR and cellBC must be in one box
							if (cellBR.sectorIndex != cellBC.sectorIndex) continue
							cellsOK = true
							break@forBR
						}
					}
					if (!cellsOK) continue@forCol
					// search for cells with removable candidate X
					// cells seen by OR and OC, without OR and OC
					val cellsToRemoveX = getCellsSeenByCells(listOf(cellOR,cellOC))
						.filter { cell -> cell != cellOR }
						.filter { cell -> cell != cellOC }
						.filter { cell -> cell.value == 0 }
						.filter { cell -> cell.centralMarks.hasNumber(candidateX) }
					if (cellsToRemoveX.isEmpty()) continue@forCol

					// 2-string kite with action found
					var regionCells = mutableListOf<Cell>()
					regionCells.addAll(cellBR.row!!.cells)
					regionCells.addAll(cellBC.column!!.cells)
					regionCells.addAll(cellBR.sector!!.cells)
					regionCells = regionCells.toSet().toList() as MutableList

					when (hintLevel) {
						HintLevels.LEVEL1 -> {
							hintMessage = strategyName
						}

						HintLevels.LEVEL2 -> {
							hintMessage =
								"$strategyName: {$candidateX}"
						}

						HintLevels.LEVEL3 -> {
							hintMessage = "$strategyName: {$candidateX}\n"
							hintMessage += context.getString(
								R.string.hint_strategy_turbot_2_string_kite_row,
								"(r${cellOR.rowIndex+1})",
								getCellAdrList(listOf(cellOR,cellBR))
							) + "\n"
							hintMessage += context.getString(
								R.string.hint_strategy_turbot_2_string_kite_box,
								"(b${cellBR.sectorIndex+1})",
								getCellAdrList(listOf(cellBR,cellBC))
							) + "\n"
							hintMessage += context.getString(
								R.string.hint_strategy_turbot_2_string_kite_col,
								"(c${cellOC.columnIndex+1})",
								getCellAdrList(listOf(cellBC,cellOC))
							) + "\n"
							cellsToHighlight[HintHighlight.REGION] =
								regionCells.map { it.rowIndex to it.columnIndex }
							cellsToHighlight[HintHighlight.CAUSE] =
								listOf(cellBR,cellBC,cellOR,cellOC).map { it.rowIndex to it.columnIndex }
						}

						HintLevels.LEVEL4 -> {
							hintMessage = "$strategyName: {$candidateX}\n"
							hintMessage += context.getString(
								R.string.hint_strategy_turbot_2_string_kite_row,
								"(r${cellOR.rowIndex+1})",
								getCellAdrList(listOf(cellOR,cellBR))
							) + "\n"
							hintMessage += context.getString(
								R.string.hint_strategy_turbot_2_string_kite_box,
								"(b${cellBR.sectorIndex+1})",
								getCellAdrList(listOf(cellBR,cellBC))
							) + "\n"
							hintMessage += context.getString(
								R.string.hint_strategy_turbot_2_string_kite_col,
								"(c${cellOC.columnIndex+1})",
								getCellAdrList(listOf(cellBC,cellOC))
							) + "\n"
							hintMessage += context.getString(
								R.string.hint_remove_from,
								"{$candidateX}",
								getCellAdrList(cellsToRemoveX)
							)
							cellsToHighlight[HintHighlight.REGION] =
								regionCells.map { it.rowIndex to it.columnIndex }
							cellsToHighlight[HintHighlight.CAUSE] =
								listOf(cellBR,cellBC,cellOR,cellOC).map { it.rowIndex to it.columnIndex }
							cellsToHighlight[HintHighlight.TARGET] =
								cellsToRemoveX.map { it.rowIndex to it.columnIndex }
						}
					}
					return true
				}
			}
		}
		return false
	}

	// Turbot - Crane

	private fun checkForTurbotCrane(): Boolean {

		/*** turbot - crane
		 *
		 * 	- family: turbot fish (X-chain)
		 *
		 * 	- single candidate elimination
		 *
		 * 	- chain contains 4 node cells
		 *
		 * 	- chain of strong link - weak link - strong link
		 * 		- variant ROW
		 * 			- strong link in a box
		 * 			- weak link from box to row (a strong link is also ok)
		 * 			- strong link from row to column
		 * 		- variant COL
		 * 			- strong link in a box
		 * 			- weak link from box to column (a strong link is also ok)
		 * 			- strong link from column to row
		 * 	- candidate can be removed from cells seen by the endpoint cells
		 *
		 */

		val strategyName = context.getString(R.string.hint_strategy_turbot_crane)

		// loop over all possible candidates
		forCandidateX@ for (candidateX in allowedCandidates) {
			// loop over all boxes
			forBox@ for (box in board.getHousesSectors()) {
				val boxCells = box.cells
					.filter { cell -> cell.value == 0 }
					.filter { cell -> candidateX in cell.centralMarks.marksValues }
					.toList()
				if (boxCells.size != 2) continue@forBox // only 2 cells for the strong link
				if (boxCells[0].rowIndex == boxCells[1].rowIndex) continue@forBox
				if (boxCells[0].columnIndex == boxCells[1].columnIndex) continue@forBox
				// search for weak link in row/column
				forWeakLinkInRow@ for (weakLinkInRow in listOf(true,false)) {
					var cellNode1 = Cell()
					var cellNode2 = Cell()
					forNode2@ for (cell in boxCells) {
						cellNode1 = cell
						cellNode2 = boxCells.filterNot { it == cellNode1 }.first()
						val line1 = if (weakLinkInRow) cellNode2.row else cellNode2.column
						val weakLinkCells = line1!!.cells
							.filter { cell -> cell != cellNode2 }
							.filter { cell -> cell.value == 0 }
							.filter { cell -> candidateX in cell.centralMarks.marksValues }
							.toList()
						if (weakLinkCells.isEmpty()) continue@forNode2 // 2x == special case
						// search for second strong link in column/row
						forStrongLink2@ for (cellNode3 in weakLinkCells) {
							val line2 = if (weakLinkInRow) cellNode3.column else cellNode3.row
							val strongLink2Cells = line2!!.cells
								.filter { cell -> cell != cellNode3 }
								.filter { cell -> cell.value == 0 }
								.filter { cell -> candidateX in cell.centralMarks.marksValues }
								.toList()
							if (strongLink2Cells.size != 1) continue@forStrongLink2
							val cellNode4 = strongLink2Cells.first()
							// search for cells with removable candidate X
							// cells seen by cellNode1 and cellNode4, without cellNode2 and cellNode3
							val cellsToRemoveX = getCellsSeenByCells(listOf(cellNode1,cellNode4))
								.filter { cell -> cell != cellNode1 }
								.filter { cell -> cell != cellNode2 }
								.filter { cell -> cell != cellNode3 }
								.filter { cell -> cell != cellNode4 }
								.filter { cell -> cell.value == 0 }
								.filter { cell -> cell.centralMarks.hasNumber(candidateX) }
							if (cellsToRemoveX.isEmpty()) continue@forStrongLink2

							// crane with needed user action found

							// setup regionCells
							var regionCells = mutableListOf<Cell>()
							regionCells.addAll(cellNode1.sector!!.cells)
							if (weakLinkInRow) {
								var mm = setOf(0,8)
								mm = listOf(cellNode2,cellNode3).map{ it.columnIndex }.toSortedSet()
								regionCells.addAll(cellNode2.row!!.cells
									.filter { it.columnIndex >= mm.min() }
									.filter { it.columnIndex <= mm.max() }
								)
								mm = listOf(cellNode3,cellNode4).map{ it.rowIndex }.toSortedSet()
								regionCells.addAll(cellNode3.column!!.cells
									.filter { it.rowIndex >= mm.min() }
									.filter { it.rowIndex <= mm.max() }
								)
							} else {
								var mm = setOf(0,8)
								mm = listOf(cellNode2,cellNode3).map{ it.rowIndex }.toSortedSet()
								regionCells.addAll(cellNode2.column!!.cells
									.filter { it.rowIndex >= mm.min() }
									.filter { it.rowIndex <= mm.max() }
								)
								mm = listOf(cellNode3,cellNode4).map{ it.columnIndex }.toSortedSet()
								regionCells.addAll(cellNode3.row!!.cells
									.filter { it.columnIndex >= mm.min() }
									.filter { it.columnIndex <= mm.max() }
								)
							}
							regionCells = regionCells.toSet().toList() as MutableList

							// setup message
							when (hintLevel) {

								HintLevels.LEVEL1 -> { hintMessage = strategyName }

								HintLevels.LEVEL2 -> { hintMessage = "$strategyName: {$candidateX}" }

								HintLevels.LEVEL3 -> {
									hintMessage = "$strategyName: {$candidateX}\n"
									hintMessage += context.getString(
										R.string.hint_strategy_turbot_crane_box,
										"(b${cellNode1.sectorIndex+1})",
										getCellAdrList(listOf(cellNode1,cellNode2))
									) + "\n"
									if (weakLinkInRow) {
										hintMessage += context.getString(
											R.string.hint_strategy_turbot_crane_row,
											"(r${cellNode2.rowIndex + 1})",
											getCellAdrList(listOf(cellNode2,cellNode3))
										) + "\n"
										hintMessage += context.getString(
											R.string.hint_strategy_turbot_crane_col,
											"(c${cellNode3.columnIndex + 1})",
											getCellAdrList(listOf(cellNode3,cellNode4))
										) + "\n"
									} else {
										hintMessage += context.getString(
											R.string.hint_strategy_turbot_crane_col,
											"(c${cellNode2.columnIndex + 1})",
											getCellAdrList(listOf(cellNode2,cellNode3))
										) + "\n"
										hintMessage += context.getString(
											R.string.hint_strategy_turbot_crane_row,
											"(r${cellNode3.rowIndex + 1})",
											getCellAdrList(listOf(cellNode3,cellNode4))
										) + "\n"
									}
									cellsToHighlight[HintHighlight.REGION] =
										regionCells.map { it.rowIndex to it.columnIndex }
									cellsToHighlight[HintHighlight.CAUSE] =
										listOf(cellNode1,cellNode2,cellNode3,cellNode4).map { it.rowIndex to it.columnIndex }
								}

								HintLevels.LEVEL4 -> {
									hintMessage = "$strategyName: {$candidateX}\n"
									hintMessage += context.getString(
										R.string.hint_strategy_turbot_crane_box,
										"(b${cellNode1.sectorIndex+1})",
										getCellAdrList(listOf(cellNode1,cellNode2))
									) + "\n"
									if (weakLinkInRow) {
										hintMessage += context.getString(
											R.string.hint_strategy_turbot_crane_row,
											"(r${cellNode2.rowIndex + 1})",
											getCellAdrList(listOf(cellNode2,cellNode3))
										) + "\n"
										hintMessage += context.getString(
											R.string.hint_strategy_turbot_crane_col,
											"(c${cellNode3.columnIndex + 1})",
											getCellAdrList(listOf(cellNode3,cellNode4))
										) + "\n"
									} else {
										hintMessage += context.getString(
											R.string.hint_strategy_turbot_crane_col,
											"(c${cellNode2.columnIndex + 1})",
											getCellAdrList(listOf(cellNode2,cellNode3))
										) + "\n"
										hintMessage += context.getString(
											R.string.hint_strategy_turbot_crane_row,
											"(r${cellNode3.rowIndex + 1})",
											getCellAdrList(listOf(cellNode3,cellNode4))
										) + "\n"
									}
									hintMessage += context.getString(
										R.string.hint_remove_from,
										"{$candidateX}",
										getCellAdrList(cellsToRemoveX)
									)
									cellsToHighlight[HintHighlight.REGION] =
										regionCells.map { it.rowIndex to it.columnIndex }
									cellsToHighlight[HintHighlight.CAUSE] =
										listOf(cellNode1,cellNode2,cellNode3,cellNode4).map { it.rowIndex to it.columnIndex }
									cellsToHighlight[HintHighlight.TARGET] =
										cellsToRemoveX.map { it.rowIndex to it.columnIndex }
								}
							} // when (hintLevel)
							return true
						} // forStrongLink2@
					} // forNode2@
				} // forWeakLinkInRow@
			} // forBox@
		} // forCandidateX@
		return false
	}

	// Empty Rectangle

	private fun checkForEmptyRectangle(): Boolean {

		/*** Empty Rectangle
 		 *
		 *  - single candidate elimination
		 *  - conjugate pair = two instances of the candidate in a house
		 *
		 *  - conjugate pair in row
		 *
		 *     .  C  .  x  x  x  .  .  .
		 *     .  .  .  .  .  x  .  .  .
		 *     .  .  .  .  .  x  .  .  .
		 *     .  .  .  .  .  .  .  .  .
		 *     .  .  .  .  .  .  .  .  .
		 *     .  B  .  .  .  A  .  .  .
		 *     .  .  .  .  .  .  .  .  .
		 *     .  .  .  .  .  .  .  .  .
		 *     .  .  .  .  .  .  .  .  .
		 *
		 *  - conjugate pair in column
		 *
		 *     .  A  .  x  x  x  .  .  .
		 *     .  .  .  .  .  x  .  .  .
		 *     .  .  .  .  .  x  .  .  .
		 *     .  .  .  .  .  .  .  .  .
		 *     .  .  .  .  .  .  .  .  .
		 *     .  B  .  .  .  C  .  .  .
		 *     .  .  .  .  .  .  .  .  .
		 *     .  .  .  .  .  .  .  .  .
		 *     .  .  .  .  .  .  .  .  .
		 *
		 *
		 *  *** Search starting with ER-box
		 *
		 *  - search for each possible candidate X
		 *  - identify an ER-box with candidates only in one row and one column
		 *  	- each line must contain in minimum one candidate X,
		 *        the candidate in the cross point of row and column did not count
		 *  - search for a conjugate pair (cell A & cell B) with candidate X
		 *  	- should be outside of the ER-box
		 *  	- the line with A & B can be a row or column
		 *  	- A should be:
		 *  		- in the same column of the ER-box candidates
		 *  		- or in the same row of the ER-box candidates
		 *  	- B should not be in the same box as A
		 *  	  B should not see any cell in the ER box
		 *  - search for cell C with candidate X
		 *  	- the position of cell C depends of:
		 *  		- A is in the column of the ER-box
		 *  			= A & B is in a row
		 *  			- C is in the cross point of B column and ER-box row
		 *  			- C sees the ER-box row and B
		 *  		- A is in the row of the ER-box
		 *  			= A & B is in a column
		 *  			- C is in the cross point of B row and ER-box column
		 *  			- C sees the ER-box column and B
		 *  - if C contains candidate X, then the candidate X can be removed from C
		 *
		 *  *** Search starting with conjugate pair - ! that's faster !
		 *
		 *  - loop over allowed candidates
		 * 	- loop over orientation of the conjugate pair line
		 * 		pair in row = Yes or No
		 * 	- loop over lines (orientation -> row/column)
		 * 	- find a conjugate pair A & B in the line
		 * 	- loop over pair cells A & B
		 * 	- find crossLineCells for pair cells
		 *	- find ER box for pair cell A
		 *  - check if box is a ER box
		 *	- find in ER box line to C
		 *	- use row/col from cell B and from one cell in line to C
		 *	- check cell C for candidate
		 *
		 */

		var strategyName = context.getString(R.string.hint_strategy_empty_rectangle)

		// loop over all possible candidates
		forCandidateX@ for (candidateX in allowedCandidates) {
			// loop over orientation
			forOrientation@ for (pairInRow in listOf(true,false)) {
				val houses =  if (pairInRow) board.getHousesRows() else board.getHousesColumns()
				// loop over all lines (row/column)
				forPairLine@ for (pairLine in houses ){
					val pairLineCells = pairLine.cells
						.filter { cell -> cell.value == 0 }
						.filter { cell -> candidateX in cell.centralMarks.marksValues }
						.toList()
					if (pairLineCells.size != 2) continue@forPairLine // a pair of cells needed
					if (pairLineCells[0].sectorIndex == pairLineCells[1].sectorIndex) continue@forPairLine

					// find cells in cross line for each pair cells
					var crossLinesCells =  ArrayList<List<Cell>>()
					for (pairCell in pairLineCells) {
						var lineCells = (if (pairInRow) pairCell.column!!.cells else pairCell.row!!.cells)
							.filter { cell -> cell.value == 0 }
							.filter { cell -> candidateX in cell.centralMarks.marksValues }
							.filter { cell -> cell.sectorIndex != pairCell.sectorIndex }
						if (lineCells.isEmpty()) continue@forPairLine
						crossLinesCells.add(lineCells)
					}

					// search ER box
					forPairCell@ for ( pairCellIndex in pairLineCells.indices ) {
						val pairCellA = pairLineCells[pairCellIndex]
						val pairCellB = pairLineCells.filter { it != pairCellA }.first()

						// get boxCellMap
						val boxCellsMap = crossLinesCells[pairCellIndex]
							.groupBy { it.sectorIndex }
							.toSortedMap()

						// loop over boxes
						forBox@ for ( boxIndex in boxCellsMap.keys ) {
							val boxCellsLineA = boxCellsMap[boxIndex]!!.toList()
							val boxLineCellsMap = boxCellsLineA.first().sector!!.cells
								.filter { cell -> cell.value == 0 }
								.filter { cell -> candidateX in cell.centralMarks.marksValues }
								.filter { cell -> cell !in boxCellsLineA}
								.groupBy { if (pairInRow) it.rowIndex else it.columnIndex }
								.toSortedMap()
							if (boxLineCellsMap.size != 1) continue@forBox
							val boxCellsLineC = boxLineCellsMap[boxLineCellsMap.firstKey()]!!.toList()
							val cellC = if (pairInRow) {
								board.getCell(boxCellsLineC.first().rowIndex,pairCellB.columnIndex)
							} else {
								board.getCell(pairCellB.rowIndex,boxCellsLineC.first().columnIndex)
							}
							if (cellC.value != 0) continue@forBox
							if (!cellC.centralMarks.hasNumber(candidateX)) continue@forBox

							strategyName += if (pairInRow) " (R)" else " (C)"

							// setup regionCells
							var regionCells = mutableListOf<Cell>()
							regionCells.addAll(board.getHousesSectors()[boxIndex].cells.toList())
							if (pairInRow) {
								var mm = setOf(0,8)
								mm = listOf(pairCellA,pairCellB).map{ it.columnIndex }.toSortedSet()
								regionCells.addAll(pairCellA.row!!.cells
									.filter { it.columnIndex >= mm.min() }
									.filter { it.columnIndex <= mm.max() }
								)
								mm = listOf(pairCellA,boxCellsLineA.first()).map{ it.rowIndex }.toSortedSet()
								regionCells.addAll(pairCellA.column!!.cells
									.filter { it.rowIndex >= mm.min() }
									.filter { it.rowIndex <= mm.max() }
								)
								mm = listOf(pairCellB,cellC).map{ it.rowIndex }.toSortedSet()
								regionCells.addAll(pairCellB.column!!.cells
									.filter { it.rowIndex >= mm.min() }
									.filter { it.rowIndex <= mm.max() }
								)
								mm = listOf(cellC,boxCellsLineC.first()).map{ it.columnIndex }.toSortedSet()
								regionCells.addAll(cellC.row!!.cells
									.filter { it.columnIndex >= mm.min() }
									.filter { it.columnIndex <= mm.max() }
								)
							} else {
								var mm = setOf(0,8)
								mm = listOf(pairCellA,pairCellB).map{ it.rowIndex }.toSortedSet()
								regionCells.addAll(pairCellA.column!!.cells
									.filter { it.rowIndex >= mm.min() }
									.filter { it.rowIndex <= mm.max() }
								)
								mm = listOf(pairCellA,boxCellsLineA.first()).map{ it.columnIndex }.toSortedSet()
								regionCells.addAll(pairCellA.row!!.cells
									.filter { it.columnIndex >= mm.min() }
									.filter { it.columnIndex <= mm.max() }
								)
								mm = listOf(pairCellB,cellC).map{ it.columnIndex }.toSortedSet()
								regionCells.addAll(pairCellB.row!!.cells
									.filter { it.columnIndex >= mm.min() }
									.filter { it.columnIndex <= mm.max() }
								)
								mm = listOf(cellC,boxCellsLineC.first()).map{ it.rowIndex }.toSortedSet()
								regionCells.addAll(cellC.column!!.cells
									.filter { it.rowIndex >= mm.min() }
									.filter { it.rowIndex <= mm.max() }
								)
							}
							regionCells = regionCells.toSet().toList() as MutableList

							// setup regionCells
							var causeCells = mutableListOf<Cell>()
							causeCells.add(pairCellA)
							causeCells.add(pairCellB)
							causeCells.addAll(boxCellsLineA)
							causeCells.addAll(boxCellsLineC)
							causeCells.add(cellC)
							causeCells = causeCells.toSet().toList() as MutableList

							// setup message
							when (hintLevel) {

								HintLevels.LEVEL1 -> { hintMessage = strategyName }

								HintLevels.LEVEL2 -> { hintMessage = "$strategyName: {$candidateX}" }

								HintLevels.LEVEL3 -> {
									hintMessage = "$strategyName: {$candidateX}\n"
									hintMessage += context.getString(
										R.string.hint_strategy_empty_rectangle_pair,
										"(${(if (pairInRow) getCellRowAdr(pairCellA) else getCellColAdr(pairCellA))})",
										getCellAdrList(listOf(pairCellA,pairCellB))
									) + "\n"
									hintMessage += context.getString(
										R.string.hint_strategy_empty_rectangle_box,
										"(${(if (pairInRow) getCellColAdr(pairCellA) else getCellRowAdr(pairCellA))})",
										"(${getCellBoxAdr(boxCellsLineA.first())})",
										"(${(if (pairInRow) getCellRowAdr(cellC) else getCellColAdr(cellC))})",
									) + "\n"
									hintMessage += context.getString(
										R.string.hint_strategy_empty_rectangle_cell,
										"(${(if (pairInRow) getCellRowAdr(cellC) else getCellColAdr(cellC))})",
										"[${getCellAdr(cellC)}]"
									) + "\n"
									cellsToHighlight[HintHighlight.REGION] =
										regionCells.map { it.rowIndex to it.columnIndex }
									cellsToHighlight[HintHighlight.CAUSE] =
										causeCells.map { it.rowIndex to it.columnIndex }
								}

								HintLevels.LEVEL4 -> {
									hintMessage = "$strategyName: {$candidateX}\n"
									hintMessage += context.getString(
										R.string.hint_strategy_empty_rectangle_pair,
										"(${(if (pairInRow) getCellRowAdr(pairCellA) else getCellColAdr(pairCellA))})",
										getCellAdrList(listOf(pairCellA,pairCellB))
									) + "\n"
									hintMessage += context.getString(
										R.string.hint_strategy_empty_rectangle_box,
										"(${(if (pairInRow) getCellColAdr(pairCellA) else getCellRowAdr(pairCellA))})",
										"(${getCellBoxAdr(boxCellsLineA.first())})",
										"(${(if (pairInRow) getCellRowAdr(cellC) else getCellColAdr(cellC))})",
									) + "\n"
									hintMessage += context.getString(
										R.string.hint_strategy_empty_rectangle_cell,
										"(${(if (pairInRow) getCellRowAdr(cellC) else getCellColAdr(cellC))})",
										"[${getCellAdr(cellC)}]"
									) + "\n"
									hintMessage += context.getString(
										R.string.hint_remove_from,
										"{$candidateX}",
										"[${getCellAdr(cellC)}]"
									)
									cellsToHighlight[HintHighlight.REGION] =
										regionCells.map { it.rowIndex to it.columnIndex }
									cellsToHighlight[HintHighlight.CAUSE] =
										causeCells.map { it.rowIndex to it.columnIndex }
									cellsToHighlight[HintHighlight.TARGET] =
										listOf(cellC).map { it.rowIndex to it.columnIndex }
								}
							} // when (hintLevel)
							return true
						}//forBox@
					}//forPairCell@
				}//forPairLine@
			}//forOrientation@
		}//forCandidateX@
		return false
	}


	/**
	 * Helper
	 */

	private fun getCellsSeenByCells(cellList: List<Cell>): List<Cell> {
		var seenCells = mutableListOf<Cell>()
		for ((i,cell) in cellList.withIndex()) {
			var seenCellsByCell = mutableListOf<Cell>()
			seenCellsByCell.addAll(cell.row!!.cells.toList())
			seenCellsByCell.addAll(cell.column!!.cells.toList())
			seenCellsByCell.addAll(cell.sector!!.cells.toList())
			seenCellsByCell = seenCellsByCell.toSet().toList() as MutableList<Cell>
			if (i==0) {
				seenCells.addAll(seenCellsByCell)
			} else {
				seenCells = seenCells.intersect(seenCellsByCell).toSet().toList() as MutableList<Cell>
			}
		}
		return seenCells
	}

	private fun getCellMarks(cell: Cell): String {
		return cell.centralMarks.marksValues.joinToString(",", "{", "}")
	}
	private fun getCellMarks(list: List<Int>): String {
		return list.joinToString(",", "{", "}")
	}

	private fun getCellBoxAdr(cell: Cell): String = "b${cell.sectorIndex + 1}"
	private fun getCellRowAdr(cell: Cell): String = "r${cell.rowIndex + 1}"
	private fun getCellColAdr(cell: Cell): String = "c${cell.columnIndex + 1}"

	private fun getCellAdr(cell: Cell): String = "r${cell.rowIndex + 1}c${cell.columnIndex + 1}"

	private fun getCellAdrList(cells: List<Cell>): String {
		val cellAdrList = ArrayList<String>()
		cells.forEach { cellAdrList.add(getCellAdr(it)) }
		return cellAdrList.joinToString(",", "[", "]")
	}

	private fun <T> combinations(pool: List<T>, length: Int): Sequence<List<T>> = sequence {

		/*** Combinations without repetitions
		 *
		 * binomial coefficient:
		 *
		 * 		  n!         ( n )
		 *    ---------   => (   )
		 *    (n-k)!*k!      ( k )
		 */

		if (pool.size < length) error("pool size (${pool.size}) must be >= length ($length)")
		if (length !in listOf(2, 3, 4, 5, 6, 7)) error("length must be 2, 3, 4, 5, 6 or 7")

		when (length) {
			2 -> {
				for (i in 0..<pool.size - (length-1))
					for (j in i+1..<pool.size)
						yield(listOf(pool[i], pool[j]))

			}

			3 -> {
				for (i in 0..<pool.size - (length-1))
					for (j in i+1..<pool.size - (length-2))
						for (k in j+1..<pool.size)
							yield(listOf(pool[i], pool[j], pool[k]))
			}

			4 -> {
				for (i in 0..<pool.size - (length-1))
					for (j in i+1..<pool.size - (length-2))
						for (k in j+1..<pool.size - (length-3))
							for (l in k+1..<pool.size)
								yield(listOf(pool[i], pool[j], pool[k], pool[l]))
			}

			5 -> {
				for (i in 0..<pool.size - (length-1))
					for (j in i+1..<pool.size - (length-2))
						for (k in j+1..<pool.size - (length-3))
							for (l in k+1..<pool.size - (length-4))
								for (m in l+1..<pool.size)
									yield(listOf(pool[i], pool[j], pool[k], pool[l], pool[m]))
			}

			6 -> {
				for (i in 0..<pool.size - (length-1))
					for (j in i+1..<pool.size - (length-2))
						for (k in j+1..<pool.size - (length-3))
							for (l in k+1..<pool.size - (length-4))
								for (m in l+1..<pool.size - (length-5))
									for (n in m+1..<pool.size)
										yield(listOf(pool[i], pool[j], pool[k], pool[l], pool[m], pool[n]))
			}

			7 -> {
				for (i in 0..<pool.size - (length-1))
					for (j in i+1..<pool.size - (length-2))
						for (k in j+1..<pool.size - (length-3))
							for (l in k+1..<pool.size - (length-4))
								for (m in l+1..<pool.size - (length-5))
									for (n in m+1..<pool.size - (length-6))
										for (o in n+1..<pool.size)
											yield(listOf(pool[i], pool[j], pool[k], pool[l], pool[m], pool[n], pool[o]))
			}
		}
	}

}
