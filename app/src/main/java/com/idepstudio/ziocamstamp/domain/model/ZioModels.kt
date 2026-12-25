package com.idepstudio.ziocamstamp.domain.model

import kotlinx.serialization.Serializable
import java.util.Locale

enum class AppLanguage(
    val code: String,
    val displayName: String,
    val locale: Locale
) {
    ID("ID", "Bahasa Indonesia", Locale("id", "ID")),
    EN("EN", "English", Locale.ENGLISH)
}

enum class ThemeMode(val displayName: String) {
    DARK("Dark"),
    LIGHT("Light"),
    SYSTEM("System")
}

enum class TimestampMode(val displayName: String) {
    LIVE("Live Timestamp"),
    MANUAL("Manual Timestamp"),
    HISTORICAL("Historical Timestamp")
}

enum class MapStyleId(
    val id: String,
    val displayName: String,
    val subtitle: String,
    val providerAttribution: String
) {
    DARK_MAP(
        id = "dark_map",
        displayName = "Dark Map",
        subtitle = "Peta gelap premium",
        providerAttribution = "OpenFreeMap © OpenMapTiles · OpenStreetMap"
    ),
    LIGHT_MAP(
        id = "light_map",
        displayName = "Light Map",
        subtitle = "Peta terang minimalis",
        providerAttribution = "OpenFreeMap © OpenMapTiles · OpenStreetMap"
    ),
    SATELLITE(
        id = "satellite",
        displayName = "Satellite",
        subtitle = "Satelit HD & nama jalan",
        providerAttribution = "Esri World Imagery · OpenFreeMap © OSM"
    ),
    TERRAIN(
        id = "terrain",
        displayName = "Terrain",
        subtitle = "Kontur & relief elevasi",
        providerAttribution = "OpenFreeMap © OSM · Elevation: Mapzen / AWS Open Data"
    ),
    STREET(
        id = "street",
        displayName = "Street Map",
        subtitle = "Detail jalan & label",
        providerAttribution = "OpenFreeMap © OpenMapTiles · OpenStreetMap"
    ),
    MINIMAL(
        id = "minimal",
        displayName = "Minimal Map",
        subtitle = "Bersih fokus pada pin",
        providerAttribution = "OpenFreeMap © OpenMapTiles · OpenStreetMap"
    ),
    NIGHT_GRID(
        id = "night_grid",
        displayName = "Night Grid",
        subtitle = "Peta gelap aksen kuning",
        providerAttribution = "OpenFreeMap © OpenMapTiles · OpenStreetMap"
    )
}

enum class LayerType {
    TIMESTAMP,
    LOCATION_TEXT,
    MAP,
    LOGO,
    CUSTOM_TEXT,
    QR_CODE,
    DECORATION
}

enum class GalleryCategory(val label: String) {
    ALL("All Photos"),
    TIMESTAMP("Timestamp"),
    ORIGINAL("Original"),
    EDITED("Edited"),
    VIDEOS("Videos"),
    FAVORITES("Favorites"),
    PROJECTS("Projects")
}

enum class AspectRatioOption(val label: String, val portraitWidthOverHeight: Float?) {
    RATIO_3_4("3:4", 3f / 4f),
    RATIO_4_5("4:5", 4f / 5f),
    RATIO_1_1("1:1", 1f),
    RATIO_16_9("16:9", 9f / 16f),
    FULL("Full", null);

    fun ratioForOrientation(isLandscape: Boolean): Float? {
        val base = portraitWidthOverHeight ?: return null
        return if (isLandscape && base != 1f) 1f / base else base
    }
}

enum class CoordinateFormat(val label: String) {
    DECIMAL("Decimal (-6.2000, 106.8167)"),
    DMS("DMS (6°12' S · 106°49' E)")
}

data class AppPreferences(
    // Camera Settings
    val defaultCameraFront: Boolean = false,
    val defaultAspectRatio: AspectRatioOption = AspectRatioOption.RATIO_3_4,
    val saveOriginalPhoto: Boolean = false,
    val mirrorSelfie: Boolean = true,
    val volumeShutter: Boolean = true,
    val showGrid: Boolean = true,
    val showLevelIndicator: Boolean = true,
    // Timestamp Settings
    val use24HourFormat: Boolean = true,
    val dateFormatPattern: String = "dd MMM yyyy",
    val activeTemplateName: String = "Field Work",
    val activeMapStyle: MapStyleId = MapStyleId.DARK_MAP,
    // Location Settings
    val includeLocationInOverlay: Boolean = true,
    val coordinateFormat: CoordinateFormat = CoordinateFormat.DECIMAL,
    val showCompassHeading: Boolean = true,
    val customSatelliteTileUrl: String = "",
    // Storage Settings
    val jpegQuality: Int = 95,
    val folderName: String = "ZioCamStamp",
    // Appearance & Language
    val themeMode: ThemeMode = ThemeMode.DARK,
    val language: AppLanguage = AppLanguage.ID
)

/**
 * Canonical serializable document model shared between preview and export (ADR-004).
 * Coordinates are normalized in 0f..1f relative to canvas dimensions.
 */
@Serializable
data class RenderDocument(
    val schemaVersion: Int = 1,
    val canvasWidth: Int,
    val canvasHeight: Int,
    val layers: List<CanvasLayer> = emptyList()
)

@Serializable
data class CanvasLayer(
    val id: String,
    val type: LayerType,
    val normalizedX: Float,
    val normalizedY: Float,
    val normalizedWidth: Float,
    val normalizedHeight: Float,
    val rotationDegrees: Float = 0f,
    val opacity: Float = 1f,
    val zIndex: Int = 0,
    val visible: Boolean = true,
    val locked: Boolean = false,
    val payloadJson: String = "{}"
) {
    fun clamped(): CanvasLayer = copy(
        normalizedX = normalizedX.coerceIn(0f, 1f),
        normalizedY = normalizedY.coerceIn(0f, 1f),
        normalizedWidth = normalizedWidth.coerceIn(0.02f, 1f),
        normalizedHeight = normalizedHeight.coerceIn(0.02f, 1f),
        opacity = opacity.coerceIn(0f, 1f)
    )
}

enum class GpsFixState {
    PERMISSION_REQUIRED,
    SEARCHING,
    NO_FIX,
    FIXED
}

data class GpsStatusInfo(
    val state: GpsFixState = GpsFixState.PERMISSION_REQUIRED,
    val latitude: Double? = null,
    val longitude: Double? = null,
    val accuracyMeters: Float? = null,
    val placeLabel: String? = null
)

data class StorageOverview(
    val totalPhotos: Int = 0,
    val stampedPhotos: Int = 0,
    val originalPhotos: Int = 0,
    val projectCount: Int = 0,
    val usedBytes: Long = 0L,
    val availableDeviceBytes: Long = 0L
)
