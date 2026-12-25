package com.idepstudio.ziocamstamp.feature.camera

import androidx.camera.core.CameraInfo
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.idepstudio.ziocamstamp.core.database.dao.MediaAssetDao
import com.idepstudio.ziocamstamp.core.datastore.AppPreferencesRepository
import com.idepstudio.ziocamstamp.core.datastore.LogoOverlayPreferencesRepository
import com.idepstudio.ziocamstamp.core.datastore.MapOverlayPreferencesRepository
import com.idepstudio.ziocamstamp.core.datastore.TimestampOverlayPreferencesRepository
import com.idepstudio.ziocamstamp.core.location.LocationTracker
import com.idepstudio.ziocamstamp.core.media.MediaStorageRepository
import com.idepstudio.ziocamstamp.domain.model.ActivityBadgeStyle
import com.idepstudio.ziocamstamp.domain.model.AppLanguage
import com.idepstudio.ziocamstamp.domain.model.AppPreferences
import com.idepstudio.ziocamstamp.domain.model.AspectRatioOption
import com.idepstudio.ziocamstamp.domain.model.CameraCapabilities
import com.idepstudio.ziocamstamp.domain.model.CameraCaptureState
import com.idepstudio.ziocamstamp.domain.model.CameraFilterOption
import com.idepstudio.ziocamstamp.domain.model.CameraLensFacing
import com.idepstudio.ziocamstamp.domain.model.FlashOption
import com.idepstudio.ziocamstamp.domain.model.LocationSnapshot
import com.idepstudio.ziocamstamp.domain.model.LogoOverlayConfig
import com.idepstudio.ziocamstamp.domain.model.MapOverlayConfig
import com.idepstudio.ziocamstamp.domain.model.TimerOption
import com.idepstudio.ziocamstamp.domain.model.TimestampMode
import com.idepstudio.ziocamstamp.domain.model.TimestampOverlayConfig
import com.idepstudio.ziocamstamp.domain.model.TimestampPosition
import com.idepstudio.ziocamstamp.rendering.map.MapSnapshotEngine
import com.idepstudio.ziocamstamp.rendering.map.MapStyleResolver
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.io.File
import javax.inject.Inject

data class CameraUiState(
    val captureState: CameraCaptureState = CameraCaptureState.UNINITIALIZED,
    val capabilities: CameraCapabilities = CameraCapabilities(),
    val lensFacing: CameraLensFacing = CameraLensFacing.BACK,
    val flashOption: FlashOption = FlashOption.AUTO,
    val timerOption: TimerOption = TimerOption.OFF,
    val aspectRatio: AspectRatioOption = AspectRatioOption.RATIO_3_4,
    val activeFilter: CameraFilterOption = CameraFilterOption.NONE,
    val zoomRatio: Float = 1.0f,
    val exposureIndex: Int = 0,
    val showGrid: Boolean = true,
    val showLevel: Boolean = true,
    val showProPanel: Boolean = false,
    val timestampConfig: TimestampOverlayConfig = TimestampOverlayConfig(),
    val countdownRemaining: Int = 0,
    val lastCapturedUri: String? = null,
    val statusMessage: String? = null,
    val errorMessage: String? = null
) {
    val canCapture: Boolean
        get() = captureState == CameraCaptureState.READY || captureState == CameraCaptureState.FOCUSING
}

@HiltViewModel
class CameraViewModel @Inject constructor(
    private val capabilityRepository: CameraCapabilityRepository,
    val mediaStorageRepository: MediaStorageRepository,
    val mapStyleResolver: MapStyleResolver,
    val mapSnapshotEngine: MapSnapshotEngine,
    private val preferencesRepository: AppPreferencesRepository,
    private val mapOverlayPreferencesRepository: MapOverlayPreferencesRepository,
    private val logoOverlayPreferencesRepository: LogoOverlayPreferencesRepository,
    private val timestampOverlayPreferencesRepository: TimestampOverlayPreferencesRepository,
    private val locationTracker: LocationTracker,
    mediaAssetDao: MediaAssetDao
) : ViewModel() {

    private val _uiState = MutableStateFlow(CameraUiState())
    val uiState: StateFlow<CameraUiState> = _uiState.asStateFlow()

    val preferences: StateFlow<AppPreferences> = preferencesRepository.preferencesFlow
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = AppPreferences()
        )

    val mapOverlayConfig: StateFlow<MapOverlayConfig> = mapOverlayPreferencesRepository.configFlow
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = MapOverlayConfig()
        )

    val logoOverlayConfig: StateFlow<LogoOverlayConfig> = logoOverlayPreferencesRepository.configFlow
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = LogoOverlayConfig()
        )

    val locationSnapshot: StateFlow<LocationSnapshot?> = combine(
        locationTracker.latestSnapshot,
        timestampOverlayPreferencesRepository.configFlow
    ) { liveGps, tsCfg ->
        if (tsCfg.useManualLocation && tsCfg.manualLatitude != null && tsCfg.manualLongitude != null) {
            LocationSnapshot(
                latitude = tsCfg.manualLatitude,
                longitude = tsCfg.manualLongitude,
                accuracyMeters = liveGps?.accuracyMeters,
                altitudeMeters = liveGps?.altitudeMeters,
                headingDegrees = liveGps?.headingDegrees,
                temperatureCelsius = liveGps?.temperatureCelsius,
                weatherLabel = liveGps?.weatherLabel,
                weatherCode = liveGps?.weatherCode,
                street = tsCfg.manualAddress.takeIf { it.isNotBlank() }
            )
        } else {
            liveGps
        }
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = locationTracker.latestSnapshot.value
    )

    val latestPhotoUri: StateFlow<String?> = mediaAssetDao.observeAll()
        .map { it.firstOrNull()?.uri }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = null
        )

    private var countdownJob: Job? = null

    init {
        viewModelScope.launch {
            preferencesRepository.preferencesFlow.collect { prefs ->
                _uiState.update { state ->
                    state.copy(
                        showGrid = prefs.showGrid,
                        showLevel = prefs.showLevelIndicator,
                        aspectRatio = prefs.defaultAspectRatio,
                        timestampConfig = state.timestampConfig.copy(
                            use24Hour = prefs.use24HourFormat,
                            coordinateFormat = prefs.coordinateFormat,
                            showCoordinates = prefs.includeLocationInOverlay,
                            showAddress = prefs.includeLocationInOverlay,
                            showCompass = prefs.showCompassHeading
                        )
                    )
                }
            }
        }
        viewModelScope.launch {
            timestampOverlayPreferencesRepository.configFlow.collect { savedTs ->
                _uiState.update { state ->
                    state.copy(
                        timestampConfig = savedTs.copy(
                            use24Hour = preferences.value.use24HourFormat,
                            coordinateFormat = preferences.value.coordinateFormat,
                            showCoordinates = preferences.value.includeLocationInOverlay,
                            showAddress = preferences.value.includeLocationInOverlay,
                            showCompass = preferences.value.showCompassHeading
                        )
                    )
                }
            }
        }
    }

    fun startLocationTracking() {
        locationTracker.startUpdates()
    }

    fun stopLocationTracking() {
        locationTracker.stopUpdates()
    }

    fun onCameraBound(cameraProvider: ProcessCameraProvider, cameraInfo: CameraInfo) {
        val currentFacing = _uiState.value.lensFacing
        val caps = capabilityRepository.inspect(cameraProvider, cameraInfo, currentFacing)
        _uiState.update { state ->
            state.copy(
                captureState = CameraCaptureState.READY,
                capabilities = caps,
                zoomRatio = caps.clampZoom(1.0f),
                exposureIndex = caps.clampExposureIndex(0),
                flashOption = if (caps.isFlashSupported) state.flashOption else FlashOption.OFF,
                errorMessage = null
            )
        }
    }

    fun onCameraBindError(message: String) {
        _uiState.update {
            it.copy(
                captureState = CameraCaptureState.ERROR,
                errorMessage = message
            )
        }
    }

    fun switchCamera() {
        val state = _uiState.value
        if (!state.capabilities.canSwitchCamera) return
        if (state.captureState == CameraCaptureState.CAPTURING || state.captureState == CameraCaptureState.PROCESSING) {
            return
        }
        val next = if (state.lensFacing == CameraLensFacing.BACK) {
            CameraLensFacing.FRONT
        } else {
            CameraLensFacing.BACK
        }
        _uiState.update {
            it.copy(
                lensFacing = next,
                captureState = CameraCaptureState.UNINITIALIZED,
                errorMessage = null
            )
        }
    }

    fun cycleFlash() {
        val state = _uiState.value
        if (!state.capabilities.isFlashSupported) return
        val next = when (state.flashOption) {
            FlashOption.AUTO -> FlashOption.ON
            FlashOption.ON -> FlashOption.OFF
            FlashOption.OFF -> FlashOption.AUTO
        }
        _uiState.update { it.copy(flashOption = next) }
    }

    fun cycleTimer() {
        val entries = TimerOption.entries
        val next = entries[(entries.indexOf(_uiState.value.timerOption) + 1) % entries.size]
        _uiState.update { it.copy(timerOption = next) }
    }

    fun cycleAspectRatio() {
        val entries = AspectRatioOption.entries
        val next = entries[(entries.indexOf(_uiState.value.aspectRatio) + 1) % entries.size]
        _uiState.update { it.copy(aspectRatio = next) }
        viewModelScope.launch { preferencesRepository.setAspectRatio(next) }
    }

    fun cycleFilter() {
        val entries = CameraFilterOption.entries
        val next = entries[(entries.indexOf(_uiState.value.activeFilter) + 1) % entries.size]
        _uiState.update { it.copy(activeFilter = next) }
    }

    fun selectFilter(filter: CameraFilterOption) {
        _uiState.update { it.copy(activeFilter = filter) }
    }

    fun toggleManualMode() {
        val current = _uiState.value.timestampConfig
        val isManualActive = current.mode != TimestampMode.LIVE || current.useManualLocation
        viewModelScope.launch {
            if (isManualActive) {
                timestampOverlayPreferencesRepository.update {
                    it.copy(mode = TimestampMode.LIVE, useManualLocation = false)
                }
            } else {
                timestampOverlayPreferencesRepository.update {
                    it.copy(
                        mode = TimestampMode.MANUAL,
                        displayInstantUtc = it.displayInstantUtc ?: System.currentTimeMillis(),
                        useManualLocation = it.manualLatitude != null && it.manualLongitude != null
                    )
                }
            }
        }
    }

    fun toggleGrid() {
        val next = !_uiState.value.showGrid
        _uiState.update { it.copy(showGrid = next) }
        viewModelScope.launch { preferencesRepository.setShowGrid(next) }
    }

    fun toggleProPanel() {
        _uiState.update { it.copy(showProPanel = !it.showProPanel) }
    }

    fun cycleStampPosition() {
        val entries = TimestampPosition.entries
        val cur = _uiState.value.timestampConfig.position
        val next = entries[(entries.indexOf(cur) + 1) % entries.size]
        _uiState.update { it.copy(timestampConfig = it.timestampConfig.copy(position = next)) }
    }

    fun toggleStampScrim() {
        _uiState.update {
            it.copy(
                timestampConfig = it.timestampConfig.copy(
                    showScrimBackground = !it.timestampConfig.showScrimBackground
                )
            )
        }
    }

    fun setActivityBadgeEnabled(enabled: Boolean) {
        viewModelScope.launch {
            timestampOverlayPreferencesRepository.update {
                it.copy(activityBadgeEnabled = enabled)
            }
        }
    }

    fun selectActivityBadgeStyle(style: ActivityBadgeStyle) {
        viewModelScope.launch {
            timestampOverlayPreferencesRepository.update {
                it.copy(activityBadgeStyle = style)
            }
        }
    }

    fun setActivityBadgeOpacity(opacity: Float) {
        viewModelScope.launch {
            timestampOverlayPreferencesRepository.update {
                it.copy(activityBadgeOpacity = opacity.coerceIn(0.35f, 1.0f))
            }
        }
    }

    fun selectActivityLabel(label: String) {
        val cleaned = label.trim()
        viewModelScope.launch {
            timestampOverlayPreferencesRepository.update {
                if (cleaned.isEmpty()) {
                    it.copy(activityBadgeEnabled = false, activityLabel = "")
                } else {
                    it.copy(activityBadgeEnabled = true, activityLabel = cleaned)
                }
            }
        }
    }

    fun saveCustomActivityLabel(rawLabel: String) {
        val cleaned = rawLabel.trim().take(24)
        if (cleaned.isEmpty()) return
        viewModelScope.launch {
            timestampOverlayPreferencesRepository.update { cur ->
                val updatedList = (listOf(cleaned) + cur.savedCustomActivityLabels)
                    .distinctBy { it.lowercase() }
                    .take(12)
                cur.copy(
                    activityBadgeEnabled = true,
                    activityLabel = cleaned,
                    savedCustomActivityLabels = updatedList
                )
            }
        }
    }

    fun deleteCustomActivityLabel(label: String) {
        viewModelScope.launch {
            timestampOverlayPreferencesRepository.update { cur ->
                val updatedList = cur.savedCustomActivityLabels.filterNot { it.equals(label, ignoreCase = true) }
                val nextActive = if (cur.activityLabel.equals(label, ignoreCase = true)) "" else cur.activityLabel
                cur.copy(
                    activityLabel = nextActive,
                    savedCustomActivityLabels = updatedList
                )
            }
        }
    }

    fun toggleTrustWatermark() {
        viewModelScope.launch {
            timestampOverlayPreferencesRepository.update {
                it.copy(showTrustWatermark = !it.showTrustWatermark)
            }
        }
    }

    fun setZoomRatio(ratio: Float) {
        val clamped = _uiState.value.capabilities.clampZoom(ratio)
        _uiState.update { it.copy(zoomRatio = clamped) }
    }

    fun setExposureIndex(index: Int) {
        val clamped = _uiState.value.capabilities.clampExposureIndex(index)
        _uiState.update { it.copy(exposureIndex = clamped) }
    }

    fun requestCapture(executeCapture: () -> Unit) {
        val state = _uiState.value
        if (!state.canCapture) return

        val delaySeconds = state.timerOption.seconds
        if (delaySeconds <= 0) {
            _uiState.update { it.copy(captureState = CameraCaptureState.CAPTURING, errorMessage = null) }
            executeCapture()
            return
        }

        countdownJob?.cancel()
        countdownJob = viewModelScope.launch {
            _uiState.update {
                it.copy(
                    captureState = CameraCaptureState.COUNTDOWN,
                    countdownRemaining = delaySeconds,
                    errorMessage = null
                )
            }
            for (remaining in delaySeconds downTo 1) {
                _uiState.update { it.copy(countdownRemaining = remaining) }
                delay(1_000L)
            }
            _uiState.update {
                it.copy(
                    captureState = CameraCaptureState.CAPTURING,
                    countdownRemaining = 0
                )
            }
            executeCapture()
        }
    }

    fun cancelCountdown() {
        countdownJob?.cancel()
        if (_uiState.value.captureState == CameraCaptureState.COUNTDOWN) {
            _uiState.update {
                it.copy(captureState = CameraCaptureState.READY, countdownRemaining = 0)
            }
        }
    }

    fun onRawPhotoCaptured(tempFile: File, isLandscape: Boolean = false) {
        val state = _uiState.value
        val prefs = preferences.value
        val currentLocation = if (prefs.includeLocationInOverlay) locationSnapshot.value else null
        val shouldMirror = state.lensFacing == CameraLensFacing.FRONT && prefs.mirrorSelfie
        val targetRatio = state.aspectRatio.ratioForOrientation(isLandscape)

        _uiState.update { it.copy(captureState = CameraCaptureState.PROCESSING) }

        viewModelScope.launch {
            runCatching {
                val weather = locationSnapshot.value?.let {
                    if (it.temperatureCelsius != null) {
                        Triple(it.temperatureCelsius, it.weatherLabel ?: "", it.weatherCode ?: -1)
                    } else {
                        locationTracker.fetchWeatherSnapshot(it.latitude, it.longitude)
                    }
                }
                val enrichedLocation = if (currentLocation != null && weather != null && currentLocation.temperatureCelsius == null) {
                    currentLocation.copy(
                        temperatureCelsius = weather.first,
                        weatherLabel = weather.second,
                        weatherCode = weather.third
                    )
                } else {
                    currentLocation
                }
                mediaStorageRepository.processAndSaveStampedCapture(
                    tempRawFile = tempFile,
                    folderName = prefs.folderName,
                    jpegQuality = prefs.jpegQuality,
                    saveOriginalCopy = prefs.saveOriginalPhoto,
                    mirrorHorizontal = shouldMirror,
                    cameraId = state.capabilities.cameraId,
                    lensFacing = state.lensFacing,
                    timestampConfig = state.timestampConfig,
                    locationSnapshot = enrichedLocation,
                    mapOverlayConfig = mapOverlayConfig.value,
                    logoOverlayConfig = logoOverlayConfig.value,
                    targetAspectRatio = targetRatio,
                    cameraFilter = state.activeFilter,
                    locale = prefs.language.locale
                )
            }.onSuccess { result ->
                val savedPrefix = if (prefs.language == AppLanguage.EN) "Saved" else "Tersimpan"
                _uiState.update {
                    it.copy(
                        captureState = CameraCaptureState.READY,
                        lastCapturedUri = result.uri.toString(),
                        statusMessage = "$savedPrefix (${result.width}×${result.height})"
                    )
                }
                delay(2_200L)
                _uiState.update { it.copy(statusMessage = null) }
            }.onFailure { err ->
                runCatching { tempFile.delete() }
                val fallbackErr = if (prefs.language == AppLanguage.EN) {
                    "Failed to save stamped photo"
                } else {
                    "Gagal menyimpan foto bertimestamp"
                }
                _uiState.update {
                    it.copy(
                        captureState = CameraCaptureState.READY,
                        errorMessage = err.localizedMessage ?: fallbackErr
                    )
                }
            }
        }
    }

    fun onCaptureFailed(message: String) {
        _uiState.update {
            it.copy(
                captureState = CameraCaptureState.READY,
                errorMessage = message
            )
        }
    }
}
