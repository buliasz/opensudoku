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

package org.moire.opensudoku.game

private const val numRows = 9
private const val numCols = 9
private const val numValues = 9
private const val numConstraints = 4
private const val numCells = numRows * numCols

class SudokuSolver(cellCollection: SudokuBoard) {
	var validSolution = ArrayList<Array<Int>>()
		private set
	private lateinit var linkedList: Array<Array<Node?>>
	private lateinit var head: Node
	private var solution: ArrayList<Node> = ArrayList()
	private var solutionCounter: Int = 0

	init {
		initializeNodesMatrix()
		initializeNodesLinks()
		setPuzzle(cellCollection)
	}
	/* ---------------PUBLIC FUNCTIONS--------------- */
	/**
	 * Modifies linked list based on the original state of the board
	 */
	private fun setPuzzle(board: SudokuBoard) {
		val cells = board.cells
		for (rowIndex in 0..8) {
			for (columnIndex in 0..8) {
				val cell = cells[rowIndex][columnIndex]
				if (cell.isEditable) continue

				val matrixRow = cellToRow(rowIndex, columnIndex, cell.value - 1)
				val matrixCol = 9 * rowIndex + columnIndex // calculates column of node based on cell constraint
				val rowNode = linkedList[matrixRow][matrixCol] ?: continue // should not happen, only if imported sudoku has errors
				var rightNode = rowNode
				do {
					cover(rightNode)
					rightNode = rightNode.right
				} while (rightNode !== rowNode)
			}
		}
	}

	fun solve(): Int {
		solutionCounter = 0
		dlx()
		return solutionCounter
	}

	private fun saveSolution() {
		if (solutionCounter == 1) {
			solution.forEach { node ->
				val rowColVal = matrixRowToRowColumnValue(node.rowID)
				validSolution.add(rowColVal)
			}
		}
	}

	/* ---------------FUNCTIONS TO IMPLEMENT SOLVER--------------- */
	private fun initializeNodesMatrix() {
		linkedList = Array(numRows * numCols * numValues + 1) { arrayOfNulls(numCells * numConstraints) }

		// add row of 1's for column headers
		linkedList[0] = Array(numCells * numConstraints) { Node() }

		// calculate column where constraint will go
		val rowShift = numCells
		val colShift = numCells * 2
		val blockShift = numCells * 3
		var cellColumn = 0
		var rowColumn = 0
		var blockColumn = 0
		for (row in 0..<numRows) {
			var colColumn = 0
			for (col in 0..<numCols) {
				for (value in 0..<numValues) {
					val matrixRow = cellToRow(row, col, value)

					// cell
					linkedList[matrixRow][cellColumn] = Node()

					// row
					linkedList[matrixRow][rowColumn + rowShift] = Node()
					rowColumn++

					// col
					linkedList[matrixRow][colColumn + colShift] = Node()
					colColumn++

					// block
					linkedList[matrixRow][blockColumn + blockShift] = Node()
					blockColumn++
				}
				cellColumn++
				rowColumn -= numCols
				if (col % 3 != 2) {
					blockColumn -= numCols
				}
			}
			rowColumn += numCols
			if (row % 3 != 2) {
				blockColumn -= numCols * 3
			}
		}
	}

	private fun initializeNodesLinks() {
		head = Node()
		val rows = linkedList.size
		val cols = linkedList[0].size

		// link nodes in linkedList
		for (i in 0..<rows) {
			for (j in 0..<cols) {
				if (linkedList[i][j] == null) continue

				var a: Int
				var b: Int

				// link left
				a = i
				b = j
				do {
					b = moveLeft(b, cols)
				} while (linkedList[a][b] == null)
				linkedList[i][j]!!.left = linkedList[a][b]!!

				// link right
				a = i
				b = j
				do {
					b = moveRight(b, cols)
				} while (linkedList[a][b] == null)
				linkedList[i][j]!!.right = linkedList[a][b]!!

				// link up
				a = i
				b = j
				do {
					a = moveUp(a, rows)
				} while (linkedList[a][b] == null)
				linkedList[i][j]!!.up = linkedList[a][b]!!

				// link up
				a = i
				b = j
				do {
					a = moveDown(a, rows)
				} while (linkedList[a][b] == null)
				linkedList[i][j]!!.down = linkedList[a][b]!!

				// initialize remaining node info
				linkedList[i][j]!!.columnHeader = linkedList[0][j]!!
				linkedList[i][j]!!.rowID = i
				linkedList[i][j]!!.colID = j
			}
		}

		// link head node
		head.right = linkedList[0][0]!!
		head.left = linkedList[0][cols - 1]!!
		linkedList[0][0]!!.left = head
		linkedList[0][cols - 1]!!.right = head
	}

	/**
	 * Dancing links algorithm
	 */
	private fun dlx() {
		if (head.right === head) { // all nodes covered
			solutionCounter += 1
			saveSolution()
			return
		}

		var colNode = chooseLeastCountNode()
		cover(colNode)

		var rowNode = colNode.down
		while (rowNode !== colNode) {
			solution.add(rowNode)
			var rightNode = rowNode.right
			while (rightNode !== rowNode) {
				cover(rightNode)
				rightNode = rightNode.right
			}

			dlx()
			if (solutionCounter > 1) {
				return  // if found 2 solutions, no need to check more, otherwise check if there's more
			}

			// undo operations and try the next row
			solution.removeAt(solution.size - 1)
			colNode = rowNode.columnHeader
			var leftNode = rowNode.left
			while (leftNode !== rowNode) {
				uncover(leftNode)
				leftNode = leftNode.left
			}
			rowNode = rowNode.down
		}
		uncover(colNode)
	}

	/* ---------------UTILITY FUNCTIONS--------------- */

	/**
	 * Converts from puzzle cell to constraint matrix
	 *
	 * @param row             0-8 index
	 * @param col             0-8 index
	 * @param value           0-8 index (representing values 1-9)
	 * @return row in constraintMatrix corresponding to cell indices and value
	 */
	private fun cellToRow(row: Int, col: Int, value: Int): Int = 81 * row + 9 * col + value + 1

	private fun matrixRowToRowColumnValue(matrixRow: Int): Array<Int> {
		val matrixRowVal = matrixRow - 1
		return arrayOf(matrixRowVal / 81, matrixRowVal % 81 / 9, matrixRowVal % 9 + 1)
	}

	/**
	 * Functions to move cyclically through matrix
	 */
	private fun moveLeft(j: Int, numCols: Int): Int = if (j - 1 < 0) numCols - 1 else j - 1

	private fun moveRight(j: Int, numCols: Int): Int = (j + 1) % numCols

	private fun moveUp(i: Int, numRows: Int): Int = if (i - 1 < 0) numRows - 1 else i - 1

	private fun moveDown(i: Int, numRows: Int): Int = (i + 1) % numRows

	/**
	 * Unlinks node from linked list
	 */
	private fun cover(node: Node) {
		val colNode = node.columnHeader
		colNode.left.right = colNode.right
		colNode.right.left = colNode.left
		var rowNode = colNode.down
		while (rowNode !== colNode) {
			var rightNode = rowNode.right
			while (rightNode !== rowNode) {
				rightNode.up.down = rightNode.down
				rightNode.down.up = rightNode.up
				rightNode.columnHeader.count--
				rightNode = rightNode.right
			}
			rowNode = rowNode.down
		}
	}

	private fun uncover(node: Node) {
		val colNode = node.columnHeader
		var upNode = colNode.up
		while (upNode !== colNode) {
			var leftNode = upNode.left
			while (leftNode !== upNode) {
				leftNode.up.down = leftNode
				leftNode.down.up = leftNode
				leftNode.columnHeader.count++
				leftNode = leftNode.left
			}
			upNode = upNode.up
		}
		colNode.left.right = colNode
		colNode.right.left = colNode
	}

	/**
	 * Returns column node with lowest # of nodes
	 */
	private fun chooseLeastCountNode(): Node {
		var bestNode = head.right
		var currentNode = bestNode.right
		while (currentNode !== head) {
			if (currentNode.count < bestNode.count) {
				bestNode = currentNode
			}
			currentNode = currentNode.right
		}
		return bestNode
	}
}
