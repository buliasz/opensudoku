/*
 * This file is part of Open Sudoku - an open-source Sudoku game.
 * Copyright (C) 2026 by Open Sudoku authors.
 *
 * This program is free software: you can redistribute it and/or modify it under the terms of the GNU General Public License as published by the
 * Free Software Foundation, either version 3 of the License, or (at your option) any later version.
 *
 * This program is distributed in the hope that it will be useful, but WITHOUT ANY WARRANTY; without even the implied warranty of MERCHANTABILITY or
 * FITNESS FOR A PARTICULAR PURPOSE.  See the GNU General Public License for more details.
 */

package org.moire.opensudoku.platform

class AndroidPlatformFeedback : PlatformFeedback {
    override fun playHaptic(type: HapticFeedbackType) {
        // Android fallback / no-op
    }

    override fun playCompletionSound() {
        // Android fallback / no-op
    }

    override fun playDigitFinishedSound() {
        // Android fallback / no-op
    }

    override fun playErrorSound() {
        // Android fallback / no-op
    }
}

private val androidFeedbackInstance = AndroidPlatformFeedback()

actual fun getPlatformFeedback(): PlatformFeedback = androidFeedbackInstance
