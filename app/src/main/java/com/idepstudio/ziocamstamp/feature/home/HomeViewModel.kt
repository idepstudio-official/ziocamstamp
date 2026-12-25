package com.idepstudio.ziocamstamp.feature.home

import android.os.Environment
import android.os.StatFs
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.idepstudio.ziocamstamp.core.database.dao.MediaAssetDao
import com.idepstudio.ziocamstamp.core.database.dao.ProjectDao
import com.idepstudio.ziocamstamp.core.datastore.AppPreferencesRepository
import com.idepstudio.ziocamstamp.core.location.LocationTracker
import com.idepstudio.ziocamstamp.domain.model.AppLanguage
import com.idepstudio.ziocamstamp.domain.model.AppPreferences
import com.idepstudio.ziocamstamp.domain.model.GpsStatusInfo
import com.idepstudio.ziocamstamp.domain.model.StorageOverview
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

data class HomeUiState(
    val preferences: AppPreferences = AppPreferences(),
    val gpsStatus: GpsStatusInfo = GpsStatusInfo(),
    val storage: StorageOverview = StorageOverview()
)

@HiltViewModel
class HomeViewModel @Inject constructor(
    private val locationTracker: LocationTracker,
    private val preferencesRepository: AppPreferencesRepository,
    mediaAssetDao: MediaAssetDao,
    projectDao: ProjectDao
) : ViewModel() {

    init {
        locationTracker.startUpdates()
    }

    val uiState: StateFlow<HomeUiState> = combine(
        preferencesRepository.preferencesFlow,
        locationTracker.gpsStatus,
        mediaAssetDao.observeTotalCount(),
        mediaAssetDao.observeTotalSizeBytes(),
        projectDao.observeCount()
    ) { prefs, gps, totalCount, totalBytes, projectCount ->
        HomeUiState(
            preferences = prefs,
            gpsStatus = gps,
            storage = StorageOverview(
                totalPhotos = totalCount,
                projectCount = projectCount,
                usedBytes = totalBytes,
                availableDeviceBytes = readAvailableStorageBytes()
            )
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = HomeUiState(
            gpsStatus = locationTracker.gpsStatus.value,
            storage = StorageOverview(availableDeviceBytes = readAvailableStorageBytes())
        )
    )

    fun refreshLocationPermissionState() {
        locationTracker.startUpdates()
    }

    fun setLanguage(language: AppLanguage) {
        viewModelScope.launch {
            preferencesRepository.setLanguage(language)
        }
    }

    private fun readAvailableStorageBytes(): Long {
        return runCatching {
            val stat = StatFs(Environment.getDataDirectory().path)
            stat.availableBytes
        }.getOrDefault(0L)
    }
}
