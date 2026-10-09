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

package org.moire.opensudoku.ui.board

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import org.moire.opensudoku.game.Cell
import org.moire.opensudoku.game.HintHighlight
import org.moire.opensudoku.game.SudokuBoard
import org.moire.opensudoku.gui.settings.DoubleMarksMode
import org.moire.opensudoku.gui.settings.SameValueHighlightMode
import org.moire.opensudoku.gui.settings.WrongValueHighlightMode
import org.moire.opensudoku.ui.theme.LocalSudokuColors

fun getCellTintColor(colorIndex: Int, isDark: Boolean): Color? {
    if (colorIndex !in 1..9) return null
    return if (isDark) {
        when (colorIndex) {
            1 -> Color(0xFF4A1C1C)
            2 -> Color(0xFF4A2F1C)
            3 -> Color(0xFF423D15)
            4 -> Color(0xFF1D3D20)
            5 -> Color(0xFF193B3E)
            6 -> Color(0xFF1A314A)
            7 -> Color(0xFF1F2648)
            8 -> Color(0xFF381B46)
            9 -> Color(0xFF451932)
            else -> null
        }
    } else {
        when (colorIndex) {
            1 -> Color(0xFFFFCDD2)
            2 -> Color(0xFFFFE0B2)
            3 -> Color(0xFFFFF9C4)
            4 -> Color(0xFFC8E6C9)
            5 -> Color(0xFFB2EBF2)
            6 -> Color(0xFFBBDEFB)
            7 -> Color(0xFFC5CAE9)
            8 -> Color(0xFFE1BEE7)
            9 -> Color(0xFFF8BBD0)
            else -> null
        }
    }
}


@Composable
fun SudokuBoardCanvas(
    board: SudokuBoard,
    boardVersion: Int = 0,
    selectedRow: Int = -1,
    selectedCol: Int = -1,
    touchedRow: Int = -1,
    touchedCol: Int = -1,
    highlightedValue: Int = 0,
    highlightWrongValues: WrongValueHighlightMode = WrongValueHighlightMode.INDIRECT,
    highlightTouchedCell: Boolean = true,
    sameValueHighlightMode: SameValueHighlightMode = SameValueHighlightMode.NUMBERS_AND_MARK_VALUES,
    doubleMarksMode: DoubleMarksMode = DoubleMarksMode.WITH_CORNER,
    isEvenBoxColoringEnabled: Boolean = true,
    isBackgroundColorEnabled: Boolean = true,
    modifier: Modifier = Modifier,
    onCellClicked: (row: Int, col: Int) -> Unit = { _, _ -> }
) {
    @Suppress("UNUSED_EXPRESSION")
    boardVersion // Read to trigger recomposition when board changes

    val colors = LocalSudokuColors.current
    val textMeasurer = rememberTextMeasurer()
    val density = LocalDensity.current

    val thinLineWidth = with(density) { 1.dp.toPx() }
    val sectorLineWidth = with(density) { 2.5.dp.toPx() }
    val selectionBorderWidth = with(density) { 3.dp.toPx() }

    BoxWithConstraints(
        modifier = modifier,
        contentAlignment = Alignment.Center
    ) {
        val boardSize = if (maxHeight == Dp.Infinity || maxHeight.value <= 0f) {
            maxWidth
        } else if (maxWidth == Dp.Infinity || maxWidth.value <= 0f) {
            maxHeight
        } else {
            minOf(maxWidth, maxHeight)
        }

        Canvas(
            modifier = Modifier
                .size(boardSize)
                .pointerInput(board) {
                    detectTapGestures { offset ->
                        val cellWidth = size.width / 9f
                        val cellHeight = size.height / 9f
                        val col = (offset.x / cellWidth).toInt().coerceIn(0, 8)
                        val row = (offset.y / cellHeight).toInt().coerceIn(0, 8)
                        onCellClicked(row, col)
                    }
                }
        ) {
            @Suppress("UNUSED_EXPRESSION")
            boardVersion // Read inside Canvas DrawScope to invalidate cached draw

            val cellWidth = size.width / 9f
            val cellHeight = size.height / 9f
            val mainTextSizeSp = (cellHeight * 0.65f / density.density).sp
            val markTextSizeSp = (cellHeight * 0.22f / density.density).sp

        // 1. Draw cell backgrounds
        for (row in 0..8) {
            for (col in 0..8) {
                val cell = board.getCell(row, col)
                val cellLeft = col * cellWidth
                val cellTop = row * cellHeight
                val boxNumber = (row / 3) + (col / 3) + 1

                val isInvalid = shouldHighlightAsInvalid(cell, board, highlightWrongValues)
                val isTouched = highlightTouchedCell && (row == touchedRow || col == touchedCol)
                val isSameValue = shouldHighlightSameValue(cell, highlightedValue, sameValueHighlightMode)
                val isSameMark = shouldHighlightSameMark(cell, highlightedValue, sameValueHighlightMode, doubleMarksMode)

                val cellTint = if (isBackgroundColorEnabled) getCellTintColor(cell.color, colors.isDark) else null
                val backgroundColor = when {
                    isInvalid -> colors.cellInvalidBackground
                    cell.hintHighlight == HintHighlight.TARGET -> colors.cellSelectedBorder.copy(alpha = 0.35f)
                    cell.hintHighlight == HintHighlight.CAUSE -> colors.cellTouchedBackground
                    cell.hintHighlight == HintHighlight.REGION -> colors.cellHighlightedBackground
                    isSameValue -> colors.cellHighlightedBackground
                    isSameMark -> colors.cellHighlightedBackground
                    cellTint != null -> cellTint
                    isTouched -> colors.cellTouchedBackground
                    isEvenBoxColoringEnabled && (boxNumber % 2 == 0) -> {
                        if (cell.isEditable) colors.cellEvenBoxBackground else colors.cellGivenBackground
                    }
                    !cell.isEditable -> colors.cellGivenBackground
                    else -> colors.cellBackground
                }

                drawRect(
                    color = backgroundColor,
                    topLeft = Offset(cellLeft, cellTop),
                    size = Size(cellWidth, cellHeight)
                )

                // Draw cell value
                if (cell.value != 0) {
                    val textColor = when {
                        isInvalid -> colors.textInvalid
                        isSameValue -> colors.textHighlighted
                        !cell.isEditable -> colors.textGivenValue
                        else -> colors.textValue
                    }
                    val fontWeight = if (!cell.isEditable) FontWeight.Bold else FontWeight.Medium

                    val textLayout = textMeasurer.measure(
                        text = "${cell.value}",
                        style = TextStyle(
                            fontSize = mainTextSizeSp,
                            color = textColor,
                            fontWeight = fontWeight
                        )
                    )

                    drawText(
                        textLayoutResult = textLayout,
                        topLeft = Offset(
                            cellLeft + (cellWidth - textLayout.size.width) / 2f,
                            cellTop + (cellHeight - textLayout.size.height) / 2f
                        )
                    )
                } else {
                    // Draw cell pencil marks
                    drawCellMarks(
                        cell = cell,
                        cellLeft = cellLeft,
                        cellTop = cellTop,
                        cellWidth = cellWidth,
                        cellHeight = cellHeight,
                        highlightedValue = highlightedValue,
                        sameValueHighlightMode = sameValueHighlightMode,
                        doubleMarksMode = doubleMarksMode,
                        markTextSizeSp = markTextSizeSp,
                        colors = colors,
                        textMeasurer = textMeasurer
                    )
                }

                // Draw selected cell highlight
                if (row == selectedRow && col == selectedCol) {
                    drawRect(
                        color = colors.cellSelectedBorder,
                        topLeft = Offset(
                            cellLeft + selectionBorderWidth / 2f,
                            cellTop + selectionBorderWidth / 2f
                        ),
                        size = Size(
                            cellWidth - selectionBorderWidth,
                            cellHeight - selectionBorderWidth
                        ),
                        style = Stroke(width = selectionBorderWidth)
                    )
                }
            }
        }

        // 2. Draw 9x9 thin grid lines
        for (i in 0..9) {
            val pos = i * cellWidth
            drawLine(
                color = colors.gridLine,
                start = Offset(pos, 0f),
                end = Offset(pos, size.height),
                strokeWidth = thinLineWidth
            )
            drawLine(
                color = colors.gridLine,
                start = Offset(0f, pos),
                end = Offset(size.width, pos),
                strokeWidth = thinLineWidth
            )
        }

        // 3. Draw 3x3 thick sector lines
        for (i in 0..3) {
            val pos = i * (cellWidth * 3)
            drawLine(
                color = colors.sectorLine,
                start = Offset(pos, 0f),
                end = Offset(pos, size.height),
                strokeWidth = sectorLineWidth
            )
            drawLine(
                color = colors.sectorLine,
                start = Offset(0f, pos),
                end = Offset(size.width, pos),
                strokeWidth = sectorLineWidth
            )
        }
    }
}
}



private fun shouldHighlightAsInvalid(
    cell: Cell,
    board: SudokuBoard,
    highlightWrongValues: WrongValueHighlightMode
): Boolean {
    if (cell.value == 0 || !cell.isEditable) return false
    return when (highlightWrongValues) {
        WrongValueHighlightMode.OFF -> false
        WrongValueHighlightMode.DIRECT -> {
            board.validateAllCells()
            !cell.isValid
        }
        WrongValueHighlightMode.INDIRECT -> {
            board.solutionCount
            !cell.isCorrect
        }
    }
}

private fun shouldHighlightSameValue(
    cell: Cell,
    highlightedValue: Int,
    sameValueHighlightMode: SameValueHighlightMode
): Boolean {
    if (highlightedValue == 0 || cell.value == 0) return false
    return when (sameValueHighlightMode) {
        SameValueHighlightMode.NUMBERS,
        SameValueHighlightMode.NUMBERS_AND_MARK_VALUES,
        SameValueHighlightMode.NUMBERS_AND_MARK_CELLS -> cell.value == highlightedValue
        else -> false
    }
}

private fun shouldHighlightSameMark(
    cell: Cell,
    highlightedValue: Int,
    sameValueHighlightMode: SameValueHighlightMode,
    doubleMarksMode: DoubleMarksMode
): Boolean {
    if (highlightedValue == 0 || cell.value != 0) return false
    if (sameValueHighlightMode != SameValueHighlightMode.NUMBERS_AND_MARK_CELLS) return false
    return cell.primaryMarks.hasNumber(highlightedValue) ||
            (doubleMarksMode != DoubleMarksMode.SINGLE && cell.secondaryMarks.hasNumber(highlightedValue))
}

private fun androidx.compose.ui.graphics.drawscope.DrawScope.drawCellMarks(
    cell: Cell,
    cellLeft: Float,
    cellTop: Float,
    cellWidth: Float,
    cellHeight: Float,
    highlightedValue: Int,
    sameValueHighlightMode: SameValueHighlightMode,
    doubleMarksMode: DoubleMarksMode,
    markTextSizeSp: androidx.compose.ui.unit.TextUnit,
    colors: org.moire.opensudoku.ui.theme.SudokuColorScheme,
    textMeasurer: androidx.compose.ui.text.TextMeasurer
) {
    if (doubleMarksMode == DoubleMarksMode.SINGLE) {
        // Standard positional 3x3 marks
        for (digit in 1..9) {
            if (cell.primaryMarks.hasNumber(digit)) {
                val markCol = (digit - 1) % 3
                val markRow = (digit - 1) / 3
                val markX = cellLeft + (markCol + 0.5f) * (cellWidth / 3f)
                val markY = cellTop + (markRow + 0.5f) * (cellHeight / 3f)

                val isHighlighted = digit == highlightedValue &&
                        sameValueHighlightMode == SameValueHighlightMode.NUMBERS_AND_MARK_VALUES

                if (isHighlighted) {
                    drawCircle(
                        color = colors.textMarkHighlighted.copy(alpha = 0.25f),
                        radius = cellWidth / 7f,
                        center = Offset(markX, markY)
                    )
                }

                val layout = textMeasurer.measure(
                    text = "$digit",
                    style = TextStyle(
                        fontSize = markTextSizeSp,
                        color = if (isHighlighted) colors.textMarkHighlighted else colors.textMark,
                        fontWeight = if (isHighlighted) FontWeight.Bold else FontWeight.Normal
                    )
                )

                drawText(
                    textLayoutResult = layout,
                    topLeft = Offset(markX - layout.size.width / 2f, markY - layout.size.height / 2f)
                )
            }
        }
    } else {
        // Double marks: primary marks in horizontal center row, secondary marks in corners
        val primaryValues = cell.primaryMarks.marksValues
        if (primaryValues.isNotEmpty()) {
            val colCount = primaryValues.size
            primaryValues.forEachIndexed { index, digit ->
                val markX = cellLeft + (index + 0.5f) * (cellWidth / colCount.toFloat())
                val markY = cellTop + cellHeight * 0.5f

                val isHighlighted = digit == highlightedValue &&
                        sameValueHighlightMode == SameValueHighlightMode.NUMBERS_AND_MARK_VALUES

                if (isHighlighted) {
                    drawCircle(
                        color = colors.textMarkHighlighted.copy(alpha = 0.25f),
                        radius = cellWidth / 7f,
                        center = Offset(markX, markY)
                    )
                }

                val layout = textMeasurer.measure(
                    text = "$digit",
                    style = TextStyle(
                        fontSize = markTextSizeSp,
                        color = if (isHighlighted) colors.textMarkHighlighted else colors.textMark,
                        fontWeight = FontWeight.Bold
                    )
                )

                drawText(
                    textLayoutResult = layout,
                    topLeft = Offset(markX - layout.size.width / 2f, markY - layout.size.height / 2f)
                )
            }
        }

        // Secondary marks: corners (top-left, top-right, bottom-left, bottom-right)
        val secondaryValues = cell.secondaryMarks.marksValues
        if (secondaryValues.isNotEmpty()) {
            secondaryValues.forEachIndexed { index, digit ->
                val (cornerX, cornerY) = when (index % 4) {
                    0 -> (cellLeft + cellWidth * 0.2f) to (cellTop + cellHeight * 0.2f)
                    1 -> (cellLeft + cellWidth * 0.8f) to (cellTop + cellHeight * 0.2f)
                    2 -> (cellLeft + cellWidth * 0.2f) to (cellTop + cellHeight * 0.8f)
                    else -> (cellLeft + cellWidth * 0.8f) to (cellTop + cellHeight * 0.8f)
                }

                val isHighlighted = digit == highlightedValue &&
                        sameValueHighlightMode == SameValueHighlightMode.NUMBERS_AND_MARK_VALUES

                if (isHighlighted) {
                    drawCircle(
                        color = colors.textMarkHighlighted.copy(alpha = 0.25f),
                        radius = cellWidth / 7f,
                        center = Offset(cornerX, cornerY)
                    )
                }

                val layout = textMeasurer.measure(
                    text = "$digit",
                    style = TextStyle(
                        fontSize = (markTextSizeSp.value * 0.85f).sp,
                        color = if (isHighlighted) colors.textMarkHighlighted else colors.textMark,
                        fontWeight = FontWeight.Normal
                    )
                )

                drawText(
                    textLayoutResult = layout,
                    topLeft = Offset(cornerX - layout.size.width / 2f, cornerY - layout.size.height / 2f)
                )
            }
        }
    }
}
