package com.idepstudio.ziocamstamp.rendering.map

import android.content.Context
import com.idepstudio.ziocamstamp.domain.model.MapOverlayConfig
import com.idepstudio.ziocamstamp.domain.model.MapStyleId
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class MapStyleResolver @Inject constructor(
    @ApplicationContext private val context: Context
) {
    fun assetFileNameFor(style: MapStyleId): String = when (style) {
        MapStyleId.DARK_MAP -> "dark_map.json"
        MapStyleId.LIGHT_MAP -> "light_map.json"
        MapStyleId.SATELLITE -> "satellite.json"
        MapStyleId.TERRAIN -> "terrain.json"
        MapStyleId.STREET -> "street_map.json"
        MapStyleId.MINIMAL -> "minimal_map.json"
        MapStyleId.NIGHT_GRID -> "night_grid.json"
    }

    fun loadStyleJson(config: MapOverlayConfig): String {
        val primaryPath = "map_styles/${assetFileNameFor(config.style)}"
        val raw = runCatching {
            context.assets.open(primaryPath).bufferedReader().use { it.readText() }
        }.getOrElse {
            context.assets.open("map_styles/dark_map.json").bufferedReader().use { it.readText() }
        }

        if (config.style == MapStyleId.SATELLITE && config.customSatelliteTileUrl.isNotBlank()) {
            val safeUrl = config.customSatelliteTileUrl.replace("\"", "")
            return raw.replace(
                "https://server.arcgisonline.com/ArcGIS/rest/services/World_Imagery/MapServer/tile/{z}/{y}/{x}",
                safeUrl
            )
        }
        return raw
    }

    fun effectiveAttribution(config: MapOverlayConfig): String {
        if (config.style == MapStyleId.SATELLITE && config.customSatelliteTileUrl.isNotBlank()) {
            return "Custom Satellite Tiles · OpenFreeMap © OSM"
        }
        return config.style.providerAttribution
    }
}
