package com.idepstudio.ziocamstamp.feature.studio

import android.view.MotionEvent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Explore
import androidx.compose.material.icons.rounded.Map
import androidx.compose.material.icons.rounded.Straighten
import androidx.compose.material.icons.rounded.Thermostat
import androidx.compose.material.icons.rounded.WbSunny
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import com.idepstudio.ziocamstamp.core.datastore.AppPreferencesRepository
import com.idepstudio.ziocamstamp.core.datastore.MapOverlayPreferencesRepository
import com.idepstudio.ziocamstamp.core.designsystem.components.BadgeTone
import com.idepstudio.ziocamstamp.core.designsystem.components.ZioCard
import com.idepstudio.ziocamstamp.core.designsystem.components.ZioPrimaryButton
import com.idepstudio.ziocamstamp.core.designsystem.components.ZioSectionHeader
import com.idepstudio.ziocamstamp.core.designsystem.components.ZioStatusBadge
import com.idepstudio.ziocamstamp.core.designsystem.components.ZioToggleSettingRow
import com.idepstudio.ziocamstamp.core.designsystem.theme.ZioColors
import com.idepstudio.ziocamstamp.core.designsystem.theme.ZioTextStyles
import com.idepstudio.ziocamstamp.core.i18n.tr
import com.idepstudio.ziocamstamp.core.location.LocationTracker
import com.idepstudio.ziocamstamp.domain.model.MapCardShape
import com.idepstudio.ziocamstamp.domain.model.MapCardSize
import com.idepstudio.ziocamstamp.domain.model.MapOverlayConfig
import com.idepstudio.ziocamstamp.domain.model.MapPinColor
import com.idepstudio.ziocamstamp.domain.model.MapStyleId
import com.idepstudio.ziocamstamp.rendering.map.MapStyleResolver
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import org.maplibre.android.camera.CameraPosition
import org.maplibre.android.geometry.LatLng
import org.maplibre.android.maps.MapLibreMap
import org.maplibre.android.maps.MapLibreMapOptions
import org.maplibre.android.maps.MapView
import org.maplibre.android.maps.Style
import java.util.Locale
import javax.inject.Inject

@HiltViewModel
class MapStudioViewModel @Inject constructor(
    private val mapOverlayPreferencesRepository: MapOverlayPreferencesRepository,
    private val appPreferencesRepository: AppPreferencesRepository,
    val styleResolver: MapStyleResolver,
    locationTracker: LocationTracker
) : ViewModel() {

    val config: StateFlow<MapOverlayConfig> = mapOverlayPreferencesRepository.configFlow
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = MapOverlayConfig()
        )

    val locationSnapshot = locationTracker.latestSnapshot

    fun setEnabled(enabled: Boolean) = viewModelScope.launch {
        mapOverlayPreferencesRepository.update { it.copy(enabled = enabled) }
    }

    fun selectStyle(style: MapStyleId) = viewModelScope.launch {
        mapOverlayPreferencesRepository.update { it.copy(style = style) }
        appPreferencesRepository.setActiveMapStyle(style)
    }

    fun selectShape(shape: MapCardShape) = viewModelScope.launch {
        mapOverlayPreferencesRepository.update { it.copy(shape = shape) }
    }

    fun selectSize(size: MapCardSize) = viewModelScope.launch {
        mapOverlayPreferencesRepository.update { it.copy(size = size) }
    }

    fun selectPinColor(color: MapPinColor) = viewModelScope.launch {
        mapOverlayPreferencesRepository.update { it.copy(pinColor = color) }
    }

    fun setZoom(zoom: Double) = viewModelScope.launch {
        mapOverlayPreferencesRepository.update { it.copy(zoomLevel = zoom) }
    }

    fun setOpacity(opacity: Float) = viewModelScope.launch {
        mapOverlayPreferencesRepository.update { it.copy(opacity = opacity) }
    }

    fun setShowCompass(show: Boolean) = viewModelScope.launch {
        mapOverlayPreferencesRepository.update { it.copy(showMiniCompass = show) }
    }

    fun setShowScale(show: Boolean) = viewModelScope.launch {
        mapOverlayPreferencesRepository.update { it.copy(showScaleBar = show) }
    }

    fun setCustomSatelliteUrl(url: String) = viewModelScope.launch {
        mapOverlayPreferencesRepository.update { it.copy(customSatelliteTileUrl = url) }
    }
}

@Composable
fun MapStudioScreen(
    onBack: () -> Unit,
    viewModel: MapStudioViewModel = hiltViewModel()
) {
    val config by viewModel.config.collectAsStateWithLifecycle()
    val location by viewModel.locationSnapshot.collectAsStateWithLifecycle()
    val lat = location?.latitude ?: -6.2000
    val lon = location?.longitude ?: 106.8167
    val styleJson = remember(config.style, config.customSatelliteTileUrl) {
        viewModel.styleResolver.loadStyleJson(config)
    }
    var showSavedToast by remember { mutableStateOf(false) }
    val scope = rememberCoroutineScope()

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            // Top Header
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                IconButton(onClick = onBack) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                        contentDescription = "Back",
                        tint = MaterialTheme.colorScheme.onBackground
                    )
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Map Studio",
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.onBackground
                    )
                    Text(
                        text = tr("Peta Interaktif · Geser 1 Jari", "Live Interactive Map · 1-Finger Pan"),
                        style = ZioTextStyles.MonoBadge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                ZioStatusBadge(
                    label = if (config.enabled) "Overlay ON" else "Overlay OFF",
                    tone = if (config.enabled) BadgeTone.SUCCESS else BadgeTone.NEUTRAL,
                    showDot = true
                )
            }

            // Pinned Real Photo + Map + Timestamp Composite Preview (OUTSIDE LazyColumn -> zero crash & smooth 1-finger pan!)
            val cornerDp = when (config.shape) {
                MapCardShape.ROUNDED -> 22.dp
                MapCardShape.SQUARE, MapCardShape.LANDSCAPE -> 14.dp
            }
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp)
                    .height(210.dp)
                    .clip(RoundedCornerShape(18.dp))
                    .background(
                        Brush.verticalGradient(
                            listOf(Color(0xFF1F242D), Color(0xFF111318))
                        )
                    )
                    .border(1.dp, ZioColors.PrimaryYellow.copy(alpha = 0.4f), RoundedCornerShape(18.dp))
            ) {
                // Full interactive MapLibre canvas with 1-finger pan/zoom
                LiveMapLibrePreview(
                    styleJson = styleJson,
                    latitude = lat,
                    longitude = lon,
                    zoom = config.zoomLevel.coerceIn(4.0, 18.0),
                    modifier = Modifier
                        .fillMaxSize()
                        .alpha(config.opacity)
                )

                // Center Pin
                Box(
                    modifier = Modifier
                        .align(Alignment.Center)
                        .size(28.dp)
                        .clip(CircleShape)
                        .background(Color(config.pinColor.argbHex).copy(alpha = 0.30f)),
                    contentAlignment = Alignment.Center
                ) {
                    Box(
                        modifier = Modifier
                            .size(14.dp)
                            .clip(CircleShape)
                            .background(Color.White)
                            .padding(2.dp)
                            .clip(CircleShape)
                            .background(Color(config.pinColor.argbHex))
                    )
                }

                // Mini Compass Rose Icon (top-right)
                if (config.showMiniCompass) {
                    Box(
                        modifier = Modifier
                            .align(Alignment.TopEnd)
                            .padding(10.dp)
                            .size(28.dp)
                            .clip(CircleShape)
                            .background(Color(0xB8090909)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Explore,
                            contentDescription = "Compass",
                            tint = ZioColors.PrimaryYellow,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }

                // Scale Bar (top-left)
                if (config.showScaleBar) {
                    Box(
                        modifier = Modifier
                            .align(Alignment.TopStart)
                            .padding(12.dp)
                            .width(46.dp)
                            .height(3.dp)
                            .background(Color.White.copy(alpha = 0.9f))
                    )
                }

                // Real Unified Overlay Preview Strip at bottom (shows how Map + Location Tag look together on photo!)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .align(Alignment.BottomCenter)
                        .padding(8.dp)
                        .clip(RoundedCornerShape(cornerDp))
                        .background(Color(0xCC09090B))
                        .border(1.dp, Color.White.copy(alpha = 0.16f), RoundedCornerShape(cornerDp))
                        .padding(horizontal = 10.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .width(3.dp)
                            .height(34.dp)
                            .clip(RoundedCornerShape(2.dp))
                            .background(ZioColors.PrimaryYellow)
                    )
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = tr("Rabu, 23 Des 2026  18:04:15 WIB", "Wednesday, 23 Dec 2026  18:04:15"),
                            style = MaterialTheme.typography.labelMedium.copy(
                                fontWeight = FontWeight.Bold,
                                fontSize = 11.sp
                            ),
                            color = Color.White,
                            maxLines = 1
                        )
                        Text(
                            text = location?.formattedAddressLine() ?: "Jl. Kapuk Raya, Jakarta Utara",
                            style = MaterialTheme.typography.bodySmall.copy(fontSize = 10.sp),
                            color = ZioColors.TextSecondary,
                            maxLines = 1
                        )
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(Icons.Rounded.Thermostat, contentDescription = null, tint = ZioColors.PrimaryYellow, modifier = Modifier.size(11.dp))
                            Icon(Icons.Rounded.WbSunny, contentDescription = null, tint = Color.White, modifier = Modifier.size(11.dp))
                            Text(
                                text = "${location?.temperatureCelsius ?: 29}°C · ${location?.weatherLabel ?: tr("Cerah", "Clear")}",
                                style = ZioTextStyles.MonoBadge,
                                color = Color.White
                            )
                        }
                    }
                    ZioStatusBadge(
                        label = config.style.displayName,
                        tone = BadgeTone.YELLOW
                    )
                }
            }

            Spacer(modifier = Modifier.height(8.dp))

            // Scrollable Controls Below Pinned Map
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(horizontal = 20.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                item {
                    ZioCard(contentPadding = PaddingValues(vertical = 4.dp)) {
                        ZioToggleSettingRow(
                            title = tr("Tampilkan Peta di Foto", "Show Map on Photo"),
                            subtitle = tr(
                                "Sertakan kartu peta lokasi pada foto saat GPS tersedia",
                                "Include location map card on photos when GPS is available"
                            ),
                            icon = Icons.Rounded.Map,
                            checked = config.enabled,
                            onCheckedChange = viewModel::setEnabled
                        )
                    }
                }

                item {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        ZioSectionHeader(title = tr("Gaya Peta", "Map Style"))
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            MapStyleId.entries.forEach { style ->
                                val selected = config.style == style
                                Box(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(12.dp))
                                        .background(if (selected) ZioColors.PrimaryYellow else MaterialTheme.colorScheme.surface)
                                        .border(
                                            1.dp,
                                            if (selected) ZioColors.PrimaryYellow else MaterialTheme.colorScheme.outlineVariant,
                                            RoundedCornerShape(12.dp)
                                        )
                                        .clickable { viewModel.selectStyle(style) }
                                        .padding(horizontal = 14.dp, vertical = 10.dp)
                                ) {
                                    Text(
                                        text = style.displayName,
                                        style = MaterialTheme.typography.labelLarge.copy(
                                            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
                                        ),
                                        color = if (selected) ZioColors.OnPrimary else MaterialTheme.colorScheme.onSurface
                                    )
                                }
                            }
                        }
                    }
                }

                if (config.style == MapStyleId.SATELLITE) {
                    item {
                        var urlInput by remember(config.customSatelliteTileUrl) {
                            mutableStateOf(config.customSatelliteTileUrl)
                        }
                        ZioCard {
                            Text(
                                text = tr(
                                    "Sumber Tile Satelit (Opsional Custom URL)",
                                    "Satellite Tile Source (Optional Custom URL)"
                                ),
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                color = ZioColors.PrimaryYellow
                            )
                            Spacer(modifier = Modifier.height(6.dp))
                            OutlinedTextField(
                                value = urlInput,
                                onValueChange = {
                                    urlInput = it
                                    viewModel.setCustomSatelliteUrl(it)
                                },
                                placeholder = { Text(tr("https://.../tiles/{z}/{x}/{y}.jpg (opsional)", "https://.../tiles/{z}/{x}/{y}.jpg (optional)")) },
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth(),
                                colors = OutlinedTextFieldDefaults.colors(
                                    focusedBorderColor = ZioColors.PrimaryYellow,
                                    unfocusedBorderColor = MaterialTheme.colorScheme.outline
                                )
                            )
                        }
                    }
                }

                item {
                    ZioCard {
                        Text(
                            text = tr("Bentuk & Ukuran Kartu Peta", "Map Card Shape & Size"),
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Spacer(modifier = Modifier.height(10.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            MapCardShape.entries.forEach { shape ->
                                val selected = config.shape == shape
                                Box(
                                    modifier = Modifier
                                        .weight(1f)
                                        .clip(RoundedCornerShape(10.dp))
                                        .background(if (selected) ZioColors.PrimaryYellow else MaterialTheme.colorScheme.surfaceVariant)
                                        .clickable { viewModel.selectShape(shape) }
                                        .padding(vertical = 9.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = shape.label,
                                        style = MaterialTheme.typography.labelLarge,
                                        color = if (selected) ZioColors.OnPrimary else MaterialTheme.colorScheme.onSurface
                                    )
                                }
                            }
                        }
                        Spacer(modifier = Modifier.height(10.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            MapCardSize.entries.forEach { size ->
                                val selected = config.size == size
                                Box(
                                    modifier = Modifier
                                        .weight(1f)
                                        .clip(RoundedCornerShape(10.dp))
                                        .background(if (selected) ZioColors.YellowMuted else MaterialTheme.colorScheme.surfaceVariant)
                                        .border(
                                            1.dp,
                                            if (selected) ZioColors.PrimaryYellow else Color.Transparent,
                                            RoundedCornerShape(10.dp)
                                        )
                                        .clickable { viewModel.selectSize(size) }
                                        .padding(vertical = 8.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = size.label,
                                        style = MaterialTheme.typography.labelLarge,
                                        color = if (selected) ZioColors.PrimaryYellow else MaterialTheme.colorScheme.onSurface
                                    )
                                }
                            }
                        }
                    }
                }

                item {
                    ZioCard {
                        Text(
                            text = tr("Warna Pin", "Pin Color"),
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Spacer(modifier = Modifier.height(10.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            MapPinColor.entries.forEach { pin ->
                                val selected = config.pinColor == pin
                                Box(
                                    modifier = Modifier
                                        .size(38.dp)
                                        .clip(CircleShape)
                                        .background(Color(pin.argbHex))
                                        .border(
                                            width = if (selected) 3.dp else 1.dp,
                                            color = if (selected) Color.White else ZioColors.Border,
                                            shape = CircleShape
                                        )
                                        .clickable { viewModel.selectPinColor(pin) }
                                )
                            }
                        }

                        Spacer(modifier = Modifier.height(16.dp))

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text("Zoom Level", style = MaterialTheme.typography.titleSmall)
                            Text(
                                text = String.format(Locale.US, "Z%.1f", config.zoomLevel),
                                style = ZioTextStyles.MonoData,
                                color = ZioColors.PrimaryYellow
                            )
                        }
                        Slider(
                            value = config.zoomLevel.toFloat(),
                            onValueChange = { viewModel.setZoom(it.toDouble()) },
                            valueRange = 8f..17f,
                            colors = SliderDefaults.colors(
                                thumbColor = ZioColors.PrimaryYellow,
                                activeTrackColor = ZioColors.PrimaryYellow
                            )
                        )

                        Spacer(modifier = Modifier.height(8.dp))

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(tr("Transparansi Kartu", "Card Opacity"), style = MaterialTheme.typography.titleSmall)
                            Text(
                                text = "${(config.opacity * 100).toInt()}%",
                                style = ZioTextStyles.MonoData,
                                color = ZioColors.PrimaryYellow
                            )
                        }
                        Slider(
                            value = config.opacity,
                            onValueChange = { viewModel.setOpacity(it) },
                            valueRange = 0.5f..1.0f,
                            colors = SliderDefaults.colors(
                                thumbColor = ZioColors.PrimaryYellow,
                                activeTrackColor = ZioColors.PrimaryYellow
                            )
                        )
                    }
                }

                item {
                    ZioCard(contentPadding = PaddingValues(vertical = 4.dp)) {
                        ZioToggleSettingRow(
                            title = tr("Ikon Kompas", "Compass Icon"),
                            subtitle = tr(
                                "Tampilkan indikator kompas arah utara pada kartu peta",
                                "Show north compass indicator on the map card"
                            ),
                            icon = Icons.Rounded.Explore,
                            checked = config.showMiniCompass,
                            onCheckedChange = viewModel::setShowCompass
                        )
                        ZioToggleSettingRow(
                            title = tr("Skala Peta", "Map Scale Bar"),
                            subtitle = tr(
                                "Tampilkan garis skala referensi pada kartu peta",
                                "Show reference scale bar on the map card"
                            ),
                            icon = Icons.Rounded.Straighten,
                            checked = config.showScaleBar,
                            onCheckedChange = viewModel::setShowScale
                        )
                    }
                }

                item {
                    ZioPrimaryButton(
                        text = tr("Simpan Pengaturan Peta", "Save Map Settings"),
                        icon = Icons.Rounded.CheckCircle,
                        onClick = {
                            scope.launch {
                                showSavedToast = true
                                delay(950L)
                                onBack()
                            }
                        },
                        modifier = Modifier.fillMaxWidth()
                    )
                }

                item { Spacer(modifier = Modifier.height(20.dp)) }
            }
        }

        // Smooth Animated Save Notification Banner
        AnimatedVisibility(
            visible = showSavedToast,
            enter = fadeIn(),
            exit = fadeOut(),
            modifier = Modifier
                .align(Alignment.TopCenter)
                .padding(top = 62.dp)
        ) {
            Row(
                modifier = Modifier
                    .clip(RoundedCornerShape(20.dp))
                    .background(ZioColors.Success)
                    .padding(horizontal = 16.dp, vertical = 9.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(Icons.Rounded.CheckCircle, contentDescription = null, tint = Color.Black, modifier = Modifier.size(18.dp))
                Text(tr("Pengaturan Peta Tersimpan!", "Map Settings Saved!"), style = MaterialTheme.typography.labelLarge, color = Color.Black)
            }
        }
    }
}

@Composable
private fun LiveMapLibrePreview(
    styleJson: String,
    latitude: Double,
    longitude: Double,
    zoom: Double,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val mapView = remember {
        val opts = MapLibreMapOptions.createFromAttributes(context).textureMode(true)
        MapView(context, opts).apply { runCatching { onCreate(null) } }
    }
    var mapRef by remember { mutableStateOf<MapLibreMap?>(null) }
    var lastAppliedStyle by remember { mutableStateOf<String?>(null) }
    var isDestroyed by remember { mutableStateOf(false) }

    DisposableEffect(lifecycleOwner, mapView) {
        val observer = LifecycleEventObserver { _, event ->
            if (isDestroyed) return@LifecycleEventObserver
            runCatching {
                when (event) {
                    Lifecycle.Event.ON_START -> mapView.onStart()
                    Lifecycle.Event.ON_RESUME -> mapView.onResume()
                    Lifecycle.Event.ON_PAUSE -> mapView.onPause()
                    Lifecycle.Event.ON_STOP -> mapView.onStop()
                    else -> Unit
                }
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
            if (!isDestroyed) {
                runCatching {
                    mapView.onPause()
                    mapView.onStop()
                }
            }
        }
    }

    LaunchedEffect(mapRef, styleJson, isDestroyed) {
        if (isDestroyed) return@LaunchedEffect
        val map = mapRef ?: return@LaunchedEffect
        if (lastAppliedStyle != styleJson) {
            lastAppliedStyle = styleJson
            runCatching { map.setStyle(Style.Builder().fromJson(styleJson)) }
        }
    }

    LaunchedEffect(mapRef, latitude, longitude, zoom, isDestroyed) {
        if (isDestroyed) return@LaunchedEffect
        val map = mapRef ?: return@LaunchedEffect
        runCatching {
            map.cameraPosition = CameraPosition.Builder()
                .target(LatLng(latitude, longitude))
                .zoom(zoom)
                .build()
        }
    }

    AndroidView(
        factory = {
            (mapView.parent as? android.view.ViewGroup)?.removeView(mapView)
            mapView.apply {
                // Smooth 1-finger pan/zoom without parent scroll interference
                setOnTouchListener { v, event ->
                    when (event.actionMasked) {
                        MotionEvent.ACTION_DOWN, MotionEvent.ACTION_MOVE -> {
                            v.parent?.requestDisallowInterceptTouchEvent(true)
                        }
                        MotionEvent.ACTION_UP, MotionEvent.ACTION_CANCEL -> {
                            v.parent?.requestDisallowInterceptTouchEvent(false)
                        }
                    }
                    false
                }
                getMapAsync { map ->
                    if (isDestroyed) return@getMapAsync
                    runCatching {
                        map.uiSettings.isLogoEnabled = false
                        map.uiSettings.isAttributionEnabled = false
                        map.uiSettings.isCompassEnabled = false
                        lastAppliedStyle = styleJson
                        map.setStyle(Style.Builder().fromJson(styleJson))
                        map.cameraPosition = CameraPosition.Builder()
                            .target(LatLng(latitude, longitude))
                            .zoom(zoom)
                            .build()
                        mapRef = map
                    }
                }
            }
        },
        onRelease = { view ->
            if (!isDestroyed) {
                isDestroyed = true
                mapRef = null
                runCatching {
                    view.onPause()
                    view.onStop()
                    view.onDestroy()
                }
            }
        },
        modifier = modifier
    )
}
