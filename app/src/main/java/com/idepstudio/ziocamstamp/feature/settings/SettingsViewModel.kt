package com.idepstudio.ziocamstamp.feature.settings

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.idepstudio.ziocamstamp.core.datastore.AppPreferencesRepository
import com.idepstudio.ziocamstamp.domain.model.AppLanguage
import com.idepstudio.ziocamstamp.domain.model.AppPreferences
import com.idepstudio.ziocamstamp.domain.model.AspectRatioOption
import com.idepstudio.ziocamstamp.domain.model.CoordinateFormat
import com.idepstudio.ziocamstamp.domain.model.ThemeMode
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class SettingsViewModel @Inject constructor(
    private val preferencesRepository: AppPreferencesRepository
) : ViewModel() {

    val preferences: StateFlow<AppPreferences> = preferencesRepository.preferencesFlow
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = AppPreferences()
        )

    fun setSaveOriginalPhoto(enabled: Boolean) = viewModelScope.launch {
        preferencesRepository.setSaveOriginalPhoto(enabled)
    }

    fun setMirrorSelfie(enabled: Boolean) = viewModelScope.launch {
        preferencesRepository.setMirrorSelfie(enabled)
    }

    fun setVolumeShutter(enabled: Boolean) = viewModelScope.launch {
        preferencesRepository.setVolumeShutter(enabled)
    }

    fun setShowGrid(enabled: Boolean) = viewModelScope.launch {
        preferencesRepository.setShowGrid(enabled)
    }

    fun setShowLevelIndicator(enabled: Boolean) = viewModelScope.launch {
        preferencesRepository.setShowLevelIndicator(enabled)
    }

    fun cycleAspectRatio(current: AspectRatioOption) = viewModelScope.launch {
        val entries = AspectRatioOption.entries
        val next = entries[(entries.indexOf(current) + 1) % entries.size]
        preferencesRepository.setAspectRatio(next)
    }

    fun setUse24HourFormat(enabled: Boolean) = viewModelScope.launch {
        preferencesRepository.setUse24HourFormat(enabled)
    }

    fun setIncludeLocation(enabled: Boolean) = viewModelScope.launch {
        preferencesRepository.setIncludeLocationInOverlay(enabled)
    }

    fun setShowCompass(enabled: Boolean) = viewModelScope.launch {
        preferencesRepository.setShowCompassHeading(enabled)
    }

    fun cycleCoordinateFormat(current: CoordinateFormat) = viewModelScope.launch {
        val next = if (current == CoordinateFormat.DECIMAL) CoordinateFormat.DMS else CoordinateFormat.DECIMAL
        preferencesRepository.setCoordinateFormat(next)
    }

    fun cycleJpegQuality(current: Int) = viewModelScope.launch {
        val presets = listOf(85, 90, 95, 100)
        val idx = presets.indexOf(current)
        val next = presets[(idx + 1) % presets.size]
        preferencesRepository.setJpegQuality(next)
    }

    fun setThemeMode(mode: ThemeMode) = viewModelScope.launch {
        preferencesRepository.setThemeMode(mode)
    }

    fun setLanguage(language: AppLanguage) = viewModelScope.launch {
        preferencesRepository.setLanguage(language)
    }

    fun resetPreferences() = viewModelScope.launch {
        preferencesRepository.resetAllPreferences()
    }
}
