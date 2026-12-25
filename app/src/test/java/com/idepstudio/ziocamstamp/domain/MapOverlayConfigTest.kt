package com.idepstudio.ziocamstamp.domain

import com.idepstudio.ziocamstamp.domain.model.MapCardShape
import com.idepstudio.ziocamstamp.domain.model.MapOverlayConfig
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class MapOverlayConfigTest {

    @Test
    fun clamped_enforcesSafeZoomAndOpacityBounds() {
        val raw = MapOverlayConfig(
            zoomLevel = 25.0,
            opacity = 0.1f
        )
        val clamped = raw.clamped()

        assertEquals(18.0, clamped.zoomLevel, 0.001)
        assertEquals(0.45f, clamped.opacity, 0.001f)
    }

    @Test
    fun shapes_havePositiveAspectRatios() {
        MapCardShape.entries.forEach { shape ->
            assertTrue(shape.aspectWidthOverHeight > 0f)
            assertTrue(shape.cornerFraction in 0.01f..0.5f)
        }
    }
}
