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
 * Check to be done up front:
 *
 * 	- Check cells for wrong values
 * 			|Wrong value: 9 in r5c7
 * 			|-> enter value 4 into r5c7
 *
 * 	- Check central marks for missing of the solution value for the cell
 * 			|Missing Candidate: 5 in r3c6
 * 			|-> add candidate 5 into r3c6
 *
 *  - Check central marks for obsolete value
 *  		|Obsolete candidate: 6 in r5c9
 *  		|-> remove candidate 6 from r5c9
 *
 *  Strategies used to reduce the candidates and to find a value for a cell:
 *
 * 	- Check for full house
 * 			|Full House: b5
 * 		    |-> enter value 4 into r5c5
 *
 * 	- Check for naked single
 * 			|Naked Single: 5 in r5c2
 * 			|-> enter value 5 into r5c2
 *
 * 	- Check for hidden single
 * 			|Hidden Single: 5 in r5 / r5c2
 * 			|-> enter value 5 into r5c2
 *
 * 	- Check for naked / locked pair
 * 			|Naked Pair: {1,3} in r4 / [r4c1,r4c4]
 * 			|-> remove 1 from [r4c2,r4c9]
 * 			|-> remove 3 from [r4c5,r4c9]
 * 			|Locked Pair: {1,3} in [r4,b4] / [r4c1,r4c3]
 * 			|-> remove 1 from [r4c2,r4c9,r5c1]
 * 			|-> remove 3 from [r4c5,r4c9]
 *
 * 	- Check for hidden pair
 * 			|Hidden Pair: {2,4} in c3 / [r4c3,r5c3]
 * 			|-> remove 3 from [r5c3 ]
 * 			|-> remove 5 from [r4c3 ]
 * 			|-> remove 6 from [r4c3,r5c3]
 * 			|-> remove 7 from [r5c3 ]
 *
 * 	- Check for pointing pairs and triples
 * 			|Pointing Pair: 8 in b2 / c4 / [r1c4,r3c4]
 * 		    |-> remove 8 from [r6c4 ]
 * 			|Pointing Triple: 8 in b2 / c4 / [r1c4,r2c4,r3c4]
 * 		    |-> remove 8 from [r4c4,r5c4,r6c4]

 * 	- Check for claiming pairs and triples  (box line reduction)
 * 			|Claiming Pair: 4 in b1 / c3 / [r1c3,r2c3]
 * 		    |-> remove 4 from [r1c2,r2c2]
 * 			|Claiming Triple: 4 in b2 / r1 / [r1c4,r1c5,r1c6]
 * 		    |-> remove 4 from [r2c4,r3c4]
 *
 * 	- Check for naked / locked triples
 * 			|Naked Triple: {1,2,3} in r4 / [r4c1,r4c2,r4c3]
 * 			|-> remove 2 from [r4c5,r4c7]
 * 			|-> remove 3 from [r4c8 ]
 * 			|Locked Triple: {1,2,3} in [r4,b4] / [r4c1,r4c2,r4c3]
 * 			|-> remove 1 from [r4c6,r4c9,r5c1]
 * 			|-> remove 3 from [r4c5,r6c1]
 *
 * 	- Check for hidden triples
 * 			|Hidden Triple: {2,4,5} in b7 / [r8c2,r9c2,r9c3]
 * 			|-> remove 1 from [r9c2 ]
 * 			|-> remove 6 from [r9c3 ]
 *
 * 	- Check for naked quads
 * 			|Naked Quad: {1,5,6,8} in b1 / [r1c1,r2c1,r2c2,r3c1]
 * 			|-> remove 5 from [r1c2,r1c3,r2c3]
 * 			|-> remove 6 from [r2c3,r3c3]
 * 			|-> remove 8 from [r2c3 ]
 *
 * 	- Check for hidden quads
 * 			|Hidden Quad: {2,4,5,8} in b8 / [r7c5,r7c6,r8c5r8c6]
 * 			|-> remove 3 from [r7c5 ]
 * 			|-> remove 6 from [r7c5,r8c5]
 *
 * 	- Check for x-wings, row (R) and column (C)
 *          |X-Wing_R: 5 in [r2c1,r2c5,r5c1,r5c5]
 *          |-> remove 1 from [r3c1]
 *          |-> remove 1 from [r4c5,r7c5]
 *          |X-Wing_C: 1 in [r2c1,r5c1,r2c5,r5c5]
 *          |-> remove 1 from [r2c4,r2c8]
 *          |-> remove 1 from [r5c3,r5c7,r5c9]
 *
 * 	- Check for y-wings
 *          |Y-Wing: pivot = r1c2 with {3,8}
 *          |    wing = r9c2 with {3,4}
 *          |    wing = r2c3 with {8,4}
 *          |-> remove 4 from [r8c3]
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
 *  	- full house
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
 *  	- x-wings
 *  	- y-wings (xy-wings)
 *
 *  - not yet implemented:
 *  	- swordfish
 *  	- xyz-wings
 *  	- rectangle elimination
 *
 * The next step will returned only as a message from type string.
 *
 */

@file:Suppress("HardCodedStringLiteral")

package org.moire.opensudoku.game

import android.content.Context
import org.moire.opensudoku.R
import org.moire.opensudoku.utils.forEachForEach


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

class NextStepHint(private val context: Context, private val board: SudokuBoard) {

	private val msgList = mutableListOf<String>()
	/* 	cellsToHighlight
		cellsToHighlight contains for each map all cells even if they are also in another map
	    Example for "hidden pairs":
		- the REGION-map contains all cells including the CAUSE-cells and the TARGET-cells
		- the CAUSE-map contains the TARGET-cells too
		- the TARGET-map contains only the TARGET-cells
		The program logic to highlight the cells must take care of this.
	*/
	private val cellsToHighlight = mutableMapOf<HintHighlight, List<Cell>>()

	private val groupSizeNames = listOf("null", "Single", "Pair", "Triple", "Quad")


	fun getNextStepHint(): Pair<List<String>, Map<HintHighlight, List<Cell>>> {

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

			&& !checkForXWing()

			&& !checkForYWing()

		) {
			msgList.add(context.getString(R.string.next_step_not_found))
		}

		return msgList.reversed() to cellsToHighlight
	}

	private fun checkCellsForWrongValue(): Boolean {
		/**
		 * Check all cells in the grid for a wrong value
		 */
		board.cells.forEach {
			it.forEach forCells@{ cell ->
				if (!cell.isEditable) return@forCells // cell was given
				if (cell.value == 0) return@forCells // cell is empty
				if (cell.value != cell.solution) {
					msgList.add(
						"Wrong value: ${cell.value} in ${getCellAdr(cell)}\n"
							+ "-> enter value ${cell.solution} into ${getCellAdr(cell)}"
					)
					cellsToHighlight[HintHighlight.TARGET] = listOf(cell)
					return@checkCellsForWrongValue true
				}
			}
		}
		msgList.add("Check for wrong cell value done")
		return false
	}

	private fun checkCandidatesForMissingSolutionValue(): Boolean {
		/**
		 * Check the candidates for all empty cells.
		 * The marks should contain the in the grid for a wrong value.
		 */
		board.cells.forEach { row ->
			row.forEach forCells@{ cell ->
				if (cell.value > 0) return@forCells // cell has already a value
				if (!cell.centralMarks.hasNumber(cell.solution)) {
					msgList.add(
						context.getString(R.string.next_step_missing_candidate_1, cell.solution, getCellAdr(cell))
							+ "\n"
							+ context.getString(R.string.next_step_missing_candidate_2, cell.solution, getCellAdr(cell))
							+ "\n"
							+ context.getString(R.string.next_step_missing_candidate_3)
					)
					cellsToHighlight[HintHighlight.TARGET] = listOf(cell)
					return@checkCandidatesForMissingSolutionValue true
				}
			}
		}
		msgList.add("Check for missing candidates done")
		return false
	}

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
							msgList.add(
								"Obsolete candidate: $candidate in ${getCellAdr(cell)}\n"
									+ "-> remove candidate $candidate from ${getCellAdr(cell)}"
							)
							cellsToHighlight[HintHighlight.REGION] = group.cells.toList()
							cellsToHighlight[HintHighlight.CAUSE] = group.cells
								.filter { it.value == candidate }
								.toList()
							cellsToHighlight[HintHighlight.TARGET] = listOf(cell)
							return@checkCandidatesForObsoleteValue true
						}
					}
				}
			}
		}
		msgList.add("Check candidates for obsolete value done")
		return false
	}

	private fun checkForFullHouse(): Boolean {

		/*
		 * full house
		 * last cell in a house (row, column or box) without a value
		 */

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
				msgList.add(
					"Full House: ${houseType.houseAdr(emptyCell)}\n" +
						"-> place value ${emptyCell.solution} into ${getCellAdr(emptyCell)}"
				)
				cellsToHighlight[HintHighlight.REGION] = houseCells.cells.toList()
				cellsToHighlight[HintHighlight.CAUSE] = listOf(emptyCell)
				cellsToHighlight[HintHighlight.TARGET] = listOf(emptyCell)
				return true
			}
		}

		msgList.add("Check for full house done")
		return false
	}

	private fun checkForNakedSingle(): Boolean {

		/*
		 * naked single
		 * find a cell with only one candidate
		 */

		board.cells.forEach {
			it.forEach forEachCell@{ cell ->
				if (cell.value > 0) return@forEachCell // cell has already a value
				val candidates = cell.centralMarks.marksValues
				if (candidates.size == 1) {
					msgList.add(
						"Naked Single: ${candidates[0]} in ${getCellAdr(cell)}\n"
							+ "-> enter value ${candidates[0]} into ${getCellAdr(cell)}"
					)
					cellsToHighlight[HintHighlight.REGION] = listOf(cell)
					cellsToHighlight[HintHighlight.CAUSE] = listOf(cell)
					cellsToHighlight[HintHighlight.TARGET] = listOf(cell)
					return@checkForNakedSingle true
				}
			}
		}

		msgList.add("Check for naked single done")
		return false
	}

	private fun checkForHiddenSingle(): Boolean {

		/*
		 * hidden single
		 * Create a list with the count of all candidate numbers for a house.
		 * Filter the counts for all numbers with the count 1.
		 * It could be that there are more than one hidden single in a house.
		 * We take the first one ...
		 */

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
					val candidate = numberCountMapSingle.keys.toIntArray()[0]
					val cell = numberCellMap[candidate]!!
					msgList.add(
						"Hidden Single: $candidate"
							+ " in ${houseType.houseAdr(cell)} / ${getCellAdr(cell)}\n"
							+ "-> enter value $candidate into ${getCellAdr(cell)}"
					)
					cellsToHighlight[HintHighlight.REGION] = houseCells.cells
						.filterNot { it == cell }.toList()
					cellsToHighlight[HintHighlight.CAUSE] = listOf(cell)
					cellsToHighlight[HintHighlight.TARGET] = listOf(cell)
					return true
				}
			}
		}

		msgList.add("Check for hidden single done")
		return false
	}

	private fun checkForNakedPair(): Boolean = checkForNakedGroup(2)

	private fun checkForNakedTriple(): Boolean = checkForNakedGroup(3)

	private fun checkForNakedQuad(): Boolean = checkForNakedGroup(4)

	private fun checkForNakedGroup(groupSize: Int): Boolean {

		/** Naked pair / triple / quad
		 *  groupSize ... 2 = pair | 3 = triple | 4 = quad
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
		 *  Special case: LOCKED PAIR & LOCKED TRIPLE
		 *  	1. are the found cells of the house type ROW also in the same BOX
		 *  	2. are the found cells of the house type COL also in the same BOX
		 *  	3. are the found cells of the house type BOX also in the same ROW
		 *  	4. are the found cells of the house type BOX also in the same COL
		 *     -> then we have found LOCKED PAIR or LOCKED TRIPLE
		 *     -> in this case the candidates can also removed from the other house type
		 */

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
				var groupTypeName = "Naked"
				var houseAdr = houseType.houseAdr(houseCells.cells[0])
				val regionCells = arrayListOf<Cell>()
				regionCells.addAll(houseCells.cells)

				// create a list with needed solution values (= allowed candidates)
				var allowedCandidates = setOf(1, 2, 3, 4, 5, 6, 7, 8, 9)
				houseCells.cells
					.filter { it.value != 0 }
					.forEach { allowedCandidates = allowedCandidates.minus(it.value) }

				// enough candidates to have a naked group ?
				if (allowedCandidates.size < groupSize) continue@forHouse

				// create a list with all group combinations
				val groupCombinations = combinations(allowedCandidates.toList(), groupSize).toList()

				// loop over group combinations to find a hidden group
				forGroupCombination@ for (groupCombination in groupCombinations) {
					// loop over unsolved cells to find a group
					val cellsFound = houseCells.cells.filter { cell ->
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
					houseCells.cells
						.filter { it.value == 0 }
						.filter { it !in cellsFound }
						.forEach(cellsToCheck::add)

					if (groupSize < 4) {
						// check for LOCKED only for pairs and triples
						when (houseType) {

							HouseTypes.ROW, HouseTypes.COL -> {
								val cellsFoundInBoxList =
									cellsFound.map { ((it.rowIndex / 3 * 3) + (it.columnIndex / 3)) }
										.toSet()
								if (cellsFoundInBoxList.size == 1) {
									groupTypeName = "Locked"
									val boxCells = board.getHousesSectors()[cellsFoundInBoxList.elementAt(0)].cells
									regionCells.addAll(boxCells)
									boxCells
										.filter { it.value == 0 }
										.filter { it !in cellsFound }
										.filter { it !in cellsToCheck }
										.forEach(cellsToCheck::add)
									houseAdr = "($houseAdr,${HouseTypes.BOX.houseAdr(boxCells[0])})"
								}

							}

							HouseTypes.BOX -> {
								val cellsFoundInRowList = cellsFound.map(Cell::rowIndex).toSet()
								if (cellsFoundInRowList.size == 1) {
									groupTypeName = "Locked"
									val rowCells = board.getHousesRows()[cellsFoundInRowList.elementAt(0)].cells
									regionCells.addAll(rowCells)
									rowCells
										.filter { it.value == 0 }
										.filter { it !in cellsFound }
										.filter { it !in cellsToCheck }
										.forEach(cellsToCheck::add)
									houseAdr = "($houseAdr,${HouseTypes.ROW.houseAdr(rowCells[0])})"
								}

								val cellsFoundInColList = cellsFound.map(Cell::columnIndex).toSet()
								if (cellsFoundInColList.size == 1) {
									groupTypeName = "Locked"
									val colCells = board.getHousesColumns()[cellsFoundInColList.elementAt(0)].cells
									regionCells.addAll(colCells)
									colCells
										.filter { it.value == 0 }
										.filter { it !in cellsFound }
										.filter { it !in cellsToCheck }
										.forEach(cellsToCheck::add)
									houseAdr = "($houseAdr,${HouseTypes.COL.houseAdr(colCells[0])})"
								}

							}
						}
					}

					// get actions
					val removeCellsMap = mutableMapOf<Int, MutableList<Cell>>()
					for (cell in cellsToCheck) {
						val candidates = cell.centralMarks.marksValues.filter { it in groupCombination }
						for (candidate in candidates) {
							val removeCells = removeCellsMap.getOrDefault(candidate, mutableListOf())
							removeCells.add(cell)
							removeCellsMap[candidate] = removeCells
						}
					}
					// user action needed?
					if (removeCellsMap.isNotEmpty()) {
						var msg = "$groupTypeName ${groupSizeNames[groupSize]}: " +
							"${groupCombination.joinToString(",", "{", "}")} in $houseAdr / ${getCellAdrList(cellsFound)}\n"
						for ((key, value) in removeCellsMap.toSortedMap()) {
							msg += "-> remove $key from ${getCellAdrList(value)}\n"
						}
						msgList.add(msg)
						cellsToHighlight[HintHighlight.REGION] = regionCells.toList()
						cellsToHighlight[HintHighlight.CAUSE] = cellsFound.toList()
						cellsToHighlight[HintHighlight.TARGET] = removeCellsMap.values.flatten()
						return true
					}
				}
			}
		}

		msgList.add("Check for naked/locked ${groupSizeNames[groupSize]}s done")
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

		val groupName = "Hidden ${groupSizeNames[groupSize]}"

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
						var msg = "$groupName: {${groupCombination.joinToString(",")}}" +
							" in ${houseType.houseAdr(houseCells.cells[0])} / ${getCellAdrList(cellsFound)}\n"
						removeCellsMap.forEach { (number, cells) ->
							msg += "-> remove $number from ${getCellAdrList(cells)}\n"
						}
						msgList.add(msg)

						cellsToHighlight[HintHighlight.REGION] = houseCells.cells.toList()
						cellsToHighlight[HintHighlight.CAUSE] = cellsFound.toList()
						cellsToHighlight[HintHighlight.TARGET] = removeCellsMap.values.flatten()
						return true
					}
				}
			}
		}

		msgList.add("Check for ${groupName}s done")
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

		val groupTypeName = "Pointing" // ...Pair/Triple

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
				// all cells in the same row?
				if (cells.map(Cell::rowIndex).toSet().size == 1) {
					val cellsToWorkOn = cells[0].row!!.cells
						.filter { it !in cells }
						.filter { it.value == 0 }
						.filter { it.centralMarks.hasNumber(number) }
					if (cellsToWorkOn.isNotEmpty()) {
						regionCells.addAll(cells[0].row!!.cells)
						var msg = ""
						msg += "$groupTypeName ${groupSizeNames[cells.size]}: "
						msg += "$number in ${houseType.houseAdr(cells[0])}"
						msg += "/ ${HouseTypes.ROW.houseAdr(cells[0])}"
						msg += "/ ${getCellAdrList(cells)}\n"
						msg += "-> remove $number from ${getCellAdrList(cellsToWorkOn)}"
						msgList.add(msg)
						cellsToHighlight[HintHighlight.REGION] = regionCells.toList()
						cellsToHighlight[HintHighlight.CAUSE] = cells
						cellsToHighlight[HintHighlight.TARGET] = cellsToWorkOn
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
						var msg = ""
						msg += "$groupTypeName ${groupSizeNames[cells.size]}:"
						msg += " $number in ${houseType.houseAdr(cells[0])}"
						msg += " / ${HouseTypes.COL.houseAdr(cells[0])}"
						msg += " / ${getCellAdrList(cells)}\n"
						msg += "-> remove $number from ${getCellAdrList(cellsToWorkOn)}"
						msgList.add(msg)
						cellsToHighlight[HintHighlight.REGION] = regionCells.toList()
						cellsToHighlight[HintHighlight.CAUSE] = cells
						cellsToHighlight[HintHighlight.TARGET] = cellsToWorkOn
						return true
					}
				}
			}
		}

		msgList.add("Check for pointed pairs / triples done")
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

		val groupTypeName = "Claiming" // ...Pair/Triple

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

						if (cellsToWorkOn.isNotEmpty()) {
							regionCells.addAll(cells[0].sector!!.cells)
							var msg = ""
							msg += "$groupTypeName ${groupSizeNames[cells.size]}:"
							msg += " $number in ${HouseTypes.BOX.houseAdr(cells[0])}"
							msg += " / ${houseType.houseAdr(cells[0])}"
							msg += " / ${getCellAdrList(cells)}\n"
							msg += "-> remove $number from ${getCellAdrList(cellsToWorkOn)}"
							msgList.add(msg)
							cellsToHighlight[HintHighlight.REGION] = regionCells.toList()
							cellsToHighlight[HintHighlight.CAUSE] = cells
							cellsToHighlight[HintHighlight.TARGET] = cellsToWorkOn
							return true
						}
					}
				}
			}
		}

		msgList.add("Check for claiming pairs / triples done")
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

		val groupTypeNameBase = "X-Wing" // ... _R/_C  ... row / column
		val cells = board.cells
		var rowWing = true // rowWing vs. colWing
		var groupTypeName = ""

		fun getCell(baseSetLine: Int, coverSetLine: Int): Cell {
			return if (rowWing)
				cells[baseSetLine][coverSetLine]
			else
				cells[coverSetLine][baseSetLine]
		}

		forLineWing@ for (lineWing in listOf("ROW", "COL")) {
			if (lineWing == "ROW") {
				rowWing = true
				groupTypeName = "${groupTypeNameBase}_R"
			} else {
				rowWing = false
				groupTypeName = "${groupTypeNameBase}_C"
			}

			forCandidate@ for (candidate in 1..9) {
				//println("$groupTypeName c=$candidate")

				forBaseSetLineOne@ for (baseSetLineOne in 0..<boardSize) {
					// search in baseSetLineOne for cells with the candidate
					//println("$groupTypeName $candidate $baseSetLineOne")
					val coverSetLineList = mutableListOf<Int>()
					for (coverSetLine in 0..<boardSize) {
						val cell = getCell(baseSetLineOne, coverSetLine)
						if (cell.value > 0) continue // cell has already a value -> next coverSetLine
						if (cell.centralMarks.hasNumber(candidate)) coverSetLineList.add(coverSetLine)
					}
					//println("$groupTypeName $candidate $baseSetLineOne $coverSetLineList")
					if (coverSetLineList.size != 2) continue@forBaseSetLineOne
					// baseSetLineOne has only two cells with this candidate
					//println("$groupTypeName c=$candidate ml1=$baseSetLineOne clx=$coverSetLineList")
					forBaseSetLineTwo@ for (baseSetLineTwo in (baseSetLineOne + 1)..<boardSize) {
						//println("$groupTypeName c=$candidate bl1=$baseSetLineOne bl2=$baseSetLineTwo cll=$coverSetLineList")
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
						//println("$groupTypeName c=$candidate bl1=$baseSetLineOne bl2=$baseSetLineTwo  cll=$coverSetLineList -> baseSetLineTwo found")
						val wingCells = mutableListOf<Cell>()
						wingCells.add(getCell(baseSetLineOne, coverSetLineList[0]))
						wingCells.add(getCell(baseSetLineOne, coverSetLineList[1]))
						wingCells.add(getCell(baseSetLineTwo, coverSetLineList[0]))
						wingCells.add(getCell(baseSetLineTwo, coverSetLineList[1]))
						//println("$groupTypeName $candidate cells: ${getCellAdrList(wingCells)}")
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
								//println("$groupTypeName $candidate cellsToWorkOn: ${getCellAdr(cell)}")
								//println("$groupTypeName $candidate cellsToWorkOn: ${getCellAdrList(cellsToWorkOn)}")
							}
						}
						if (cellsToWorkOn.isEmpty()) continue@forBaseSetLineTwo
						var msg = ""
						msg += "$groupTypeName: $candidate in ${getCellAdrList(wingCells)}\n"
						cellsToWorkOn.forEach { entry ->
							msg += "-> remove $candidate from ${getCellAdrList(entry.value)}\n"
						}
						msgList.add(msg)

						val baseCells = hashSetOf<Cell>()
						wingCells.forEach {
							baseCells.addAll(it.row?.cells.orEmpty())
							baseCells.addAll(it.column?.cells.orEmpty())
						}
						cellsToHighlight[HintHighlight.REGION] = baseCells.toList()
						cellsToHighlight[HintHighlight.CAUSE] = wingCells
						cellsToHighlight[HintHighlight.TARGET] = cellsToWorkOn.values.flatten()
						return true
					}
				}
			}
		}

		msgList.add("Check for $groupTypeName done")
		return false
	}

	private fun checkForYWing(): Boolean {

		/** Y-Wing
		 *
		 * the central cell is named 'pivot' or 'hinge'
		 * thw wing cells are named 'pincer' or 'wing'
		 *
		 * all cell must have two candidate
		 *
		 * the pivot cell contains the candidates A and B
		 *
		 * the wing cells contains the candidates
		 * 		- wingA: A and C
		 * 		- wingB: B and C
		 *
		 * Steps:
		 * 	- create a list with all cells with two candidates
		 * 	- loop over the list for the pivot cell
		 * 	- search in the list the wing cell A with candidate A
		 * 	- get candidate C from wing cell A
		 * 	- search in the list the wing cell B with candidate B and C
		 * 	- create a list with cells which are seen by wing cell A and B
		 * 	- filter the list, not pivot, not wings, must contain candidate `false`
		 * 	- if list is not empty then we have found an y-wing with work to do
		 *
		 */

		val cells = board.cells

		// create a list with all cells with two candidates
		val cellsWithTwoCandidates = mutableListOf<Cell>()
		cells.forEachForEach { cell ->
			if (cell.value == 0 && cell.centralMarks.marksValues.size == 2) {
				cellsWithTwoCandidates.add(cell)
			}
		}

		// if more then 2 cell found start with search for an y-wing
		var candidateA: Int
		var candidateB: Int
		var candidateC: Int
		if (cellsWithTwoCandidates.size > 2) {
			for (pivotCell in cellsWithTwoCandidates) {
				candidateA = pivotCell.centralMarks.marksValues[0]
				candidateB = pivotCell.centralMarks.marksValues[1]
				// search for first pincer cell with A
				forWingCellA@ for (wingCellA in cellsWithTwoCandidates) {
					if (wingCellA == pivotCell) continue@forWingCellA
					if (!(wingCellA.centralMarks.hasNumber(candidateA))) continue@forWingCellA
					if (wingCellA.centralMarks.hasNumber(candidateB)) continue@forWingCellA
					// check if wing A is visible for pivot
					if (!((pivotCell.rowIndex == wingCellA.rowIndex) ||
							(pivotCell.columnIndex == wingCellA.columnIndex) ||
							(pivotCell.sectorIndex == wingCellA.sectorIndex))
					) continue@forWingCellA
					candidateC = (wingCellA.centralMarks.marksValues.filter { it != candidateA })[0]
					// search for the second wing cell with B and C
					forWingCellB@ for (wingCellB in cellsWithTwoCandidates) {
						if (wingCellB == pivotCell) continue@forWingCellB
						if (wingCellB == wingCellA) continue@forWingCellB
						if (!(wingCellB.centralMarks.hasNumber(candidateB))) continue@forWingCellB
						if (!(wingCellB.centralMarks.hasNumber(candidateC))) continue@forWingCellB
						// check if wing B is visible for pivot
						if (!((pivotCell.rowIndex == wingCellB.rowIndex) ||
								(pivotCell.columnIndex == wingCellB.columnIndex) ||
								(pivotCell.sectorIndex == wingCellB.sectorIndex))
						) continue@forWingCellA
						// Y-Wing found
						// search for cells to work on for C witch can be removed
						var visibleCells = mutableListOf<Cell>()
						var visibleCellsWingA = mutableListOf<Cell>()
						visibleCellsWingA.addAll(wingCellA.row!!.cells.toList())
						visibleCellsWingA.addAll(wingCellA.column!!.cells.toList())
						visibleCellsWingA.addAll(wingCellA.sector!!.cells.toList())
						visibleCells.addAll(visibleCellsWingA)
						visibleCellsWingA = visibleCellsWingA
							.filterNot { it in listOf(wingCellA, wingCellB) }
							.filter { it.value < 1 }
							.filter { it.centralMarks.hasNumber(candidateC) }
							.toSet()
							.toMutableList()
						var visibleCellsWingB = mutableListOf<Cell>()
						visibleCellsWingB.addAll(wingCellB.row!!.cells.toList())
						visibleCellsWingB.addAll(wingCellB.column!!.cells.toList())
						visibleCellsWingB.addAll(wingCellB.sector!!.cells.toList())
						visibleCells = visibleCells.intersect(visibleCellsWingB).toMutableList()
						visibleCellsWingB = visibleCellsWingB
							.filterNot { it in listOf(wingCellA, wingCellB) }
							.filter { it.value < 1 }
							.filter { it.centralMarks.hasNumber(candidateC) }
							.toSet()
							.toMutableList()
						// create one list from visibleCellsWingA and visibleCellsWingB
						val cellsToWorkOn = visibleCellsWingA.intersect(visibleCellsWingB).toList()
						if (cellsToWorkOn.isEmpty()) continue@forWingCellB
						// we have found an y-wing with work to do
						val candidatesPivot = "{$candidateA,$candidateB}"
						val candidatesWingA = "{$candidateA,$candidateC}"
						val candidatesWingB = "{$candidateB,$candidateC}"
						var msg = ""
						msg += "Y-Wing: pivot = ${getCellAdr(pivotCell)} with $candidatesPivot\n"
						msg += "     wing = ${getCellAdr(wingCellA)} with $candidatesWingA\n"
						msg += "     wing = ${getCellAdr(wingCellB)} with $candidatesWingB\n"
						msg += "-> remove $candidateC from ${getCellAdrList(cellsToWorkOn)}\n"
						msgList.add(msg)

						cellsToHighlight[HintHighlight.REGION] = visibleCells
						cellsToHighlight[HintHighlight.CAUSE] = listOf(wingCellB, wingCellA, pivotCell)
						cellsToHighlight[HintHighlight.TARGET] = cellsToWorkOn
						return true
					}
				}
			}
		}
		msgList.add("Check for Y-Wing done")
		return false
	}

	/**
	 * Helper
	 */

	private fun getCellAdr(cell: Cell): String = "r${cell.rowIndex + 1}c${cell.columnIndex + 1}"

	private fun getCellAdrList(cells: List<Cell>): String {
		val cellAdrList = ArrayList<String>()
		cells.forEach { cellAdrList.add(getCellAdr(it)) }
		return cellAdrList.joinToString(",", "[", "]")
	}

	/*
	private fun getCellAdrList(cell: Cell): String {
		return getCellAdrList(listOf(cell))
	}
	*/


	//infix fun <T> List<T>.equalsIgnoreOrder(other: List<T>) = this.size == other.size && this.toSet() == other.toSet()

	/*
	private fun factorial(n: Int): Long {
		var f: Long = 1
		for (i in 1..n) { f *= i.toLong() }
		return f
	}
	*/

	/*
	private fun combinationCount(n: Int,r:Int): Int {
		// combination count =  n! / r! * (n-r)!
		val nf = factorial(n)
		val rf = factorial(r)
		val nrf = factorial(n-r)
		val c = (nf / (rf * nrf)).toInt()
		return c
	}
	*/

	private fun <T> combinations(pool: List<T>, length: Int): Sequence<List<T>> = sequence {

		if (pool.size < length) error("pool size must be >= length")
		if (length !in listOf(2, 3, 4)) error("length must be 2, 3 or 4")

		when (length) {
			2 -> {
				for (i in 0..<pool.size - 1)
					for (j in i + 1..<pool.size)
						yield(listOf(pool[i], pool[j]))

			}

			3 -> {
				for (i in 0..<pool.size - 2)
					for (j in i + 1..<pool.size - 1)
						for (k in j + 1..<pool.size)
							yield(listOf(pool[i], pool[j], pool[k]))
			}

			4 -> {
				for (i in 0..<pool.size - 3)
					for (j in i + 1..<pool.size - 2)
						for (k in j + 1..<pool.size - 1)
							for (l in k + 1..<pool.size)
								yield(listOf(pool[i], pool[j], pool[k], pool[l]))
			}
		}
	}


	/**
	 * Tests
	 */

/*
	fun testGroupCollection() {

		val cells = board.cells

		//val cell = cells[row][col]

		val sCells = listOf<Cell>(cells[0][0],cells[4][4],cells[8][8])

		for (cell in sCells) {

			println("cell = ${getCellAdr(cell.rowIndex,cell.columnIndex)}")

			val rowCells = cell.row
			var rowCellsTxt = "rowCells = "
			for (c in rowCells!!.cells) {
				rowCellsTxt += 	" r" + (c.rowIndex + 1) + "c" + (c.columnIndex + 1) + " "
			}
			println(rowCellsTxt)
			// Assumed: rowCells =  R1C1  R1C2  R1C3  R1C4  R1C5  R1C6  R1C7  R1C8  R1C9
			// Output:  rowCells =  R1C3  R2C3  R3C3  R4C3  R5C3  R6C3  R7C3  R8C3  R9C3

			val colCells = cell.column
			var colCellsTxt = "colCells = "
			for (c in colCells!!.cells) {
				colCellsTxt += 	" r" + (c.rowIndex + 1) + "c" + (c.columnIndex + 1) + " "
			}
			println(colCellsTxt)
			// Assumed: colCells =  R1C3  R2C3  R3C3  R4C3  R5C3  R6C3  R7C3  R8C3  R9C3
			// Output:  colCells =  R1C1  R1C2  R1C3  R1C4  R1C5  R1C6  R1C7  R1C8  R1C9

			val boxCells = cell.sector
			var boxCellsTxt = "boxCells = "
			for (c in boxCells!!.cells) {
				boxCellsTxt += 	" r" + (c.rowIndex + 1) + "c" + (c.columnIndex + 1) + " "
			}
			println(boxCellsTxt)
			// Assumed: boxCells =  R1C1  R1C2  R1C3  R2C1  R2C2  R2C3  R3C1  R3C2  R3C3
			// Output:  boxCells =  R1C1  R1C2  R1C3  R2C1  R2C2  R2C3  R3C1  R3C2  R3C3

		}

		for (houseType in HouseTypes.entries){
			val houseCellsArray = when (houseType) {
				HouseTypes.ROW -> { board.getHousesRows() }
				HouseTypes.COL -> { board.getHousesColumns() }
				HouseTypes.BOX -> { board.getHousesSectors() }
			}
			for (houseCells in houseCellsArray) {
				val cell = houseCells.cells[0]
				println("$houseType  ${houseType.houseAdr(cell)}")
			}
		}

		return
	}
*/

/*
	fun testHouseTypes() {
		val cells = mutableListOf<Cell>()
		cells.add(board.cells[0][0])
		cells.add(board.cells[4][1])
		cells.add(board.cells[8][2])
		cells.add(board.cells[8][8])

		for (houseType in HouseTypes.entries) {
			println("$houseType  ${houseType.value}  ${houseType.ordinal}  "+
				    "$houseType  ${houseType.houseName()}")
			for (c in cells) {
				println("\t" +
					"${getCellAdr(c.rowIndex,c.columnIndex)}  " +
					"${houseType.houseNbr(c)}  " +
					"${houseType.houseAdr(c)}  "
				)
			}
		}
	}
*/

}
