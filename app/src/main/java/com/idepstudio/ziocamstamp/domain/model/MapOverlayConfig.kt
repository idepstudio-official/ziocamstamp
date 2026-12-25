package com.idepstudio.ziocamstamp.domain.model

enum class MapCardShape(val label: String, val aspectWidthOverHeight: Float, val cornerFraction: Float) {
    SQUARE("Square", 1.0f, 0.08f),
    LANDSCAPE("Landscape", 1.55f, 0.08f),
    ROUNDED("Rounded", 1.25f, 0.22f)
}

enum class MapCardSize(val label: String, val widthFractionOfShortEdge: Float) {
    SMALL("Small", 0.26f),
    MEDIUM("Medium", 0.34f),
    LARGE("Large", 0.42f)
}

enum class MapPinColor(val label: String, val argbHex: Long) {
    YELLOW("Zio Yellow", 0xFFF5C400),
    RED("Signal Red", 0xFFFF4545),
    EMERALD("Emerald", 0xFF36C98F),
    WHITE("Pure White", 0xFFFFFFFF)
}

data class MapOverlayConfig(
    val enabled: Boolean = true,
    val style: MapStyleId = MapStyleId.DARK_MAP,
    val shape: MapCardShape = MapCardShape.LANDSCAPE,
    val size: MapCardSize = MapCardSize.MEDIUM,
    val zoomLevel: Double = 13.8,
    val opacity: Float = 0.82f,
    val pinColor: MapPinColor = MapPinColor.YELLOW,
    val showMiniCompass: Boolean = true,
    val showScaleBar: Boolean = true,
    val customSatelliteTileUrl: String = ""
) {
    fun clamped(): MapOverlayConfig = copy(
        zoomLevel = zoomLevel.coerceIn(4.0, 18.0),
        opacity = opacity.coerceIn(0.45f, 1.0f)
    )
}
