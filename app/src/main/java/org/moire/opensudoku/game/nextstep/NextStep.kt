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

@file:Suppress("KDocUnresolvedReference")

/** package: NextStep
 *
 * This package contains the code to find a possible next step based on different strategies.
 * To check that the current puzzle is valid, same pre-check functions are available.
 *
 * Object of the NextStep is to find a value for a cell or to reduce the candidates in the central
 * marks for each cell.
 *
 * These data are used to find a next step:
 *  - value of the cells
 *    - given by the puzzle and entered by the user
 *  - the central marks, the corner marks are not used
 *  - solutions value for the cells computed by the application
 *
 * The output to user is on one hand a message with the main details to understand the
 * used strategy and on the other highlighted cells to see the region, the cause and the target
 * of the used strategy.
 *
 * Following syntax will be used for the inline documentation of the output towards the user:
 *   {n} ..... value or candidate
 *   {n,n} ... list of values or candidates
 *   (h) ..... house
 *   (h,h) ... list of houses
 *   [c] ..... cell                   !! KDocUnresolvedReference -> we use "[ c ]" to avoid this problem
 *   [c,c] ... list of cells
 *
 * Detailed documentation will be found in each class.
 *
 * These are the pre-checks which are implemented and should be called before
 * calling a strategy-function to get the next step.
 *
 * 	- Check cells for wrong values
 * 	- Check central marks for missing of the solution value for the cell
 * 	- Check central marks for obsolete values
 *
 * And these are the strategy-function to get a next step. They work independently, they should
 * be call in the following order to start with simple and end with hard strategies.
 *
 * 	- Check for Full House / Last Digit
 * 	- Check for Naked Single
 * 	- Check for Hidden Single
 * 	- Check for Naked Pair / Locked Pair -> Naked Group with size 2
 * 	- Check for Hidden Pair -> Hidden Group with size 2
 * 	- Check for Pointing Pair / Pointing Triple
 * 	- Check for Claiming Pair / Claiming Triple
 * 	- Check for Naked Triple / Locked Triple -> Naked Group with size 3
 * 	- Check for Hidden Triple -> Hidden Group with size 3
 * 	- Check for Naked Quad -> Naked Group with size 4
 * 	- Check for Hidden Quad -> Hidden Group with size 4
 * 	- Check for X-Wing -> Fish Basic Group with size 2
 * 	TODO 	checkForTurbotSkyscraper()
 * 	TODO	checkForTurbot2StringKite()
 * 	TODO	checkForTurbotCrane()
 * 	TODO	checkForEmptyRectangle()
 * 	- Check for Swordfish -> Fish Basic Group with size 3
 * 	TODO 	checkForXYWing()
 * 	TODO 	checkForXYZWing()
 * 	- Check for Jellyfish -> Fish Basic Group with size 4
 * 	TODO 	checkForWXYZWing()
 * 	- Check for Starfish -> Fish Basic Group with size 5
 * 	- Check for Whale -> Fish Basic Group with size 6
 * 	- check for Leviathan -> Fish Basic Group with size 7
 * 	...
 *
 * And this is currently the list with strategies which are waiting for implementation:
 *
 *  - remote pair
 *  - fishes extended
 *  - Grouped X-Chains / Grouped Turbot Fishes
 *  	- Grouped Skyscraper
 *  	- Grouped 2-String Kite
 *  - rectangle elimination (includes empty rectangles)
 *  - simple colouring
 *  - wxyz-wings extended
 *  - grouped 2-String Kite
 *
 */

package org.moire.opensudoku.game.nextstep

import android.content.Context
import org.moire.opensudoku.game.Cell
import org.moire.opensudoku.game.HintHighlight
import org.moire.opensudoku.game.SudokuBoard
import kotlin.collections.forEach

/**
 * Abstract class for the computing of a next step for:
 * - a classic sudoku puzzle
 * - with a size of 9x9
 * - with candidates for each unsolved cell
 * - using different strategies implemented in subclasses
 */

@Suppress("unused")
abstract class NextStep(private val context: Context,
						private val board: SudokuBoard,
						private val hintLevel: HintLevels) {

	protected val boardSize =  SudokuBoard.SUDOKU_SIZE

	/** allowed digits for values and candidates
	 */
	protected val allowedDigits = setOf(1, 2, 3, 4, 5, 6, 7, 8, 9)

	/** next step found / check failed
	 */
	protected var nextStepFound = false

	/** nextStepText
	 * This variable contains the NextStep. It contains information about the strategy to be used.
	 * Depending on the hint level more information will be given.
	 */
	var nextStepText = ""
		protected set

	/** cellsToHighlight
	 *  cellsToHighlight contains for each map all cells even if they are also in another map
	 *  Example for "hidden pairs":
	 *   - the REGION-map contains all cells including the CAUSE-cells and the TARGET-cells
	 *   - the CAUSE-map contains the TARGET-cells too
	 *   - the TARGET-map contains only the TARGET-cells
	 *  The program logic to highlight the cells must take care of this.
	 */
	var cellsToHighlight = mutableMapOf<HintHighlight, List<Pair<Int, Int>>>()
		protected set

	/** findNextStep
	 * This function tries to find a next step using a strategy. There is one special case: this
	 * function should also be used to do the pre-checks.
	 *
	 * The function uses the parameter board and hint level from the class constructor. It return
	 * the following data:
	 *  - boolean : true = next step found / false = no next step found
	 *  			true = pre-check failed / false = pre-check done successfully
	 *  - string: message for the user with information of the next step or failed pre-check
	 *  - MAP(...): lists with cells to highlight
	 */
	abstract fun search(): Boolean

	/*
	 * helper
	 */
	companion object {

		fun getCellBoxAdr(cell: Cell): String = "b${cell.sectorIndex + 1}"
		fun getCellRowAdr(cell: Cell): String = "r${cell.rowIndex + 1}"
		fun getCellColAdr(cell: Cell): String = "c${cell.columnIndex + 1}"

		fun getCellAdr(cell: Cell): String = "r${cell.rowIndex + 1}c${cell.columnIndex + 1}"

		fun getCellAdrList(cells: List<Cell>): String {
			val cellAdrList = ArrayList<String>()
			cells.forEach { cellAdrList.add(getCellAdr(it)) }
			return cellAdrList.joinToString(",", "[", "]")
		}

		fun getCellMarks(cell: Cell): String {
			return cell.centralMarks.marksValues.joinToString(",", "{", "}")
		}
		fun getCellMarks(list: List<Int>): String {
			return list.joinToString(",", "{", "}")
		}

		fun getCellsSeenByCells(cellList: List<Cell>): List<Cell> {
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

		fun <T> combinations(pool: List<T>, length: Int): Sequence<List<T>> = sequence {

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
}


