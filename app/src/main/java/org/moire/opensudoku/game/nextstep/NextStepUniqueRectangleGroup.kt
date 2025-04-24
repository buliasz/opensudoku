/*
 * This file is part of Open Sudoku - an open-source Sudoku game.
 * Copyright (C) 2009-2025 by Open Sudoku authors.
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

import android.content.Context
import org.moire.opensudoku.R
import org.moire.opensudoku.game.Cell
import org.moire.opensudoku.game.HintHighlight
import org.moire.opensudoku.game.SudokuBoard

//TODO: remove translation block unique rectangle text resources

/** Strategy: Unique Rectangle Group
 *
 * The strategies in the group "Unique Rectangle" (UR) are based on four cells.
 * These cells are located in exactly two row, two columns and two boxes.
 * All four cells have the same two candidates A and B. (pure BVC/UR-Cells with UR-Pair)
 *
 * 			AB - AB
 * 		    |    |
 * 		    AB - AB
 *
 * This situation will lead into a puzzle with more than on solutions. (deadly pattern)
 * Due too the fact that we are dealing with puzzles with only one solution, we can use this
 * condition as a base for the strategies in this group.
 *
 * For all strategies there must be at least ONE PURE BVC of the four UR-Cells with only two
 * candidates (UR-Pair).
 *
 * The strategy package 'Unique Rectangle Group' contains the following strategies:
 *
 *  - Unique Rectangle Type 1
 *  - Unique Rectangle Type 2
 *  - Unique Rectangle Type 4
 *  - Unique Rectangle Type 5 / 5+
 *  - Unique Rectangle Type 6
 *  - Unique Rectangle Type 7
 *  - ...
 *
 */
open class NextStepUniqueRectangleGroup(
	private val context: Context,
	private val board: SudokuBoard,
	private val hintLevel: HintLevels ): NextStep() {

	override  fun search(): Boolean {
		// This methode is not implemented in this class!
		return false
	}


	/** Strategy: Unique Rectangle Type 1 | 2 | 5 | 4 | 6 | 7
	 *
	 *
	 *  - UR-Cells = list of the four corner cells of the Unique Rectangle
	 *  			  => they always arranged in
	 *  					- 2 rows
	 *  					- 2 columns
	 *  					- 2 blocks
	 *  			  => they must contain the 2 UR candidates (UR-Pair)
	 *  			  => at least one of the four UR cells must contain only the UR-Pair
	 *  - nonPureCells = list of cells with one or more additional candidates
	 *  - AB = UR-Pair
	 *  - X  = one or more additional candidates
	 *  - x  = only one additional candidate
	 *
	 *
	 * ** Unique Rectangle Type 1  ... 3 pure cells plus 1 cell with UR-Pair
	 *    (UNIQUE CORNER)              and additional candidates
	 *
	 * 		AB - AB+X     	AB - AB    	   AB --- AB      AB+X - AB
	 * 		|    |          |    |         |      |       |      |
	 * 		AB - AB         AB - AB+X      AB+X - AB      AB --- AB
	 *
	 * 	 Action: If there are only one additional candidate then
	 * 	            this candidate is the solution value for the cell AB+X
	 * 	            BUT!
	 * 	            To make the handling in code easier for other types,
	 * 	            we use the two step approach. First remove the candidates
	 * 	            and then handle the "Naked Single"
	 * 	         else
	 * 	            the candidates AB can be removed from cells AB+X
	 * 	Messages:
	 *
	 *  	"Unique Rectangle Type 1"
	 *  	" ⊞ UR-Pair ➠ {6,9}"
	 *  	" ⊞ UR-Cells ➠ [ r4c2,r4c5,r6c2,r6c5 ]"
	 *  	" ⊞ Extra-Candidates ➠ {1,3}"
	 *  	" ⊞ Extra-Cells ➠ [ r4c2 ]"
	 * 		" ✎ remove candidates {6,9} from [ r4c2 ]"
	 *
	 *
	 * ** Unique Rectangle Type 2  ... 2 pure cells plus 2 cells with UR-Pair
	 *    (UNIQUE SIDE)                and 1 additional candidates
	 *                                 and these cells are in 1 row or 1 column
	 *
	 * 		AB+x - AB+x		AB --- AB		AB+x - AB		AB - AB+x
	 *      |      |		|      |		|      |		|    |
	 *  	AB --- AB		AB+x - AB+x		AB+x - AB		AB - AB+x
	 *
	 * 	 Action: In all cells seen by the two cells with the additional candidate,
	 * 	         the additional candidate can be removed.
	 *
	 * 	Messages:
	 *
	 *  	"Unique Rectangle Type 2"
	 *  	" ⊞ UR-Pair ➠ {4,6}"
	 *  	" ⊞ UR-Cells ➠ [ r6c1,r6c3,r8c1,r8c3 ]"
	 *  	" ⊞ Extra-Candidate ➠ {3}"
	 *  	" ⊞ Extra-Cells ➠ [ r8c1,r8c3 ]"
	 * 		" ✎ remove candidate {3} from [ r8c2,r8c4,r7c2,r7c3 ]"
	 *
	 *
	 * ** Unique Rectangle Type 5  ... 2 pure cells plus 2 cells with UR-Pair
	 *    (UNIQUE DIAGONAL)            and 1 additional candidates
	 *                                 and the cells are diagonal
	 *
	 * 		AB+x - AB		AB --- AB+x
	 *      |      |		|      |
	 *      AB --- AB+x		AB+x - AB
	 *
	 * 	 Action: In all cells seen by the two cells with the additional candidate,
	 * 	         the additional candidate can be removed.
	 *
	 * 	Messages:
	 *
	 *  	"Unique Rectangle Type 5"
	 *  	" ⊞ UR-Pair ➠ {1,4}"
	 *  	" ⊞ UR-Cells ➠ [ r1c4,r1c6,r9c4,r9c6 ]"
	 *  	" ⊞ Extra-Candidate ➠ {9}"
	 *  	" ⊞ Extra-Cells ➠ [ r1c4,r9c6 ]"
	 * 		" ✎ remove candidate {9} from [ r7c4 ]"
	 *
	 *
	 * ** Unique Rectangle Type 5+  ... 1 pure cells plus 3 cells with UR-Pair
	 *    (UNIQUE DIAGONAL)             and 1 additional candidates
	 *
	 * 		AB+x - AB+x		AB+x - AB+x		AB --- AB+x		AB+x - AB
	 *      |      |		|      |		|      |		|      |
	 *  	AB+x - AB		AB --- AB+x		AB+x - AB+x		AB+x - AB+x
	 *
	 * 	 Action: In all cells seen by the two cells with the additional candidate,
	 * 	         the additional candidate can be removed.
	 *
	 * 	Messages:
	 *
	 *  	"Unique Rectangle Type 5+"
	 *  	" ⊞ UR-Pair ➠ {1,6}"
	 *  	" ⊞ UR-Cells ➠ [ r3c7,r2c9,r5c7,r5c9 ]"
	 *  	" ⊞ Extra-Candidate ➠ {3}"
	 *  	" ⊞ Extra-Cells ➠ [ r2c7,r2c9,r5c9 ]"
	 * 		" ✎ remove candidate {3} from [ r1c9 ]"
	 *
	 *
	 * ** Unique Rectangle Type 4  ... 2 pure cells plus 2 cells with UR-Pair
	 *    (UNIQUE SUBSET)              and additional candidates in each extra cells
	 *                                  and both extra cells are in the same row or same column
	 *                                  and one of the UR candidates are candidate in the cells
	 *                                  seen by the extra cells
	 *                                  and the other UR candidate are not candidate in the cells
	 *                                  seen by the extra cells
	 *
	 * 		AB+X - AB+Y		AB+X - AB
	 *      |      |		|	   |
	 *  	AB --- AB		AB+Y - AB
	 *
	 * 	 Action: The UR candidates who are present as a candidate in the cells seen by the
	 * 	 		 extra cells, can be removed from the extra cells.
	 *
	 * 	Messages:
	 *
	 *  	"Unique Rectangle Type 4"
	 *  	" ⊞ UR-Pair ➠ {1,6}"
	 *  	" ⊞ UR-Cells ➠ [ r4c3,r4c5,r5c3,r5c5 ]"
	 *  	" ⊞ Extra-Candidates ➠ {9,8}"
	 *  	" ⊞ Extra-Cells ➠ [ r4c3,r5c3 ]"
	 * 		" ✎ remove candidate {6} from [ r4c3,r5c3 ]"
	 *
	 *
	 * ** Unique Rectangle Type 6  ... 2 pure UR cells and 2 non-pure UR cells
	 *    (UNIQUE CORNER)              the 2 pure UR cells are arranged diagonally
	 *    							   the UR candidates are A and B
	 *    							   the 2 non-pure UR cells can contain different additional
	 *    							   candidates
	 *
	 * 		AB --- AB+X		AB+X - AB
	 *      |      |		|	   |
	 *  	AB+Y - AB		AB --- AB+Y
	 *
	 * 									check that UR candidate A not appear in the rows and columns
	 * 									of both pure UR cells, except for the non-pure UR cells
	 * 									(i.e. all UR cells) -> restrictedURCandidate -> this candidate
	 * 									is restricted to the UR cells
	 * 									check that UR candidate B does appear outside in the row or
	 * 									column of each pure UR cell, except for the non-pure UR cells
	 * 									(i.e. all UR cells) -> nonRestrictedURCandidate
	 *
	 *									if yes, then
	 * 										- UR candidate A (restricted) can be removed from the
	 * 									      non-pure UR Cells
	 * 										- UR candidate B (non restricted)can be removed from
	 * 									  	  the pure UR Cells
	 *
	 *									if not, perform the check using reversed UR candidates,
	 *										B-A instead of A-B
	 *
	 * 	 Action: UR restrictedURCandidate can be removed from the non-pure UR Cells and
	 * 	 		 nonRestrictedURCandidate can be removed from the pure UR Cells
	 *
	 * 	Messages:
	 *
	 *  	"Unique Rectangle Type 6"
	 *  	" ⊞ UR-Pair ➠ {2,3}"
	 *  	" ⊞ UR-Cells ➠ [ r4c7,r4c9,r9c7,r9c9 ]"
	 *  	" ⊞ Extra-Candidates ➠ {}"
	 *  	" ⊞ Extra-Cells ➠ []"
	 * 		" ✎ remove candidate {2} from [ r4c7,r9c9 ]"
	 * 		" ✎ remove candidate {3} from [ r4c9,r9c7 ]"
	 *
	 *
	 * ** Unique Rectangle Type 7  ... 1 pure UR cell and in the opposite diagonal corner a non-pure
	 *    (HIDDEN RECTANGLE)           cell (extra cell), the other two cells should be non-pure cells
	 *                                 OR
	 *                                 2 pure UR cells in the opposite diagonal corner and two
	 *                                 non-pure cell
	 *                                 in both cases the additional candidates in the non-pure
	 *                                 cells must not be the same
	 *
	 * 		AB --- AB+X		AB --- AB+X
	 *      |      |		|	   |
	 *  	AB+Y - AB+Z		AB+Y - AB
	 *
	 *                                 do the check for type 7 for each combination of pure UR cell
	 *                                 and the cell in the opposite diagonal corner
	 *
	 * 								   		AB -> AB+Z
	 * 								   		AB -> AB
	 *
	 * 								   check if only one of the two UR candidates appears in either
	 * 								   the row or column of cell in the opposite diagonal corner,
	 * 								   excluding the ur cells
	 *								   the candidates that appears in row or column can be
	 *								   eliminated from the cell
	 *
	 * 	 Action: The UR candidates who are present in other cells of the row or column of the
	 * 	         cell in the opposite diagonal corner of the pure UR cell, can be removed
	 * 	         from this cell
	 *
	 * 	Messages:
	 *
	 *  	"Unique Rectangle Type 7"
	 *  	" ⊞ UR-Pair ➠ {2,3}"
	 *  	" ⊞ UR-Cells ➠ [ r4c7,r4c9,r9c7,r9c9 ]"
	 *  	" ⊞ Extra-Candidates ➠ {}"
	 *  	" ⊞ Extra-Cells ➠ [ r4c9 ]"
	 * 		" ✎ remove candidate {2} from [ r4c9 ]"
	 *
	 *
	 */
	protected fun checkForUniqueRectangle125467(): Boolean {

		var strategyName = context.getString(R.string.hint_strategy_unique_rectangle_type_n,"?")

		// create a list with all Bi-Values of the board
		var allBiValues = mutableListOf<List<Int>>()
		forRow@ for ( row in board.getHousesRows()) {
			forCellInRow@ for (cell in row.cells) {
				if (cell.value != 0) continue@forCellInRow // only empty cells
				if (cell.centralMarks.marksValues.size != 2) continue@forCellInRow // must have two candidates
				allBiValues.add(cell.centralMarks.marksValues)
			}
		}
		allBiValues = allBiValues.toSet().toList() as MutableList

		// check for each Bi-Value (UR-Candidates)
		forURCandidates@ for ( urCandidates in allBiValues ) {
			val urCellCombinations = generateAllURCellsCombination(urCandidates)

			// check each combination
			forCombination@ for ( urCells in urCellCombinations ) {
				if (!urCellsCombinationAreValid(urCandidates, urCells)) continue@forCombination

				// check the count of additional candidates
				val urCellsExtraCandidatesMap = mutableMapOf<Cell, List<Int>>()
				val urExtraCandidateCellsMap = mutableMapOf<Int, MutableList<Cell>>()
				for (urCell in urCells) {
					val cellExtraCandidates = urCell.centralMarks.marksValues
						.filter { it !in urCandidates }
					if (cellExtraCandidates.isNotEmpty()) {
						urCellsExtraCandidatesMap[urCell] = cellExtraCandidates
						for (extraCandidate in cellExtraCandidates) {
							val mapEntryCells = urExtraCandidateCellsMap.getOrDefault(
								extraCandidate,
								mutableListOf()
							)
							mapEntryCells.add(urCell)
							urExtraCandidateCellsMap[extraCandidate] = mapEntryCells
						}
					}
				}

				// check for unique rectangle
				var urTypeFound = ""
				var extraCells = listOf<Cell>()
				var extraCandidates = listOf<Int>()
				val actionCandidateCellsMap = mutableMapOf<Int, MutableList<Cell>>()

				// check each type by himself to avoid problem !

				// check for Type 1
				if (urTypeFound.isEmpty()) {
					if (urCellsExtraCandidatesMap.size == 1) {
						// one cell with extra candidates
						urTypeFound = "1"
						extraCells = urCellsExtraCandidatesMap.keys.toList()
						extraCandidates = urCellsExtraCandidatesMap[extraCells.first()]!!
						actionCandidateCellsMap[urCandidates[0]] = extraCells as MutableList
						actionCandidateCellsMap[urCandidates[1]] = extraCells
					}
				}

				// check for Type 2
				if (urTypeFound.isEmpty()) {
					if (urExtraCandidateCellsMap.size == 1) {
						// only one extra candidate
						extraCandidates = urExtraCandidateCellsMap.keys.toList()
						extraCells = urExtraCandidateCellsMap[extraCandidates.first()]!!
						if (extraCells.size == 2) {
							// extra candidate in only two cells
							if ((extraCells[0].rowIndex == extraCells[1].rowIndex)
								|| (extraCells[0].columnIndex == extraCells[1].columnIndex)
							) {
								// both cells are in one row or one column
								// UR Type 2 found
								// cells seen by extraCells, without extraCells
								val actionCells = getUnsolvedCellsSeenByAll(extraCells)
									.filter { cell -> cell.centralMarks.hasNumber(extraCandidates.first()) }
								if (actionCells.isNotEmpty()) {
									// UR Type 2 with action found
									urTypeFound = "2"
									for (candidate in extraCandidates) {
										actionCandidateCellsMap[candidate] =
											actionCells as MutableList
									}
								}
							}
						}
					}
				}

				// check for Type 5
				if (urTypeFound.isEmpty()) {
					if (urExtraCandidateCellsMap.size == 1) {
						// only one extra candidate
						extraCandidates = urExtraCandidateCellsMap.keys.toList()
						extraCells = urExtraCandidateCellsMap[extraCandidates.first()]!!
						if (extraCells.size == 2) {
							// extra candidate in only two cells
							if ((extraCells[0].rowIndex != extraCells[1].rowIndex)
								&& (extraCells[0].columnIndex != extraCells[1].columnIndex)
							) {
								// both cells are diagonal, not in the same row or column
								// UR Type 5 found
								// cells seen by extraCells, without extraCells
								val actionCells = getUnsolvedCellsSeenByAll(extraCells)
									.filter { cell -> cell.centralMarks.hasNumber(extraCandidates.first()) }
								if (actionCells.isNotEmpty()) {
									// UR Type 5 with action found
									urTypeFound = "5"
									for (candidate in extraCandidates) {
										actionCandidateCellsMap[candidate] =
											actionCells as MutableList
									}
								}
							}
						}
					}
				}

				// check for Type 5+
				if (urTypeFound.isEmpty()) {
					if (urExtraCandidateCellsMap.size == 1) {
						// only one extra candidate
						extraCandidates = urExtraCandidateCellsMap.keys.toList()
						extraCells = urExtraCandidateCellsMap[extraCandidates.first()]!!
						if (extraCells.size == 3) {
							// extra candidate in three cells
							// three cells + one pure cell -> must be Type 5+
							// UR Type 5+ found
							// cells seen by extraCells, without extraCells
							val actionCells = getUnsolvedCellsSeenByAll(extraCells)
								.filter { cell -> cell.centralMarks.hasNumber(extraCandidates.first()) }
							if (actionCells.isNotEmpty()) {
								// UR Type 5+ with action found
								urTypeFound = "5+"
								for (candidate in extraCandidates) {
									actionCandidateCellsMap[candidate] =
										actionCells as MutableList
								}
							}
						}
					}
				}

				// check for Type 4
				// (this check should be the last check , because it destroys the UR base)
				if (urTypeFound.isEmpty()) {
					if (urExtraCandidateCellsMap.size > 1) {
						// more than one extra candidate
						if (urCellsExtraCandidatesMap.size == 2) {
							// only two cells with extra candidates
							extraCells = urCellsExtraCandidatesMap.keys.toList()
							extraCandidates = urExtraCandidateCellsMap.keys.toList()
							if ((extraCells[0].rowIndex == extraCells[1].rowIndex)
								|| (extraCells[0].columnIndex == extraCells[1].columnIndex)
							) {
								// both cells are in one row or one column
								val cellsSeenByExtraCells = getUnsolvedCellsSeenByAll(extraCells)
								val urCandidatesSeen = cellsSeenByExtraCells
									.map { it.centralMarks.marksValues }
									.flatten().toSet().toList()
									.filter { it in urCandidates }
									.toList()
								if (urCandidatesSeen.size == 1) {
									// only one UR candidates was seen by the extra cells
									// UR Type 4 with action found
									urTypeFound = "4"
									actionCandidateCellsMap[urCandidatesSeen.first()] = extraCells as MutableList
								}
							}
						}
					}
				}

				// check for Type 6
				if (urTypeFound.isEmpty()) {
					val pureURCells =
						urCells.filter { it.centralMarks.marksValues.size == 2 }.toList()
					if (pureURCells.size == 2
							&& pureURCells[0].rowIndex != pureURCells[1].rowIndex
							&& pureURCells[0].columnIndex != pureURCells[1].columnIndex) {
						// two diagonal pure UR cells
						val nonPureURCells =
							urCells.filter { it !in pureURCells }.toList()
						forRestrictedURCandidate@ for (restrictedURCandidate in urCandidates) {
							val nonRestrictedURCandidate = urCandidates
								.filter{ it != restrictedURCandidate}
								.toList().first()
							forRestrictedCheck@ for (urCell in urCells) {
								val outsideCells = urCell.row!!.cells
									.plus(urCell.column!!.cells)
									.filter { it.value == 0 }
									.filter { it !in urCells }
									.toList()
								var cntCells = outsideCells
									.filter { it.centralMarks.hasNumber(restrictedURCandidate) }
									.size
								if (cntCells > 0) continue@forRestrictedURCandidate
								cntCells = outsideCells
									.filter { it.centralMarks.hasNumber(nonRestrictedURCandidate) }
									.size
								if (cntCells == 0) continue@forRestrictedURCandidate
							}
							// UR Type 6 with action found
							actionCandidateCellsMap[restrictedURCandidate] = nonPureURCells as MutableList
							actionCandidateCellsMap[nonRestrictedURCandidate] = pureURCells as MutableList
							urTypeFound = "6"
							break@forRestrictedURCandidate
						}
					}
				}

				// check for Type 7
				if (urTypeFound.isEmpty()) {
					val pureURCells =
						urCells.filter { it.centralMarks.marksValues.size == 2 }.toList()
					if ((pureURCells.size == 1)
						|| (pureURCells.size == 2
							&& pureURCells[0].rowIndex != pureURCells[1].rowIndex
							&& pureURCells[0].columnIndex != pureURCells[1].columnIndex)
					) {
						// only one pure UR cells or two diagonal pure UR cells
						forPureURCell@ for (pureURCell in pureURCells) {
							// get diagonal cell
							val diagonalCell = urCells
								.filter { it.rowIndex != pureURCell.rowIndex }
								.filter { it.columnIndex != pureURCell.columnIndex }
								.toList().first()
							// get count of ur candidates in row and column of diagonal cell
							val cellsInFocus = diagonalCell.row!!.cells
								.plus(diagonalCell.column!!.cells)
								.filter { it.value == 0 }
								.filter { it !in urCells }
								.toList()
							var urCandidateZero = 0
							var urCandidateNonZero = 0
							for (candidate in urCandidates) {
								if (cellsInFocus.count { it.centralMarks.hasNumber(candidate) } == 0) {
									urCandidateZero = candidate
								} else {
									urCandidateNonZero = candidate
								}
							}
							if (urCandidateZero == 0 || urCandidateNonZero == 0)
								continue@forPureURCell
							extraCells = listOf(diagonalCell)
							// UR Type 7 with action found
							urTypeFound = "7"
							actionCandidateCellsMap[urCandidateNonZero] = listOf(diagonalCell) as MutableList
						}
					}
				}

				// no UR with action found, go to next UR cell combination
				if (urTypeFound.isEmpty()) continue@forCombination

				/*
					UR found -> build Message
					urCells , urCandidates
					extraCells , extraCandidates
					actionCells , actionCandidates
					actionCandidatesCellsMap
				*/

				when (urTypeFound) {
					"1" -> strategyName = strategyName.replace("?", "1 (CORNER)")
					"2" -> strategyName = strategyName.replace("?", "2 (SIDE)")
					"4" -> strategyName = strategyName.replace("?", "4 (SUBSET)")
					"5" -> strategyName = strategyName.replace("?", "5 (DIAGONAL)")
					"5+" -> strategyName = strategyName.replace("?", "5+ (DIAGONAL)")
					"6" -> strategyName = strategyName.replace("?", "6 (CORNER)")
					"7" -> strategyName = strategyName.replace("?", "7 (HIDDEN RECTANGLE)")
				}

				var regionCells = mutableListOf<Cell>()
				val rowIndexList = urCells.map { it.rowIndex }.toSet().toList()
				for ( rowIndex in rowIndexList ) {
					val cells = urCells.filter { it.rowIndex == rowIndex }
					val mm = cells.map{ it.columnIndex }.toSortedSet()
					regionCells.addAll(cells.first().row!!.cells
						.filter { it.columnIndex >= mm.min() }
						.filter { it.columnIndex <= mm.max() }
					)
				}
				val columnIndexList = urCells.map { it.columnIndex }.toSet().toList()
				for ( columnIndex in columnIndexList ) {
					val cells = urCells.filter { it.columnIndex == columnIndex }
					val mm = cells.map{ it.rowIndex }.toSortedSet()
					regionCells.addAll(cells.first().column!!.cells
						.filter { it.rowIndex >= mm.min() }
						.filter { it.rowIndex <= mm.max() }
					)
				}
				regionCells = regionCells.toSet().toList() as MutableList<Cell>

				val causeCells = mutableListOf<Cell>()
				causeCells.addAll(urCells)

				var targetCells = mutableListOf<Cell>()
				//targetCells.addAll(actionCells)
				targetCells.addAll(actionCandidateCellsMap.values.flatten())
				targetCells = targetCells.toSet().toList() as MutableList<Cell>

				when (hintLevel) {
					HintLevels.LEVEL1 -> {
						nextStepText = strategyName
					}
					HintLevels.LEVEL2 -> {
						nextStepText = "$strategyName\n"
						nextStepText += context.getString(R.string.hint_strategy_unique_rectangle_pair
							,formatCellMarks(urCandidates)) + "\n"
					}
					HintLevels.LEVEL3 -> {
						nextStepText = "$strategyName\n"
						nextStepText += context.getString(R.string.hint_strategy_unique_rectangle_pair
							,formatCellMarks(urCandidates)) + "\n"
						nextStepText += context.getString(R.string.hint_strategy_unique_rectangle_cells
							,getCellsGridAddress(urCells)) + "\n"
						nextStepText += if ( extraCandidates.size == 1)
							context.getString(R.string.hint_strategy_unique_rectangle_extra_candidate,
								formatCellMarks(extraCandidates)) + "\n"
						else
							context.getString(R.string.hint_strategy_unique_rectangle_extra_candidates,
								formatCellMarks(extraCandidates)) + "\n"
						nextStepText += context.getString(R.string.hint_strategy_unique_rectangle_extra_cells
							,getCellsGridAddress(extraCells))
						cellsToHighlight[HintHighlight.REGION] = regionCells
							.map { it.rowIndex to it.columnIndex }
						cellsToHighlight[HintHighlight.CAUSE] = causeCells
							.map { it.rowIndex to it.columnIndex }
					}
					HintLevels.LEVEL4 -> {
						nextStepText = "$strategyName\n"
						nextStepText += context.getString(R.string.hint_strategy_unique_rectangle_pair
							,formatCellMarks(urCandidates)) + "\n"
						nextStepText += context.getString(R.string.hint_strategy_unique_rectangle_cells
							,getCellsGridAddress(urCells)) + "\n"
						nextStepText += if ( extraCandidates.size == 1)
							context.getString(R.string.hint_strategy_unique_rectangle_extra_candidate,
								formatCellMarks(extraCandidates)) + "\n"
						else
							context.getString(R.string.hint_strategy_unique_rectangle_extra_candidates,
								formatCellMarks(extraCandidates)) + "\n"
						nextStepText += context.getString(R.string.hint_strategy_unique_rectangle_extra_cells
							,getCellsGridAddress(extraCells)) + "\n"
						for (actionCandidate in actionCandidateCellsMap.keys) {
							nextStepText += context.getString(R.string.hint_remove_candidate_from,
								"{$actionCandidate}",
								getCellsGridAddress(actionCandidateCellsMap[actionCandidate]!!
									.toList()))
								if (actionCandidate != actionCandidateCellsMap.keys.last()) {
										nextStepText += "\n"
								}
						}
						cellsToHighlight[HintHighlight.REGION] = regionCells
							.map { it.rowIndex to it.columnIndex }
						cellsToHighlight[HintHighlight.CAUSE] = causeCells
							.map { it.rowIndex to it.columnIndex }
						cellsToHighlight[HintHighlight.TARGET] = targetCells
							.map { it.rowIndex to it.columnIndex }
					}
				}
				return true
			} // forCellInRow@
		} // forRow@
		return false // nothing found
	}


	/** generateAllURCellsCombination()
	 *
	 * This function generates a list with all possible combinations of the cells in the board
	 * containing the BiValue. Is the combination of the cells is a valid UR-Cells combination
	 * must be checked in a further step.
	 *
	 */
	private fun generateAllURCellsCombination(biValue: List<Int>): List<List<Cell>> {
		// create a list with all Bi-Values
		val allPossibleURCells = mutableListOf<Cell>()
		forRow@ for ( row in board.getHousesRows()) {
			forCellInRow@ for (cell in row.cells) {
				if (cell.value != 0) continue@forCellInRow // only empty cells
				if (cell.centralMarks.marksValues.size < 2) continue@forCellInRow
				if ( !cell.centralMarks.marksValues.containsAll(biValue) ) continue@forCellInRow
				allPossibleURCells.add(cell)
			}
		}
		if ( allPossibleURCells.size < 4 ) return listOf()
		return combinations(allPossibleURCells,4).toList()
	}


	/** checkURCellsCombination
	 *
	 * This function checks if the urCells are valid or not.
	 */
	private fun urCellsCombinationAreValid(biValue: List<Int>, urCells: List<Cell>): Boolean {
		var cellFound = false
		for ( cell in urCells ) {
			if ( cell.centralMarks.marksValues.size == biValue.size
				&& cell.centralMarks.marksValues.toSet() == biValue.toSet() ) {
				cellFound = true
				break
			}
		}
		if ( !cellFound ) return false // no pure cell found
		val rowList = urCells.map { it.rowIndex }.toSet().toList()
		if ( rowList.size != 2 ) return false // not only in two row
		val colList = urCells.map { it.columnIndex }.toSet().toList()
		if ( colList.size != 2 ) return false // not only in two columns
		val boxList = urCells.map { it.sectorIndex }.toSet().toList()
		if ( boxList.size != 2 ) return false // not only in two boxes
		return true // valid
	}

}
