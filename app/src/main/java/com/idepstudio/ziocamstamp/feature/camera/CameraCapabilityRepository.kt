package com.idepstudio.ziocamstamp.feature.camera

import android.hardware.camera2.CameraCharacteristics
import android.hardware.camera2.CameraMetadata
import androidx.annotation.OptIn
import androidx.camera.camera2.interop.Camera2CameraInfo
import androidx.camera.camera2.interop.ExperimentalCamera2Interop
import androidx.camera.core.CameraInfo
import androidx.camera.core.CameraSelector
import androidx.camera.lifecycle.ProcessCameraProvider
import com.idepstudio.ziocamstamp.domain.model.CameraCapabilities
import com.idepstudio.ziocamstamp.domain.model.CameraLensFacing
import com.idepstudio.ziocamstamp.domain.model.CapabilityStatus
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class CameraCapabilityRepository @Inject constructor() {

    @OptIn(ExperimentalCamera2Interop::class)
    fun inspect(
        cameraProvider: ProcessCameraProvider,
        cameraInfo: CameraInfo,
        lensFacing: CameraLensFacing
    ): CameraCapabilities {
        val hasBack = runCatching {
            cameraProvider.hasCamera(CameraSelector.DEFAULT_BACK_CAMERA)
        }.getOrDefault(false)
        val hasFront = runCatching {
            cameraProvider.hasCamera(CameraSelector.DEFAULT_FRONT_CAMERA)
        }.getOrDefault(false)

        val zoomState = cameraInfo.zoomState.value
        val minZoom = zoomState?.minZoomRatio ?: 1.0f
        val maxZoom = zoomState?.maxZoomRatio ?: 1.0f

        val exposureState = cameraInfo.exposureState
        val evSupported = exposureState.isExposureCompensationSupported &&
            exposureState.exposureCompensationRange.upper > exposureState.exposureCompensationRange.lower

        val camera2Info = runCatching { Camera2CameraInfo.from(cameraInfo) }.getOrNull()
        val cameraId = runCatching { camera2Info?.cameraId }.getOrNull()
        val capabilities = runCatching {
            camera2Info?.getCameraCharacteristic(CameraCharacteristics.REQUEST_AVAILABLE_CAPABILITIES)
        }.getOrNull() ?: IntArray(0)

        val supportsManualSensor = capabilities.contains(
            CameraMetadata.REQUEST_AVAILABLE_CAPABILITIES_MANUAL_SENSOR
        )
        val supportsRaw = capabilities.contains(
            CameraMetadata.REQUEST_AVAILABLE_CAPABILITIES_RAW
        )
        val minFocusDistance = runCatching {
            camera2Info?.getCameraCharacteristic(CameraCharacteristics.LENS_INFO_MINIMUM_FOCUS_DISTANCE)
        }.getOrNull() ?: 0f
        val supportsManualFocus = supportsManualSensor && minFocusDistance > 0f

        return CameraCapabilities(
            cameraId = cameraId,
            lensFacing = lensFacing,
            hasBackCamera = hasBack,
            hasFrontCamera = hasFront,
            flashStatus = if (cameraInfo.hasFlashUnit()) {
                CapabilityStatus.SUPPORTED
            } else {
                CapabilityStatus.UNSUPPORTED
            },
            minZoomRatio = minZoom,
            maxZoomRatio = maxZoom,
            exposureMinIndex = if (evSupported) exposureState.exposureCompensationRange.lower else 0,
            exposureMaxIndex = if (evSupported) exposureState.exposureCompensationRange.upper else 0,
            exposureStepEv = if (evSupported) exposureState.exposureCompensationStep.toFloat() else 0f,
            exposureStatus = if (evSupported) CapabilityStatus.SUPPORTED else CapabilityStatus.UNSUPPORTED,
            manualSensorStatus = if (supportsManualSensor) CapabilityStatus.SUPPORTED else CapabilityStatus.UNSUPPORTED,
            manualFocusStatus = if (supportsManualFocus) CapabilityStatus.SUPPORTED else CapabilityStatus.UNSUPPORTED,
            rawCaptureStatus = if (supportsRaw) CapabilityStatus.SUPPORTED else CapabilityStatus.UNSUPPORTED,
            dualCameraStatus = CapabilityStatus.UNSUPPORTED
        )
    }
}
