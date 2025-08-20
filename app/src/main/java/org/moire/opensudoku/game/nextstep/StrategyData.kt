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

package org.moire.opensudoku.game.nextstep

/** enum class with an id for each strategy
 */
enum class StrategyIds() {
	NONE,
	WRONG_VALUES,
	MISSING_CANDIDATES,
	OBSOLETE_CANDIDATES,
	FULL_HOUSE,
	NAKED_SINGLE,
	HIDDEN_SINGLE,
	NAKED_GROUP,
	NAKED_PAIR,
	LOCKED_GROUP,
	LOCKED_PAIR,
	HIDDEN_GROUP,
	HIDDEN_PAIR,
	POINTING_GROUP,
	POINTING_PAIR,
	POINTING_TRIPLE,
	CLAIMING_GROUP,
	CLAIMING_PAIR,
	CLAIMING_TRIPLE,
	NAKED_TRIPLE,
	LOCKED_TRIPLE,
	HIDDEN_TRIPLE,
	NAKED_QUAD,
	HIDDEN_QUAD,
	BASIC_FISH_GROUP,
	BASIC_FISH_2N_X_WING,
	REMOTE_PAIR,
	CHUTE_REMOTE_PAIR,
	CHUTE_REMOTE_PAIR_SINGLE,
	CHUTE_REMOTE_PAIR_DOUBLE,
	CHUTE_REMOTE_PAIR_BONUS,
	TURBOT_SKYSCRAPER,
	TURBOT_2_STRING_KITE,
	TURBOT_CRANE,
	EMPTY_RECTANGLE,
	BASIC_FISH_3N_SWORDFISH,
	XY_WING,
	XYZ_WING,
	BUG1,
	UNIQUE_RECTANGLE_TYPE_1,
	UNIQUE_RECTANGLE_TYPE_1M,
	UNIQUE_RECTANGLE_TYPE_2,
	UNIQUE_RECTANGLE_TYPE_3,
	UNIQUE_RECTANGLE_TYPE_4,
	UNIQUE_RECTANGLE_TYPE_4M,
	UNIQUE_RECTANGLE_TYPE_5,
	UNIQUE_RECTANGLE_TYPE_5P,
	UNIQUE_RECTANGLE_TYPE_6,
	UNIQUE_RECTANGLE_TYPE_7,
	BASIC_FISH_4N_JELLYFISH,
	WXYZ_WING,
	BASIC_FISH_5N_STARFISH,
	BASIC_FISH_6N_WHALE,
	BASIC_FISH_7N_LEVIATHAN,
	NO_NEXT_STEP_FOUND,
}



