package com.idepstudio.ziocamstamp.feature.camera

import com.idepstudio.ziocamstamp.domain.model.CameraCapabilities
import com.idepstudio.ziocamstamp.domain.model.CapabilityStatus
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class CameraCapabilitiesTest {

    @Test
    fun clampZoom_respectsHardwareBounds() {
        val caps = CameraCapabilities(minZoomRatio = 0.6f, maxZoomRatio = 8.0f)
        assertEquals(0.6f, caps.clampZoom(0.2f), 0.001f)
        assertEquals(8.0f, caps.clampZoom(15.0f), 0.001f)
        assertEquals(2.5f, caps.clampZoom(2.5f), 0.001f)
    }

    @Test
    fun zoomStops_returnsOnlyStopsWithinDeviceRange() {
        val caps = CameraCapabilities(minZoomRatio = 1.0f, maxZoomRatio = 3.0f)
        assertEquals(listOf(1.0f, 2.0f, 3.0f), caps.zoomStops())
    }

    @Test
    fun unsupportedCapabilities_exposeFalseConvenienceFlags() {
        val caps = CameraCapabilities(
            hasBackCamera = true,
            hasFrontCamera = false,
            flashStatus = CapabilityStatus.UNSUPPORTED,
            exposureStatus = CapabilityStatus.UNSUPPORTED
        )
        assertFalse(caps.canSwitchCamera)
        assertFalse(caps.isFlashSupported)
        assertFalse(caps.isExposureSupported)
    }

    @Test
    fun exposureClamp_restrictsIndexToSupportedRange() {
        val caps = CameraCapabilities(
            exposureMinIndex = -12,
            exposureMaxIndex = 12,
            exposureStatus = CapabilityStatus.SUPPORTED
        )
        assertTrue(caps.isExposureSupported)
        assertEquals(-12, caps.clampExposureIndex(-99))
        assertEquals(12, caps.clampExposureIndex(99))
        assertEquals(4, caps.clampExposureIndex(4))
    }
}
