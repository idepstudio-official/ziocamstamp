package com.idepstudio.ziocamstamp.core.update

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class AppUpdatePolicyTest {

    @Test
    fun `below min_version_code enforces mandatory update even when force_update is false`() {
        val policy = RemoteVersionPolicy(
            minVersionCode = 4,
            latestVersionCode = 5,
            latestVersionName = "1.0.5",
            forceUpdate = false,
            downloadUrl = "https://example.com/app.apk",
            changelog = "Critical fix"
        )
        val state = UpdatePolicyEvaluator.evaluate(
            currentVersionCode = 3,
            currentVersionName = "1.0.3",
            policy = policy
        )
        assertTrue(state is AppUpdateState.MandatoryUpdate)
        val mandatory = state as AppUpdateState.MandatoryUpdate
        assertEquals("1.0.5", mandatory.latestVersionName)
        assertEquals("https://example.com/app.apk", mandatory.downloadUrl)
    }

    @Test
    fun `force_update true blocks older version even if equal to min_version_code`() {
        val policy = RemoteVersionPolicy(
            minVersionCode = 3,
            latestVersionCode = 4,
            latestVersionName = "1.0.4",
            forceUpdate = true,
            downloadUrl = "https://example.com/v4.apk",
            changelog = "Mandatory release"
        )
        val state = UpdatePolicyEvaluator.evaluate(3, "1.0.3", policy)
        assertTrue(state is AppUpdateState.MandatoryUpdate)
    }

    @Test
    fun `optional update shown when current meets min but older than latest and force is false`() {
        val policy = RemoteVersionPolicy(
            minVersionCode = 3,
            latestVersionCode = 4,
            latestVersionName = "1.0.4",
            forceUpdate = false,
            downloadUrl = "https://example.com/v4.apk",
            changelog = "Minor polish"
        )
        val state = UpdatePolicyEvaluator.evaluate(3, "1.0.3", policy)
        assertTrue(state is AppUpdateState.OptionalUpdate)
    }

    @Test
    fun `installing new version automatically unlocks smart lock`() {
        val policy = RemoteVersionPolicy(
            minVersionCode = 4,
            latestVersionCode = 4,
            latestVersionName = "1.0.4",
            forceUpdate = true,
            downloadUrl = "https://example.com/v4.apk",
            changelog = "New version"
        )
        val state = UpdatePolicyEvaluator.evaluate(4, "1.0.4", policy)
        assertEquals(AppUpdateState.UpToDate, state)
    }

    @Test
    fun `parses snake_case and camelCase JSON safely and rejects malformed input`() {
        val snake = UpdatePolicyEvaluator.parseJson(
            """
            {
              "min_version_code": 4,
              "latest_version_code": 5,
              "latest_version_name": "1.0.5",
              "force_update": true,
              "download_url": "https://idepstudio.com/app.apk",
              "changelog": "Fix kamera"
            }
            """.trimIndent()
        )
        assertNotNull(snake)
        assertEquals(4, snake!!.minVersionCode)
        assertEquals(5, snake.latestVersionCode)
        assertEquals("1.0.5", snake.latestVersionName)
        assertTrue(snake.forceUpdate)

        val camel = UpdatePolicyEvaluator.parseJson(
            """{"minVersionCode":3,"latestVersionCode":4,"latestVersionName":"1.0.4","forceUpdate":false,"downloadUrl":"https://x.test/a.apk"}"""
        )
        assertNotNull(camel)
        assertEquals(3, camel!!.minVersionCode)
        assertEquals("https://x.test/a.apk", camel.downloadUrl)

        assertNull(UpdatePolicyEvaluator.parseJson("not valid json"))
        assertNull(UpdatePolicyEvaluator.parseJson("{}"))
    }
}
