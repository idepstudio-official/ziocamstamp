package com.idepstudio.ziocamstamp.core.location

import android.content.Context
import android.location.Geocoder
import android.os.Build
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder
import java.util.Locale
import javax.inject.Inject
import javax.inject.Singleton

data class PlaceSuggestion(
    val title: String,
    val fullAddress: String,
    val latitude: Double,
    val longitude: Double
)

/**
 * Smart, responsive, zero-API-key address autocomplete & reverse geocoding.
 * Queries Photon (location-biased for fast street/landmark suggestions) with automatic
 * Nominatim OpenStreetMap fallback so Indonesian & global streets always resolve accurately.
 */
@Singleton
class PlaceSearchService @Inject constructor(
    @ApplicationContext private val context: Context
) {
    suspend fun searchPlaces(
        query: String,
        biasLat: Double = -6.2000,
        biasLon: Double = 106.8167
    ): List<PlaceSuggestion> = withContext(Dispatchers.IO) {
        val trimmed = query.trim()
        if (trimmed.length < 2) return@withContext emptyList()

        val photonResults = queryPhoton(trimmed, biasLat, biasLon)
        if (photonResults.size >= 3) return@withContext photonResults

        val nominatimResults = queryNominatim(trimmed)
        (photonResults + nominatimResults)
            .distinctBy { "${it.title.lowercase()}_${"%.3f".format(Locale.US, it.latitude)}" }
            .take(6)
    }

    private fun queryPhoton(query: String, biasLat: Double, biasLon: Double): List<PlaceSuggestion> {
        return runCatching {
            val encoded = URLEncoder.encode(query, "UTF-8")
            val urlStr = String.format(
                Locale.US,
                "https://photon.komoot.io/api/?q=%s&limit=6&lat=%.4f&lon=%.4f",
                encoded,
                biasLat,
                biasLon
            )
            val conn = (URL(urlStr).openConnection() as HttpURLConnection).apply {
                connectTimeout = 3_500
                readTimeout = 3_500
                requestMethod = "GET"
                setRequestProperty("User-Agent", "ZioCamStamp/1.0 (IDEP Studio)")
            }
            try {
                if (conn.responseCode != 200) return@runCatching emptyList()
                val body = conn.inputStream.bufferedReader().use { it.readText() }
                val features = JSONObject(body).optJSONArray("features") ?: return@runCatching emptyList()
                buildList {
                    for (i in 0 until features.length()) {
                        val feature = features.optJSONObject(i) ?: continue
                        val coords = feature.optJSONObject("geometry")?.optJSONArray("coordinates") ?: continue
                        if (coords.length() < 2) continue
                        val lon = coords.optDouble(0, Double.NaN)
                        val lat = coords.optDouble(1, Double.NaN)
                        if (lat.isNaN() || lon.isNaN()) continue

                        val props = feature.optJSONObject("properties") ?: continue
                        val name = props.optString("name", "").trim()
                        val street = props.optString("street", "").trim()
                        val district = props.optString("district", "").trim()
                        val city = props.optString("city", "").trim()
                        val state = props.optString("state", "").trim()
                        val country = props.optString("country", "").trim()

                        val title = name.ifBlank { street }.ifBlank { district }.ifBlank { city }
                        val parts = listOf(name, street, district, city, state, country)
                            .filter { it.isNotBlank() && !it.contains("+") }
                            .distinct()
                        val fullAddr = parts.joinToString(", ")
                        if (title.isNotBlank() && fullAddr.isNotBlank()) {
                            add(PlaceSuggestion(title, fullAddr, lat, lon))
                        }
                    }
                }
            } finally {
                conn.disconnect()
            }
        }.getOrDefault(emptyList())
    }

    private fun queryNominatim(query: String): List<PlaceSuggestion> {
        return runCatching {
            val encoded = URLEncoder.encode(query, "UTF-8")
            val url = URL("https://nominatim.openstreetmap.org/search?format=jsonv2&addressdetails=1&limit=5&q=$encoded")
            val conn = (url.openConnection() as HttpURLConnection).apply {
                connectTimeout = 4_000
                readTimeout = 4_000
                requestMethod = "GET"
                setRequestProperty("User-Agent", "ZioCamStamp/1.0 (IDEP Studio)")
                setRequestProperty("Accept-Language", "id,en")
            }
            try {
                if (conn.responseCode != 200) return@runCatching emptyList()
                val body = conn.inputStream.bufferedReader().use { it.readText() }
                val arr = JSONArray(body)
                buildList {
                    for (i in 0 until arr.length()) {
                        val obj = arr.optJSONObject(i) ?: continue
                        val lat = obj.optString("lat").toDoubleOrNull() ?: continue
                        val lon = obj.optString("lon").toDoubleOrNull() ?: continue
                        val display = obj.optString("display_name", "").trim()
                        val name = obj.optString("name", "").trim()
                        val title = name.ifBlank { display.substringBefore(",").trim() }
                        if (title.isNotBlank() && display.isNotBlank()) {
                            add(PlaceSuggestion(title, display, lat, lon))
                        }
                    }
                }
            } finally {
                conn.disconnect()
            }
        }.getOrDefault(emptyList())
    }

    @Suppress("DEPRECATION")
    suspend fun reverseGeocodeAddress(lat: Double, lon: Double): String? = withContext(Dispatchers.IO) {
        runCatching {
            if (!Geocoder.isPresent()) return@runCatching null
            val geocoder = Geocoder(context, Locale.getDefault())
            val addr = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                var result: android.location.Address? = null
                val latch = java.util.concurrent.CountDownLatch(1)
                geocoder.getFromLocation(lat, lon, 1) { list ->
                    result = list.firstOrNull()
                    latch.countDown()
                }
                latch.await(2_500L, java.util.concurrent.TimeUnit.MILLISECONDS)
                result
            } else {
                geocoder.getFromLocation(lat, lon, 1)?.firstOrNull()
            } ?: return@runCatching null

            val parts = listOfNotNull(
                addr.thoroughfare,
                addr.subLocality,
                addr.locality ?: addr.subAdminArea,
                addr.adminArea
            )
                .map { it.trim() }
                .filter { it.isNotBlank() && !it.contains("+") && !it.equals("Unnamed Road", true) }
                .distinct()
            parts.takeIf { it.isNotEmpty() }?.joinToString(", ")
        }.getOrNull()
    }
}
