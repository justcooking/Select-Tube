package com.selecttube.app.domain.takeout

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import java.nio.charset.StandardCharsets
import java.util.zip.ZipEntry
import java.util.zip.ZipOutputStream

class SubscriptionImportParserTest {

    @Test
    fun parsesTakeoutCsvWithBomQuotedCommasAndDeduplication() {
        val csv = "\uFEFFChannel Id,Channel Url,Channel Title\r\n" +
            "UCHnyfMqiRRG1u-2MsSQLbXA,http://www.youtube.com/channel/UCHnyfMqiRRG1u-2MsSQLbXA,Veritasium\r\n" +
            "UCsXVk37bltHxD1rDPwtNM8Q,http://www.youtube.com/channel/UCsXVk37bltHxD1rDPwtNM8Q,\"Kurzgesagt, In a Nutshell\"\r\n" +
            "UCHnyfMqiRRG1u-2MsSQLbXA,http://www.youtube.com/channel/UCHnyfMqiRRG1u-2MsSQLbXA,Veritasium Duplicate\r\n" +
            "bad-id,http://example.com,Invalid\r\n"

        val result = SubscriptionImportParser.parse(
            ByteArrayInputStream(csv.toByteArray(StandardCharsets.UTF_8)),
            existingChannelIds = setOf("UCHnyfMqiRRG1u-2MsSQLbXA"),
        )

        assertEquals(ImportSource.TAKEOUT_CSV, result.source)
        assertEquals(2, result.channels.size)
        assertEquals(1, result.skippedRows)
        assertTrue(result.channels[0].alreadySubscribed)
        assertEquals("Veritasium", result.channels[0].name)
        assertFalse(result.channels[1].alreadySubscribed)
        assertEquals("Kurzgesagt, In a Nutshell", result.channels[1].name)
    }

    @Test
    fun parsesTakeoutZipWithLocalizedFilenameFallback() {
        val csv = "ID,URL,Titre\n" +
            "UC_x5XG1OV2P6uZZ5FSM9Ttw,http://www.youtube.com/channel/UC_x5XG1OV2P6uZZ5FSM9Ttw,Google for Developers\n"

        val zipBytes = ByteArrayOutputStream().use { baos ->
            ZipOutputStream(baos).use { zos ->
                zos.putNextEntry(ZipEntry("Takeout/YouTube/abonnements/abonnements.csv"))
                zos.write(csv.toByteArray(StandardCharsets.UTF_8))
                zos.closeEntry()
            }
            baos.toByteArray()
        }

        val result = SubscriptionImportParser.parse(ByteArrayInputStream(zipBytes))

        assertEquals(ImportSource.TAKEOUT_ZIP, result.source)
        assertEquals(1, result.channels.size)
        assertEquals("UC_x5XG1OV2P6uZZ5FSM9Ttw", result.channels[0].channelId)
        assertEquals("Google for Developers", result.channels[0].name)
    }

    @Test
    fun parsesNewPipeJsonAndFiltersToYouTubeOnly() {
        val json = """
            {
              "app_version": "0.27.0",
              "subscriptions": [
                {
                  "service_id": 0,
                  "url": "https://www.youtube.com/channel/UCBJycsmduvYEL83R_U4JriQ",
                  "name": "Marques Brownlee"
                },
                {
                  "service_id": 1,
                  "url": "https://soundcloud.com/someone",
                  "name": "SoundCloud Artist"
                }
              ]
            }
        """.trimIndent()

        val result = SubscriptionImportParser.parse(
            ByteArrayInputStream(json.toByteArray(StandardCharsets.UTF_8))
        )

        assertEquals(ImportSource.NEWPIPE_JSON, result.source)
        assertEquals(1, result.channels.size)
        assertEquals(1, result.skippedRows)
        assertEquals("UCBJycsmduvYEL83R_U4JriQ", result.channels[0].channelId)
        assertEquals("Marques Brownlee", result.channels[0].name)
    }
}
