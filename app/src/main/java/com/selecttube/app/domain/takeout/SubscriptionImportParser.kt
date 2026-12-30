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

class SubscriptionImportException(message: String) : Exception(message)

object SubscriptionImportParser {

    private const val MAX_ENTRY_BYTES = 5 * 1024 * 1024
    private const val MAX_ZIP_ENTRIES = 200
    private val CHANNEL_ID_REGEX = Regex("^UC[A-Za-z0-9_-]{22}$")
    private val CHANNEL_ID_IN_URL_REGEX = Regex("/channel/(UC[A-Za-z0-9_-]{22})")

    fun parse(
        inputStream: InputStream,
        existingChannelIds: Set<String> = emptySet(),
    ): ImportParseResult {
        val rawBytes = readBounded(inputStream, MAX_ENTRY_BYTES * 2)
        if (rawBytes.isEmpty()) {
            throw SubscriptionImportException("The selected file is empty.")
        }

        if (isZip(rawBytes)) {
            return parseTakeoutZip(rawBytes, existingChannelIds)
        }

        val text = decodeUtf8(rawBytes).trimStart()
        return if (text.startsWith("{")) {
            parseNewPipeJson(text, existingChannelIds)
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
        var fallbackCsvText: String? = null
        var entriesScanned = 0

        ZipInputStream(ByteArrayInputStream(zipBytes)).use { zis ->
            while (entriesScanned < MAX_ZIP_ENTRIES) {
                val entry = zis.nextEntry ?: break
                entriesScanned++
                if (entry.isDirectory) continue

                val lowerName = entry.name.lowercase()
                if (!lowerName.endsWith(".csv")) continue

                val entryBytes = readBounded(zis, MAX_ENTRY_BYTES, throwOnLimit = false) ?: continue
                val csvText = decodeUtf8(entryBytes)

                if (lowerName.endsWith("subscriptions.csv")) {
                    return parseTakeoutCsv(csvText, ImportSource.TAKEOUT_ZIP, existingChannelIds)
                }

                if (fallbackCsvText == null && looksLikeSubscriptionsCsv(csvText)) {
                    fallbackCsvText = csvText
                }
            }
        }

        val fallback = fallbackCsvText
            ?: throw SubscriptionImportException(
                "Could not find a YouTube subscriptions CSV inside this ZIP. " +
                    "Make sure \"subscriptions\" was selected in Google Takeout."
            )

        return parseTakeoutCsv(fallback, ImportSource.TAKEOUT_ZIP, existingChannelIds)
    }

    private fun looksLikeSubscriptionsCsv(csvText: String): Boolean {
        val rows = parseCsvRows(csvText, maxRows = 6)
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
        val seen = LinkedHashSet<String>()
        val channels = mutableListOf<ParsedImportChannel>()
        var skipped = 0

        for ((index, row) in rows.withIndex()) {
            if (row.all { it.isBlank() }) continue

            val rawId = row.getOrNull(0)?.trim().orEmpty()
            if (!CHANNEL_ID_REGEX.matches(rawId)) {
                if (index > 0) skipped++
                continue
            }

            if (!seen.add(rawId)) continue

            val rawName = row.getOrNull(2)?.trim().orEmpty()
            val displayName = rawName.ifBlank { rawId }
            channels.add(
                ParsedImportChannel(
                    channelId = rawId,
                    name = displayName,
                    alreadySubscribed = rawId in existingChannelIds,
                )
            )
        }

        if (channels.isEmpty()) {
            throw SubscriptionImportException(
                "No valid YouTube channels were found in this file."
            )
        }

        return ImportParseResult(
            source = source,
            channels = channels,
            skippedRows = skipped,
        )
    }

    private fun parseNewPipeJson(
        jsonText: String,
        existingChannelIds: Set<String>,
    ): ImportParseResult {
        val subsStart = jsonText.indexOf("\"subscriptions\"")
        if (subsStart == -1) {
            throw SubscriptionImportException("Unsupported JSON format. Expected a NewPipe subscriptions export.")
        }
        val arrayStart = jsonText.indexOf('[', subsStart)
        if (arrayStart == -1) {
            throw SubscriptionImportException("Invalid NewPipe JSON: missing subscriptions array.")
        }

        val objects = extractTopLevelObjectsInArray(jsonText, arrayStart)
        val seen = LinkedHashSet<String>()
        val channels = mutableListOf<ParsedImportChannel>()
        var skipped = 0

        for (obj in objects) {
            val serviceId = extractJsonInt(obj, "service_id")
            if (serviceId != null && serviceId != 0) {
                skipped++
                continue
            }

            val url = extractJsonString(obj, "url").orEmpty()
            val match = CHANNEL_ID_IN_URL_REGEX.find(url)
            val channelId = match?.groupValues?.getOrNull(1)
            if (channelId == null || !CHANNEL_ID_REGEX.matches(channelId)) {
                skipped++
                continue
            }

            if (!seen.add(channelId)) continue

            val name = extractJsonString(obj, "name")?.trim().orEmpty().ifBlank { channelId }
            channels.add(
                ParsedImportChannel(
                    channelId = channelId,
                    name = name,
                    alreadySubscribed = channelId in existingChannelIds,
                )
            )
        }

        if (channels.isEmpty()) {
            throw SubscriptionImportException("No YouTube subscriptions were found in this NewPipe JSON file.")
        }

        return ImportParseResult(
            source = ImportSource.NEWPIPE_JSON,
            channels = channels,
            skippedRows = skipped,
        )
    }

    private fun parseCsvRows(text: String, maxRows: Int = Int.MAX_VALUE): List<List<String>> {
        val rows = mutableListOf<List<String>>()
        val currentRow = mutableListOf<String>()
        val field = StringBuilder()
        var inQuotes = false
        var i = 0
        val n = text.length

        while (i < n && rows.size < maxRows) {
            val c = text[i]
            if (inQuotes) {
                if (c == '"') {
                    if (i + 1 < n && text[i + 1] == '"') {
                        field.append('"')
                        i += 2
                        continue
                    } else {
                        inQuotes = false
                    }
                } else {
                    field.append(c)
                }
            } else {
                when (c) {
                    '"' -> inQuotes = true
                    ',' -> {
                        currentRow.add(field.toString())
                        field.setLength(0)
                    }
                    '\r' -> {
                        if (i + 1 < n && text[i + 1] == '\n') i++
                        currentRow.add(field.toString())
                        field.setLength(0)
                        rows.add(currentRow.toList())
                        currentRow.clear()
                    }
                    '\n' -> {
                        currentRow.add(field.toString())
                        field.setLength(0)
                        rows.add(currentRow.toList())
                        currentRow.clear()
                    }
                    else -> field.append(c)
                }
            }
            i++
        }

        if ((field.isNotEmpty() || currentRow.isNotEmpty()) && rows.size < maxRows) {
            currentRow.add(field.toString())
            rows.add(currentRow.toList())
        }

        return rows
    }

    private fun extractTopLevelObjectsInArray(json: String, arrayStart: Int): List<String> {
        val result = mutableListOf<String>()
        var inString = false
        var escaped = false
        var depth = 0
        var objStart = -1

        var i = arrayStart + 1
        while (i < json.length) {
            val c = json[i]
            if (inString) {
                if (escaped) {
                    escaped = false
                } else if (c == '\\') {
                    escaped = true
                } else if (c == '"') {
                    inString = false
                }
            } else {
                when (c) {
                    '"' -> inString = true
                    '{' -> {
                        if (depth == 0) objStart = i
                        depth++
                    }
                    '}' -> {
                        depth--
                        if (depth == 0 && objStart != -1) {
                            result.add(json.substring(objStart, i + 1))
                            objStart = -1
                        }
                    }
                    ']' -> if (depth == 0) break
                }
            }
            i++
        }
        return result
    }

    private fun extractJsonString(obj: String, key: String): String? {
        val regex = Regex("\"$key\"\\s*:\\s*\"((?:[^\"\\\\]|\\\\.)*)\"")
        val raw = regex.find(obj)?.groupValues?.getOrNull(1) ?: return null
        return unescapeJsonString(raw)
    }

    private fun extractJsonInt(obj: String, key: String): Int? {
        val regex = Regex("\"$key\"\\s*:\\s*(-?\\d+)")
        return regex.find(obj)?.groupValues?.getOrNull(1)?.toIntOrNull()
    }

    private fun unescapeJsonString(raw: String): String {
        val sb = StringBuilder(raw.length)
        var i = 0
        while (i < raw.length) {
            val c = raw[i]
            if (c == '\\' && i + 1 < raw.length) {
                when (val next = raw[i + 1]) {
                    '"', '\\', '/' -> {
                        sb.append(next)
                        i += 2
                    }
                    'b' -> { sb.append('\b'); i += 2 }
                    'f' -> { sb.append('\u000C'); i += 2 }
                    'n' -> { sb.append('\n'); i += 2 }
                    'r' -> { sb.append('\r'); i += 2 }
                    't' -> { sb.append('\t'); i += 2 }
                    'u' -> {
                        if (i + 5 < raw.length) {
                            val code = raw.substring(i + 2, i + 6).toIntOrNull(16)
                            if (code != null) {
                                sb.append(code.toChar())
                                i += 6
                                continue
                            }
                        }
                        sb.append(c)
                        i++
                    }
                    else -> {
                        sb.append(next)
                        i += 2
                    }
                }
            } else {
                sb.append(c)
                i++
            }
        }
        return sb.toString()
    }

    private fun decodeUtf8(bytes: ByteArray): String {
        val text = String(bytes, StandardCharsets.UTF_8)
        return text.removePrefix("\uFEFF")
    }

    private fun readBounded(
        stream: InputStream,
        maxBytes: Int,
        throwOnLimit: Boolean = true,
    ): ByteArray {
        val out = ByteArrayOutputStream()
        val buffer = ByteArray(8192)
        var total = 0
        while (true) {
            val read = stream.read(buffer)
            if (read <= 0) break
            total += read
            if (total > maxBytes) {
                if (throwOnLimit) {
                    throw SubscriptionImportException("File is too large to be a YouTube subscriptions export.")
                }
                return ByteArray(0)
            }
            out.write(buffer, 0, read)
        }
        return out.toByteArray()
    }
}
