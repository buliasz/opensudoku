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

package org.moire.opensudoku.gui

import android.content.Context
import org.moire.opensudoku.game.nextstep.StrategyIds
import org.moire.opensudoku.game.nextstep.StrategyLevelIds

fun StrategyLevelIds.getStrategyLevelName(context: Context): String = getStrategyLevelName(context.asStringResolver())

fun StrategyIds.getStrategyName(context: Context): String = getStrategyName(context.asStringResolver())

fun StrategyIds.Companion.getStrategyNameList(context: Context): List<String> = getStrategyNameList(context.asStringResolver())

fun StrategyIds.Companion.getStrategyNameListGroupByLevel(context: Context): List<String> = getStrategyNameListGroupByLevel(context.asStringResolver())

fun StrategyIds.Companion.getStrategyNameListWithRatingValues(context: Context): List<String> = getStrategyNameListWithRatingValues(context.asStringResolver())
