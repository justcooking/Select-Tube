package com.selecttube.app.domain.takeout

import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import java.io.InputStream
import java.nio.charset.StandardCharsets
import java.util.zip.ZipInputStream

enum class ImportSource {
    TAKEOUT_ZIP,
    TAKEOUT_CSV,
    NEWPIPE_JSON,
}

data class ParsedImportChannel(
    val channelId: String,
    val name: String,
    val alreadySubscribed: Boolean = false,
)

data class ImportParseResult(
    val source: ImportSource,
    val channels: List<ParsedImportChannel>,
    val skippedRows: Int,
)

class SubscriptionImportException(message: String, cause: Throwable? = null) : Exception(message, cause)

object SubscriptionImportParser {

    private const val MAX_FILE_BYTES = 25 * 1024 * 1024
    private const val MAX_ZIP_ENTRY_BYTES = 5 * 1024 * 1024
    private const val MAX_ZIP_ENTRIES = 200

    private val CHANNEL_ID_REGEX = Regex("^UC[A-Za-z0-9_-]{22}$")
    private val CHANNEL_URL_ID_REGEX = Regex("/channel/(UC[A-Za-z0-9_-]{22})")

    fun parse(
        inputStream: InputStream,
        existingChannelIds: Set<String> = emptySet(),
    ): ImportParseResult {
        val bytes = readBounded(inputStream, MAX_FILE_BYTES)
        return parse(bytes, existingChannelIds)
    }

    fun parse(
        bytes: ByteArray,
        existingChannelIds: Set<String> = emptySet(),
    ): ImportParseResult {
        if (bytes.isEmpty()) {
            throw SubscriptionImportException("The selected file is empty.")
        }

        if (isZip(bytes)) {
            return parseTakeoutZip(bytes, existingChannelIds)
        }

        val text = decodeUtf8StrippingBom(bytes)
        val trimmed = text.trimStart()
        return if (trimmed.startsWith("{")) {
            parseNewPipeJson(trimmed, existingChannelIds)
        } else {
            parseTakeoutCsv(text, ImportSource.TAKEOUT_CSV, existingChannelIds)
        }
    }

    private fun isZip(bytes: ByteArray): Boolean =
        bytes.size >= 4 &&
            bytes[0] == 0x50.toByte() &&
            bytes[1] == 0x4B.toByte() &&
            bytes[2] == 0x03.toByte() &&
            bytes[3] == 0x04.toByte()

    private fun parseTakeoutZip(
        zipBytes: ByteArray,
        existingChannelIds: Set<String>,
    ): ImportParseResult {
        var exactCsvText: String? = null
        var fallbackCsvText: String? = null
        var scannedEntries = 0

        try {
            ZipInputStream(ByteArrayInputStream(zipBytes)).use { zis ->
                while (scannedEntries < MAX_ZIP_ENTRIES) {
                    val entry = zis.nextEntry ?: break
                    scannedEntries++
                    if (entry.isDirectory) {
                        zis.closeEntry()
                        continue
                    }

                    val entryName = entry.name.replace('\\', '/')
                    if (!entryName.endsWith(".csv", ignoreCase = true)) {
                        zis.closeEntry()
                        continue
                    }

                    val declaredSize = entry.size
                    if (declaredSize > MAX_ZIP_ENTRY_BYTES) {
                        zis.closeEntry()
                        continue
                    }

                    val entryBytes = readBoundedOrNull(zis, MAX_ZIP_ENTRY_BYTES)
                    zis.closeEntry()
                    if (entryBytes == null) continue

                    val text = decodeUtf8StrippingBom(entryBytes)
                    val fileName = entryName.substringAfterLast('/')
                    if (fileName.equals("subscriptions.csv", ignoreCase = true)) {
                        exactCsvText = text
                        break
                    } else if (fallbackCsvText == null && looksLikeSubscriptionsCsv(text)) {
                        fallbackCsvText = text
                    }
                }
            }
        } catch (e: SubscriptionImportException) {
            throw e
        } catch (e: Exception) {
            throw SubscriptionImportException("Could not read the ZIP archive. Make sure it is a valid Google Takeout download.", e)
        }

        val csvText = exactCsvText ?: fallbackCsvText
            ?: throw SubscriptionImportException(
                "No YouTube subscriptions CSV found inside this ZIP. Make sure \"subscriptions\" was selected in Google Takeout.",
            )

        return parseTakeoutCsv(csvText, ImportSource.TAKEOUT_ZIP, existingChannelIds)
    }

    private fun looksLikeSubscriptionsCsv(text: String): Boolean {
        val rows = parseCsvRows(text, maxRows = 5)
        return rows.any { row ->
            row.isNotEmpty() && CHANNEL_ID_REGEX.matches(row[0].trim())
        }
    }

    private fun parseTakeoutCsv(
        csvText: String,
        source: ImportSource,
        existingChannelIds: Set<String>,
    ): ImportParseResult {
        val rows = parseCsvRows(csvText)
        if (rows.isEmpty()) {
            throw SubscriptionImportException("No rows found in the CSV file.")
        }

        val seen = LinkedHashSet<String>()
        val channels = mutableListOf<ParsedImportChannel>()
        var skippedRows = 0

        rows.forEachIndexed { index, cols ->
            val rawId = cols.getOrNull(0)?.trim().orEmpty()
            if (rawId.isEmpty()) {
                if (cols.any { it.isNotBlank() }) skippedRows++
                return@forEachIndexed
            }

            if (!CHANNEL_ID_REGEX.matches(rawId)) {
                val isHeader = index == 0 && (
                    rawId.contains("channel", ignoreCase = true) ||
                        rawId.contains("id", ignoreCase = true) ||
                        cols.getOrNull(1)?.contains("url", ignoreCase = true) == true
                    )
                if (!isHeader) skippedRows++
                return@forEachIndexed
            }

            if (!seen.add(rawId)) return@forEachIndexed

            val rawName = cols.getOrNull(2)?.trim().orEmpty()
            val displayName = rawName.ifBlank { rawId }
            channels.add(
                ParsedImportChannel(
                    channelId = rawId,
                    name = displayName,
                    alreadySubscribed = rawId in existingChannelIds,
                ),
            )
        }

        if (channels.isEmpty()) {
            throw SubscriptionImportException("No valid YouTube channels were found in this file.")
        }

        return ImportParseResult(
            source = source,
            channels = channels,
            skippedRows = skippedRows,
        )
    }

    private fun parseNewPipeJson(
        jsonText: String,
        existingChannelIds: Set<String>,
    ): ImportParseResult {
        val root = try {
            MinimalJsonParser(jsonText).parseValue() as? Map<*, *>
        } catch (e: Exception) {
            throw SubscriptionImportException("Invalid JSON file.", e)
        } ?: throw SubscriptionImportException("Expected a JSON object in the selected file.")

        val subs = root["subscriptions"] as? List<*>
            ?: throw SubscriptionImportException("This JSON file does not contain a NewPipe \"subscriptions\" list.")

        val seen = LinkedHashSet<String>()
        val channels = mutableListOf<ParsedImportChannel>()
        var skippedRows = 0

        for (entry in subs) {
            val obj = entry as? Map<*, *>
            if (obj == null) {
                skippedRows++
                continue
            }

            val serviceId = (obj["service_id"] as? Number)?.toInt() ?: 0
            if (serviceId != 0) {
                skippedRows++
                continue
            }

            val url = (obj["url"] as? String)?.trim().orEmpty()
            val channelId = CHANNEL_URL_ID_REGEX.find(url)?.groupValues?.getOrNull(1)
            if (channelId == null || !CHANNEL_ID_REGEX.matches(channelId)) {
                skippedRows++
                continue
            }

            if (!seen.add(channelId)) continue

            val name = (obj["name"] as? String)?.trim().orEmpty().ifBlank { channelId }
            channels.add(
                ParsedImportChannel(
                    channelId = channelId,
                    name = name,
                    alreadySubscribed = channelId in existingChannelIds,
                ),
            )
        }

        if (channels.isEmpty()) {
            throw SubscriptionImportException("No valid YouTube subscriptions were found in this NewPipe JSON file.")
        }

        return ImportParseResult(
            source = ImportSource.NEWPIPE_JSON,
            channels = channels,
            skippedRows = skippedRows,
        )
    }

    private fun parseCsvRows(text: String, maxRows: Int = Int.MAX_VALUE): List<List<String>> {
        val rows = mutableListOf<List<String>>()
        var currentRow = mutableListOf<String>()
        val field = StringBuilder()
        var inQuotes = false
        var i = 0
        val len = text.length

        while (i < len && rows.size < maxRows) {
            val c = text[i]
            if (inQuotes) {
                if (c == '"') {
                    if (i + 1 < len && text[i + 1] == '"') {
                        field.append('"')
                        i += 2
                    } else {
                        inQuotes = false
                        i++
                    }
                } else {
                    field.append(c)
                    i++
                }
            } else {
                when (c) {
                    '"' -> {
                        if (field.isEmpty()) {
                            inQuotes = true
                        } else {
                            field.append(c)
                        }
                        i++
                    }
                    ',' -> {
                        currentRow.add(field.toString())
                        field.setLength(0)
                        i++
                    }
                    '\r' -> {
                        currentRow.add(field.toString())
                        field.setLength(0)
                        rows.add(currentRow)
                        currentRow = mutableListOf()
                        i += if (i + 1 < len && text[i + 1] == '\n') 2 else 1
                    }
                    '\n' -> {
                        currentRow.add(field.toString())
                        field.setLength(0)
                        rows.add(currentRow)
                        currentRow = mutableListOf()
                        i++
                    }
                    else -> {
                        field.append(c)
                        i++
                    }
                }
            }
        }

        if (rows.size < maxRows && (field.isNotEmpty() || currentRow.isNotEmpty())) {
            currentRow.add(field.toString())
            rows.add(currentRow)
        }

        return rows
    }

    private fun decodeUtf8StrippingBom(bytes: ByteArray): String {
        val raw = String(bytes, StandardCharsets.UTF_8)
        return if (raw.startsWith("\uFEFF")) raw.substring(1) else raw
    }

    private fun readBounded(inputStream: InputStream, maxBytes: Int): ByteArray {
        return readBoundedOrNull(inputStream, maxBytes)
            ?: throw SubscriptionImportException("File is too large to import (limit is ${maxBytes / (1024 * 1024)} MB).")
    }

    private fun readBoundedOrNull(inputStream: InputStream, maxBytes: Int): ByteArray? {
        val out = ByteArrayOutputStream()
        val buffer = ByteArray(8192)
        var total = 0
        while (true) {
            val read = inputStream.read(buffer)
            if (read == -1) break
            total += read
            if (total > maxBytes) return null
            out.write(buffer, 0, read)
        }
        return out.toByteArray()
    }
}

private class MinimalJsonParser(private val src: String) {
    private var pos = 0

    fun parseValue(): Any? {
        skipWhitespace()
        if (pos >= src.length) throw IllegalArgumentException("Unexpected end of JSON")
        return when (src[pos]) {
            '{' -> parseObject()
            '[' -> parseArray()
            '"' -> parseString()
            't' -> consumeLiteral("true", true)
            'f' -> consumeLiteral("false", false)
            'n' -> consumeLiteral("null", null)
            else -> parseNumber()
        }
    }

    private fun parseObject(): Map<String, Any?> {
        pos++ // '{'
        val map = LinkedHashMap<String, Any?>()
        skipWhitespace()
        if (pos < src.length && src[pos] == '}') {
            pos++
            return map
        }
        while (pos < src.length) {
            skipWhitespace()
            if (pos >= src.length || src[pos] != '"') throw IllegalArgumentException("Expected string key")
            val key = parseString()
            skipWhitespace()
            if (pos >= src.length || src[pos] != ':') throw IllegalArgumentException("Expected ':'")
            pos++
            val value = parseValue()
            map[key] = value
            skipWhitespace()
            if (pos >= src.length) throw IllegalArgumentException("Unterminated object")
            when (src[pos]) {
                ',' -> pos++
                '}' -> {
                    pos++
                    return map
                }
                else -> throw IllegalArgumentException("Expected ',' or '}'")
            }
        }
        throw IllegalArgumentException("Unterminated object")
    }

    private fun parseArray(): List<Any?> {
        pos++ // '['
        val list = mutableListOf<Any?>()
        skipWhitespace()
        if (pos < src.length && src[pos] == ']') {
            pos++
            return list
        }
        while (pos < src.length) {
            list.add(parseValue())
            skipWhitespace()
            if (pos >= src.length) throw IllegalArgumentException("Unterminated array")
            when (src[pos]) {
                ',' -> pos++
                ']' -> {
                    pos++
                    return list
                }
                else -> throw IllegalArgumentException("Expected ',' or ']'")
            }
        }
        throw IllegalArgumentException("Unterminated array")
    }

    private fun parseString(): String {
        pos++ // '"'
        val sb = StringBuilder()
        while (pos < src.length) {
            val c = src[pos++]
            when (c) {
                '"' -> return sb.toString()
                '\\' -> {
                    if (pos >= src.length) throw IllegalArgumentException("Unterminated escape")
                    when (val esc = src[pos++]) {
                        '"', '\\', '/' -> sb.append(esc)
                        'b' -> sb.append('\b')
                        'f' -> sb.append('\u000C')
                        'n' -> sb.append('\n')
                        'r' -> sb.append('\r')
                        't' -> sb.append('\t')
                        'u' -> {
                            if (pos + 4 > src.length) throw IllegalArgumentException("Invalid unicode escape")
                            val hex = src.substring(pos, pos + 4)
                            sb.append(hex.toInt(16).toChar())
                            pos += 4
                        }
                        else -> sb.append(esc)
                    }
                }
                else -> sb.append(c)
            }
        }
        throw IllegalArgumentException("Unterminated string")
    }

    private fun parseNumber(): Number {
        val start = pos
        while (pos < src.length && src[pos] in "0123456789+-eE.") {
            pos++
        }
        val token = src.substring(start, pos)
        if (token.isEmpty()) throw IllegalArgumentException("Invalid number at $start")
        return if (token.contains('.') || token.contains('e') || token.contains('E')) {
            token.toDouble()
        } else {
            token.toLong()
        }
    }

    private fun <T> consumeLiteral(literal: String, value: T): T {
        if (!src.startsWith(literal, pos)) throw IllegalArgumentException("Expected $literal")
        pos += literal.length
        return value
    }

    private fun skipWhitespace() {
        while (pos < src.length && src[pos].isWhitespace()) {
            pos++
        }
    }
}
