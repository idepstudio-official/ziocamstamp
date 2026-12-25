package com.idepstudio.ziocamstamp.core.datastore

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.doublePreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.idepstudio.ziocamstamp.domain.model.MapCardShape
import com.idepstudio.ziocamstamp.domain.model.MapCardSize
import com.idepstudio.ziocamstamp.domain.model.MapOverlayConfig
import com.idepstudio.ziocamstamp.domain.model.MapPinColor
import com.idepstudio.ziocamstamp.domain.model.MapStyleId
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import javax.inject.Inject
import javax.inject.Singleton

private val Context.mapOverlayDataStore: DataStore<Preferences> by preferencesDataStore(
    name = "ziocamstamp_map_overlay"
)

@Singleton
class MapOverlayPreferencesRepository @Inject constructor(
    @ApplicationContext private val context: Context
) {
    private object Keys {
        val ENABLED = booleanPreferencesKey("map_overlay_enabled")
        val STYLE = stringPreferencesKey("map_overlay_style")
        val SHAPE = stringPreferencesKey("map_overlay_shape")
        val SIZE = stringPreferencesKey("map_overlay_size")
        val ZOOM = doublePreferencesKey("map_overlay_zoom")
        val OPACITY = floatPreferencesKey("map_overlay_opacity")
        val PIN_COLOR = stringPreferencesKey("map_overlay_pin_color")
        val SHOW_COMPASS = booleanPreferencesKey("map_overlay_show_compass")
        val SHOW_SCALE = booleanPreferencesKey("map_overlay_show_scale")
        val CUSTOM_SATELLITE_URL = stringPreferencesKey("map_overlay_custom_sat_url")
    }

    val configFlow: Flow<MapOverlayConfig> = context.mapOverlayDataStore.data.map { prefs ->
        MapOverlayConfig(
            enabled = prefs[Keys.ENABLED] ?: true,
            style = prefs[Keys.STYLE]
                ?.let { id -> MapStyleId.entries.firstOrNull { it.id == id } }
                ?: MapStyleId.DARK_MAP,
            shape = prefs[Keys.SHAPE]
                ?.let { runCatching { MapCardShape.valueOf(it) }.getOrNull() }
                ?: MapCardShape.LANDSCAPE,
            size = prefs[Keys.SIZE]
                ?.let { runCatching { MapCardSize.valueOf(it) }.getOrNull() }
                ?: MapCardSize.MEDIUM,
            zoomLevel = prefs[Keys.ZOOM] ?: 13.8,
            opacity = prefs[Keys.OPACITY] ?: 0.82f,
            pinColor = prefs[Keys.PIN_COLOR]
                ?.let { runCatching { MapPinColor.valueOf(it) }.getOrNull() }
                ?: MapPinColor.YELLOW,
            showMiniCompass = prefs[Keys.SHOW_COMPASS] ?: true,
            showScaleBar = prefs[Keys.SHOW_SCALE] ?: true,
            customSatelliteTileUrl = prefs[Keys.CUSTOM_SATELLITE_URL] ?: ""
        ).clamped()
    }

    suspend fun update(transform: (MapOverlayConfig) -> MapOverlayConfig) {
        context.mapOverlayDataStore.edit { prefs ->
            val current = MapOverlayConfig(
                enabled = prefs[Keys.ENABLED] ?: true,
                style = prefs[Keys.STYLE]
                    ?.let { id -> MapStyleId.entries.firstOrNull { it.id == id } }
                    ?: MapStyleId.DARK_MAP,
                shape = prefs[Keys.SHAPE]
                    ?.let { runCatching { MapCardShape.valueOf(it) }.getOrNull() }
                    ?: MapCardShape.LANDSCAPE,
                size = prefs[Keys.SIZE]
                    ?.let { runCatching { MapCardSize.valueOf(it) }.getOrNull() }
                    ?: MapCardSize.MEDIUM,
                zoomLevel = prefs[Keys.ZOOM] ?: 13.8,
                opacity = prefs[Keys.OPACITY] ?: 0.82f,
                pinColor = prefs[Keys.PIN_COLOR]
                    ?.let { runCatching { MapPinColor.valueOf(it) }.getOrNull() }
                    ?: MapPinColor.YELLOW,
                showMiniCompass = prefs[Keys.SHOW_COMPASS] ?: true,
                showScaleBar = prefs[Keys.SHOW_SCALE] ?: true,
                customSatelliteTileUrl = prefs[Keys.CUSTOM_SATELLITE_URL] ?: ""
            )
            val next = transform(current).clamped()
            prefs[Keys.ENABLED] = next.enabled
            prefs[Keys.STYLE] = next.style.id
            prefs[Keys.SHAPE] = next.shape.name
            prefs[Keys.SIZE] = next.size.name
            prefs[Keys.ZOOM] = next.zoomLevel
            prefs[Keys.OPACITY] = next.opacity
            prefs[Keys.PIN_COLOR] = next.pinColor.name
            prefs[Keys.SHOW_COMPASS] = next.showMiniCompass
            prefs[Keys.SHOW_SCALE] = next.showScaleBar
            prefs[Keys.CUSTOM_SATELLITE_URL] = next.customSatelliteTileUrl.trim()
        }
    }
}
