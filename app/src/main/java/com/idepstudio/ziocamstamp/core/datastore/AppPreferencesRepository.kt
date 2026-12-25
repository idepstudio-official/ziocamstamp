package com.idepstudio.ziocamstamp.core.datastore

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.idepstudio.ziocamstamp.domain.model.AppLanguage
import com.idepstudio.ziocamstamp.domain.model.AppPreferences
import com.idepstudio.ziocamstamp.domain.model.AspectRatioOption
import com.idepstudio.ziocamstamp.domain.model.CoordinateFormat
import com.idepstudio.ziocamstamp.domain.model.MapStyleId
import com.idepstudio.ziocamstamp.domain.model.ThemeMode
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import javax.inject.Inject
import javax.inject.Singleton

private val Context.zioPreferencesDataStore: DataStore<Preferences> by preferencesDataStore(
    name = "ziocamstamp_preferences"
)

@Singleton
class AppPreferencesRepository @Inject constructor(
    @ApplicationContext private val context: Context
) {
    private object Keys {
        val DEFAULT_CAMERA_FRONT = booleanPreferencesKey("default_camera_front")
        val DEFAULT_ASPECT_RATIO = stringPreferencesKey("default_aspect_ratio")
        val SAVE_ORIGINAL_PHOTO = booleanPreferencesKey("save_original_photo")
        val MIRROR_SELFIE = booleanPreferencesKey("mirror_selfie")
        val VOLUME_SHUTTER = booleanPreferencesKey("volume_shutter")
        val SHOW_GRID = booleanPreferencesKey("show_grid")
        val SHOW_LEVEL = booleanPreferencesKey("show_level")
        val USE_24_HOUR = booleanPreferencesKey("use_24_hour")
        val DATE_FORMAT = stringPreferencesKey("date_format")
        val ACTIVE_TEMPLATE = stringPreferencesKey("active_template")
        val ACTIVE_MAP_STYLE = stringPreferencesKey("active_map_style")
        val INCLUDE_LOCATION = booleanPreferencesKey("include_location")
        val COORDINATE_FORMAT = stringPreferencesKey("coordinate_format")
        val SHOW_COMPASS = booleanPreferencesKey("show_compass")
        val CUSTOM_SATELLITE_URL = stringPreferencesKey("custom_satellite_url")
        val JPEG_QUALITY = intPreferencesKey("jpeg_quality")
        val FOLDER_NAME = stringPreferencesKey("folder_name")
        val THEME_MODE = stringPreferencesKey("theme_mode")
        val APP_LANGUAGE = stringPreferencesKey("app_language")
    }

    val preferencesFlow: Flow<AppPreferences> = context.zioPreferencesDataStore.data.map { prefs ->
        AppPreferences(
            defaultCameraFront = prefs[Keys.DEFAULT_CAMERA_FRONT] ?: false,
            defaultAspectRatio = prefs[Keys.DEFAULT_ASPECT_RATIO]
                ?.let { raw ->
                    if (raw == "RATIO_4_3") AspectRatioOption.RATIO_3_4
                    else runCatching { AspectRatioOption.valueOf(raw) }.getOrNull()
                }
                ?: AspectRatioOption.RATIO_3_4,
            saveOriginalPhoto = prefs[Keys.SAVE_ORIGINAL_PHOTO] ?: false,
            mirrorSelfie = prefs[Keys.MIRROR_SELFIE] ?: true,
            volumeShutter = prefs[Keys.VOLUME_SHUTTER] ?: true,
            showGrid = prefs[Keys.SHOW_GRID] ?: true,
            showLevelIndicator = prefs[Keys.SHOW_LEVEL] ?: true,
            use24HourFormat = prefs[Keys.USE_24_HOUR] ?: true,
            dateFormatPattern = prefs[Keys.DATE_FORMAT] ?: "dd MMM yyyy",
            activeTemplateName = prefs[Keys.ACTIVE_TEMPLATE] ?: "Field Work",
            activeMapStyle = prefs[Keys.ACTIVE_MAP_STYLE]
                ?.let { id -> MapStyleId.entries.firstOrNull { it.id == id } }
                ?: MapStyleId.DARK_MAP,
            includeLocationInOverlay = prefs[Keys.INCLUDE_LOCATION] ?: true,
            coordinateFormat = prefs[Keys.COORDINATE_FORMAT]
                ?.let { runCatching { CoordinateFormat.valueOf(it) }.getOrNull() }
                ?: CoordinateFormat.DECIMAL,
            showCompassHeading = prefs[Keys.SHOW_COMPASS] ?: true,
            customSatelliteTileUrl = prefs[Keys.CUSTOM_SATELLITE_URL] ?: "",
            jpegQuality = prefs[Keys.JPEG_QUALITY] ?: 95,
            folderName = prefs[Keys.FOLDER_NAME] ?: "ZioCamStamp",
            themeMode = prefs[Keys.THEME_MODE]
                ?.let { runCatching { ThemeMode.valueOf(it) }.getOrNull() }
                ?: ThemeMode.DARK,
            language = prefs[Keys.APP_LANGUAGE]
                ?.let { runCatching { AppLanguage.valueOf(it) }.getOrNull() }
                ?: AppLanguage.ID
        )
    }

    suspend fun setSaveOriginalPhoto(enabled: Boolean) {
        context.zioPreferencesDataStore.edit { it[Keys.SAVE_ORIGINAL_PHOTO] = enabled }
    }

    suspend fun setMirrorSelfie(enabled: Boolean) {
        context.zioPreferencesDataStore.edit { it[Keys.MIRROR_SELFIE] = enabled }
    }

    suspend fun setVolumeShutter(enabled: Boolean) {
        context.zioPreferencesDataStore.edit { it[Keys.VOLUME_SHUTTER] = enabled }
    }

    suspend fun setShowGrid(enabled: Boolean) {
        context.zioPreferencesDataStore.edit { it[Keys.SHOW_GRID] = enabled }
    }

    suspend fun setShowLevelIndicator(enabled: Boolean) {
        context.zioPreferencesDataStore.edit { it[Keys.SHOW_LEVEL] = enabled }
    }

    suspend fun setUse24HourFormat(enabled: Boolean) {
        context.zioPreferencesDataStore.edit { it[Keys.USE_24_HOUR] = enabled }
    }

    suspend fun setIncludeLocationInOverlay(enabled: Boolean) {
        context.zioPreferencesDataStore.edit { it[Keys.INCLUDE_LOCATION] = enabled }
    }

    suspend fun setShowCompassHeading(enabled: Boolean) {
        context.zioPreferencesDataStore.edit { it[Keys.SHOW_COMPASS] = enabled }
    }

    suspend fun setAspectRatio(option: AspectRatioOption) {
        context.zioPreferencesDataStore.edit { it[Keys.DEFAULT_ASPECT_RATIO] = option.name }
    }

    suspend fun setCoordinateFormat(format: CoordinateFormat) {
        context.zioPreferencesDataStore.edit { it[Keys.COORDINATE_FORMAT] = format.name }
    }

    suspend fun setActiveMapStyle(style: MapStyleId) {
        context.zioPreferencesDataStore.edit { it[Keys.ACTIVE_MAP_STYLE] = style.id }
    }

    suspend fun setActiveTemplateName(name: String) {
        context.zioPreferencesDataStore.edit { it[Keys.ACTIVE_TEMPLATE] = name }
    }

    suspend fun setJpegQuality(quality: Int) {
        context.zioPreferencesDataStore.edit { it[Keys.JPEG_QUALITY] = quality.coerceIn(70, 100) }
    }

    suspend fun setThemeMode(mode: ThemeMode) {
        context.zioPreferencesDataStore.edit { it[Keys.THEME_MODE] = mode.name }
    }

    suspend fun setLanguage(language: AppLanguage) {
        context.zioPreferencesDataStore.edit { it[Keys.APP_LANGUAGE] = language.name }
    }

    suspend fun resetAllPreferences() {
        context.zioPreferencesDataStore.edit { it.clear() }
    }
}
