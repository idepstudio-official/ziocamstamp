package com.idepstudio.ziocamstamp.rendering

import com.idepstudio.ziocamstamp.domain.model.CoordinateFormat
import com.idepstudio.ziocamstamp.domain.model.LocationSnapshot
import com.idepstudio.ziocamstamp.domain.model.TimestampMode
import com.idepstudio.ziocamstamp.domain.model.TimestampOverlayConfig
import com.idepstudio.ziocamstamp.rendering.timestamp.TimestampFormatter
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.Instant
import java.time.ZoneId
import java.util.Locale

class TimestampFormatterTest {

    @Test
    fun format_withoutLocation_neverFabricatesAddressOrCoordinates() {
        val instant = Instant.parse("2026-12-22T12:00:00Z").toEpochMilli()
        val block = TimestampFormatter.format(
            captureInstantUtc = instant,
            captureZoneId = ZoneId.of("Asia/Jakarta"),
            config = TimestampOverlayConfig(use24Hour = true, showTimezone = true),
            location = null,
            locale = Locale.US
        )

        assertTrue(block.primaryDateTimeLine.contains("22 Dec 2026"))
        assertTrue(block.primaryDateTimeLine.contains("19:00:00"))
        assertNull(block.addressLine)
        assertNull(block.telemetryLine)
        assertNull(block.modeTag)
    }

    @Test
    fun format_withLocationAndDms_includesTelemetryAndAddress() {
        val instant = Instant.parse("2026-12-22T12:00:00Z").toEpochMilli()
        val loc = LocationSnapshot(
            latitude = -6.2000,
            longitude = 106.8167,
            accuracyMeters = 7.4f,
            altitudeMeters = 14.2,
            headingDegrees = 135f,
            street = "Jl. Sudirman",
            city = "Jakarta Selatan"
        )
        val block = TimestampFormatter.format(
            captureInstantUtc = instant,
            captureZoneId = ZoneId.of("Asia/Jakarta"),
            config = TimestampOverlayConfig(coordinateFormat = CoordinateFormat.DMS),
            location = loc,
            locale = Locale.US
        )

        assertEquals("Jl. Sudirman, Jakarta Selatan", block.addressLine)
        assertNotNull(block.telemetryLine)
        assertTrue(block.telemetryLine!!.contains("6°12'"))
        assertTrue(block.telemetryLine!!.contains("±7m"))
        assertTrue(block.telemetryLine!!.contains("14m ASL"))
        assertTrue(block.telemetryLine!!.contains("135° SE"))
    }

    @Test
    fun format_manualMode_usesDisplayOverrideAndEmitsTransparencyTag() {
        val captureInstant = Instant.parse("2026-12-22T12:00:00Z").toEpochMilli()
        val manualInstant = Instant.parse("2024-05-10T03:15:00Z").toEpochMilli()
        val block = TimestampFormatter.format(
            captureInstantUtc = captureInstant,
            captureZoneId = ZoneId.of("Asia/Jakarta"),
            config = TimestampOverlayConfig(
                mode = TimestampMode.MANUAL,
                displayInstantUtc = manualInstant,
                displayZoneId = "Asia/Jakarta",
                showModeTagOnPhoto = true
            ),
            location = null,
            locale = Locale.US
        )

        assertEquals("MANUAL TIME", block.modeTag)
        assertTrue(block.primaryDateTimeLine.contains("10 May 2024"))
        assertTrue(block.primaryDateTimeLine.contains("10:15:00"))
    }

    @Test
    fun cardinalDirection_mapsBoundaryAnglesAccurately() {
        assertEquals("N", TimestampFormatter.cardinalDirection(0f))
        assertEquals("N", TimestampFormatter.cardinalDirection(355f))
        assertEquals("E", TimestampFormatter.cardinalDirection(90f))
        assertEquals("S", TimestampFormatter.cardinalDirection(180f))
        assertEquals("W", TimestampFormatter.cardinalDirection(270f))
    }
}
