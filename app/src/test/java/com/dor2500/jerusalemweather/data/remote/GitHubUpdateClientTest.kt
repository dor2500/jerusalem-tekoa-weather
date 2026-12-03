package com.dor2500.jerusalemweather.data.remote

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

class GitHubUpdateClientTest {

    @Test
    fun `isNewerVersion compares semantic versions accurately`() {
        assertTrue(GitHubUpdateClient.isNewerVersion("v1.0.1", "1.0.0"))
        assertTrue(GitHubUpdateClient.isNewerVersion("v1.2.0", "1.1.9"))
        assertTrue(GitHubUpdateClient.isNewerVersion("2.0.0", "1.9.9"))
        assertFalse(GitHubUpdateClient.isNewerVersion("v1.0.0", "1.0.0"))
        assertFalse(GitHubUpdateClient.isNewerVersion("v0.9.9", "1.0.0"))
        assertFalse(GitHubUpdateClient.isNewerVersion("v1.0.0-beta", "1.0.0"))
    }

    @Test
    fun `parseReleaseJson extracts tag notes and apk asset`() {
        val sampleJson = """
            {
              "tag_name": "v1.1.0",
              "name": "גרסה 1.1.0 — עדכון ירושמיים",
              "body": "- שיפורי ביצועים\n- כפתור עדכונים ישירות מ-GitHub Releases",
              "html_url": "https://github.com/dor2500/jerusalem-tekoa-weather/releases/tag/v1.1.0",
              "published_at": "2026-12-03T12:00:00Z",
              "assets": [
                {
                  "name": "jerusalem-tekoa-weather-v1.1.0.apk",
                  "browser_download_url": "https://github.com/dor2500/jerusalem-tekoa-weather/releases/download/v1.1.0/jerusalem-tekoa-weather-v1.1.0.apk",
                  "size": 12345678
                }
              ]
            }
        """.trimIndent()

        val client = GitHubUpdateClient()
        val parsed = client.parseReleaseJson(sampleJson)

        assertEquals("v1.1.0", parsed.tagName)
        assertEquals("גרסה 1.1.0 — עדכון ירושמיים", parsed.title)
        assertTrue(parsed.notes.contains("כפתור עדכונים"))
        assertNotNull(parsed.apkAsset)
        assertEquals("jerusalem-tekoa-weather-v1.1.0.apk", parsed.apkAsset?.name)
        assertEquals(12345678L, parsed.apkAsset?.sizeBytes)
    }
}
