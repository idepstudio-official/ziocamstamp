package com.idepstudio.ziocamstamp.core.location

import android.Manifest
import android.annotation.SuppressLint
import android.content.Context
import android.content.pm.PackageManager
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import android.location.Geocoder
import android.location.Location
import android.location.LocationListener
import android.location.LocationManager
import android.os.Build
import android.os.Looper
import androidx.core.content.ContextCompat
import com.idepstudio.ziocamstamp.domain.model.GpsFixState
import com.idepstudio.ziocamstamp.domain.model.GpsStatusInfo
import com.idepstudio.ziocamstamp.domain.model.LocationSnapshot
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL
import java.util.Locale
import javax.inject.Inject
import javax.inject.Singleton
import kotlin.math.roundToInt

/**
 * Local-first optional GPS, reverse-geocoding, and compass heading tracker.
 * Never crashes on permission denial or missing hardware; never fabricates coordinates or addresses.
 */
@Singleton
class LocationTracker @Inject constructor(
    @ApplicationContext private val context: Context
) {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    private val _gpsStatus = MutableStateFlow(GpsStatusInfo(state = GpsFixState.PERMISSION_REQUIRED))
    val gpsStatus: StateFlow<GpsStatusInfo> = _gpsStatus.asStateFlow()

    private val _latestSnapshot = MutableStateFlow<LocationSnapshot?>(null)
    val latestSnapshot: StateFlow<LocationSnapshot?> = _latestSnapshot.asStateFlow()

    private var activeLocationListener: LocationListener? = null
    private var activeCompassListener: SensorEventListener? = null
    @Volatile
    private var currentHeadingDegrees: Float? = null
    @Volatile
    private var lastGeocodedLat: Double = Double.NaN
    @Volatile
    private var lastGeocodedLon: Double = Double.NaN
    @Volatile
    private var lastWeatherFetchTimeMs: Long = 0L

    fun hasLocationPermission(): Boolean {
        val fine = ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.ACCESS_FINE_LOCATION
        ) == PackageManager.PERMISSION_GRANTED
        val coarse = ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.ACCESS_COARSE_LOCATION
        ) == PackageManager.PERMISSION_GRANTED
        return fine || coarse
    }

    @SuppressLint("MissingPermission")
    fun startUpdates() {
        if (!hasLocationPermission()) {
            _gpsStatus.value = GpsStatusInfo(state = GpsFixState.PERMISSION_REQUIRED)
            _latestSnapshot.value = null
            return
        }

        startCompassUpdates()

        val locationManager = context.getSystemService(Context.LOCATION_SERVICE) as? LocationManager
        if (locationManager == null) {
            _gpsStatus.value = GpsStatusInfo(state = GpsFixState.NO_FIX)
            return
        }

        // Seed with freshest last-known fix if available
        val lastKnown = listOf(LocationManager.GPS_PROVIDER, LocationManager.NETWORK_PROVIDER)
            .mapNotNull { provider -> runCatching { locationManager.getLastKnownLocation(provider) }.getOrNull() }
            .maxByOrNull { it.time }

        if (lastKnown != null) {
            onNewLocation(lastKnown)
        } else {
            _gpsStatus.value = GpsStatusInfo(state = GpsFixState.SEARCHING)
        }

        if (activeLocationListener != null) return

        val listener = object : LocationListener {
            override fun onLocationChanged(location: Location) {
                onNewLocation(location)
            }

            @Deprecated("Deprecated in Java")
            override fun onStatusChanged(provider: String?, status: Int, extras: android.os.Bundle?) = Unit

            override fun onProviderEnabled(provider: String) = Unit

            override fun onProviderDisabled(provider: String) = Unit
        }
        activeLocationListener = listener

        val providers = listOf(LocationManager.GPS_PROVIDER, LocationManager.NETWORK_PROVIDER)
        var requestedAny = false
        providers.forEach { provider ->
            runCatching {
                if (locationManager.isProviderEnabled(provider)) {
                    locationManager.requestLocationUpdates(
                        provider,
                        3_000L,
                        3f,
                        listener,
                        Looper.getMainLooper()
                    )
                    requestedAny = true
                }
            }
        }

        if (!requestedAny && lastKnown == null) {
            _gpsStatus.value = GpsStatusInfo(state = GpsFixState.NO_FIX)
        }
    }

    fun stopUpdates() {
        val locationManager = context.getSystemService(Context.LOCATION_SERVICE) as? LocationManager
        activeLocationListener?.let { listener ->
            runCatching { locationManager?.removeUpdates(listener) }
        }
        activeLocationListener = null

        val sensorManager = context.getSystemService(Context.SENSOR_SERVICE) as? SensorManager
        activeCompassListener?.let { listener ->
            runCatching { sensorManager?.unregisterListener(listener) }
        }
        activeCompassListener = null
    }

    private fun startCompassUpdates() {
        if (activeCompassListener != null) return
        val sensorManager = context.getSystemService(Context.SENSOR_SERVICE) as? SensorManager ?: return
        val rotationVector = sensorManager.getDefaultSensor(Sensor.TYPE_ROTATION_VECTOR) ?: return

        val listener = object : SensorEventListener {
            private val rotationMatrix = FloatArray(9)
            private val orientationAngles = FloatArray(3)

            override fun onSensorChanged(event: SensorEvent) {
                runCatching {
                    val values = event.values
                    if (values.size < 3) return
                    val safeVector = if (values.size > 4) values.copyOf(4) else values
                    SensorManager.getRotationMatrixFromVector(rotationMatrix, safeVector)
                    SensorManager.getOrientation(rotationMatrix, orientationAngles)
                    val azimuthDeg = Math.toDegrees(orientationAngles[0].toDouble()).toFloat()
                    if (!azimuthDeg.isNaN() && !azimuthDeg.isInfinite()) {
                        currentHeadingDegrees = ((azimuthDeg % 360f) + 360f) % 360f
                    }
                }
            }

            override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) = Unit
        }
        activeCompassListener = listener
        sensorManager.registerListener(listener, rotationVector, SensorManager.SENSOR_DELAY_UI)
    }

    private fun onNewLocation(location: Location) {
        val prev = _latestSnapshot.value
        val snapshot = LocationSnapshot(
            latitude = location.latitude,
            longitude = location.longitude,
            accuracyMeters = if (location.hasAccuracy()) location.accuracy else null,
            altitudeMeters = if (location.hasAltitude()) location.altitude else null,
            headingDegrees = currentHeadingDegrees,
            fixTimeUtc = location.time,
            street = prev?.street,
            village = prev?.village,
            district = prev?.district,
            city = prev?.city,
            province = prev?.province,
            country = prev?.country,
            temperatureCelsius = prev?.temperatureCelsius,
            weatherLabel = prev?.weatherLabel,
            weatherCode = prev?.weatherCode
        )
        _latestSnapshot.value = snapshot
        _gpsStatus.value = GpsStatusInfo(
            state = GpsFixState.FIXED,
            latitude = snapshot.latitude,
            longitude = snapshot.longitude,
            accuracyMeters = snapshot.accuracyMeters,
            placeLabel = snapshot.formattedAddressLine()
        )

        val movedEnough = lastGeocodedLat.isNaN() ||
            kotlin.math.abs(location.latitude - lastGeocodedLat) > 0.0004 ||
            kotlin.math.abs(location.longitude - lastGeocodedLon) > 0.0004

        val shouldFetchWeather = prev?.temperatureCelsius == null ||
            movedEnough ||
            (System.currentTimeMillis() - lastWeatherFetchTimeMs > 10 * 60_000L)

        if (shouldFetchWeather) {
            lastWeatherFetchTimeMs = System.currentTimeMillis()
            scope.launch {
                val weather = fetchOpenMeteoWeather(location.latitude, location.longitude)
                if (weather != null) {
                    val cur = _latestSnapshot.value ?: snapshot
                    _latestSnapshot.value = cur.copy(
                        temperatureCelsius = weather.first,
                        weatherLabel = weather.second,
                        weatherCode = weather.third
                    )
                }
            }
        }

        if (movedEnough && Geocoder.isPresent()) {
            lastGeocodedLat = location.latitude
            lastGeocodedLon = location.longitude
            scope.launch {
                val resolved = reverseGeocode(location.latitude, location.longitude)
                if (resolved != null) {
                    val cleanStreet = sanitizePlaceSegment(resolved.thoroughfare)
                        ?: sanitizePlaceSegment(resolved.featureName)
                    val updated = snapshot.copy(
                        street = cleanStreet,
                        village = sanitizePlaceSegment(resolved.subLocality),
                        district = sanitizePlaceSegment(resolved.subAdminArea),
                        city = sanitizePlaceSegment(resolved.locality)
                            ?: sanitizePlaceSegment(resolved.subAdminArea),
                        province = sanitizePlaceSegment(resolved.adminArea),
                        country = sanitizePlaceSegment(resolved.countryName)
                    )
                    _latestSnapshot.value = updated
                    _gpsStatus.value = _gpsStatus.value.copy(
                        placeLabel = updated.formattedAddressLine()
                    )
                }
            }
        }
    }

    @Suppress("DEPRECATION")
    private suspend fun reverseGeocode(lat: Double, lon: Double): android.location.Address? =
        withContext(Dispatchers.IO) {
            runCatching {
                val geocoder = Geocoder(context, Locale.getDefault())
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                    var result: android.location.Address? = null
                    val latch = java.util.concurrent.CountDownLatch(1)
                    geocoder.getFromLocation(lat, lon, 1) { addresses ->
                        result = addresses.firstOrNull()
                        latch.countDown()
                    }
                    latch.await(2_500L, java.util.concurrent.TimeUnit.MILLISECONDS)
                    result
                } else {
                    geocoder.getFromLocation(lat, lon, 1)?.firstOrNull()
                }
            }.getOrNull()
        }

    private fun sanitizePlaceSegment(raw: String?): String? {
        val trimmed = raw?.trim() ?: return null
        if (trimmed.isEmpty()) return null
        // Filter out Google Plus Codes (e.g., "VQ66+HWV", "8P58VQ66+HW") and unnamed road codes
        if (trimmed.contains("+")) return null
        if (Regex("^[A-Z0-9]{4,8}\\+[A-Z0-9]{2,4}$").matches(trimmed)) return null
        if (trimmed.equals("Unnamed Road", ignoreCase = true)) return null
        return trimmed
    }

    suspend fun fetchWeatherSnapshot(lat: Double, lon: Double): Triple<Int, String, Int>? {
        return fetchOpenMeteoWeather(lat, lon)
    }

    private suspend fun fetchOpenMeteoWeather(lat: Double, lon: Double): Triple<Int, String, Int>? =
        withContext(Dispatchers.IO) {
            runCatching {
                val urlStr = String.format(
                    Locale.US,
                    "https://api.open-meteo.com/v1/forecast?latitude=%.4f&longitude=%.4f&current=temperature_2m,weather_code&timezone=auto",
                    lat,
                    lon
                )
                val conn = (URL(urlStr).openConnection() as HttpURLConnection).apply {
                    connectTimeout = 4_000
                    readTimeout = 4_000
                    requestMethod = "GET"
                    setRequestProperty("User-Agent", "ZioCamStamp/1.0")
                }
                try {
                    if (conn.responseCode != 200) return@runCatching null
                    val body = conn.inputStream.bufferedReader().use { it.readText() }
                    val current = JSONObject(body).optJSONObject("current") ?: return@runCatching null
                    if (!current.has("temperature_2m")) return@runCatching null
                    val tempC = current.getDouble("temperature_2m").roundToInt()
                    val code = current.optInt("weather_code", -1)
                    Triple(tempC, mapWmoWeatherCode(code), code)
                } finally {
                    conn.disconnect()
                }
            }.getOrNull()
        }

    private fun mapWmoWeatherCode(code: Int): String = when (code) {
        0 -> "Cerah"
        1, 2 -> "Cerah Berawan"
        3 -> "Berawan"
        45, 48 -> "Berkabut"
        51, 53, 55, 56, 57 -> "Gerimis"
        61, 63, 65, 66, 67, 80, 81, 82 -> "Hujan"
        71, 73, 75, 77, 85, 86 -> "Salju"
        95, 96, 99 -> "Badai Petir"
        else -> ""
    }
}
