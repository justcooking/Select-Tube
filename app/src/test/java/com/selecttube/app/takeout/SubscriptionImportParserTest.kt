package com.selecttube.app.takeout

import com.selecttube.app.domain.takeout.ImportSource
import com.selecttube.app.domain.takeout.SubscriptionImportException
import com.selecttube.app.domain.takeout.SubscriptionImportParser
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.ByteArrayOutputStream
import java.nio.charset.StandardCharsets
import java.util.zip.ZipEntry
import java.util.zip.ZipOutputStream

class SubscriptionImportParserTest {

    private val id1 = "UC_x5XG1OV2P6uZZ5FSM9Ttw"
    private val id2 = "UCsXVk37bltHxD1rDPwtNM8Q"
    private val id3 = "UCHnyfMqiRRG1u-2MsSQLbXA"

    @Test
    fun `parses standard Google Takeout CSV with BOM, quoted commas, and emojis`() {
        val csv = "\uFEFFChannel Id,Channel Url,Channel Title\r\n" +
            "$id1,http://www.youtube.com/channel/$id1,Google for Developers\r\n" +
            "$id2,http://www.youtube.com/channel/$id2,\"Kurzgesagt – In a Nutshell, Inc. 🚀\"\r\n" +
            "$id3,http://www.youtube.com/channel/$id3,\r\n"

        val result = SubscriptionImportParser.parse(
            bytes = csv.toByteArray(StandardCharsets.UTF_8),
            existingChannelIds = setOf(id1),
        )

        assertEquals(ImportSource.TAKEOUT_CSV, result.source)
        assertEquals(0, result.skippedRows)
        assertEquals(3, result.channels.size)

        assertEquals(id1, result.channels[0].channelId)
        assertEquals("Google for Developers", result.channels[0].name)
        assertTrue(result.channels[0].alreadySubscribed)

        assertEquals(id2, result.channels[1].channelId)
        assertEquals("Kurzgesagt – In a Nutshell, Inc. 🚀", result.channels[1].name)
        assertFalse(result.channels[1].alreadySubscribed)

        assertEquals(id3, result.channels[2].channelId)
        assertEquals(id3, result.channels[2].name)
    }

    @Test
    fun `parses Google Takeout ZIP directly without manual extraction`() {
        val csv = "Channel Id,Channel Url,Channel Title\n" +
            "$id1,https://www.youtube.com/channel/$id1,Veritasium\n" +
            "$id1,https://www.youtube.com/channel/$id1,Veritasium Duplicate\n" +
            "not_a_valid_id,https://example.com,Bad Row\n"

        val zipBytes = createZip(
            mapOf(
                "Takeout/archive_browser.html" to "<html></html>",
                "Takeout/YouTube and YouTube Music/subscriptions/subscriptions.csv" to csv,
            ),
        )

        val result = SubscriptionImportParser.parse(zipBytes)

        assertEquals(ImportSource.TAKEOUT_ZIP, result.source)
        assertEquals(1, result.channels.size)
        assertEquals(1, result.skippedRows)
        assertEquals("Veritasium", result.channels[0].name)
    }

    @Test
    fun `parses localized Takeout ZIP via channel ID fallback`() {
        val csv = "ID de la chaîne,URL de la chaîne,Titre de la chaîne\n" +
            "$id2,https://www.youtube.com/channel/$id2,Kurzgesagt\n"

        val zipBytes = createZip(
            mapOf(
                "Takeout/YouTube et YouTube Music/abonnements/abonnements.csv" to csv,
            ),
        )

        val result = SubscriptionImportParser.parse(zipBytes)

        assertEquals(ImportSource.TAKEOUT_ZIP, result.source)
        assertEquals(1, result.channels.size)
        assertEquals(id2, result.channels[0].channelId)
        assertEquals("Kurzgesagt", result.channels[0].name)
    }

    @Test
    fun `parses NewPipe JSON export and filters non-YouTube services`() {
        val json = """
            {
              "app_version": "0.27.2",
              "app_version_int": 1000,
              "subscriptions": [
                {
                  "service_id": 0,
                  "url": "https://www.youtube.com/channel/$id3",
                  "name": "Veritasium"
                },
                {
                  "service_id": 1,
                  "url": "https://soundcloud.com/example",
                  "name": "SoundCloud Artist"
                }
              ]
            }
        """.trimIndent()

        val result = SubscriptionImportParser.parse(json.toByteArray(StandardCharsets.UTF_8))

        assertEquals(ImportSource.NEWPIPE_JSON, result.source)
        assertEquals(1, result.channels.size)
        assertEquals(1, result.skippedRows)
        assertEquals(id3, result.channels[0].channelId)
        assertEquals("Veritasium", result.channels[0].name)
    }

    @Test(expected = SubscriptionImportException::class)
    fun `throws when ZIP contains no subscriptions CSV`() {
        val zipBytes = createZip(mapOf("Takeout/README.txt" to "hello"))
        SubscriptionImportParser.parse(zipBytes)
    }

    private fun createZip(entries: Map<String, String>): ByteArray {
        val out = ByteArrayOutputStream()
        ZipOutputStream(out).use { zos ->
            entries.forEach { (name, content) ->
                zos.putNextEntry(ZipEntry(name))
                zos.write(content.toByteArray(StandardCharsets.UTF_8))
                zos.closeEntry()
            }
        }
        return out.toByteArray()
    }
}
