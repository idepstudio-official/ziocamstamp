package com.idepstudio.ziocamstamp.core.datastore

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.doublePreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.idepstudio.ziocamstamp.domain.model.ActivityBadgeStyle
import com.idepstudio.ziocamstamp.domain.model.CoordinateFormat
import com.idepstudio.ziocamstamp.domain.model.TimestampMode
import com.idepstudio.ziocamstamp.domain.model.TimestampOverlayConfig
import com.idepstudio.ziocamstamp.domain.model.TimestampPosition
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import javax.inject.Inject
import javax.inject.Singleton

private val Context.timestampOverlayDataStore: DataStore<Preferences> by preferencesDataStore(
    name = "ziocamstamp_timestamp_overlay"
)

@Singleton
class TimestampOverlayPreferencesRepository @Inject constructor(
    @ApplicationContext private val context: Context
) {
    private object Keys {
        val MODE = stringPreferencesKey("ts_mode")
        val DISPLAY_INSTANT = longPreferencesKey("ts_display_instant")
        val DISPLAY_ZONE = stringPreferencesKey("ts_display_zone")
        val USE_24_HOUR = booleanPreferencesKey("ts_use_24h")
        val SHOW_DATE = booleanPreferencesKey("ts_show_date")
        val SHOW_DAY = booleanPreferencesKey("ts_show_day")
        val SHOW_SECONDS = booleanPreferencesKey("ts_show_seconds")
        val SHOW_TIMEZONE = booleanPreferencesKey("ts_show_timezone")
        val SHOW_ADDRESS = booleanPreferencesKey("ts_show_address")
        val SHOW_COORDS = booleanPreferencesKey("ts_show_coords")
        val COORD_FORMAT = stringPreferencesKey("ts_coord_format")
        val SHOW_ACCURACY = booleanPreferencesKey("ts_show_accuracy")
        val SHOW_ALTITUDE = booleanPreferencesKey("ts_show_altitude")
        val SHOW_COMPASS = booleanPreferencesKey("ts_show_compass")
        val USER_NAME = stringPreferencesKey("ts_user_name")
        val COMPANY_NAME = stringPreferencesKey("ts_company_name")
        val PROJECT_NAME = stringPreferencesKey("ts_project_name")
        val DOC_NUMBER = stringPreferencesKey("ts_doc_number")
        val NOTE = stringPreferencesKey("ts_note")
        val POSITION = stringPreferencesKey("ts_position")
        val SHOW_ACCENT_BAR = booleanPreferencesKey("ts_show_accent_bar")
        val SHOW_SCRIM = booleanPreferencesKey("ts_show_scrim")
        val USE_MANUAL_LOCATION = booleanPreferencesKey("ts_use_manual_loc")
        val MANUAL_LAT = doublePreferencesKey("ts_manual_lat")
        val MANUAL_LON = doublePreferencesKey("ts_manual_lon")
        val MANUAL_ADDRESS = stringPreferencesKey("ts_manual_address")
        val ACTIVITY_BADGE_ENABLED = booleanPreferencesKey("ts_activity_badge_enabled")
        val ACTIVITY_LABEL = stringPreferencesKey("ts_activity_label")
        val ACTIVITY_BADGE_STYLE = stringPreferencesKey("ts_activity_badge_style")
        val ACTIVITY_BADGE_OPACITY = floatPreferencesKey("ts_activity_badge_opacity")
        val CUSTOM_ACTIVITY_LABELS = stringPreferencesKey("ts_custom_activity_labels")
        val SHOW_TRUST_WATERMARK = booleanPreferencesKey("ts_show_trust_watermark")
    }

    private fun decodeCustomLabels(raw: String?): List<String> =
        raw?.split("||")?.map { it.trim() }?.filter { it.isNotEmpty() }?.distinct() ?: emptyList()

    private fun encodeCustomLabels(labels: List<String>): String =
        labels.map { it.replace("||", "").trim() }.filter { it.isNotEmpty() }.distinct().joinToString("||")

    val configFlow: Flow<TimestampOverlayConfig> = context.timestampOverlayDataStore.data.map { prefs ->
        TimestampOverlayConfig(
            mode = prefs[Keys.MODE]
                ?.let { runCatching { TimestampMode.valueOf(it) }.getOrNull() }
                ?: TimestampMode.LIVE,
            displayInstantUtc = prefs[Keys.DISPLAY_INSTANT],
            displayZoneId = prefs[Keys.DISPLAY_ZONE],
            use24Hour = prefs[Keys.USE_24_HOUR] ?: true,
            showDate = prefs[Keys.SHOW_DATE] ?: true,
            showDayOfWeek = prefs[Keys.SHOW_DAY] ?: true,
            showSeconds = prefs[Keys.SHOW_SECONDS] ?: true,
            showTimezone = prefs[Keys.SHOW_TIMEZONE] ?: true,
            showAddress = prefs[Keys.SHOW_ADDRESS] ?: true,
            showCoordinates = prefs[Keys.SHOW_COORDS] ?: true,
            coordinateFormat = prefs[Keys.COORD_FORMAT]
                ?.let { runCatching { CoordinateFormat.valueOf(it) }.getOrNull() }
                ?: CoordinateFormat.DECIMAL,
            showAccuracy = prefs[Keys.SHOW_ACCURACY] ?: true,
            showAltitude = prefs[Keys.SHOW_ALTITUDE] ?: true,
            showCompass = prefs[Keys.SHOW_COMPASS] ?: true,
            userName = prefs[Keys.USER_NAME] ?: "",
            companyName = prefs[Keys.COMPANY_NAME] ?: "",
            projectName = prefs[Keys.PROJECT_NAME] ?: "",
            docNumber = prefs[Keys.DOC_NUMBER] ?: "",
            note = prefs[Keys.NOTE] ?: "",
            position = prefs[Keys.POSITION]
                ?.let { runCatching { TimestampPosition.valueOf(it) }.getOrNull() }
                ?: TimestampPosition.BOTTOM_LEFT,
            showAccentBar = prefs[Keys.SHOW_ACCENT_BAR] ?: true,
            showScrimBackground = prefs[Keys.SHOW_SCRIM] ?: true,
            useManualLocation = prefs[Keys.USE_MANUAL_LOCATION] ?: false,
            manualLatitude = prefs[Keys.MANUAL_LAT],
            manualLongitude = prefs[Keys.MANUAL_LON],
            manualAddress = prefs[Keys.MANUAL_ADDRESS] ?: "",
            activityBadgeEnabled = prefs[Keys.ACTIVITY_BADGE_ENABLED] ?: true,
            activityLabel = prefs[Keys.ACTIVITY_LABEL] ?: "Absensi",
            activityBadgeStyle = prefs[Keys.ACTIVITY_BADGE_STYLE]
                ?.let { runCatching { ActivityBadgeStyle.valueOf(it) }.getOrNull() }
                ?: ActivityBadgeStyle.CLASSIC_PILL,
            activityBadgeOpacity = (prefs[Keys.ACTIVITY_BADGE_OPACITY] ?: 0.96f).coerceIn(0.35f, 1.0f),
            savedCustomActivityLabels = decodeCustomLabels(prefs[Keys.CUSTOM_ACTIVITY_LABELS]),
            showTrustWatermark = prefs[Keys.SHOW_TRUST_WATERMARK] ?: true
        )
    }

    suspend fun update(transform: (TimestampOverlayConfig) -> TimestampOverlayConfig) {
        context.timestampOverlayDataStore.edit { prefs ->
            val current = TimestampOverlayConfig(
                mode = prefs[Keys.MODE]
                    ?.let { runCatching { TimestampMode.valueOf(it) }.getOrNull() }
                    ?: TimestampMode.LIVE,
                displayInstantUtc = prefs[Keys.DISPLAY_INSTANT],
                displayZoneId = prefs[Keys.DISPLAY_ZONE],
                use24Hour = prefs[Keys.USE_24_HOUR] ?: true,
                showDate = prefs[Keys.SHOW_DATE] ?: true,
                showDayOfWeek = prefs[Keys.SHOW_DAY] ?: true,
                showSeconds = prefs[Keys.SHOW_SECONDS] ?: true,
                showTimezone = prefs[Keys.SHOW_TIMEZONE] ?: true,
                showAddress = prefs[Keys.SHOW_ADDRESS] ?: true,
                showCoordinates = prefs[Keys.SHOW_COORDS] ?: true,
                coordinateFormat = prefs[Keys.COORD_FORMAT]
                    ?.let { runCatching { CoordinateFormat.valueOf(it) }.getOrNull() }
                    ?: CoordinateFormat.DECIMAL,
                showAccuracy = prefs[Keys.SHOW_ACCURACY] ?: true,
                showAltitude = prefs[Keys.SHOW_ALTITUDE] ?: true,
                showCompass = prefs[Keys.SHOW_COMPASS] ?: true,
                userName = prefs[Keys.USER_NAME] ?: "",
                companyName = prefs[Keys.COMPANY_NAME] ?: "",
                projectName = prefs[Keys.PROJECT_NAME] ?: "",
                docNumber = prefs[Keys.DOC_NUMBER] ?: "",
                note = prefs[Keys.NOTE] ?: "",
                position = prefs[Keys.POSITION]
                    ?.let { runCatching { TimestampPosition.valueOf(it) }.getOrNull() }
                    ?: TimestampPosition.BOTTOM_LEFT,
                showAccentBar = prefs[Keys.SHOW_ACCENT_BAR] ?: true,
                showScrimBackground = prefs[Keys.SHOW_SCRIM] ?: true,
                useManualLocation = prefs[Keys.USE_MANUAL_LOCATION] ?: false,
                manualLatitude = prefs[Keys.MANUAL_LAT],
                manualLongitude = prefs[Keys.MANUAL_LON],
                manualAddress = prefs[Keys.MANUAL_ADDRESS] ?: "",
                activityBadgeEnabled = prefs[Keys.ACTIVITY_BADGE_ENABLED] ?: true,
                activityLabel = prefs[Keys.ACTIVITY_LABEL] ?: "Absensi",
                activityBadgeStyle = prefs[Keys.ACTIVITY_BADGE_STYLE]
                    ?.let { runCatching { ActivityBadgeStyle.valueOf(it) }.getOrNull() }
                    ?: ActivityBadgeStyle.CLASSIC_PILL,
                activityBadgeOpacity = (prefs[Keys.ACTIVITY_BADGE_OPACITY] ?: 0.96f).coerceIn(0.35f, 1.0f),
                savedCustomActivityLabels = decodeCustomLabels(prefs[Keys.CUSTOM_ACTIVITY_LABELS]),
                showTrustWatermark = prefs[Keys.SHOW_TRUST_WATERMARK] ?: true
            )
            val next = transform(current)
            prefs[Keys.MODE] = next.mode.name
            if (next.displayInstantUtc != null) prefs[Keys.DISPLAY_INSTANT] = next.displayInstantUtc
            else prefs.remove(Keys.DISPLAY_INSTANT)
            if (next.displayZoneId != null) prefs[Keys.DISPLAY_ZONE] = next.displayZoneId
            else prefs.remove(Keys.DISPLAY_ZONE)
            prefs[Keys.USE_24_HOUR] = next.use24Hour
            prefs[Keys.SHOW_DATE] = next.showDate
            prefs[Keys.SHOW_DAY] = next.showDayOfWeek
            prefs[Keys.SHOW_SECONDS] = next.showSeconds
            prefs[Keys.SHOW_TIMEZONE] = next.showTimezone
            prefs[Keys.SHOW_ADDRESS] = next.showAddress
            prefs[Keys.SHOW_COORDS] = next.showCoordinates
            prefs[Keys.COORD_FORMAT] = next.coordinateFormat.name
            prefs[Keys.SHOW_ACCURACY] = next.showAccuracy
            prefs[Keys.SHOW_ALTITUDE] = next.showAltitude
            prefs[Keys.SHOW_COMPASS] = next.showCompass
            prefs[Keys.USER_NAME] = next.userName
            prefs[Keys.COMPANY_NAME] = next.companyName
            prefs[Keys.PROJECT_NAME] = next.projectName
            prefs[Keys.DOC_NUMBER] = next.docNumber
            prefs[Keys.NOTE] = next.note
            prefs[Keys.POSITION] = next.position.name
            prefs[Keys.SHOW_ACCENT_BAR] = next.showAccentBar
            prefs[Keys.SHOW_SCRIM] = next.showScrimBackground
            prefs[Keys.USE_MANUAL_LOCATION] = next.useManualLocation
            if (next.manualLatitude != null) prefs[Keys.MANUAL_LAT] = next.manualLatitude
            else prefs.remove(Keys.MANUAL_LAT)
            if (next.manualLongitude != null) prefs[Keys.MANUAL_LON] = next.manualLongitude
            else prefs.remove(Keys.MANUAL_LON)
            prefs[Keys.MANUAL_ADDRESS] = next.manualAddress
            prefs[Keys.ACTIVITY_BADGE_ENABLED] = next.activityBadgeEnabled
            prefs[Keys.ACTIVITY_LABEL] = next.activityLabel
            prefs[Keys.ACTIVITY_BADGE_STYLE] = next.activityBadgeStyle.name
            prefs[Keys.ACTIVITY_BADGE_OPACITY] = next.activityBadgeOpacity.coerceIn(0.35f, 1.0f)
            prefs[Keys.CUSTOM_ACTIVITY_LABELS] = encodeCustomLabels(next.savedCustomActivityLabels)
            prefs[Keys.SHOW_TRUST_WATERMARK] = next.showTrustWatermark
        }
    }
}
