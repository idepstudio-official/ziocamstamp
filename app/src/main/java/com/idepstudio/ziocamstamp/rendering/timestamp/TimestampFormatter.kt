package com.idepstudio.ziocamstamp.rendering.timestamp

import com.idepstudio.ziocamstamp.domain.model.CoordinateFormat
import com.idepstudio.ziocamstamp.domain.model.FormattedTimestampBlock
import com.idepstudio.ziocamstamp.domain.model.LocationSnapshot
import com.idepstudio.ziocamstamp.domain.model.TimestampMode
import com.idepstudio.ziocamstamp.domain.model.TimestampOverlayConfig
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale
import kotlin.math.abs
import kotlin.math.floor
import kotlin.math.roundToInt

/**
 * Deterministic formatter shared by live Camera HUD preview and full-resolution photo export.
 * Produces clean, realistic field-camera text without decorative clutter or fabricated fields.
 */
object TimestampFormatter {

    fun format(
        captureInstantUtc: Long,
        captureZoneId: ZoneId,
        config: TimestampOverlayConfig,
        location: LocationSnapshot?,
        locale: Locale = Locale.getDefault()
    ): FormattedTimestampBlock {
        val effectiveInstant = if (config.mode != TimestampMode.LIVE && config.displayInstantUtc != null) {
            Instant.ofEpochMilli(config.displayInstantUtc)
        } else {
            Instant.ofEpochMilli(captureInstantUtc)
        }

        val effectiveZone = config.displayZoneId
            ?.let { runCatching { ZoneId.of(it) }.getOrNull() }
            ?: captureZoneId

        val zoned = effectiveInstant.atZone(effectiveZone)

        val datePart = buildString {
            if (config.showDayOfWeek) append("EEEE, ")
            if (config.showDate) append("dd MMM yyyy")
        }.trim()

        val timePart = buildString {
            append(if (config.use24Hour) "HH:mm" else "hh:mm")
            if (config.showSeconds) append(":ss")
            if (!config.use24Hour) append(" a")
            if (config.showTimezone) append(" z")
        }

        val pattern = listOf(datePart, timePart).filter { it.isNotBlank() }.joinToString("  ")
        val primaryLine = zoned.format(DateTimeFormatter.ofPattern(pattern, locale))

        val addressLine = if (config.showAddress) location?.formattedAddressLine() else null

        val telemetryParts = mutableListOf<String>()
        if (location != null) {
            if (config.showCoordinates) {
                telemetryParts += formatCoordinates(
                    lat = location.latitude,
                    lon = location.longitude,
                    format = config.coordinateFormat
                )
            }
            if (config.showAccuracy && location.accuracyMeters != null && location.accuracyMeters > 0f) {
                telemetryParts += "±${location.accuracyMeters.roundToInt()}m"
            }
            if (config.showAltitude && location.altitudeMeters != null) {
                telemetryParts += "${location.altitudeMeters.roundToInt()}m ASL"
            }
            if (config.showCompass && location.headingDegrees != null) {
                val deg = ((location.headingDegrees % 360f) + 360f) % 360f
                telemetryParts += "${deg.roundToInt()}° ${cardinalDirection(deg)}"
            }
        }
        val telemetryLine = telemetryParts.takeIf { it.isNotEmpty() }?.joinToString("  ·  ")

        val weatherLine = if (config.showWeather && location?.temperatureCelsius != null) {
            val localizedWeather = localizedWeatherLabel(location.weatherCode, location.weatherLabel, locale)
            if (!localizedWeather.isNullOrBlank()) {
                "${location.temperatureCelsius}°C  ·  $localizedWeather"
            } else {
                "${location.temperatureCelsius}°C"
            }
        } else {
            null
        }

        val metaParts = listOfNotNull(
            config.projectName.takeIf { it.isNotBlank() },
            config.companyName.takeIf { it.isNotBlank() },
            config.docNumber.takeIf { it.isNotBlank() }?.let { "#$it" },
            config.userName.takeIf { it.isNotBlank() }
        )
        val metadataLine = metaParts.takeIf { it.isNotEmpty() }?.joinToString("  |  ")

        val noteLine = config.note.takeIf { it.isNotBlank() }

        val modeTag = if (!config.showModeTagOnPhoto) {
            null
        } else {
            when (config.mode) {
                TimestampMode.LIVE -> null
                TimestampMode.MANUAL -> "MANUAL TIME"
                TimestampMode.HISTORICAL -> "HISTORICAL"
            }
        }

        val compactTimePattern = if (config.use24Hour) "HH:mm" else "hh:mm a"
        val compactTimeBadge = zoned.format(DateTimeFormatter.ofPattern(compactTimePattern, locale))

        val effectiveActivityLabel = if (config.activityBadgeEnabled) {
            config.activityLabel.trim().takeIf { it.isNotBlank() }
        } else {
            null
        }

        return FormattedTimestampBlock(
            primaryDateTimeLine = primaryLine,
            addressLine = addressLine,
            telemetryLine = telemetryLine,
            weatherLine = weatherLine,
            weatherCode = location?.weatherCode,
            metadataLine = metadataLine,
            noteLine = noteLine,
            modeTag = modeTag,
            activityLabel = effectiveActivityLabel,
            compactTimeBadge = compactTimeBadge
        )
    }

    private fun localizedWeatherLabel(code: Int?, fallback: String?, locale: Locale): String? {
        val isEn = locale.language.equals("en", ignoreCase = true)
        if (code == null || code < 0) return fallback
        return if (isEn) {
            when (code) {
                0 -> "Clear"
                1, 2 -> "Partly Cloudy"
                3 -> "Cloudy"
                45, 48 -> "Foggy"
                51, 53, 55, 56, 57 -> "Drizzle"
                61, 63, 65, 66, 67, 80, 81, 82 -> "Rain"
                71, 73, 75, 77, 85, 86 -> "Snow"
                95, 96, 99 -> "Thunderstorm"
                else -> fallback
            }
        } else {
            when (code) {
                0 -> "Cerah"
                1, 2 -> "Cerah Berawan"
                3 -> "Berawan"
                45, 48 -> "Berkabut"
                51, 53, 55, 56, 57 -> "Gerimis"
                61, 63, 65, 66, 67, 80, 81, 82 -> "Hujan"
                71, 73, 75, 77, 85, 86 -> "Salju"
                95, 96, 99 -> "Badai Petir"
                else -> fallback
            }
        }
    }

    fun formatCoordinates(lat: Double, lon: Double, format: CoordinateFormat): String {
        return when (format) {
            CoordinateFormat.DECIMAL -> String.format(Locale.US, "%.6f, %.6f", lat, lon)
            CoordinateFormat.DMS -> "${toDms(lat, "N", "S")}  ${toDms(lon, "E", "W")}"
        }
    }

    private fun toDms(value: Double, posDir: String, negDir: String): String {
        val dir = if (value >= 0) posDir else negDir
        val absVal = abs(value)
        val deg = floor(absVal).toInt()
        val minFull = (absVal - deg) * 60.0
        val min = floor(minFull).toInt()
        val sec = (minFull - min) * 60.0
        return String.format(Locale.US, "%d°%02d'%04.1f\"%s", deg, min, sec, dir)
    }

    fun cardinalDirection(degrees: Float): String {
        val normalized = ((degrees % 360f) + 360f) % 360f
        val dirs = arrayOf("N", "NE", "E", "SE", "S", "SW", "W", "NW")
        val index = ((normalized + 22.5f) / 45f).toInt() % 8
        return dirs[index]
    }
}
