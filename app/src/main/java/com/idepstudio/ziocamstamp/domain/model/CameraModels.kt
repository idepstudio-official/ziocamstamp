package com.idepstudio.ziocamstamp.domain.model

enum class CapabilityStatus {
    SUPPORTED,
    UNSUPPORTED,
    UNKNOWN,
    TEMPORARILY_UNAVAILABLE
}

enum class FlashOption(val label: String) {
    AUTO("AUTO"),
    ON("ON"),
    OFF("OFF")
}

enum class TimerOption(val seconds: Int, val label: String) {
    OFF(0, "OFF"),
    SEC_3(3, "3s"),
    SEC_5(5, "5s"),
    SEC_10(10, "10s")
}

enum class CameraLensFacing(val label: String) {
    BACK("Back"),
    FRONT("Front")
}

enum class CameraCaptureState {
    UNINITIALIZED,
    READY,
    FOCUSING,
    COUNTDOWN,
    CAPTURING,
    PROCESSING,
    ERROR
}

/**
 * Runtime hardware capabilities discovered via CameraInfo + Camera2CameraInfo.
 * UI reads only this model and never hardcodes OEM/device assumptions (ADR-004).
 */
data class CameraCapabilities(
    val cameraId: String? = null,
    val lensFacing: CameraLensFacing = CameraLensFacing.BACK,
    val hasBackCamera: Boolean = false,
    val hasFrontCamera: Boolean = false,
    val flashStatus: CapabilityStatus = CapabilityStatus.UNKNOWN,
    val minZoomRatio: Float = 1.0f,
    val maxZoomRatio: Float = 1.0f,
    val exposureMinIndex: Int = 0,
    val exposureMaxIndex: Int = 0,
    val exposureStepEv: Float = 0f,
    val exposureStatus: CapabilityStatus = CapabilityStatus.UNKNOWN,
    val manualSensorStatus: CapabilityStatus = CapabilityStatus.UNSUPPORTED,
    val manualFocusStatus: CapabilityStatus = CapabilityStatus.UNSUPPORTED,
    val rawCaptureStatus: CapabilityStatus = CapabilityStatus.UNSUPPORTED,
    val dualCameraStatus: CapabilityStatus = CapabilityStatus.UNSUPPORTED
) {
    val canSwitchCamera: Boolean get() = hasBackCamera && hasFrontCamera
    val isFlashSupported: Boolean get() = flashStatus == CapabilityStatus.SUPPORTED
    val isZoomSupported: Boolean get() = maxZoomRatio > minZoomRatio + 0.05f
    val isExposureSupported: Boolean get() =
        exposureStatus == CapabilityStatus.SUPPORTED && exposureMaxIndex > exposureMinIndex

    fun clampZoom(ratio: Float): Float = ratio.coerceIn(minZoomRatio, maxZoomRatio)
    fun clampExposureIndex(index: Int): Int = index.coerceIn(exposureMinIndex, exposureMaxIndex)

    /**
     * Generates clean zoom quick-preset stops within actual device range.
     */
    fun zoomStops(): List<Float> {
        if (!isZoomSupported) return listOf(1.0f)
        val candidates = listOf(0.5f, 0.6f, 1.0f, 2.0f, 3.0f, 5.0f)
        val filtered = candidates.filter { it >= minZoomRatio - 0.01f && it <= maxZoomRatio + 0.01f }
            .map { clampZoom(it) }
            .distinct()
        return if (filtered.isEmpty()) listOf(clampZoom(1.0f)) else filtered
    }
}
