package com.idepstudio.ziocamstamp.domain.model

/**
 * Structured location snapshot captured at shutter time.
 * Missing fields remain null — never fabricated.
 */
data class LocationSnapshot(
    val latitude: Double,
    val longitude: Double,
    val accuracyMeters: Float? = null,
    val altitudeMeters: Double? = null,
    val headingDegrees: Float? = null,
    val fixTimeUtc: Long? = null,
    val street: String? = null,
    val village: String? = null,
    val district: String? = null,
    val city: String? = null,
    val province: String? = null,
    val country: String? = null,
    val temperatureCelsius: Int? = null,
    val weatherLabel: String? = null,
    val weatherCode: Int? = null
) {
    fun formattedAddressLine(): String? {
        val parts = listOfNotNull(
            street?.takeIf { it.isNotBlank() },
            village?.takeIf { it.isNotBlank() },
            district?.takeIf { it.isNotBlank() },
            city?.takeIf { it.isNotBlank() },
            province?.takeIf { it.isNotBlank() }
        ).distinct()
        return if (parts.isEmpty()) null else parts.joinToString(", ")
    }
}

enum class TimestampPosition(val label: String) {
    BOTTOM_LEFT("Bottom Left"),
    BOTTOM_RIGHT("Bottom Right"),
    TOP_LEFT("Top Left"),
    TOP_RIGHT("Top Right")
}

val DEFAULT_ACTIVITY_LABELS = listOf(
    "Absensi",
    "Check-In",
    "Check-Out",
    "Proyek",
    "Inspeksi",
    "Pengiriman",
    "Kunjungan",
    "Laporan"
)

val DEFAULT_ACTIVITY_LABELS_EN = listOf(
    "Attendance",
    "Check-In",
    "Check-Out",
    "Project",
    "Inspection",
    "Delivery",
    "Site Visit",
    "Report"
)

enum class ActivityBadgeStyle(val displayName: String, val descId: String, val descEn: String) {
    CLASSIC_PILL("Classic Pill", "Kapsul putih + label kuning tegas", "White capsule + bold yellow label"),
    DARK_PRO("Dark Pro", "Matte gelap elegan + garis kuning", "Sleek dark matte + yellow hairline"),
    SOLID_YELLOW("Yellow Bold", "Kuning penuh visibilitas tinggi", "High-contrast full yellow badge"),
    GLASS_OUTLINE("Glass Outline", "Kaca transparan + bingkai putih", "Frosted glass + crisp white frame"),
    MINIMAL_TAG("Minimal Tag", "Strip ringkas + aksen garis kiri", "Compact strip + yellow accent bar")
}

/**
 * Full per-field timestamp configuration.
 * Display time is strictly separated from immutable CaptureMetadata (ADR-004).
 */
data class TimestampOverlayConfig(
    val mode: TimestampMode = TimestampMode.LIVE,
    val displayInstantUtc: Long? = null,
    val displayZoneId: String? = null,
    val use24Hour: Boolean = true,
    val showDate: Boolean = true,
    val showDayOfWeek: Boolean = true,
    val showSeconds: Boolean = true,
    val showTimezone: Boolean = true,
    val showAddress: Boolean = true,
    val showCoordinates: Boolean = true,
    val coordinateFormat: CoordinateFormat = CoordinateFormat.DECIMAL,
    val showAccuracy: Boolean = true,
    val showAltitude: Boolean = true,
    val showCompass: Boolean = true,
    val showWeather: Boolean = true,
    val userName: String = "",
    val companyName: String = "",
    val projectName: String = "",
    val docNumber: String = "",
    val note: String = "",
    val position: TimestampPosition = TimestampPosition.BOTTOM_LEFT,
    val showAccentBar: Boolean = true,
    val showScrimBackground: Boolean = true,
    val showModeTagOnPhoto: Boolean = false,
    val useManualLocation: Boolean = false,
    val manualLatitude: Double? = null,
    val manualLongitude: Double? = null,
    val manualAddress: String = "",
    val activityBadgeEnabled: Boolean = true,
    val activityLabel: String = "Absensi",
    val activityBadgeStyle: ActivityBadgeStyle = ActivityBadgeStyle.CLASSIC_PILL,
    val activityBadgeOpacity: Float = 0.96f,
    val savedCustomActivityLabels: List<String> = emptyList(),
    val showTrustWatermark: Boolean = true
)

data class FormattedTimestampBlock(
    val primaryDateTimeLine: String,
    val addressLine: String? = null,
    val telemetryLine: String? = null,
    val weatherLine: String? = null,
    val weatherCode: Int? = null,
    val metadataLine: String? = null,
    val noteLine: String? = null,
    val modeTag: String? = null, // Non-null only for MANUAL / HISTORICAL transparency
    val activityLabel: String? = null,
    val compactTimeBadge: String = ""
) {
    val allSecondaryLines: List<String>
        get() = listOfNotNull(addressLine, telemetryLine, weatherLine, metadataLine, noteLine)
}
