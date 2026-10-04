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

package org.moire.opensudoku.game.nextstep

/**
 * Built-in multiplatform string resolver providing human-readable English descriptions
 * and argument substitution for Sudoku solving hints and strategies.
 */
object DefaultStringResolver : StringResolver {

    private val templates = mapOf(
        "hint_confirm" to "This will fill in the correct value for the selected cell. Do you want to continue?",
        "hint_no_step_found" to "No next step found using the implemented strategies.",
        "hint_strategy_no_step_found" to "Next step not found",
        "hint_strategy_wrong_value" to "Incorrect Value Found",
        "hint_strategy_wrong_value_cell" to " ⊞ Cell ➠ %1\$s",
        "hint_strategy_missing_candidate" to "Missing Candidate in pencil notes",
        "hint_strategy_missing_candidate_cell" to " ⊞ Cell ➠ %1\$s",
        "hint_strategy_missing_candidate_note" to "Are your pencil notes complete and up to date?",
        "hint_strategy_obsolete_candidate" to "Obsolete Candidate in notes",
        "hint_strategy_obsolete_candidate_cell" to " ⊞ Cell ➠ %1\$s",
        "hint_enter_value_into" to " ✎ Enter value %1\$s into %2\$s",
        "hint_add_candidate_into" to " ✎ Add note %1\$s into %2\$s",
        "hint_remove_candidate_from" to " ✎ Remove note %1\$s from %2\$s",
        "hint_remove_candidates_from" to " ✎ Remove notes %1\$s from %2\$s",
        "hint_replace_value" to " ✎ Replace %1\$s with %2\$s",
        "hint_strategy_last_digit" to "Last Remaining Digit (Full House)",
        "hint_strategy_last_digit_value" to " ⊞ Value ➠ %1\$s",
        "hint_strategy_last_digit_house" to " ⊞ House ➠ %1\$s",
        "hint_strategy_naked_single" to "Naked Single",
        "hint_strategy_naked_single_candidate" to " ⊞ Candidate ➠ %1\$s",
        "hint_strategy_naked_single_cell" to " ⊞ Cell ➠ %1\$s",
        "hint_strategy_hidden_single" to "Hidden Single",
        "hint_strategy_hidden_single_candidate" to " ⊞ Candidate ➠ %1\$s",
        "hint_strategy_hidden_single_house" to " ⊞ House ➠ %1\$s",
        "hint_strategy_hidden_single_cell" to " ⊞ Cell ➠ %1\$s",
        "hint_strategy_naked_group" to "Naked Group with size %1\$s",
        "hint_strategy_naked_pair" to "Naked Pair",
        "hint_strategy_naked_triple" to "Naked Triple",
        "hint_strategy_naked_quad" to "Naked Quad",
        "hint_strategy_hidden_group" to "Hidden Group with size %1\$s",
        "hint_strategy_hidden_pair" to "Hidden Pair",
        "hint_strategy_hidden_triple" to "Hidden Triple",
        "hint_strategy_hidden_quad" to "Hidden Quad",
        "hint_strategy_pointing_pair" to "Pointing Pair",
        "hint_strategy_pointing_triple" to "Pointing Triple",
        "hint_strategy_claiming_pair" to "Claiming Pair",
        "hint_strategy_claiming_triple" to "Claiming Triple",
        "hint_strategy_fish_basic_2n" to "X-Wing",
        "hint_strategy_fish_basic_3n" to "Swordfish",
        "hint_strategy_remote_pair" to "Remote Pair",
        "hint_strategy_xy_wing" to "XY-Wing",
        "hint_strategy_xyz_wing" to "XYZ-Wing",
        "hint_strategy_unique_rectangle" to "Unique Rectangle",
        "puzzle_has_no_solution" to "Puzzle has no solution",
        "puzzle_has_multiple_solutions" to "Puzzle has multiple solutions",
        "rating_stop_after_n_steps" to "Rating stopped after %s steps",
        "rating_puzzle_used_strategies" to "Strategies Used:",
        "rating_puzzle_level" to "Level: %s",
        "rating_puzzle_rating_value" to "Rating: %s min",
        "hint_strategy_level_basic" to "Basic",
        "hint_strategy_level_intermediate" to "Intermediate",
        "hint_strategy_level_advanced" to "Advanced",
        "hint_strategy_level_master" to "Master"
    )

    override fun getString(stringRes: String, vararg formatArgs: Any): String {
        val raw = templates[stringRes] ?: stringRes
        if (formatArgs.isEmpty()) return raw

        var formatted = raw
        formatArgs.forEachIndexed { index, arg ->
            val argNum = index + 1
            formatted = formatted
                .replace("%$argNum\$s", arg.toString())
                .replace("%$argNum\$d", arg.toString())
        }
        // General %s replacement if indexed wasn't used
        for (arg in formatArgs) {
            if (formatted.contains("%s")) {
                formatted = formatted.replaceFirst("%s", arg.toString())
            }
        }
        return formatted
    }
}
