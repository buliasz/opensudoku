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
import org.moire.opensudoku.repository.ratingStrategiesDeserialize
import org.moire.opensudoku.repository.ratingStrategiesSerialize

data class ParsedPuzzle(
    val folderName: String? = null,
    val originalValues: String,
    private var _board: SudokuBoard? = null,
    val created: Long = currentTimeMillis(),
    val state: Int = SudokuGame.GAME_STATE_NOT_STARTED,
    val time: Long = 0L,
    val mistakeCounter: Int? = null,
    val hintUsage: Int? = null,
    val lastPlayed: Long = 0L,
    val cellsData: String? = null,
    val commandStack: String? = null,
    val userNote: String = "",
    val ratingLevel: Int = 0,
    val ratingValue: Int = 0,
    val suid: String? = null,
    val solution: String? = null,
    val ratingStrategies: String? = null,
    val ratingVersion: Int = 0
) {
    val board: SudokuBoard
        get() {
            var b = _board
            if (b == null) {
                b = if (!cellsData.isNullOrEmpty()) {
                    try {
                        SudokuBoard.deserialize(cellsData, false).first
                    } catch (_: Exception) {
                        SudokuBoard.fromString(originalValues, false)
                    }
                } else {
                    SudokuBoard.fromString(originalValues, false)
                }
                _board = b
            }
            return b
        }

    constructor(
        board: SudokuBoard,
        folderName: String? = null,
        created: Long = currentTimeMillis(),
        state: Int = SudokuGame.GAME_STATE_NOT_STARTED,
        time: Long = 0L,
        mistakeCounter: Int? = null,
        hintUsage: Int? = null,
        lastPlayed: Long = 0L,
        cellsData: String? = null,
        commandStack: String? = null,
        userNote: String = "",
        ratingLevel: Int = 0,
        ratingValue: Int = 0,
        suid: String? = null,
        solution: String? = null,
        ratingStrategies: String? = null,
        ratingVersion: Int = 0
    ) : this(
        folderName = folderName,
        originalValues = board.originalValues,
        _board = board,
        created = created,
        state = state,
        time = time,
        mistakeCounter = mistakeCounter,
        hintUsage = hintUsage,
        lastPlayed = lastPlayed,
        cellsData = cellsData ?: board.serialize(),
        commandStack = commandStack,
        userNote = userNote,
        ratingLevel = ratingLevel,
        ratingValue = ratingValue,
        suid = suid,
        solution = solution,
        ratingStrategies = ratingStrategies,
        ratingVersion = ratingVersion
    )

    fun toSudokuGame(targetFolderId: Long): SudokuGame {
        val cd = cellsData ?: board.serialize()
        val dataVer = SudokuBoard.getDataVersion(cd).let { if (it < 0) SudokuBoard.DATA_VERSION_5 else it }
        return SudokuGame(
            boardProvider = { board to dataVer },
            serializedCommandStack = commandStack,
            rawCellsData = cd,
            rawOriginalValues = originalValues
        ).apply {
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
            this.ratingVersion = this@ParsedPuzzle.ratingVersion
            this@ParsedPuzzle.ratingStrategies?.let { this.ratingStrategies = ratingStrategiesDeserialize(it) }
            this.suid = this@ParsedPuzzle.suid
            this.solution = this@ParsedPuzzle.solution
        }
    }
}

object SudokuImportExport {

    private val attributeRegex = Regex("""([\w:-]+)\s*=\s*(?:"([^"]*)"|'([^']*)')""")
    private val folderTagRegex = Regex("""(?s)<folder\s+([^>]*?)>(.*?)</folder>""")
    private val standaloneGameTagRegex = Regex("""(?s)<game\s+([^>]*?)(?:/>|>(.*?)</game>)""")
    private val nameTagRegex = Regex("""(?s)<name\s*>(.*?)</name\s*>""")
    private val createdTagRegex = Regex("""(?s)<created\s*>(.*?)</created\s*>""")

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

        if (!trimmed.contains('\n') && trimmed.startsWith("SUID:", ignoreCase = true)) {
            val decoded = parseSuid(trimmed.substring(5).trim())
            return if (decoded != null) listOf(decoded) else emptyList()
        }

        if (trimmed.length in 20..40 && !trimmed.contains('\n') && trimmed.all { it.isLetterOrDigit() }) {
            val decoded = parseSuid(trimmed)
            if (decoded != null) return listOf(decoded)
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
                    val gameAttrs = parseAttributes(gameMatch.groupValues[1]).toMutableMap()
                    val childContent = gameMatch.groupValues[2].trim()
                    if (childContent.isNotEmpty() && !gameAttrs.containsKey("cells_data") && !gameAttrs.containsKey("data")) {
                        val dataTagMatch = Regex("""(?s)<data\s*>(.*?)</data\s*>""").find(childContent)
                        val extractedData = dataTagMatch?.groupValues?.get(1)?.trim() ?: childContent
                        if (extractedData.isNotBlank()) {
                            gameAttrs["data"] = unescapeXml(extractedData)
                        }
                    }
                    val parsed = createParsedPuzzleFromAttributes(gameAttrs, folderName)
                    if (parsed != null) {
                        results.add(parsed)
                    }
                }
            }
        } else {
            // Standalone game elements or legacy OpenSudoku v1 XML without enclosing <folder> tags
            val legacyFolderName = nameTagRegex.find(xml)?.groupValues?.get(1)?.trim()?.let { unescapeXml(it) }?.ifBlank { null }
            val legacyCreatedRaw = createdTagRegex.find(xml)?.groupValues?.get(1)?.trim()
            val legacyCreated = legacyCreatedRaw?.let { parseCreatedTimestamp(it) }

            val gameMatches = standaloneGameTagRegex.findAll(xml)
            for (gameMatch in gameMatches) {
                val gameAttrs = parseAttributes(gameMatch.groupValues[1]).toMutableMap()
                val childContent = gameMatch.groupValues[2].trim()
                if (childContent.isNotEmpty() && !gameAttrs.containsKey("cells_data") && !gameAttrs.containsKey("data")) {
                    val dataTagMatch = Regex("""(?s)<data\s*>(.*?)</data\s*>""").find(childContent)
                    val extractedData = dataTagMatch?.groupValues?.get(1)?.trim() ?: childContent
                    if (extractedData.isNotBlank()) {
                        gameAttrs["data"] = unescapeXml(extractedData)
                    }
                }
                val parsed = createParsedPuzzleFromAttributes(gameAttrs, legacyFolderName, legacyCreated)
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
            val key = match.groupValues[1]
            val valDouble = match.groupValues[2]
            val valSingle = match.groupValues[3]
            val value = if (valDouble.isNotEmpty()) valDouble else valSingle
            map[key] = unescapeXml(value)
        }
        return map
    }

    private val numericXmlEntityRegex = Regex("""&#(x[0-9a-fA-F]+|\d+);""")

    private fun unescapeXml(str: String): String {
        val named = str.replace("&quot;", "\"")
            .replace("&apos;", "'")
            .replace("&lt;", "<")
            .replace("&gt;", ">")
            .replace("&amp;", "&")

        return numericXmlEntityRegex.replace(named) { matchResult ->
            val rawValue = matchResult.groupValues[1]
            try {
                val codePoint = if (rawValue.startsWith("x", ignoreCase = true)) {
                    rawValue.substring(1).toInt(16)
                } else {
                    rawValue.toInt(10)
                }
                codePoint.toChar().toString()
            } catch (_: Exception) {
                matchResult.value
            }
        }
    }

    fun parseCreatedTimestamp(raw: String): Long? {
        val clean = raw.trim()
        if (clean.isEmpty()) return null

        clean.toLongOrNull()?.let { num ->
            return if (num < 10_000_000_000L) num * 1000L else num
        }

        val isoRegex = Regex("""^(\d{4})-(\d{2})-(\d{2})""")
        val match = isoRegex.find(clean)
        if (match != null) {
            val year = match.groupValues[1].toIntOrNull() ?: return null
            val month = match.groupValues[2].toIntOrNull() ?: return null
            val day = match.groupValues[3].toIntOrNull() ?: return null
            return epochMillisFromDate(year, month, day)
        }

        return null
    }

    private fun epochMillisFromDate(year: Int, month: Int, day: Int): Long {
        var y = year
        var m = month
        if (m <= 2) {
            y -= 1
            m += 12
        }
        val era = y / 400
        val yoe = y - era * 400
        val doy = (153 * (m - 3) + 2) / 5 + day - 1
        val doe = yoe * 365 + yoe / 4 - yoe / 100 + doy
        val days = era * 146097L + doe - 719468L
        return days * 86400_000L
    }

    private fun createParsedPuzzleFromAttributes(
        attrs: Map<String, String>,
        folderName: String?,
        defaultCreated: Long? = null
    ): ParsedPuzzle? {
        val cellsData = attrs["cells_data"] ?: attrs["data"] ?: return null
        val resolvedFolderName = folderName?.ifBlank { null }
            ?: attrs["folder"]?.ifBlank { null }
            ?: attrs["folder_name"]?.ifBlank { null }
            ?: attrs["category"]?.ifBlank { null }
        val originalValues = attrs["original_values"]
        val orig = if (!originalValues.isNullOrBlank() && originalValues.length >= 81) {
            originalValues
        } else {
            try {
                val (deserializedBoard, _) = SudokuBoard.deserialize(cellsData, false)
                deserializedBoard.originalValues
            } catch (_: Exception) {
                try {
                    SudokuBoard.fromString(cellsData, false).originalValues
                } catch (_: Exception) {
                    return null
                }
            }
        }

        val createdAttr = attrs["created"]?.let { parseCreatedTimestamp(it) }
            ?: defaultCreated
            ?: currentTimeMillis()

        return ParsedPuzzle(
            folderName = resolvedFolderName,
            originalValues = orig,
            created = createdAttr,
            state = attrs["state"]?.toIntOrNull() ?: SudokuGame.GAME_STATE_NOT_STARTED,
            time = attrs["time"]?.toLongOrNull() ?: 0L,
            mistakeCounter = attrs["mistake_counter"]?.toIntOrNull(),
            hintUsage = attrs["hint_usage"]?.toIntOrNull(),
            lastPlayed = attrs["last_played"]?.toLongOrNull() ?: 0L,
            cellsData = cellsData,
            commandStack = attrs["command_stack"],
            userNote = attrs["user_note"] ?: attrs["note"] ?: "",
            ratingLevel = attrs["rating_level"]?.toIntOrNull() ?: 0,
            ratingValue = attrs["rating_value"]?.toIntOrNull() ?: 0,
            suid = attrs["suid"],
            solution = attrs["solution"],
            ratingStrategies = attrs["rating_strategies"],
            ratingVersion = attrs["rating_version"]?.toIntOrNull() ?: 0
        )
    }

    internal fun parseSuid(encoded: String): ParsedPuzzle? {
        return try {
            val plainData = SuidGenerator3F().decode(encoded)
            if (plainData.length != 81) return null
            val (board, _) = SudokuBoard.deserialize(plainData, false)
            ParsedPuzzle(board = board, suid = encoded)
        } catch (_: Exception) {
            null
        }
    }

    private val whitespaceRegex = Regex("""\s+""")

    private fun isValid81(str: String): Boolean {
        if (str.length != 81) return false
        for (i in 0 until 81) {
            val c = str[i]
            if (c !in '0'..'9' && c != '.') return false
        }
        return true
    }

    private fun findContiguous81(str: String): String? {
        var count = 0
        var start = -1
        for (i in str.indices) {
            val c = str[i]
            if (c in '0'..'9' || c == '.') {
                if (count == 0) start = i
                count++
                if (count == 81) {
                    return str.substring(start, start + 81)
                }
            } else {
                count = 0
                start = -1
            }
        }
        return null
    }

    private fun parsePlainTextOrSdm(text: String): List<ParsedPuzzle> {
        val results = mutableListOf<ParsedPuzzle>()
        var lineIndex = 0

        text.lineSequence().forEach { line ->
            val clean = line.trim()
            if (clean.isEmpty()) return@forEach

            if (clean.startsWith("SUID:", ignoreCase = true)) {
                val encoded = clean.substring(5).trim()
                val decoded = parseSuid(encoded)
                if (decoded != null) {
                    lineIndex++
                    results.add(decoded)
                    return@forEach
                }
            }

            if (clean.length in 20..40 && clean.all { it.isLetterOrDigit() }) {
                val decoded = parseSuid(clean)
                if (decoded != null) {
                    lineIndex++
                    results.add(decoded)
                    return@forEach
                }
            }

            if (clean.length < 81) return@forEach

            // 1. Direct 81-char SDM check (fast path)
            if (clean.length == 81 && isValid81(clean)) {
                lineIndex++
                results.add(
                    ParsedPuzzle(
                        originalValues = clean.replace('.', '0'),
                        userNote = "#$lineIndex"
                    )
                )
                return@forEach
            }

            // 2. Whitespace-separated tokens (SEPB: "<hash> <81-digits> <rating>", or SDM with index)
            val tokens = clean.split(whitespaceRegex)
            var puzzleStr: String? = null
            var note: String? = null
            var ratingVal = 0

            for (i in tokens.indices) {
                val token = tokens[i]
                if (token.length == 81 && isValid81(token)) {
                    puzzleStr = token.replace('.', '0')
                    if (i > 0) {
                        note = "#${tokens[0]}"
                    }
                    if (i + 1 < tokens.size) {
                        val ratingFloat = tokens[i + 1].toFloatOrNull()
                        if (ratingFloat != null) {
                            ratingVal = (ratingFloat * 10).toInt()
                        }
                    }
                    break
                }
            }

            if (puzzleStr != null) {
                lineIndex++
                results.add(
                    ParsedPuzzle(
                        originalValues = puzzleStr,
                        userNote = note ?: "#$lineIndex",
                        ratingValue = ratingVal
                    )
                )
            } else {
                // 3. Fallback: search for 81 contiguous puzzle characters
                val extracted = findContiguous81(clean)
                if (extracted != null) {
                    lineIndex++
                    results.add(
                        ParsedPuzzle(
                            originalValues = extracted.replace('.', '0'),
                            userNote = "#$lineIndex"
                        )
                    )
                }
            }
        }
        return results
    }

    /**
     * Exports a single puzzle into OpenSudoku v3 XML format.
     */
    fun exportToXml(folderName: String, game: SudokuGame): String {
        return exportToXml(folderName, listOf(game))
    }

    /**
     * Exports a list of puzzles into OpenSudoku v3 XML format.
     */
    fun exportToXml(folderName: String, games: List<SudokuGame>): String {
        return buildString(256 + games.size * 950) {
            exportToXmlTo(folderName, games, this)
        }
    }

    /**
     * Streams a list of puzzles into OpenSudoku v3 XML format directly to [out].
     */
    fun exportToXmlTo(folderName: String, games: Iterable<SudokuGame>, out: Appendable) {
        out.appendLine("""<?xml version="1.0" encoding="utf-8"?>""")
        out.appendLine("""<opensudoku version="3">""")
        out.append("""  <folder name="""")
        appendXmlEscaped(out, folderName)
        out.append("""" created="""").append(currentTimeMillis().toString()).appendLine("""">""")
        for (game in games) {
            appendGameXml(out, game)
        }
        out.appendLine("""  </folder>""")
        out.appendLine("""</opensudoku>""")
    }

    /**
     * Exports all folders and puzzles into a single OpenSudoku v3 XML backup document.
     */
    fun exportAllToXml(foldersWithGames: Iterable<Pair<FolderInfo, Iterable<SudokuGame>>>): String {
        return buildString {
            exportAllToXmlTo(foldersWithGames, this)
        }
    }

    fun exportAllToXml(foldersWithGames: Sequence<Pair<FolderInfo, Iterable<SudokuGame>>>): String {
        return exportAllToXml(foldersWithGames.asIterable())
    }

    /**
     * Streams all folders and puzzles into a single OpenSudoku v3 XML backup document directly to [out].
     */
    fun exportAllToXmlTo(foldersWithGames: Iterable<Pair<FolderInfo, Iterable<SudokuGame>>>, out: Appendable) {
        out.appendLine("""<?xml version="1.0" encoding="utf-8"?>""")
        out.appendLine("""<opensudoku version="3">""")
        for ((folder, games) in foldersWithGames) {
            out.append("""  <folder name="""")
            appendXmlEscaped(out, folder.name)
            out.append("""" created="""").append(folder.created.toString()).appendLine("""">""")
            for (game in games) {
                appendGameXml(out, game)
            }
            out.appendLine("""  </folder>""")
        }
        out.appendLine("""</opensudoku>""")
    }

    fun exportAllToXmlTo(foldersWithGames: Sequence<Pair<FolderInfo, Iterable<SudokuGame>>>, out: Appendable) {
        exportAllToXmlTo(foldersWithGames.asIterable(), out)
    }

    private fun appendGameXml(out: Appendable, game: SudokuGame) {
        out.append("""    <game created="""").append(game.created.toString())
            .append("""" state="""").append(game.state.toString())
            .append("""" time="""").append(game.playingDuration.toString())
            .append("""" mistake_counter="""").append((game.mistakeCounter ?: 0).toString())
            .append("""" hint_usage="""").append((game.hintUsage ?: 0).toString())
            .append("""" last_played="""").append(game.lastPlayed.toString())
            .append("""" cells_data="""")
        appendXmlEscaped(out, game.serializeBoardForExport())
        out.append("""" command_stack="""")
        appendXmlEscaped(out, game.commandStack.serialize())
        out.append("""" user_note="""")
        appendXmlEscaped(out, game.userNote)
        out.append("""" rating_version="""").append(game.ratingVersion.toString())
            .append("""" rating_level="""").append(game.ratingLevel.toString())
            .append("""" rating_value="""").append(game.ratingValue.toString())
            .append("""" rating_strategies="""").append(ratingStrategiesSerialize(game.ratingStrategies))
            .appendLine("""" />""")
    }

    /**
     * Exports puzzles to SDM format (one 81-character puzzle per line).
     */
    fun exportToSdm(games: List<SudokuGame>): String {
        return games.joinToString("\n") { it.getOriginalValuesForExport() }
    }

    /**
     * Exports a single puzzle to an 81-character string.
     */
    fun exportSinglePuzzle(game: SudokuGame): String {
        return game.getOriginalValuesForExport()
    }

    private fun appendXmlEscaped(out: Appendable, str: String) {
        for (i in 0 until str.length) {
            when (val ch = str[i]) {
                '&' -> out.append("&amp;")
                '<' -> out.append("&lt;")
                '>' -> out.append("&gt;")
                '"' -> out.append("&quot;")
                '\'' -> out.append("&apos;")
                '\n' -> out.append("&#10;")
                '\r' -> out.append("&#13;")
                else -> out.append(ch)
            }
        }
    }

    /**
     * Checks if any parsed puzzle has an explicit folder name.
     * Only .opensudoku XML format with <folder> elements defines folder names.
     */
    fun hasExplicitFolderNames(puzzles: List<ParsedPuzzle>): Boolean {
        return puzzles.any { !it.folderName.isNullOrBlank() }
    }

    /**
     * Extracts a user-friendly suggested folder name from a file name.
     * E.g. "hard.txt" -> "Hard", "sudoku17.sdm" -> "Sudoku17".
     */
    fun suggestFolderNameFromFileName(fileName: String?): String {
        val base = fileName?.substringBeforeLast('.').orEmpty().trim()
        return if (base.isNotBlank()) {
            base.replaceFirstChar { if (it.isLowerCase()) it.titlecase() else it.toString() }
        } else {
            "Imported"
        }
    }

    /**
     * Computes a unique folder name if the suggested name already exists.
     * E.g. "Hard" -> "Hard 2" if "Hard" exists, "Hard 3" if "Hard 2" exists.
     */
    fun suggestUniqueFolderName(baseName: String, existingFolderNames: Collection<String>): String {
        val rawClean = baseName.trim().ifEmpty { "Imported" }
        val clean = rawClean.replaceFirstChar { if (it.isLowerCase()) it.titlecase() else it.toString() }
        if (existingFolderNames.none { it.equals(clean, ignoreCase = true) }) {
            return clean
        }
        var counter = 2
        while (existingFolderNames.any { it.equals("$clean $counter", ignoreCase = true) }) {
            counter++
        }
        return "$clean $counter"
    }
}
