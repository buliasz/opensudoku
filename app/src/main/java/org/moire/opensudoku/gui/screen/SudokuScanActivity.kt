/*
 * This file is part of Open Sudoku - an open-source Sudoku game.
 * Copyright (C) 2009-2026 by Open Sudoku authors.
 *
 * This program is free software: you can redistribute it and/or modify it under the terms of the GNU General Public License as published by the
 * Free Software Foundation, either version 3 of the License, or (at your option) any later version.
 *
 * This program is distributed in the hope that it will be useful, but WITHOUT ANY WARRANTY; without even the implied warranty of MERCHANTABILITY or
 * FITNESS FOR A PARTICULAR PURPOSE.  See the GNU General Public License for more details.
 *
 * You should have received a copy of the GNU General Public License along with this program.  If not, see <https://www.gnu.org/licenses/>.
 */

package org.moire.opensudoku.gui.screen

import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.util.Log
import android.view.Surface
import android.view.View
import android.view.WindowManager
import android.widget.Toast
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import org.moire.opensudoku.R
import org.moire.opensudoku.game.SudokuBoard
import org.moire.opensudoku.game.SudokuBoard.Companion.SUDOKU_SIZE
import org.moire.opensudoku.game.SudokuBoard.Companion.fromArray
import org.moire.opensudoku.game.SudokuSolver
import org.moire.opensudoku.gui.Tag
import org.opencv.android.CameraActivity
import org.opencv.android.CameraBridgeViewBase
import org.opencv.android.CameraBridgeViewBase.CvCameraViewFrame
import org.opencv.android.CameraBridgeViewBase.CvCameraViewListener2
import org.opencv.android.OpenCVLoader
import org.opencv.core.Core
import org.opencv.core.CvType
import org.opencv.core.Mat
import org.opencv.core.MatOfPoint
import org.opencv.core.MatOfPoint2f
import org.opencv.core.Point
import org.opencv.core.Scalar
import org.opencv.core.Size
import org.opencv.geometry.Geometry
import org.opencv.imgproc.Imgproc
import kotlin.math.min

const val NUMBER_OF_REQUIRED_VALID_PUZZLE_RECOGNITIONS = 3

/**
 * Uses the device's camera to try and recognise a sudoku.
 */
class SudokuScanActivity : CameraActivity(), CvCameraViewListener2 {
	private lateinit var openCvCameraView: CameraBridgeViewBase
	private lateinit var digitRecognizer: DigitRecognizer
	private lateinit var imageViewFinder: Mat
	private var imageCorrected: Mat? = null
	private val contours: MutableList<MatOfPoint> = ArrayList()
	private var isDuringOCR = false
	private var lastRecognizedBoard: Array<IntArray>? = null
	private var successfulRecognitionCount = 0
	private var bestCollection: SudokuBoard? = null
	private var ocrCount = 0
	private var frameCount = 0

	public override fun onCreate(savedInstanceState: Bundle?) {
		super.onCreate(savedInstanceState)

		if (!OpenCVLoader.initLocal()) {
			Log.e(TAG, "OpenCV initialization failed!")
			Toast.makeText(this, getString(R.string.camera_initialization_failed), Toast.LENGTH_LONG).show()
			finish()
			return
		}

		this.window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
		this.setContentView(R.layout.puzzle_scan)

		val windowInsetsController = WindowCompat.getInsetsController(window, window.decorView)
		windowInsetsController.systemBarsBehavior = WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
		windowInsetsController.hide(WindowInsetsCompat.Type.statusBars())

		openCvCameraView = findViewById<CameraBridgeViewBase>(R.id.camera_view).apply {
			visibility = View.VISIBLE
			setCvCameraViewListener(this@SudokuScanActivity)
		}
		digitRecognizer = DigitRecognizer(this)
	}

	public override fun onPause() {
		super.onPause()
		openCvCameraView.disableView()
	}

	public override fun onResume() {
		super.onResume()
		openCvCameraView.enableView()
	}

	override fun getCameraViewList(): List<CameraBridgeViewBase> {
		return listOf(openCvCameraView)
	}

	public override fun onDestroy() {
		digitRecognizer.close()
		super.onDestroy()
	}

	override fun onCameraViewStarted(width: Int, height: Int) {
		Log.i(TAG, "onCameraViewStarted: ${width}x${height}")
		// No manual View transformation.

		// Create viewfinder overlay. Matches camera buffer dimensions (landscape).
		imageViewFinder = Mat.zeros(height, width, CvType.CV_8UC4)
		val squareSide = min(width, height) * 0.8
		val topLeft = Point((width - squareSide) / 2.0, (height - squareSide) / 2.0)
		val bottomRight = Point((width + squareSide) / 2.0, (height + squareSide) / 2.0)
		Imgproc.rectangle(imageViewFinder, topLeft, bottomRight, WHITE, Imgproc.FILLED)
	}

	override fun onCameraViewStopped() {
		imageViewFinder.release()
		synchronized(this) {
			imageCorrected?.release()
			imageCorrected = null
		}
	}

	override fun onCameraFrame(inputFrame: CvCameraViewFrame): Mat {
		val rgba = inputFrame.rgba()
		val gray = inputFrame.gray()
		frameCount++

		val rotation = if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.R) {
			display?.rotation
		} else {
			@Suppress("DEPRECATION")
			(getSystemService(Context.WINDOW_SERVICE) as WindowManager).defaultDisplay.rotation
		}
		val isPortrait = rotation == Surface.ROTATION_0 || rotation == Surface.ROTATION_180

		// Use upright Mat for everything in portrait
		val procRgba = if (isPortrait) {
			val rotated = Mat()
			Core.rotate(rgba, rotated, Core.ROTATE_90_CLOCKWISE)
			rotated
		} else {
			rgba
		}

		val procGray = if (isPortrait) {
			val rotated = Mat()
			Core.rotate(gray, rotated, Core.ROTATE_90_CLOCKWISE)
			rotated
		} else {
			gray
		}

		if (isDuringOCR) {
			compositeViewFinder(procRgba, if (isPortrait) getUprightViewFinder() else imageViewFinder)
			compositeDebugInfo(procRgba)
			return finishFrame(procRgba, rgba, isPortrait, procGray)
		}
		isDuringOCR = true

		val boardContour = findSudokuBoardContour(procGray)
		if (boardContour == null) {
			compositeViewFinder(procRgba, if (isPortrait) getUprightViewFinder() else imageViewFinder)
			compositeDebugInfo(procRgba)
			isDuringOCR = false
			return finishFrame(procRgba, rgba, isPortrait, procGray)
		}

		// Draw on upright frame
		val pts = MatOfPoint()
		boardContour.convertTo(pts, CvType.CV_32S)
		Imgproc.drawContours(procRgba, listOf(pts), 0, DARK_GREEN, 6)

		val targetSize = 450.0
		val imageToCorrect = Mat(targetSize.toInt(), targetSize.toInt(), CvType.CV_8UC1)
		removePerspective(procGray, imageToCorrect, boardContour)

		val grid = imageToCorrect.getGridInfo()
		if (grid.gridWidth < 100 || grid.gridHeight < 100) {
			compositeViewFinder(procRgba, if (isPortrait) getUprightViewFinder() else imageViewFinder)
			compositeDebugInfo(procRgba)
			isDuringOCR = false
			imageToCorrect.release()
			return finishFrame(procRgba, rgba, isPortrait, procGray)
		}

		Imgproc.threshold(imageToCorrect, imageToCorrect, 0.0, 255.0, Imgproc.THRESH_BINARY_INV + Imgproc.THRESH_OTSU)
		val values = recognizeDigits(imageToCorrect)
		analyzeOcrResult(values)
		isDuringOCR = false

		compositeViewFinder(procRgba, if (isPortrait) getUprightViewFinder() else imageViewFinder)
		synchronized(this) {
			imageCorrected?.release()
			imageCorrected = imageToCorrect
		}
		compositeDebugInfo(procRgba)

		return finishFrame(procRgba, rgba, isPortrait, procGray)
	}

	private fun finishFrame(procRgba: Mat, originalRgba: Mat, isPortrait: Boolean, procGray: Mat): Mat {
		if (isPortrait) {
			// CRITICAL: Return a Mat that matches the ORIGINAL Landscape dimensions to avoid crash
			Core.rotate(procRgba, originalRgba, Core.ROTATE_90_COUNTERCLOCKWISE)
			procRgba.release()
			procGray.release()
			return originalRgba
		}
		return procRgba
	}

	private var uprightViewFinder: Mat? = null
	private fun getUprightViewFinder(): Mat {
		if (uprightViewFinder == null) {
			uprightViewFinder = Mat()
			Core.rotate(imageViewFinder, uprightViewFinder!!, Core.ROTATE_90_CLOCKWISE)
		}
		return uprightViewFinder!!
	}

	private fun recognizeDigits(image: Mat): Array<IntArray> {
		val values = Array(SUDOKU_SIZE) { IntArray(SUDOKU_SIZE) }
		val cellWidth = image.width() / SUDOKU_SIZE
		val cellHeight = image.height() / SUDOKU_SIZE
		val padding = (cellWidth * 0.15).toInt()
		for (row in 0 until SUDOKU_SIZE) {
			for (col in 0 until SUDOKU_SIZE) {
				val x = col * cellWidth + padding
				val y = row * cellHeight + padding
				val w = cellWidth - 2 * padding
				val h = cellHeight - 2 * padding
				if (x < 0 || y < 0 || x + w > image.width() || y + h > image.height()) continue
				val cell = image.submat(y, y + h, x, x + w)
				if (Core.countNonZero(cell) > (w * h * 0.05)) {
					values[row][col] = digitRecognizer.classify(cell)
				}
				cell.release()
			}
		}
		return values
	}

	private fun analyzeOcrResult(values: Array<IntArray>) {
		ocrCount++
		var numbersRecognized = 0
		for (row in 0 until SUDOKU_SIZE) {
			for (col in 0 until SUDOKU_SIZE) {
				if (values[row][col] != 0) numbersRecognized++
			}
		}
		lastRecognizedBoard = values
		if (numbersRecognized < 17) return
		val board = fromArray(values, false)
		if (!board.validateAllCells()) return
		if (SudokuSolver.countSolutions(board, 2) != 1) return
		successfulRecognitionCount++
		if (board.valuesCount > (bestCollection?.valuesCount ?: 0)) {
			bestCollection = board
		}
		if (successfulRecognitionCount >= NUMBER_OF_REQUIRED_VALID_PUZZLE_RECOGNITIONS) {
			this.setResult(RESULT_OK, Intent().putExtra(Tag.CELL_COLLECTION, bestCollection!!.serialize()))
			finish()
		}
	}

	private fun compositeViewFinder(background: Mat, viewFinder: Mat) {
		if (background.size() != viewFinder.size()) return
		Core.addWeighted(background, 0.5, viewFinder, 0.3, 0.0, background)
		val y = (background.height() * 0.05).toInt()
		val markerSize = 40
		var x = background.width() / 2 - (NUMBER_OF_REQUIRED_VALID_PUZZLE_RECOGNITIONS - 1) * markerSize * 2 / 2
		for (i in 1..NUMBER_OF_REQUIRED_VALID_PUZZLE_RECOGNITIONS) {
			val color = if (i <= successfulRecognitionCount) GREEN else RED
			Imgproc.drawMarker(background, Point(x.toDouble(), y.toDouble()), color, Imgproc.MARKER_SQUARE, markerSize)
			x += markerSize * 2
		}
	}

	private fun compositeDebugInfo(background: Mat) {
		val imageToShow = synchronized(this) { imageCorrected?.clone() } ?: return
		if (imageToShow.empty()) { imageToShow.release(); return }
		if (imageToShow.type() == CvType.CV_8UC1) {
			Imgproc.cvtColor(imageToShow, imageToShow, Imgproc.COLOR_GRAY2BGRA)
		}
		
		val rotation = if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.R) {
			display?.rotation
		} else {
			@Suppress("DEPRECATION")
			(getSystemService(WINDOW_SERVICE) as WindowManager).defaultDisplay.rotation
		}
		val isPortrait = rotation == Surface.ROTATION_0 || rotation == Surface.ROTATION_180

		imageToShow.drawGrid(SUDOKU_SIZE, SUDOKU_SIZE, RED, 100)
		lastRecognizedBoard?.let { imageToShow.printInValuesScaled(it, 1.0, isPortrait) }

		val scale = background.height() * 0.4 / imageToShow.height()
		val displayMat = Mat()
		Imgproc.resize(imageToShow, displayMat, Size(imageToShow.width() * scale, imageToShow.height() * scale))
		
		val rows = min(background.rows(), displayMat.rows())
		val cols = min(background.cols(), displayMat.cols())
		val sub = background.submat(0, rows, 0, cols)
		val overlay = displayMat.submat(0, rows, 0, cols)
		Core.addWeighted(sub, 0.0, overlay, 1.0, 0.0, sub)
		overlay.release(); sub.release(); displayMat.release(); imageToShow.release()
	}

	private fun removePerspective(srcImage: Mat?, dstImage: Mat?, contour: MatOfPoint2f) {
		val cornerPoints = findCornerPoints(contour.toArray())
		val targetSize = 450.0
		val padding = 10.0
		val rect = MatOfPoint2f(*cornerPoints)
		val dst = MatOfPoint2f(
			Point(padding, padding), Point(targetSize - padding, padding),
			Point(targetSize - padding, targetSize - padding), Point(padding, targetSize - padding)
		)
		val transform = Geometry.getPerspectiveTransform(rect, dst)
		Imgproc.warpPerspective(srcImage, dstImage, transform, Size(targetSize, targetSize))
		rect.release(); dst.release(); transform.release()
	}

	private fun findCornerPoints(points: Array<Point>): Array<Point> {
		var maxSum = Double.MIN_VALUE; var maxSumIdx = 0
		var minSum = Double.MAX_VALUE; var minSumIdx = 0
		var maxDiff = Double.MIN_VALUE; var maxDiffIdx = 0
		var minDiff = Double.MAX_VALUE; var minDiffIdx = 0
		for (i in points.indices) {
			val sum = points[i].x + points[i].y
			val diff = points[i].y - points[i].x
			if (sum > maxSum) { maxSum = sum; maxSumIdx = i }
			if (sum < minSum) { minSum = sum; minSumIdx = i }
			if (diff > maxDiff) { maxDiff = diff; maxDiffIdx = i }
			if (diff < minDiff) { minDiff = diff; minDiffIdx = i }
		}
		return arrayOf(points[minSumIdx], points[minDiffIdx], points[maxSumIdx], points[maxDiffIdx])
	}

	private fun findSudokuBoardContour(detectionGray: Mat?): MatOfPoint2f? {
		val edges = Mat()
		Imgproc.Canny(detectionGray, edges, 200.0, 255.0)
		contours.clear()
		Imgproc.findContours(edges, contours, Mat(), Imgproc.RETR_TREE, Imgproc.CHAIN_APPROX_SIMPLE)
		if (contours.isEmpty()) { edges.release(); return null }
		var maxA = 0.0; var imax = 0
		for (i in contours.indices) {
			val area = Geometry.contourArea(contours[i])
			if (area > maxA) { maxA = area; imax = i }
		}
		val c2f = MatOfPoint2f(*contours[imax].toArray())
		val approx = MatOfPoint2f()
		val perimeter = Geometry.arcLength(c2f, true)
		Geometry.approxPolyDP(c2f, approx, 0.02 * perimeter, true)
		edges.release(); c2f.release()
		return approx
	}

	companion object {
		private const val TAG = "SudokuScanActivity"
		val RED = Scalar(255.0, 0.0, 0.0)
		val GREEN = Scalar(0.0, 255.0, 0.0)
		val DARK_GREEN = Scalar(0.0, 127.0, 0.0)
		val WHITE = Scalar(255.0, 255.0, 255.0)
	}
}

internal fun Mat.printInValuesScaled(lastRecognizedBoard: Array<IntArray>, fontScaleBase: Double, rotate90CW: Boolean = false) {
	val targetMat = if (rotate90CW) {
		val rotated = Mat()
		Core.rotate(this, rotated, Core.ROTATE_90_COUNTERCLOCKWISE)
		rotated
	} else {
		this
	}

	val grid = targetMat.getGridInfo()
	for (row in 0 until SUDOKU_SIZE) {
		for (col in 0 until SUDOKU_SIZE) {
			val value = if (rotate90CW) {
				// Map row/col from original upright board to the CCW rotated Mat
				// Original(r, c) -> RotatedCCW: new_r = SUDOKU_SIZE - 1 - c, new_c = r
				lastRecognizedBoard[col][SUDOKU_SIZE - 1 - row]
			} else {
				lastRecognizedBoard[row][col]
			}

			if (value != 0) {
				val text = "$value"
				val font = Imgproc.FONT_HERSHEY_DUPLEX
				val fontScale = 1.5 * fontScaleBase
				val thickness = (2 * fontScaleBase).toInt().coerceAtLeast(1)
				val textSize = Imgproc.getTextSize(text, font, fontScale, thickness, null)
				
				val textLocation = Point(
					grid.getColX(col + 0.5) - textSize.width / 2, 
					grid.getRowY(row + 0.5) + textSize.height / 2
				)
				Imgproc.putText(targetMat, text, textLocation, font, fontScale, SudokuScanActivity.RED, thickness)
			}
		}
	}

	if (rotate90CW) {
		Core.rotate(targetMat, this, Core.ROTATE_90_CLOCKWISE)
		targetMat.release()
	}
}

internal fun Mat.drawGrid(rows: Int, cols: Int, color: Scalar, thicknessDivisor: Int) {
	val grid = getGridInfo()
	for (row in 0..rows) {
		val y = grid.getRowY(row.toDouble())
		Imgproc.line(this, Point(grid.minX, y), Point(grid.maxX, y), color, (grid.gridHeight / thicknessDivisor).toInt().coerceAtLeast(1))
	}
	for (col in 0..cols) {
		val x = grid.getColX(col.toDouble())
		Imgproc.line(this, Point(x, grid.minY), Point(x, grid.maxY), color, (grid.gridWidth / thicknessDivisor).toInt().coerceAtLeast(1))
	}
}

internal fun Mat.getGridInfo(): GridParams {
	return GridParams().apply {
		xPadding = width().toDouble() / 60
		yPadding = height().toDouble() / 60
		minX = xPadding
		minY = yPadding
		maxX = width().toDouble() - xPadding
		maxY = height().toDouble() - yPadding
		gridWidth = maxX - minX
		gridHeight = maxY - minY
		cellWidth = gridWidth / SUDOKU_SIZE
		cellHeight = gridHeight / SUDOKU_SIZE
	}
}

class GridParams {
	var xPadding: Double = 0.0; var yPadding: Double = 0.0
	var minX: Double = 0.0; var maxX: Double = 0.0
	var minY: Double = 0.0; var maxY: Double = 0.0
	var gridHeight: Double = 0.0; var gridWidth: Double = 0.0
	var cellHeight: Double = 0.0; var cellWidth: Double = 0.0
	fun getColX(col: Double): Double = minX + gridWidth * col / SUDOKU_SIZE
	fun getRowY(row: Double): Double = minY + gridHeight * row / SUDOKU_SIZE
}
