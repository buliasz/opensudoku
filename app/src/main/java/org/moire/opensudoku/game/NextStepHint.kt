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
 *
 *  - Check for Empty Rectangle
 *			"Empty Rectangle (R): {7}"
 *  	    " ⊞ Pair ➠ (r8) ➠ [r8c2,r8c6]"
 *  	    " ⊞ Box ➠ (c2) ➠ (b1) ➠ (r2)"
 *  	    " ⊞ Cell ➠ (r2) ➠ [ r2c6 ]"
 *  	    " ✎ remove {7} from [ r2c6 ]"
 *			"Empty Rectangle (C): {9}"
 *  	    " ⊞ Pair ➠ (c2) ➠ [r5c2,r8c2]"
 *  	    " ⊞ Box ➠ (r5) ➠ (b6) ➠ (c7)"
 *  	    " ⊞ Cell ➠ (c7) ➠ [ r8c7 ]"
 *  	    " ✎ remove {9} from [ r8c7 ]"
 *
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
 */

package org.moire.opensudoku.game

import android.content.Context
import org.moire.opensudoku.R
import org.moire.opensudoku.game.nextstep.HintLevels
import org.moire.opensudoku.game.nextstep.HouseTypes
import org.moire.opensudoku.game.nextstep.NextStep.Companion.getCellAdr
import org.moire.opensudoku.game.nextstep.NextStep.Companion.getCellAdrList
import org.moire.opensudoku.game.nextstep.NextStep.Companion.getCellBoxAdr
import org.moire.opensudoku.game.nextstep.NextStep.Companion.getCellColAdr
import org.moire.opensudoku.game.nextstep.NextStep.Companion.getCellMarks
import org.moire.opensudoku.game.nextstep.NextStep.Companion.getCellRowAdr
import org.moire.opensudoku.game.nextstep.NextStep.Companion.getCellsSeenByCells
import org.moire.opensudoku.game.nextstep.NextStepClaimingPairTriple
import org.moire.opensudoku.game.nextstep.NextStepFish3nSwordfish
import org.moire.opensudoku.game.nextstep.NextStepFish2nXWing
import org.moire.opensudoku.game.nextstep.NextStepFish4nJellyfish
import org.moire.opensudoku.game.nextstep.NextStepFish5nStarfish
import org.moire.opensudoku.game.nextstep.NextStepFish6nWhale
import org.moire.opensudoku.game.nextstep.NextStepFish7nLeviathan
import org.moire.opensudoku.game.nextstep.NextStepFullHouse
import org.moire.opensudoku.game.nextstep.NextStepHiddenPair
import org.moire.opensudoku.game.nextstep.NextStepHiddenQuad
import org.moire.opensudoku.game.nextstep.NextStepHiddenSingle
import org.moire.opensudoku.game.nextstep.NextStepHiddenTriple
import org.moire.opensudoku.game.nextstep.NextStepMissingCandidate
import org.moire.opensudoku.game.nextstep.NextStepNakedPair
import org.moire.opensudoku.game.nextstep.NextStepNakedQuad
import org.moire.opensudoku.game.nextstep.NextStepNakedSingle
import org.moire.opensudoku.game.nextstep.NextStepNakedTriple
import org.moire.opensudoku.game.nextstep.NextStepObsoleteCandidate
import org.moire.opensudoku.game.nextstep.NextStepPointingPairTriple
import org.moire.opensudoku.game.nextstep.NextStepTurbot2StringKite
import org.moire.opensudoku.game.nextstep.NextStepTurbotCrane
import org.moire.opensudoku.game.nextstep.NextStepTurbotSkyscraper
import org.moire.opensudoku.game.nextstep.NextStepWrongValue
import kotlin.collections.iterator

/** NextStepHint
 *
 * This class is the interface between the gui and the implemented strategies to find a next step.
 * Object of a next step is to reduce the candidates or to find a value for a cell.
 *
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
 * A list of the implemented strategies can be found in the class NextStep.
 *
 */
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
	private var cellsToHighlight = mutableMapOf<HintHighlight, List<Pair<Int, Int>>>()

	fun getNextStepHint(): Pair<String, Map<HintHighlight, List<Pair<Int, Int>>>> {

		//var nextStep: NextStep
		var nextStep: Any? = null

		// check for wrong values
		nextStep = NextStepWrongValue(context,board,hintLevel)
		if ( nextStep.search() ) return nextStep.nextStepText to nextStep.cellsToHighlight

		// check for missing candidates
		nextStep = NextStepMissingCandidate(context,board,hintLevel)
		if ( nextStep.search() ) return nextStep.nextStepText to nextStep.cellsToHighlight

		// check for obsolete candidates
		nextStep = NextStepObsoleteCandidate(context,board,hintLevel)
		if ( nextStep.search() ) return nextStep.nextStepText to nextStep.cellsToHighlight

		// check for Full House (Last Digit)
		nextStep = NextStepFullHouse(context,board,hintLevel)
		if ( nextStep.search() ) return nextStep.nextStepText to nextStep.cellsToHighlight

		// check for Naked Single
		nextStep = NextStepNakedSingle(context,board,hintLevel)
		if ( nextStep.search() ) return nextStep.nextStepText to nextStep.cellsToHighlight

		// check for Hidden Single
		nextStep = NextStepHiddenSingle(context,board,hintLevel)
		if ( nextStep.search() ) return nextStep.nextStepText to nextStep.cellsToHighlight

		// check for Naked Pair / Locked Pair -> Naked Group with size 2
		nextStep = NextStepNakedPair(context,board,hintLevel)
		if ( nextStep.search() ) return nextStep.nextStepText to nextStep.cellsToHighlight

		// check for Hidden Pair -> Hidden Group with size 2
		nextStep = NextStepHiddenPair(context,board,hintLevel)
		if ( nextStep.search() ) return nextStep.nextStepText to nextStep.cellsToHighlight

		// check for Pointing Pair / Pointing Triple
		nextStep = NextStepPointingPairTriple(context,board,hintLevel)
		if ( nextStep.search() ) return nextStep.nextStepText to nextStep.cellsToHighlight

		// check for Claiming Pair / Claiming Triple
		nextStep = NextStepClaimingPairTriple(context,board,hintLevel)
		if ( nextStep.search() ) return nextStep.nextStepText to nextStep.cellsToHighlight

		// check for Naked Triple / Locked Triple -> Naked Group with size 3
		nextStep = NextStepNakedTriple(context,board,hintLevel)
		if ( nextStep.search() ) return nextStep.nextStepText to nextStep.cellsToHighlight

		// check for Hidden Triple -> Hidden Group with size 3
		nextStep = NextStepHiddenTriple(context,board,hintLevel)
		if ( nextStep.search() ) return nextStep.nextStepText to nextStep.cellsToHighlight

		// check for Naked Quad -> Naked Group with size 4
		nextStep = NextStepNakedQuad(context,board,hintLevel)
		if ( nextStep.search() ) return nextStep.nextStepText to nextStep.cellsToHighlight

		// check for Hidden Quad -> Hidden Group with size 4
		nextStep = NextStepHiddenQuad(context,board,hintLevel)
		if ( nextStep.search() ) return nextStep.nextStepText to nextStep.cellsToHighlight

		// check for X-Wing -> Fish Basic Group with size 2
		nextStep = NextStepFish2nXWing(context,board,hintLevel)
		if ( nextStep.search() ) return nextStep.nextStepText to nextStep.cellsToHighlight

		// check for Turbot Skyscraper
		nextStep = NextStepTurbotSkyscraper(context,board,hintLevel)
		if ( nextStep.search() ) return nextStep.nextStepText to nextStep.cellsToHighlight

		// check for Turbot 2-String-Kite
		nextStep = NextStepTurbot2StringKite(context,board,hintLevel)
		if ( nextStep.search() ) return nextStep.nextStepText to nextStep.cellsToHighlight

		// check for Turbot Crane
		nextStep = NextStepTurbotCrane(context,board,hintLevel)
		if ( nextStep.search() ) return nextStep.nextStepText to nextStep.cellsToHighlight

//			&& !checkForEmptyRectangle()


		// check for Swordfish -> Fish Basic Group with size 3
		nextStep = NextStepFish3nSwordfish(context,board,hintLevel)
		if ( nextStep.search() ) return nextStep.nextStepText to nextStep.cellsToHighlight

//			&& !checkForXYWing()
//			&& !checkForXYZWing()

		// check for Jellyfish -> Fish Basic Group with size 4
		nextStep = NextStepFish4nJellyfish(context,board,hintLevel)
		if ( nextStep.search() ) return nextStep.nextStepText to nextStep.cellsToHighlight

//			&& !checkForWXYZWing()

		// check for Starfish -> Fish Basic Group with size 5
		nextStep = NextStepFish5nStarfish(context,board,hintLevel)
		if ( nextStep.search() ) return nextStep.nextStepText to nextStep.cellsToHighlight

		// check for Whale -> Fish Basic Group with size 6
		nextStep = NextStepFish6nWhale(context,board,hintLevel)
		if ( nextStep.search() ) return nextStep.nextStepText to nextStep.cellsToHighlight

		// check for Leviathan -> Fish Basic Group with size 7
		nextStep = NextStepFish7nLeviathan(context,board,hintLevel)
		if ( nextStep.search() ) return nextStep.nextStepText to nextStep.cellsToHighlight


		if (!false
			&& !checkForEmptyRectangle()
			//&& !checkForFishBasic3nSwordfish()
			&& !checkForXYWing()
			&& !checkForXYZWing()
			//&& !checkForFishBasic4nJellyfish()
			&& !checkForWXYZWing()
			//&& !checkForFishBasic5nStarfish()
			//&& !checkForFishBasic6nWhale()
			//&& !checkForFishBasic7nLeviathan()

		) {
			hintMessage = context.getString(R.string.hint_no_step_found)
		}

		return hintMessage to cellsToHighlight
	}


	/** Strategies
	 */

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
						} // forBox@
					} // forPairCell@
				} // forPairLine@
			} // forOrientation@
		} // forCandidateX@
		return false
	}

}
