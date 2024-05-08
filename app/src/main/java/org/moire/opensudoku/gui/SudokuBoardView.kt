/*
 * This file is part of Open Sudoku - an open-source Sudoku game.
 * Copyright (C) 2009-2024 by original authors.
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
package org.moire.opensudoku.gui

import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Rect
import android.os.Looper
import android.util.AttributeSet
import android.view.KeyEvent
import android.view.MotionEvent
import android.view.View
import android.view.animation.AlphaAnimation
import android.view.animation.Animation
import androidx.annotation.ColorInt
import com.google.android.material.color.MaterialColors
import org.moire.opensudoku.R
import org.moire.opensudoku.game.Cell
import org.moire.opensudoku.game.CellCollection
import org.moire.opensudoku.game.CellMarks
import org.moire.opensudoku.game.SudokuGame
import org.moire.opensudoku.utils.splitToN
import kotlin.math.min
import kotlin.math.roundToInt

/**
 * Sudoku board widget.
 */
class SudokuBoardView(context: Context, attrs: AttributeSet? = null) : View(context, attrs) {
	private var blinkingDigit: Int = 0
	private val blinker = Blinker(this)
	var mSelectedCell: Cell? = null
		private set(value) {
			if (field !== value) {
				field = value
				onCellSelectedListener(value)
			}
		}

	private var mCellWidth = 0f
	private var mCellHeight = 0f
	private var mTouchedCell: Cell? = null
	internal var mHighlightedValue = 0
	internal var highlightDirectlyWrongValues = true
		set(value) {
			field = value
			postInvalidate()
		}
	internal var highlightIndirectlyWrongValues = true
		set(value) {
			field = value
			postInvalidate()
		}
	internal var highlightTouchedCell = true
	internal var autoHideTouchedCellHint = true
	internal var highlightSimilarCells = HighlightMode.NONE
	internal var isDoubleMarksEnabled: Boolean = true

	private lateinit var mGame: SudokuGame
	private lateinit var mCells: CellCollection
	var onReadonlyChangeListener: (() -> Unit)? = null

	/**
	 * Registers callback which will be invoked when user taps the cell.
	 */
	internal var onCellTappedListener: (Cell) -> Unit = {}

	/**
	 * Callback invoked when cell is selected. Cell selection can change without user interaction.
	 */
	internal lateinit var onCellSelectedListener: (Cell?) -> Unit
	private val mLinePaint = Paint()
	private val mSectorLinePaint = Paint()
	private val mText = Paint()
	private val mTextReadOnly = Paint()
	private val mTextSecondary = Paint()
	private val mTextTouched = Paint()
	private val mTextFocused = Paint()
	private val mTextHighlighted = Paint()
	private val mTextMark = Paint()
	private val mTextMarkSecondary = Paint()
	private val mTextMarkTouched = Paint()
	private val mTextMarkFocused = Paint()
	private val mTextMarkHighlighted = Paint()

	/**
	 * Stores the background and foreground paints for each cell so they can be drawn
	 * in one pass. First two indices are the cell's row and column, the last one is
	 * paints for the cell's background, text, or marks text, respectively.
	 *
	 *
	 * So [1][3][0] is the background ([0]) paint of the cell in the second ([1]) row
	 * in the fourth ([3]) column.
	 */
	private var mPaints: Array<Array<Array<Paint>>>
	private var mNumberLeft = 0
	private var mNumberTop = 0
	private var mMarksTop = 0f
	private var mSectorLineWidth = 0
	private val mBackground = Paint()
	private val mBackgroundSecondary = Paint()
	private val mBackgroundReadOnly = Paint()
	private val mBackgroundTouched = Paint()
	private val mBackgroundFocused = Paint()
	private val mBackgroundHighlighted = Paint()
	private val mTextInvalid = Paint()
	private val mBackgroundInvalid = Paint()
	private val bounds = Rect()
	private val paint = Paint()

	/** Move the cell focus to the right if a value (not mark) is entered  */
	internal var moveCellSelectionOnPress = false

	init {
		isFocusable = true
		isFocusableInTouchMode = true
		mText.isAntiAlias = true
		mTextReadOnly.isAntiAlias = true
		mTextInvalid.isAntiAlias = true
		mTextSecondary.isAntiAlias = true
		mTextTouched.isAntiAlias = true
		mTextFocused.isAntiAlias = true
		mTextHighlighted.isAntiAlias = true
		mTextMark.isAntiAlias = true
		mTextMarkSecondary.isAntiAlias = true
		mTextMarkFocused.isAntiAlias = true
		mTextMarkTouched.isAntiAlias = true
		mTextMarkHighlighted.isAntiAlias = true
		mPaints = Array(9) { Array(9) { arrayOf(mBackground, mText, mTextMark) } }
		setAllColorsFromThemedContext(context)
		contentDescription = context.getString(R.string.sudoku_board_widget)
	}

	override fun onDraw(canvas: Canvas) {
		super.onDraw(canvas)

		val width = width - paddingRight
		val height = height - paddingBottom
		val paddingLeft = paddingLeft
		val paddingTop = paddingTop

		// Ensure the whole canvas starts with the background colour, in case any other colours are transparent.
		canvas.drawRect(0f, 0f, width.toFloat(), height.toFloat(), mBackground)

		// draw cells
		var cellLeft: Int
		var cellTop: Int
		val numberAscent = mText.ascent()
		val marksAscent = mTextMark.ascent()
		if (highlightIndirectlyWrongValues) {
			mCells.solutionCount // make sure solution is known for cells to use for highlighting
		}
		for (row in 0..8) {
			for (col in 0..8) {
				// Default colours for ordinary cells
				mPaints[row][col][0] = mBackground
				mPaints[row][col][1] = mText
				mPaints[row][col][2] = mTextMark
				val cell = mCells.getCell(row, col)

				// Even boxes
				if (mBackgroundSecondary.color != Color.TRANSPARENT) {
					val boxNumber = row / 3 + col / 3 + 1 // 1-based
					if (boxNumber % 2 == 0) {
						mPaints[row][col][0] = mBackgroundSecondary
						mPaints[row][col][1] = mTextSecondary
						mPaints[row][col][2] = mTextMarkSecondary
					} else {
						mPaints[row][col][0] = mBackground
						mPaints[row][col][1] = mText
						mPaints[row][col][2] = mTextMark
					}
				}

				// Read-only (given digit) cells
				if (!cell.isEditable) {
					mPaints[row][col][0] = mBackgroundReadOnly
					mPaints[row][col][1] = mTextReadOnly
				}

				if (shouldHighlightCell(cell)) {
					mPaints[row][col][0] = mBackgroundHighlighted
					if (cell.isEditable) mPaints[row][col][1] = mTextHighlighted
					mPaints[row][col][2] = mTextMarkHighlighted
				}

				// Seeing that a cell is invalid is more important than it being highlighted. Only mark editable cells as errors, there's no point
				// marking a given cell with an error (partly because the user can't change it, and partly because then the user can't easily see which
				// of the cells containing the error are editable).
				if (highlightDirectlyWrongValues && cell.value != 0 && cell.isEditable && !cell.isValid) {
					mPaints[row][col][0] = mBackgroundInvalid
					mPaints[row][col][1] = mTextInvalid
					mPaints[row][col][2] = mTextMark // Not read, set to avoid risk of NPEs
				}
				if (highlightIndirectlyWrongValues && cell.value != 0 && !cell.matchesSolution) {
					mPaints[row][col][0] = mBackgroundInvalid
					mPaints[row][col][1] = mTextInvalid
					mPaints[row][col][2] = mTextMark // Not read, set to avoid risk of NPEs
				}

				// Highlight this cell if (a) we're highlighting cells in the same row/column as the touched cell, and (b) this cell is in that row or column.
				val touchedCell = mTouchedCell
				if (highlightTouchedCell && touchedCell != null) {
					val touchedRow = touchedCell.rowIndex
					val touchedCol = touchedCell.columnIndex
					if (row == touchedRow || col == touchedCol) {
						mPaints[row][col][0] = mBackgroundTouched
						mPaints[row][col][1] = mTextTouched
						mPaints[row][col][2] = mTextMarkTouched
					}
				}
				cellLeft = (col * mCellWidth + paddingLeft).roundToInt()
				cellTop = (row * mCellHeight + paddingTop).roundToInt()

				// Draw the cell background
				canvas.drawRect(cellLeft.toFloat(), cellTop.toFloat(), cellLeft + mCellWidth, cellTop + mCellHeight, mPaints[row][col][0])

				// Draw cell contents
				val value = cell.value
				if (value != 0) {
					if (value != blinkingDigit) { // draw the digit if not in the blinking phase, otherwise hide the digit
						canvas.drawText("$value", (cellLeft + mNumberLeft).toFloat(), cellTop + mNumberTop - numberAscent, mPaints[row][col][1])
					}
				} else {
					// Each cell is divided to 3 rows for all marks drawing
					if (!isDoubleMarksEnabled) {
						for (number in cell.centralMarks.marksValues) {
							val numberOfCols = 3
							val markRow = (number - 1) / numberOfCols
							val markCol = (number - 1) % numberOfCols
							val markNumber = "$number"
							val charWidth = mPaints[row][col][2].getCharWidth(markNumber)
							val markSpaceWidth = mCellWidth / (numberOfCols + 1f)
							val posX = cellLeft + (markCol + 1f) * markSpaceWidth - charWidth / 2f
							val posY = cellTop + mMarksTop - marksAscent + markRow * mPaints[row][col][2].textSize

							if (number == mHighlightedValue && highlightSimilarCells == HighlightMode.NUMBERS_AND_MARK_VALUES) {
								canvas.drawCircle(
									posX + charWidth / 2f,
									posY - mPaints[row][col][2].textSize * 0.38f,
									mPaints[row][col][2].textSize * 0.6f,
									mBackgroundHighlighted
								)
							}

							canvas.drawText(markNumber, posX, posY, mPaints[row][col][2])
						}
					} else {
						if (!cell.centralMarks.isEmpty) { // central marks are drawn in the 2nd row only, centre-aligned.
							drawMarks(mPaints[row][col][2], cell.centralMarks.marksValues, canvas, cellTop, cellLeft, MarkPlacement.CENTER)
						}
						if (!cell.cornerMarks.isEmpty) { // corner marks go to 1st and 3rd row corners
							cell.cornerMarks.marksValues.sort()
							val splitMarks = cell.cornerMarks.marksValues.splitToN(4)
							drawMarks(mPaints[row][col][2], splitMarks[0], canvas, cellTop, cellLeft, MarkPlacement.TOP_LEFT)
							drawMarks(mPaints[row][col][2], splitMarks[1], canvas, cellTop, cellLeft, MarkPlacement.TOP_RIGHT)
							drawMarks(mPaints[row][col][2], splitMarks[2], canvas, cellTop, cellLeft, MarkPlacement.BOTTOM_LEFT)
							drawMarks(mPaints[row][col][2], splitMarks[3], canvas, cellTop, cellLeft, MarkPlacement.BOTTOM_RIGHT)
						}
					}
				}
			}
		}

		// draw vertical lines
		for (c in 0..9) {
			val x = c * mCellWidth + paddingLeft
			canvas.drawLine(x, paddingTop.toFloat(), x, height.toFloat(), mLinePaint)
		}

		// draw horizontal lines
		for (rowIndex in 0..9) {
			val y = rowIndex * mCellHeight + paddingTop
			canvas.drawLine(paddingLeft.toFloat(), y, width.toFloat(), y, mLinePaint)
		}
		val sectorLineWidth1 = mSectorLineWidth / 2
		val sectorLineWidth2 = sectorLineWidth1 + mSectorLineWidth % 2

		// draw sector (thick) lines
		var c = 0
		while (c <= 9) {
			val x = c * mCellWidth + paddingLeft
			canvas.drawRect(x - sectorLineWidth1, paddingTop.toFloat(), x + sectorLineWidth2, height.toFloat(), mSectorLinePaint)
			c += 3
		}
		var r = 0
		while (r <= 9) {
			val y = r * mCellHeight + paddingTop
			canvas.drawRect(paddingLeft.toFloat(), y - sectorLineWidth1, width.toFloat(), y + sectorLineWidth2, mSectorLinePaint)
			r += 3
		}

		// highlight selected cell
		val selectedCell = mSelectedCell
		if (!isReadOnly && selectedCell != null) {
			cellLeft = (selectedCell.columnIndex * mCellWidth).roundToInt() + paddingLeft
			cellTop = (selectedCell.rowIndex * mCellHeight).roundToInt() + paddingTop

			// The stroke is drawn half inside and half outside the given cell. Compensate by adjusting the cell's bounds by half the
			// stroke width to move it entirely inside the cell.
			val halfStrokeWidth = mBackgroundFocused.strokeWidth / 2
			mBackgroundFocused.alpha = 128
			canvas.drawRect(
				cellLeft + halfStrokeWidth,
				cellTop + halfStrokeWidth,
				cellLeft + mCellWidth - halfStrokeWidth,
				cellTop + mCellHeight - halfStrokeWidth,
				mBackgroundFocused
			)
		}
	}

	private fun shouldHighlightCell(cell: Cell): Boolean {
		if (mSelectedCell === cell || mHighlightedValue == 0) {
			return false
		}
		return when (highlightSimilarCells) {
			HighlightMode.NUMBERS, HighlightMode.NUMBERS_AND_MARK_VALUES -> {
				cell.value == mHighlightedValue
			}

			HighlightMode.NUMBERS_AND_MARK_CELLS -> {
				if (cell.value != 0) {
					cell.value == mHighlightedValue
				} else {
					cell.centralMarks.hasNumber(mHighlightedValue) || cell.cornerMarks.hasNumber(mHighlightedValue)
				}
			}

			else -> {
				false
			}
		}
	}

	private fun drawMarks(paintSrc: Paint, marks: List<Int>, canvas: Canvas, cellTop: Int, cellLeft: Int, placement: MarkPlacement) {
		if (marks.isEmpty()) {
			return
		}

		paint.set(paintSrc)
		paint.textAlign = placement.textAlign
		val marksText = marks.joinToString("")

		// Determine the font size to use
		paint.getTextBounds(marksText, 0, marksText.length, bounds)
		if (bounds.width() / mCellWidth > 0.97f) { // if necessary scale down the size of text, and recalculate the bounds
			paint.textSize = paint.textSize * 0.97f * mCellWidth / bounds.width()
			paint.getTextBounds(marksText, 0, marksText.length, bounds)
		}

		// Horizontally align the text
		val offsetX = mCellWidth * placement.xm

		// Vertically align the central marks
		val offsetY = bounds.height() + placement.ym * (mCellHeight - bounds.height())

		if (highlightSimilarCells == HighlightMode.NUMBERS_AND_MARK_VALUES) {
			marks.forEachIndexed { index, value ->
				if (value == mHighlightedValue) {
					var valueXOffset = bounds.width().toFloat() / marks.size.toFloat() * (index.toFloat() + 0.5f)
					valueXOffset = when (placement.textAlign) {
						Paint.Align.CENTER -> offsetX + valueXOffset - bounds.width() / 2f
						Paint.Align.LEFT -> offsetX + valueXOffset + 1
						Paint.Align.RIGHT -> offsetX + valueXOffset - bounds.width() - 1
					}
					canvas.drawCircle(
						cellLeft + valueXOffset,
						cellTop + offsetY - bounds.height() / 2f + 1,
						bounds.height() * 0.7f,
						mBackgroundHighlighted
					)
				}
			}
		}
		canvas.drawText(marksText, cellLeft + offsetX, cellTop + offsetY, paint)
	}

	fun setAllColorsFromThemedContext(context: Context) {
		// Grid lines
		setLineColor(MaterialColors.getColor(context, R.attr.colorLine, Color.BLACK))
		setSectorLineColor(MaterialColors.getColor(context, R.attr.colorSectorLine, Color.BLACK))

		// Normal cell
		setTextColor(MaterialColors.getColor(context, R.attr.colorText, Color.BLACK))
		setTextColorMarks(MaterialColors.getColor(context, R.attr.colorMarksText, Color.BLACK))
		mBackground.color = MaterialColors.getColor(context, R.attr.colorBackground, Color.WHITE)

		// Default view behaviour is to highlight a view that has the focus. This highlights the entire board and leads to incorrect colours.
		defaultFocusHighlightEnabled = false

		// Read-only cell
		colorReadOnlyText = MaterialColors.getColor(context, R.attr.colorReadOnlyText, Color.WHITE)
		colorReadOnlyBackground = MaterialColors.getColor(context, R.attr.colorReadOnlyBackground, Color.RED)

		// Even 3x3 boxes
		setTextColorEven(MaterialColors.getColor(context, R.attr.colorEvenText, Color.BLACK))
		setTextColorMarksEven(MaterialColors.getColor(context, R.attr.colorEvenText, Color.BLACK))
		setBackgroundColorEven(MaterialColors.getColor(context, R.attr.colorEvenBackground, Color.TRANSPARENT))

		// Touched
		setTextColorTouched(MaterialColors.getColor(context, R.attr.colorTouchedText, Color.BLACK))
		setTextColorMarksTouched(MaterialColors.getColor(context, R.attr.colorTouchedMarksText, Color.BLACK))
		setBackgroundColorTouched(MaterialColors.getColor(context, R.attr.colorTouchedBackground, Color.WHITE))

		// Selected / focused
		setBackgroundColorSelected(MaterialColors.getColor(context, R.attr.colorSelectedBackground, Color.WHITE))

		// Highlighted cell
		colorHighlightedText = MaterialColors.getColor(context, R.attr.colorHighlightedText, Color.WHITE)
		setTextColorMarksHighlighted(MaterialColors.getColor(context, R.attr.colorHighlightedMarksText, Color.WHITE))
		colorHighlightedBackground = MaterialColors.getColor(context, R.attr.colorHighlightedBackground, Color.BLACK)

		// Invalid values
		setTextColorError(MaterialColors.getColor(context, R.attr.colorInvalidText, Color.WHITE))
		setBackgroundColorError(MaterialColors.getColor(context, R.attr.colorInvalidBackground, Color.BLACK))
	}

	fun setLineColor(@ColorInt color: Int) {
		mLinePaint.color = color
	}

	fun setSectorLineColor(@ColorInt color: Int) {
		mSectorLinePaint.color = color
	}

	fun setTextColor(@ColorInt color: Int) {
		mText.color = color
	}

	fun setTextColorMarks(@ColorInt color: Int) {
		mTextMark.color = color
	}

	override fun setBackgroundColor(@ColorInt color: Int) {
		mBackground.color = color
	}

	@get:ColorInt
	var colorReadOnlyText: Int
		get() = mTextReadOnly.color
		set(color) {
			mTextReadOnly.color = color
		}

	fun setBackgroundColorEven(@ColorInt color: Int) {
		mBackgroundSecondary.color = color
	}

	@get:ColorInt
	var colorReadOnlyBackground: Int
		get() = mBackgroundReadOnly.color
		set(color) {
			mBackgroundReadOnly.color = color
		}

	fun setBackgroundColorTouched(@ColorInt color: Int) {
		mBackgroundTouched.color = color
	}

	fun setBackgroundColorSelected(@ColorInt color: Int) {
		mBackgroundFocused.color = color
	}

	@get:ColorInt
	var colorHighlightedBackground: Int
		get() = mBackgroundHighlighted.color
		set(color) {
			mBackgroundHighlighted.color = color
		}

	@get:ColorInt
	var colorHighlightedText: Int
		get() = mTextHighlighted.color
		set(color) {
			mTextHighlighted.color = color
		}

	fun setTextColorMarksHighlighted(@ColorInt color: Int) {
		mTextMarkHighlighted.color = color
	}

	fun setTextColorEven(@ColorInt color: Int) {
		mTextSecondary.color = color
	}

	fun setTextColorMarksEven(@ColorInt color: Int) {
		mTextMarkSecondary.color = color
	}

	fun setTextColorTouched(@ColorInt color: Int) {
		mTextTouched.color = color
	}

	fun setTextColorMarksTouched(@ColorInt color: Int) {
		mTextMarkTouched.color = color
	}

	fun setTextColorError(@ColorInt color: Int) {
		mTextInvalid.color = color
	}

	fun setBackgroundColorError(@ColorInt color: Int) {
		mBackgroundInvalid.color = color
	}

	fun setGame(game: SudokuGame) {
		mGame = game
		cells = game.mCells
	}

	var cells: CellCollection
		get() = mCells
		set(cells) {
			mCells = cells
			mCells.ensureOnChangeListener(this::postInvalidate)
			postInvalidate()
		}
	var isReadOnly: Boolean = false
		set(newValue) {
			if (field != newValue) {
				field = newValue
				postInvalidate()
				onReadonlyChangeListener?.invoke()
			}
		}

	fun hideTouchedCellHint() {
		mTouchedCell = null
		postInvalidate()
	}

	fun invokeOnCellSelected() {
		onCellSelectedListener(mSelectedCell)
	}

	override fun onMeasure(widthMeasureSpec: Int, heightMeasureSpec: Int) {
		val widthMode = MeasureSpec.getMode(widthMeasureSpec)
		val widthSize = MeasureSpec.getSize(widthMeasureSpec)
		val heightMode = MeasureSpec.getMode(heightMeasureSpec)
		val heightSize = MeasureSpec.getSize(heightMeasureSpec)
		var width: Int
		var height: Int
		if (widthMode == MeasureSpec.EXACTLY) {
			width = widthSize
		} else {
			width = DEFAULT_BOARD_SIZE
			if (widthMode == MeasureSpec.AT_MOST && width > widthSize) {
				width = widthSize
			}
		}
		if (heightMode == MeasureSpec.EXACTLY) {
			height = heightSize
		} else {
			height = DEFAULT_BOARD_SIZE
			if (heightMode == MeasureSpec.AT_MOST && height > heightSize) {
				height = heightSize
			}
		}
		if (widthMode != MeasureSpec.EXACTLY) {
			width = height
		}
		if (heightMode != MeasureSpec.EXACTLY) {
			height = width
		}
		if (widthMode == MeasureSpec.AT_MOST && width > widthSize) {
			width = widthSize
		}
		if (heightMode == MeasureSpec.AT_MOST && height > heightSize) {
			height = heightSize
		}

		// Ensure the board is square
		height = min(height, width)
		width = height
		mCellWidth = (width - paddingLeft - paddingRight) / 9.0f
		mCellHeight = (height - paddingTop - paddingBottom) / 9.0f
		setMeasuredDimension(width, height)
		val cellTextSize = mCellHeight * 0.75f
		mText.textSize = cellTextSize
		mTextReadOnly.textSize = cellTextSize
		mTextInvalid.textSize = cellTextSize
		mTextSecondary.textSize = cellTextSize
		mTextTouched.textSize = cellTextSize
		mTextFocused.textSize = cellTextSize
		mTextHighlighted.textSize = cellTextSize

		// compute offsets in each cell to center the rendered number
		mNumberLeft = ((mCellWidth - mText.measureText("9")) / 2).toInt()
		mNumberTop = ((mCellHeight - mText.textSize) / 2).toInt()

		// add some offset because in some resolutions marks are cut-off in the top
		mMarksTop = mCellHeight / 50.0f
		val marksTextSize = (mCellHeight - mMarksTop * 2) / 3.0f
		mTextMark.textSize = marksTextSize
		mTextMarkSecondary.textSize = marksTextSize
		mTextMarkFocused.textSize = marksTextSize
		mTextMarkTouched.textSize = marksTextSize
		mTextMarkHighlighted.textSize = marksTextSize
		mSectorLineWidth = computeSectorLineWidth(width, height)
		mBackgroundFocused.style = Paint.Style.STROKE
		mBackgroundFocused.strokeWidth = mSectorLineWidth.toFloat()
	}

	private fun computeSectorLineWidth(widthInPx: Int, heightInPx: Int): Int {
		val sizeInPx = min(widthInPx, heightInPx)
		val dipScale = context.resources.displayMetrics.density
		val sizeInDip = sizeInPx / dipScale
		var sectorLineWidthInDip = 2.0f
		if (sizeInDip > 150) {
			sectorLineWidthInDip = 3.0f
		}
		return (sectorLineWidthInDip * dipScale).toInt()
	}

	override fun onTouchEvent(event: MotionEvent): Boolean {
		if (isReadOnly) return false

		val x = event.x.toInt()
		val y = event.y.toInt()
		when (event.action) {
			MotionEvent.ACTION_DOWN, MotionEvent.ACTION_MOVE -> mTouchedCell = getCellAtPoint(x, y)
			MotionEvent.ACTION_UP -> {
				mSelectedCell = getCellAtPoint(x, y)
				performClick()
			}

			MotionEvent.ACTION_CANCEL -> mTouchedCell = null
		}
		postInvalidate()
		return true
	}

	override fun performClick(): Boolean {
		invalidate() // selected cell has changed, update board as soon as you can
		mSelectedCell?.let(onCellTappedListener)
		if (autoHideTouchedCellHint) {
			mTouchedCell = null
		}
		return super.performClick()
	}

	override fun onKeyDown(keyCode: Int, event: KeyEvent): Boolean {
		if (isReadOnly) return false

		val selectedCell = mSelectedCell

		when (keyCode) {
			KeyEvent.KEYCODE_DPAD_UP -> return moveCellSelection(0, -1)
			KeyEvent.KEYCODE_DPAD_RIGHT -> return moveCellSelection(1, 0)
			KeyEvent.KEYCODE_DPAD_DOWN -> return moveCellSelection(0, 1)
			KeyEvent.KEYCODE_DPAD_LEFT -> return moveCellSelection(-1, 0)
			KeyEvent.KEYCODE_0, KeyEvent.KEYCODE_SPACE, KeyEvent.KEYCODE_DEL -> {
				// clear value in selected cell
				if (selectedCell != null) {
					if (event.isAltPressed) {
						mGame.setCellCentralMarks(selectedCell, CellMarks.EMPTY, true)
					} else if (event.isShiftPressed) {
						mGame.setCellCornerMarks(selectedCell, CellMarks.EMPTY, true)
					} else {
						mGame.setCellValue(selectedCell, 0, true)
						moveCellSelectionRight()
					}
				}
				return true
			}

			KeyEvent.KEYCODE_DPAD_CENTER -> {
				selectedCell?.let(onCellTappedListener)
				return true
			}
		}

		if (keyCode >= KeyEvent.KEYCODE_1 && keyCode <= KeyEvent.KEYCODE_9 && selectedCell != null) {
			val selNumber = keyCode - KeyEvent.KEYCODE_0
			if (event.isAltPressed) {    // add or remove number in cell's central marks
				mGame.setCellCentralMarks(selectedCell, selectedCell.centralMarks.toggleNumber(selNumber), true)
			} else if (event.isShiftPressed) {    // add or remove number in cell's corner marks
				mGame.setCellCornerMarks(selectedCell, selectedCell.cornerMarks.toggleNumber(selNumber), true)
			} else {  // enter number in cell
				mGame.setCellValue(selectedCell, selNumber, true)
				if (moveCellSelectionOnPress) {
					moveCellSelectionRight()
				}
			}
			return true
		}

		return false
	}

	/**
	 * Moves selected cell by one cell to the right. If edge is reached, selection
	 * skips on beginning of another line.
	 */
	fun moveCellSelectionRight() {
		val selectedCell = mSelectedCell ?: return

		if (!moveCellSelection(1, 0)) {
			var selRow = selectedCell.rowIndex
			selRow++
			if (!moveCellSelectionTo(selRow, 0)) {
				moveCellSelectionTo(0, 0)
			}
		}
		postInvalidate()
	}

	/**
	 * Moves selected by vx cells right and vy cells down. vx and vy can be negative. Returns true,
	 * if new cell is selected.
	 *
	 * @param vx Horizontal offset, by which move selected cell.
	 * @param vy Vertical offset, by which move selected cell.
	 */
	private fun moveCellSelection(vx: Int, vy: Int): Boolean {
		val selectedCell = mSelectedCell ?: return false
		val newRow = selectedCell.rowIndex + vy
		val newCol = selectedCell.columnIndex + vx
		return moveCellSelectionTo(newRow, newCol)
	}

	/**
	 * Moves selection to the cell given by row and column index.
	 *
	 * @param row Row index of cell which should be selected.
	 * @param col Column index of cell which should be selected.
	 * @return True, if cell was successfully selected.
	 */
	fun moveCellSelectionTo(row: Int, col: Int): Boolean {
		if (col >= 0 && col < CellCollection.SUDOKU_SIZE && row >= 0 && row < CellCollection.SUDOKU_SIZE) {
			mSelectedCell = mCells.getCell(row, col)
			postInvalidate()
			return true
		}
		return false
	}

	fun clearCellSelection() {
		mSelectedCell = null
		postInvalidate()
	}

	/**
	 * Returns cell at given screen coordinates. Returns null if no cell is found.
	 */
	private fun getCellAtPoint(x: Int, y: Int): Cell? {
		// take into account padding
		val lx = x - paddingLeft
		val ly = y - paddingTop
		val row = (ly / mCellHeight).toInt()
		val col = (lx / mCellWidth).toInt()
		return if (col >= 0 && col < CellCollection.SUDOKU_SIZE && row >= 0 && row < CellCollection.SUDOKU_SIZE) {
			mCells.getCell(row, col)
		} else {
			null
		}
	}

	fun blinkValue(digit: Int) {
		val anim: Animation = AlphaAnimation(0.0f, 1.0f)
		anim.duration = 50 //You can manage the blinking time with this parameter
		anim.startOffset = 20
		anim.repeatMode = Animation.REVERSE
		anim.repeatCount = 4
		blinker.blink(digit)
	}

	enum class HighlightMode {
		NONE,
		NUMBERS,
		NUMBERS_AND_MARK_VALUES,
		NUMBERS_AND_MARK_CELLS,
	}

	companion object {
		const val DEFAULT_BOARD_SIZE = 100

		private class Blinker(private val sudokuBoard: SudokuBoardView) : Timer(250, Looper.getMainLooper()) {
			private var blinkCount = 0
			private var blinkingDigit = 0

			fun blink(newDigit: Int) {
				blinkingDigit = newDigit
				blinkCount = 0
				start()
			}

			override fun step(count: Int, time: Long): Boolean {
				if (sudokuBoard.blinkingDigit == 0) {
					sudokuBoard.blinkingDigit = blinkingDigit
					blinkCount += 1
				} else {
					sudokuBoard.blinkingDigit = 0
					if (blinkCount >= 2) { // stop blinking
						sudokuBoard.postInvalidate()
						return true
					}
				}
				sudokuBoard.postInvalidate()
				return false
			}
		}
	}
}

enum class MarkPlacement(val textAlign: Paint.Align, val xm: Float, val ym: Float) {
	CENTER(Paint.Align.CENTER, 0.5f, 0.5f),
	TOP_LEFT(Paint.Align.LEFT, 0.05f, 0.06f),
	TOP_RIGHT(Paint.Align.RIGHT, 0.97f, 0.06f),
	BOTTOM_LEFT(Paint.Align.LEFT, 0.05f, 0.94f),
	BOTTOM_RIGHT(Paint.Align.RIGHT, 0.97f, 0.94f),
}

internal fun Paint.getCharWidth(singleCharString: String): Float {
	val widths = FloatArray(1)
	getTextWidths(singleCharString, widths)
	return widths[0]
}
