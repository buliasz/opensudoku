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
import org.moire.opensudoku.game.SudokuBoard
import org.moire.opensudoku.game.HintHighlight

/** Strategy: SDC - Sue De Coq
 * Search for an SDC Type 1 or Type 2.
 */
class NextStepSDC(
	private val context: Context,
	private val board: SudokuBoard,
	private val hintLevel: HintLevels ): NextStep(context) {

	override fun search(): Boolean {
		return checkForSDC()
	}

	// enum for a loop over rol and col
	enum class LineTypes {
		LineRow,
		LineCol
	}

	/** checkForSDC()
	 *
	 * - SDC = Sue de Coq = Two-Sector Disjoint Subsets
	 *
	 * 		- one bi-value cell in a line
	 * 		- one bi-value cell in a block
	 * 		- subset cells
	 * 			- type 1 -> two cells
	 * 			- type 2 -> three cells
	 *
	 *
	 * Message:
	 *
	 *  "SDC - Sue de Coq - Type 1 (N4)"
	 *  " ⊞ Line cell ➠ [ r7c2 ] ➠ {5,7}"
	 *  " ⊞ Block cell ➠ [ r8c6 ] ➠ {1,3}"
	 *  " ⊞ Subset cells ➠ [ r7c4,r7c5 ]"
	 * 	" ✎ remove candidate {3} from [ r9c4,r9c5,r9c6 ]"
	 *
	 *  "SDC - Sue de Coq - Type 2 (N5)"
	 *
	 */
	private fun checkForSDC(): Boolean {

		// search all bi-value cells
		val biValueCells = getBoardBiValueCells(board)

		// find first bi-value cell in row or column = biValueCellLine
		forBiValueCellLine@ for (biValueCellLine in biValueCells) {
			// use in line type ROW and COL
			forLineType@ for (lineType in LineTypes.entries) {
				// find second bi-value in block = biValueCellBlock
				forBiValueCellBlock@ for (biValueCellBlock in biValueCells) {
					// different cell
					if (biValueCellLine == biValueCellBlock) continue@forBiValueCellBlock
					// not in the same block
					if (biValueCellLine.sectorIndex == biValueCellBlock.sectorIndex) continue@forBiValueCellBlock
					// not in the same row/column
					if (lineType == LineTypes.LineRow) {
						if (biValueCellLine.rowIndex == biValueCellBlock.rowIndex) continue@forBiValueCellBlock
					} else {
						if (biValueCellLine.columnIndex == biValueCellBlock.columnIndex) continue@forBiValueCellBlock
					}
					// not the same candidates
					for (candidate in biValueCellLine.primaryMarks.marksValues) {
						if (biValueCellBlock.primaryMarks.hasNumber(candidate)) continue@forBiValueCellBlock
					}
					// must be in the same block line
					if (lineType == LineTypes.LineRow) {
						val sectorIndexLine = biValueCellLine.sectorIndex / 3
						val sectorIndexBlock = biValueCellBlock.sectorIndex / 3
						if (sectorIndexLine != sectorIndexBlock) continue@forBiValueCellBlock
					} else {
						val sectorIndexLine = biValueCellLine.sectorIndex % 3
						val sectorIndexBlock = biValueCellBlock.sectorIndex % 3
						if (sectorIndexLine != sectorIndexBlock) continue@forBiValueCellBlock
					}
					// collect candidatesAll
					val candidatesAll = (biValueCellLine.primaryMarks.marksValues + biValueCellBlock.primaryMarks.marksValues).sorted()
					// collect subset cells
					val rowBlockCells = mutableListOf<Cell>()
					if (lineType == LineTypes.LineRow) {
						val rowX = biValueCellLine.rowIndex
						val col1 = (biValueCellBlock.sectorIndex % 3) * 3
						rowBlockCells.add(board.getCell(rowX,col1))
						rowBlockCells.add(board.getCell(rowX,col1+1))
						rowBlockCells.add(board.getCell(rowX,col1+2))
					} else {
						val colX = biValueCellLine.columnIndex
						val row1 = (biValueCellBlock.sectorIndex / 3) * 3
						rowBlockCells.add(board.getCell(row1,colX))
						rowBlockCells.add(board.getCell(row1+1,colX))
						rowBlockCells.add(board.getCell(row1+2,colX))
					}

					// remove ready cells and cells with the wrong count of candidates
					val subSetCells = mutableListOf<Cell>()
					for (cell in rowBlockCells) {
						if (cell.value == 0
							&& cell.primaryMarks.marksValues.size >= 2
							&& cell.primaryMarks.marksValues.size <= 5) subSetCells.add(cell)
					}

					// two or three cells are needed
					if (subSetCells.size < 2) continue@forBiValueCellBlock

					// three cells -> check type 2
					if (subSetCells.size == 3) {
						val subSetCandidates = (subSetCells[0].primaryMarks.marksValues +
							subSetCells[1].primaryMarks.marksValues +
							subSetCells[2].primaryMarks.marksValues).toSet().toList()
						// subset should contain 5 candidates = 2 * bi-value + 1 * extra
						if (subSetCandidates.size != 5) continue@forBiValueCellBlock
						// subset should contain value of bi-value cells
						if (!subSetCandidates.containsAll(candidatesAll)) continue@forBiValueCellBlock

						println("ToDo: check type 2 - ${lineType.toString()} ${biValueCellLine.gridAddress} , ${biValueCellBlock.gridAddress}  , ${candidatesAll}  ${getCellsGridAddress(subSetCells)}")
					}

					// two or three cells -> check type 1
					val subSetCellsType2 = mutableListOf<Cell>()
					forMarkValueCheck@ for (cell in subSetCells) {
						// only 2 up 4 candidates are allowed
						if (cell.primaryMarks.marksValues.size <= 4) {
							// only candidates of the bi-value cells are allowed
							for (markValue in cell.primaryMarks.marksValues) {
								if (markValue !in candidatesAll) continue@forMarkValueCheck
							}
							subSetCellsType2.add(cell)
						}
					}
					if (subSetCellsType2.size < 2) continue@forBiValueCellBlock

					// check each pair of cells for possible actions
					val subSetCellsCombinations = combinations(subSetCellsType2,2)
					forCombination@ for (subSetCellsCombination in subSetCellsCombinations) {
						// check that all candidates are in the subset
						val subSetCandidates = (subSetCellsCombination[0].primaryMarks.marksValues +
								subSetCellsCombination[1].primaryMarks.marksValues).toSet().toList()
						if (!subSetCandidates.containsAll(candidatesAll)) continue@forCombination
						// get action cells for row/col
						var possibleActionCells = if (lineType == LineTypes.LineRow) {
							board.getHousesRows()[biValueCellLine.rowIndex].cells.toList()
						} else {
							board.getHousesColumns()[biValueCellLine.columnIndex].cells.toList()
						}
						forX@ for (cell in possibleActionCells) {
							if (cell.value != 0) continue@forX
							if (cell in subSetCellsCombination) continue@forX
							if (cell == biValueCellLine) continue@forX
							for (candidate in biValueCellLine.primaryMarks.marksValues) {
								if (cell.primaryMarks.hasNumber(candidate)) {
									nextStepActionRemoveCandidatesAddCell(candidate,cell)
								}
							}
						}

						// get action cells for block
						possibleActionCells = board.getHousesSectors()[biValueCellBlock.sectorIndex].cells.toList()
						forX@ for (cell in possibleActionCells) {
							if (cell.value != 0) continue@forX
							if (cell in subSetCellsCombination) continue@forX
							if (cell == biValueCellBlock) continue@forX
							for (candidate in biValueCellBlock.primaryMarks.marksValues) {
								if (cell.primaryMarks.hasNumber(candidate)) {
									nextStepActionRemoveCandidatesAddCell(candidate,cell)
								}
							}
						}

						// action found?
						if (nextStepActionRemoveCandidates.isNotEmpty()) {
							buildMessageSDC1(biValueCellLine,
											 biValueCellBlock,
											 subSetCellsCombination,
											 lineType)
							return true
						}

					}// forCombination@
				}// forBiValueCellBlock@
			} // forLineType@
		}// forBiValueCellLine@

		// no SDC found
		return false
	}

	/** buildMessageForSDC1()
	 */
	private fun buildMessageSDC1(biValueCellLine: Cell,
								 biValueCellBlock: Cell,
								 subSetCells: List<Cell>,
								 lineType: LineTypes) {

		nextStepState = NextStepStates.STEP_FOUND
		nextStepStrategyId = StrategyIds.SUE_DE_COQ_TYPE_1
		nextStepStrategyName = nextStepStrategyId.getStrategyName(context)

		var regionCells = mutableListOf<Cell>()
		if (lineType == LineTypes.LineRow) {
			regionCells.addAll(biValueCellLine.row!!.cells)
		} else {
			regionCells.addAll(biValueCellLine.column!!.cells)
		}
		regionCells.addAll(biValueCellBlock.sector!!.cells)
		regionCells = regionCells.toSet().toList() as MutableList

		val actionCells = nextStepActionRemoveCandidates.values.flatten().toSet().toList()

		var causeCells = mutableListOf<Cell>()
		causeCells.add(biValueCellLine)
		causeCells.add(biValueCellBlock)
		causeCells.addAll(subSetCells)
		causeCells = causeCells.toSet().toList() as MutableList

		when (hintLevel) {
			HintLevels.LEVEL1 -> {
				nextStepText = nextStepStrategyName
			}

			HintLevels.LEVEL2 -> {
				nextStepText = nextStepStrategyName
				nextStepText += "\n" + context.getString(
					R.string.hint_strategy_sue_de_coq_line,
					formatCellMarks(biValueCellLine)
				)
				nextStepText += "\n" + context.getString(
					R.string.hint_strategy_sue_de_coq_block,
					formatCellMarks(biValueCellBlock)
				)
			}

			HintLevels.LEVEL3 -> {
				nextStepText = nextStepStrategyName
				nextStepText += "\n" + context.getString(
					R.string.hint_strategy_sue_de_coq_line,
					"[${biValueCellLine.gridAddress}] ➠ ${formatCellMarks(biValueCellLine)}"
				)
				nextStepText += "\n" + context.getString(
					R.string.hint_strategy_sue_de_coq_block,
					"[${biValueCellBlock.gridAddress}] ➠ ${formatCellMarks(biValueCellBlock)}"
				)
				nextStepText += "\n" + context.getString(
					R.string.hint_strategy_sue_de_coq_subset,
					getCellsGridAddress(subSetCells)
				)
				cellsToHighlight[HintHighlight.REGION] =
					regionCells.map { it.rowIndex to it.columnIndex }
				cellsToHighlight[HintHighlight.CAUSE] =
					causeCells.map { it.rowIndex to it.columnIndex }
			}

			HintLevels.LEVEL4 -> {
				nextStepText = nextStepStrategyName
				nextStepText += "\n" + context.getString(
					R.string.hint_strategy_sue_de_coq_line,
					"[${biValueCellLine.gridAddress}] ➠ ${formatCellMarks(biValueCellLine)}"
				)
				nextStepText += "\n" + context.getString(
					R.string.hint_strategy_sue_de_coq_block,
					"[${biValueCellBlock.gridAddress}] ➠ ${formatCellMarks(biValueCellBlock)}"
				)
				nextStepText += "\n" + context.getString(
					R.string.hint_strategy_sue_de_coq_subset,
					getCellsGridAddress(subSetCells)
				)
				nextStepText += "\n" + getNextStepActionRemoveCandidatesAsText()
				cellsToHighlight[HintHighlight.REGION] =
					regionCells.map { it.rowIndex to it.columnIndex }
				cellsToHighlight[HintHighlight.CAUSE] =
					causeCells.map { it.rowIndex to it.columnIndex }
				cellsToHighlight[HintHighlight.TARGET] =
					actionCells.map { it.rowIndex to it.columnIndex }
			}
		}
	}
}



