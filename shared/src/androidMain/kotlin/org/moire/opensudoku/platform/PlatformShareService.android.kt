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

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember

class AndroidPlatformShareService : PlatformShareService {
    override fun shareText(text: String, title: String) {
        // Android Compose fallback
    }

    override fun shareFile(fileName: String, content: String) {
        // Android Compose fallback
    }
}

@Composable
actual fun rememberShareService(): PlatformShareService {
    return remember { AndroidPlatformShareService() }
}
