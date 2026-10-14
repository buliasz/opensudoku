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
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.changedToUp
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
import org.moire.opensudoku.ui.theme.getContrastingMarkColor

import org.moire.opensudoku.settings.GameSettingsRepository
import org.moire.opensudoku.settings.LocalGameSettingsRepository

fun getCellTintColor(
    colorIndex: Int,
    isDark: Boolean,
    settingsRepository: GameSettingsRepository? = null
): Color? {
    if (colorIndex !in 1..9) return null
    val defaultColor = if (isDark) {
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
    } ?: return null

    return if (settingsRepository != null) {
        settingsRepository.getCustomCellColor(colorIndex, isDark, defaultColor)
    } else {
        defaultColor
    }
}

fun formatSudokuDigit(digit: Int, font: String): String {
    return if (font.length == 9 && digit in 1..9) {
        font[digit - 1].toString()
    } else {
        "$digit"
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
    doubleMarksMode: DoubleMarksMode = DoubleMarksMode.SINGLE,
    selectedFont: String = "123456789",
    highlightInvalidPencilMarks: Boolean = false,
    isEvenBoxColoringEnabled: Boolean = true,
    isBackgroundColorEnabled: Boolean = true,
    blinkingDigit: Int = 0,
    modifier: Modifier = Modifier,
    onCellClicked: (row: Int, col: Int) -> Unit = { _, _ -> }
) {
    val settingsRepo = LocalGameSettingsRepository.current
    @Suppress("UNUSED_EXPRESSION")
    boardVersion // Read to trigger recomposition when board changes

    val colors = LocalSudokuColors.current
    val textMeasurer = rememberTextMeasurer()
    val density = LocalDensity.current

    val thinLineWidth = with(density) { 1.dp.toPx() }
    val sectorLineWidth = with(density) { 2.5.dp.toPx() }
    val selectionBorderWidth = with(density) { 3.dp.toPx() }

    var activeTouchedRow by remember { mutableStateOf(-1) }
    var activeTouchedCol by remember { mutableStateOf(-1) }
    val effectiveTouchedRow = if (touchedRow >= 0) touchedRow else activeTouchedRow
    val effectiveTouchedCol = if (touchedCol >= 0) touchedCol else activeTouchedCol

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
                    awaitEachGesture {
                        val down = awaitFirstDown()
                        val cellWidth = size.width / 9f
                        val cellHeight = size.height / 9f
                        activeTouchedRow = (down.position.y / cellHeight).toInt().coerceIn(0, 8)
                        activeTouchedCol = (down.position.x / cellWidth).toInt().coerceIn(0, 8)

                        var isClick = true
                        while (true) {
                            val event = awaitPointerEvent()
                            val change = event.changes.firstOrNull() ?: break
                            if (change.changedToUp()) {
                                break
                            }
                            if (change.isConsumed) {
                                isClick = false
                                break
                            }
                            activeTouchedRow = (change.position.y / cellHeight).toInt().coerceIn(0, 8)
                            activeTouchedCol = (change.position.x / cellWidth).toInt().coerceIn(0, 8)
                        }
                        val finalRow = activeTouchedRow
                        val finalCol = activeTouchedCol
                        activeTouchedRow = -1
                        activeTouchedCol = -1
                        if (isClick && finalRow in 0..8 && finalCol in 0..8) {
                            onCellClicked(finalRow, finalCol)
                        }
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
                val isTouched = highlightTouchedCell && (row == effectiveTouchedRow || col == effectiveTouchedCol)
                val isSameValue = shouldHighlightSameValue(cell, highlightedValue, sameValueHighlightMode)
                val isSameMark = shouldHighlightSameMark(cell, highlightedValue, sameValueHighlightMode, doubleMarksMode)

                val cellTint = if (isBackgroundColorEnabled) getCellTintColor(cell.color, colors.isDark, settingsRepo) else null
                val backgroundColor = when {
                    isInvalid -> colors.cellInvalidBackground
                    cell.hintHighlight == HintHighlight.TARGET -> colors.cellSelectedBorder.copy(alpha = 0.35f)
                    cell.hintHighlight == HintHighlight.CAUSE -> colors.cellTouchedBackground
                    cell.hintHighlight == HintHighlight.REGION -> colors.cellHighlightedBackground
                    isSameValue -> colors.cellHighlightedBackground
                    isSameMark -> colors.pencilMarksBackground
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
                if (cell.value != 0 && (blinkingDigit == 0 || cell.value != blinkingDigit)) {
                    val textColor = when {
                        isInvalid -> colors.textInvalid
                        isSameValue -> colors.textHighlighted
                        isTouched -> colors.textTouched
                        !cell.isEditable -> colors.textGivenValue
                        else -> colors.textValue
                    }
                    val fontWeight = if (!cell.isEditable) FontWeight.Bold else FontWeight.Medium

                    val textLayout = textMeasurer.measure(
                        text = formatSudokuDigit(cell.value, selectedFont),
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
                        selectedFont = selectedFont,
                        highlightInvalidPencilMarks = highlightInvalidPencilMarks,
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



fun shouldHighlightAsInvalid(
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

internal fun getSecondaryMarkPosition(values: List<Int>, index: Int, doubleMarksMode: DoubleMarksMode): Int {
    if (doubleMarksMode == DoubleMarksMode.WITH_POSITIONAL) {
        return values[index] - 1
    }

    var atCornerIndex = index
    var remainingSize = values.size

    // top-left corner
    val corner1Count = (remainingSize + 3) / 4
    if (atCornerIndex < corner1Count) {
        return atCornerIndex
    }
    atCornerIndex -= corner1Count
    remainingSize -= corner1Count

    // top-right corner
    val corner2Count = (remainingSize + 2) / 3
    if (atCornerIndex < corner2Count) {
        return 5 - corner2Count + atCornerIndex
    }
    atCornerIndex -= corner2Count
    remainingSize -= corner2Count

    // bottom-left corner
    val corner3Count = (remainingSize + 1) / 2
    if (atCornerIndex < corner3Count) {
        return 5 + atCornerIndex
    }
    atCornerIndex -= corner3Count
    remainingSize -= corner3Count

    // bottom-right corner
    val corner4Count = remainingSize
    return 9 - corner4Count + atCornerIndex
}

internal fun getPrimaryMarkScale(numberOfMarks: Int): Float = when {
    numberOfMarks <= 5 -> 1.0f
    numberOfMarks == 6 -> 0.96f
    numberOfMarks == 7 -> 0.88f
    numberOfMarks == 8 -> 0.80f
    else -> 0.72f
}

internal fun getPrimaryMarkLayout(
    numberOfMarks: Int,
    index: Int,
    cellLeft: Float,
    cellTop: Float,
    cellWidth: Float,
    cellHeight: Float
): Pair<Offset, Float> {
    val circleRadius = minOf(cellWidth / 7f, cellHeight / 7f) * 1.3f
    if (numberOfMarks < 4) {
        val positionShift = 1
        val totalCols = numberOfMarks + 2 * positionShift
        val position = index + positionShift
        val offset = getCellMarkXY(0, totalCols, position, cellLeft, cellTop, cellWidth, cellHeight)
        return offset to circleRadius
    }

    val spanFraction = when (numberOfMarks) {
        4 -> 0.62f
        5 -> 0.72f
        6 -> 0.80f
        7 -> 0.86f
        8 -> 0.90f
        else -> 0.94f
    }
    val span = cellWidth * spanFraction
    val spacing = span / (numberOfMarks - 1)
    val centerX = cellLeft + cellWidth * 0.5f
    val centerY = cellTop + cellHeight * 0.5f
    val posX = centerX + (index - (numberOfMarks - 1) / 2f) * spacing
    return Offset(posX, centerY) to circleRadius
}

internal fun getCellMarkXY(
    row0Cols: Int,
    row1Cols: Int,
    position: Int,
    cellLeft: Float,
    cellTop: Float,
    cellWidth: Float,
    cellHeight: Float
): Offset {
    var markCol = position
    var markRow = 0
    var numberOfCols = row0Cols
    if (markCol >= numberOfCols) {
        markCol -= row0Cols
        markRow = 1
        numberOfCols = row1Cols
    }
    if (markCol >= numberOfCols) {
        markCol -= row1Cols
        markRow = 2
        numberOfCols = 9 - row0Cols - row1Cols
    }

    val safeNumberOfCols = maxOf(1, numberOfCols)
    val markSpaceWidth = cellWidth / safeNumberOfCols.toFloat()
    val markSpaceHeight = cellHeight / 3f
    val posX = cellLeft + (markCol + 0.5f) * markSpaceWidth
    val posY = cellTop + (markRow + 0.5f) * markSpaceHeight
    return Offset(posX, posY)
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
    selectedFont: String,
    highlightInvalidPencilMarks: Boolean,
    markTextSizeSp: androidx.compose.ui.unit.TextUnit,
    colors: org.moire.opensudoku.ui.theme.SudokuColorScheme,
    textMeasurer: androidx.compose.ui.text.TextMeasurer
) {
    val highlightedMarkTextColor = getContrastingMarkColor(colors.textMarkHighlighted, colors.pencilMarksBackground)

    if (doubleMarksMode == DoubleMarksMode.SINGLE) {
        // Single marks mode: positional 3x3 across all 3 rows
        val primaryValues = cell.primaryMarks.marksValues
        if (primaryValues.isEmpty()) return

        for (value in primaryValues) {
            val position = value - 1
            val offset = getCellMarkXY(3, 3, position, cellLeft, cellTop, cellWidth, cellHeight)

            val isHighlighted = value == highlightedValue &&
                    sameValueHighlightMode == SameValueHighlightMode.NUMBERS_AND_MARK_VALUES
            val isInvalid = highlightInvalidPencilMarks && (
                    cell.row?.contains(value) == true ||
                    cell.column?.contains(value) == true ||
                    cell.sector?.contains(value) == true
            )

            val circleRadius = minOf(cellWidth / 7f, cellHeight / 7f) * 1.3f
            if (isHighlighted) {
                drawCircle(
                    color = colors.pencilMarksBackground,
                    radius = circleRadius,
                    center = offset
                )
            }
            if (isInvalid) {
                drawCircle(
                    color = colors.textInvalid.copy(alpha = 0.2f),
                    radius = circleRadius,
                    center = offset
                )
            }

            val textColor = when {
                isInvalid -> colors.textInvalid
                isHighlighted -> highlightedMarkTextColor
                else -> colors.textMark
            }

            val layout = textMeasurer.measure(
                text = formatSudokuDigit(value, selectedFont),
                style = TextStyle(
                    fontSize = markTextSizeSp * 1.6f,
                    color = textColor,
                    fontWeight = if (isHighlighted) FontWeight.Bold else FontWeight.Normal
                )
            )

            drawText(
                textLayoutResult = layout,
                topLeft = Offset(offset.x - layout.size.width / 2f, offset.y - layout.size.height / 2f)
            )
        }
    } else {
        // Double marks (Secondary Pencil Marks enabled):
        // 1) Primary marks: drawn in middle row (row 1), centered
        val primaryValues = cell.primaryMarks.marksValues
        if (primaryValues.isNotEmpty()) {
            val numberOfCols = primaryValues.size
            val primaryMaxTextSize = markTextSizeSp.value * 1.60f
            val primaryTextSize = (primaryMaxTextSize * getPrimaryMarkScale(numberOfCols)).sp

            val markLayouts = primaryValues.indices.map { index ->
                getPrimaryMarkLayout(
                    numberOfMarks = numberOfCols,
                    index = index,
                    cellLeft = cellLeft,
                    cellTop = cellTop,
                    cellWidth = cellWidth,
                    cellHeight = cellHeight
                )
            }

            // Draw background circles first so they stay behind all pencil marks
            primaryValues.forEachIndexed { index, value ->
                val (offset, circleRadius) = markLayouts[index]

                val isHighlighted = value == highlightedValue &&
                        sameValueHighlightMode == SameValueHighlightMode.NUMBERS_AND_MARK_VALUES
                val isInvalid = highlightInvalidPencilMarks && (
                        cell.row?.contains(value) == true ||
                        cell.column?.contains(value) == true ||
                        cell.sector?.contains(value) == true
                )

                if (isHighlighted) {
                    drawCircle(
                        color = colors.pencilMarksBackground,
                        radius = circleRadius,
                        center = offset
                    )
                }
                if (isInvalid) {
                    drawCircle(
                        color = colors.textInvalid.copy(alpha = 0.2f),
                        radius = circleRadius,
                        center = offset
                    )
                }
            }

            // Draw digits on top of the background circles
            primaryValues.forEachIndexed { index, value ->
                val (offset, _) = markLayouts[index]

                val isHighlighted = value == highlightedValue &&
                        sameValueHighlightMode == SameValueHighlightMode.NUMBERS_AND_MARK_VALUES
                val isInvalid = highlightInvalidPencilMarks && (
                        cell.row?.contains(value) == true ||
                        cell.column?.contains(value) == true ||
                        cell.sector?.contains(value) == true
                )

                val textColor = when {
                    isInvalid -> colors.textInvalid
                    isHighlighted -> highlightedMarkTextColor
                    else -> colors.textMark
                }

                val layout = textMeasurer.measure(
                    text = formatSudokuDigit(value, selectedFont),
                    style = TextStyle(
                        fontSize = primaryTextSize,
                        color = textColor,
                        fontWeight = FontWeight.Bold
                    )
                )

                drawText(
                    textLayoutResult = layout,
                    topLeft = Offset(offset.x - layout.size.width / 2f, offset.y - layout.size.height / 2f)
                )
            }
        }

        // 2) Secondary marks: drawn in 1st row (5 cols) and 3rd row (4 cols)
        val secondaryValues = cell.secondaryMarks.marksValues
        if (secondaryValues.isNotEmpty()) {
            val secondaryTextSize = (markTextSizeSp.value * 1.45f).sp
            val circleRadius = minOf(cellWidth / 10f, cellHeight / 7f) * 1.5f

            secondaryValues.forEachIndexed { index, value ->
                val position = getSecondaryMarkPosition(secondaryValues, index, doubleMarksMode)
                val offset = getCellMarkXY(5, 0, position, cellLeft, cellTop, cellWidth, cellHeight)

                val isHighlighted = value == highlightedValue &&
                        sameValueHighlightMode == SameValueHighlightMode.NUMBERS_AND_MARK_VALUES
                val isInvalid = highlightInvalidPencilMarks && (
                        cell.row?.contains(value) == true ||
                        cell.column?.contains(value) == true ||
                        cell.sector?.contains(value) == true
                )

                if (isHighlighted) {
                    drawCircle(
                        color = colors.pencilMarksBackground,
                        radius = circleRadius,
                        center = offset
                    )
                }
                if (isInvalid) {
                    drawCircle(
                        color = colors.textInvalid.copy(alpha = 0.2f),
                        radius = circleRadius,
                        center = offset
                    )
                }

                val textColor = when {
                    isInvalid -> colors.textInvalid
                    isHighlighted -> highlightedMarkTextColor
                    else -> colors.textMark
                }

                val layout = textMeasurer.measure(
                    text = formatSudokuDigit(value, selectedFont),
                    style = TextStyle(
                        fontSize = secondaryTextSize,
                        color = textColor,
                        fontWeight = FontWeight.Normal
                    )
                )

                drawText(
                    textLayoutResult = layout,
                    topLeft = Offset(offset.x - layout.size.width / 2f, offset.y - layout.size.height / 2f)
                )
            }
        }
    }
}
