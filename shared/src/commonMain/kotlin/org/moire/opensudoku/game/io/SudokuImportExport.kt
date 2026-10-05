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

package org.moire.opensudoku.game.io

import org.moire.opensudoku.game.FolderInfo
import org.moire.opensudoku.game.SudokuBoard
import org.moire.opensudoku.game.SudokuGame
import org.moire.opensudoku.game.currentTimeMillis
import org.moire.opensudoku.game.suid.SuidGenerator3F

data class ParsedPuzzle(
    val folderName: String? = null,
    val board: SudokuBoard,
    val created: Long = currentTimeMillis(),
    val state: Int = SudokuGame.GAME_STATE_NOT_STARTED,
    val time: Long = 0L,
    val mistakeCounter: Int? = null,
    val hintUsage: Int? = null,
    val lastPlayed: Long = 0L,
    val userNote: String = "",
    val ratingLevel: Int = 0,
    val ratingValue: Int = 0
) {
    fun toSudokuGame(targetFolderId: Long): SudokuGame {
        return SudokuGame(board).apply {
            this.folderId = targetFolderId
            this.created = this@ParsedPuzzle.created
            this.state = this@ParsedPuzzle.state
            this.playingDuration = this@ParsedPuzzle.time
            this.mistakeCounter = this@ParsedPuzzle.mistakeCounter
            this.hintUsage = this@ParsedPuzzle.hintUsage
            this.lastPlayed = this@ParsedPuzzle.lastPlayed
            this.userNote = this@ParsedPuzzle.userNote
            this.ratingLevel = this@ParsedPuzzle.ratingLevel
            this.ratingValue = this@ParsedPuzzle.ratingValue
        }
    }
}

object SudokuImportExport {

    private val attributeRegex = Regex("""(\w+)="([^"]*)"""")
    private val folderTagRegex = Regex("""<folder\s+([^>]*?)>(.*?)</folder>""", RegexOption.DOT_MATCHES_ALL)
    private val standaloneGameTagRegex = Regex("""<game\s+([^>]*?)(?:/>|>(.*?)</game>)""", RegexOption.DOT_MATCHES_ALL)

    /**
     * Parses puzzles from input text.
     * Supports:
     * - OpenSudoku XML (v1, v2, v3 or single game elements)
     * - SUID: encoded format
     * - SDM / 81-character puzzle strings (one or multiple lines)
     */
    fun parse(text: String): List<ParsedPuzzle> {
        val trimmed = text.trim()
        if (trimmed.isEmpty()) return emptyList()

        if (trimmed.contains("<opensudoku") || trimmed.contains("<game")) {
            return parseXml(trimmed)
        }

        if (trimmed.startsWith("SUID:")) {
            val decoded = parseSuid(trimmed.substring(5).trim())
            return if (decoded != null) listOf(decoded) else emptyList()
        }

        return parsePlainTextOrSdm(trimmed)
    }

    private fun parseXml(xml: String): List<ParsedPuzzle> {
        val results = mutableListOf<ParsedPuzzle>()

        val folderMatches = folderTagRegex.findAll(xml).toList()
        if (folderMatches.isNotEmpty()) {
            for (match in folderMatches) {
                val folderAttrsRaw = match.groupValues[1]
                val folderContent = match.groupValues[2]
                val folderAttrs = parseAttributes(folderAttrsRaw)
                val folderName = folderAttrs["name"]

                val gameMatches = standaloneGameTagRegex.findAll(folderContent)
                for (gameMatch in gameMatches) {
                    val gameAttrs = parseAttributes(gameMatch.groupValues[1])
                    val parsed = createParsedPuzzleFromAttributes(gameAttrs, folderName)
                    if (parsed != null) {
                        results.add(parsed)
                    }
                }
            }
        } else {
            // Standalone game elements without enclosing folder
            val gameMatches = standaloneGameTagRegex.findAll(xml)
            for (gameMatch in gameMatches) {
                val gameAttrs = parseAttributes(gameMatch.groupValues[1])
                val parsed = createParsedPuzzleFromAttributes(gameAttrs, null)
                if (parsed != null) {
                    results.add(parsed)
                }
            }
        }

        return results
    }

    private fun parseAttributes(raw: String): Map<String, String> {
        val map = mutableMapOf<String, String>()
        for (match in attributeRegex.findAll(raw)) {
            map[match.groupValues[1]] = unescapeXml(match.groupValues[2])
        }
        return map
    }

    private fun unescapeXml(str: String): String {
        return str.replace("&quot;", "\"")
            .replace("&apos;", "'")
            .replace("&lt;", "<")
            .replace("&gt;", ">")
            .replace("&amp;", "&")
    }

    private fun createParsedPuzzleFromAttributes(attrs: Map<String, String>, folderName: String?): ParsedPuzzle? {
        val cellsData = attrs["cells_data"] ?: attrs["data"] ?: return null
        val board = try {
            val (deserializedBoard, _) = SudokuBoard.deserialize(cellsData, false)
            deserializedBoard
        } catch (_: Exception) {
            try {
                SudokuBoard.fromString(cellsData, false)
            } catch (_: Exception) {
                return null
            }
        }

        return ParsedPuzzle(
            folderName = folderName,
            board = board,
            created = attrs["created"]?.toLongOrNull() ?: currentTimeMillis(),
            state = attrs["state"]?.toIntOrNull() ?: SudokuGame.GAME_STATE_NOT_STARTED,
            time = attrs["time"]?.toLongOrNull() ?: 0L,
            mistakeCounter = attrs["mistake_counter"]?.toIntOrNull(),
            hintUsage = attrs["hint_usage"]?.toIntOrNull(),
            lastPlayed = attrs["last_played"]?.toLongOrNull() ?: 0L,
            userNote = attrs["user_note"] ?: "",
            ratingLevel = attrs["rating_level"]?.toIntOrNull() ?: 0,
            ratingValue = attrs["rating_value"]?.toIntOrNull() ?: 0
        )
    }

    private fun parseSuid(encoded: String): ParsedPuzzle? {
        return try {
            val plainData = SuidGenerator3F().decode(encoded)
            val (board, _) = SudokuBoard.deserialize(plainData, false)
            ParsedPuzzle(board = board)
        } catch (_: Exception) {
            null
        }
    }

    private fun parsePlainTextOrSdm(text: String): List<ParsedPuzzle> {
        val results = mutableListOf<ParsedPuzzle>()
        for (line in text.lines()) {
            val clean = line.trim()
            if (clean.length < 81) continue

            // Find 81 characters of digits and/or dots
            var candidate = ""
            for (ch in clean) {
                if (ch.isDigit() || ch == '.') {
                    candidate += ch
                    if (candidate.length == 81) break
                }
            }

            if (candidate.length == 81) {
                try {
                    val board = SudokuBoard.fromString(candidate, false)
                    results.add(ParsedPuzzle(board = board))
                } catch (_: Exception) {}
            }
        }
        return results
    }

    /**
     * Exports a list of puzzles into OpenSudoku v3 XML format.
     */
    fun exportToXml(folderName: String, games: List<SudokuGame>): String {
        return buildString {
            appendLine("""<?xml version="1.0" encoding="utf-8"?>""")
            appendLine("""<opensudoku version="3">""")
            appendLine("""  <folder name="${escapeXml(folderName)}" created="${currentTimeMillis()}">""")
            for (game in games) {
                val cellsData = escapeXml(game.board.serialize())
                val note = escapeXml(game.userNote)
                append("""    <game created="${game.created}" """)
                append("""state="${game.state}" """)
                append("""time="${game.playingDuration}" """)
                append("""mistake_counter="${game.mistakeCounter ?: 0}" """)
                append("""hint_usage="${game.hintUsage ?: 0}" """)
                append("""last_played="${game.lastPlayed}" """)
                append("""cells_data="$cellsData" """)
                append("""user_note="$note" """)
                append("""rating_level="${game.ratingLevel}" """)
                append("""rating_value="${game.ratingValue}" />""")
                appendLine()
            }
            appendLine("""  </folder>""")
            appendLine("""</opensudoku>""")
        }
    }

    /**
     * Exports all folders and puzzles into a single OpenSudoku v3 XML backup document.
     */
    fun exportAllToXml(foldersWithGames: List<Pair<FolderInfo, List<SudokuGame>>>): String {
        return buildString {
            appendLine("""<?xml version="1.0" encoding="utf-8"?>""")
            appendLine("""<opensudoku version="3">""")
            for ((folder, games) in foldersWithGames) {
                appendLine("""  <folder name="${escapeXml(folder.name)}" created="${folder.created}">""")
                for (game in games) {
                    val cellsData = escapeXml(game.board.serialize())
                    val note = escapeXml(game.userNote)
                    append("""    <game created="${game.created}" """)
                    append("""state="${game.state}" """)
                    append("""time="${game.playingDuration}" """)
                    append("""mistake_counter="${game.mistakeCounter ?: 0}" """)
                    append("""hint_usage="${game.hintUsage ?: 0}" """)
                    append("""last_played="${game.lastPlayed}" """)
                    append("""cells_data="$cellsData" """)
                    append("""user_note="$note" """)
                    append("""rating_level="${game.ratingLevel}" """)
                    append("""rating_value="${game.ratingValue}" />""")
                    appendLine()
                }
                appendLine("""  </folder>""")
            }
            appendLine("""</opensudoku>""")
        }
    }

    /**
     * Exports puzzles to SDM format (one 81-character puzzle per line).
     */
    fun exportToSdm(games: List<SudokuGame>): String {
        return games.joinToString("\n") { it.board.originalValues }
    }

    /**
     * Exports a single puzzle to an 81-character string.
     */
    fun exportSinglePuzzle(game: SudokuGame): String {
        return game.board.originalValues
    }

    private fun escapeXml(str: String): String {
        return str.replace("&", "&amp;")
            .replace("<", "&lt;")
            .replace(">", "&gt;")
            .replace("\"", "&quot;")
            .replace("'", "&apos;")
    }
}
