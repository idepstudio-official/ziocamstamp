package com.idepstudio.ziocamstamp.feature.studio

import android.app.DatePickerDialog
import android.app.TimePickerDialog
import android.net.Uri
import android.view.MotionEvent
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.LocationOn
import androidx.compose.material.icons.rounded.MyLocation
import androidx.compose.material.icons.rounded.PhotoLibrary
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material.icons.rounded.Save
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import com.idepstudio.ziocamstamp.core.datastore.AppPreferencesRepository
import com.idepstudio.ziocamstamp.core.datastore.LogoOverlayPreferencesRepository
import com.idepstudio.ziocamstamp.core.datastore.MapOverlayPreferencesRepository
import com.idepstudio.ziocamstamp.core.datastore.TimestampOverlayPreferencesRepository
import com.idepstudio.ziocamstamp.core.designsystem.components.BadgeTone
import com.idepstudio.ziocamstamp.core.designsystem.components.ZioCard
import com.idepstudio.ziocamstamp.core.designsystem.components.ZioPrimaryButton
import com.idepstudio.ziocamstamp.core.designsystem.components.ZioSecondaryButton
import com.idepstudio.ziocamstamp.core.designsystem.components.ZioStatusBadge
import com.idepstudio.ziocamstamp.core.designsystem.components.ZioToggleSettingRow
import com.idepstudio.ziocamstamp.core.designsystem.theme.ZioColors
import com.idepstudio.ziocamstamp.core.designsystem.theme.ZioTextStyles
import com.idepstudio.ziocamstamp.core.i18n.currentAppLocale
import com.idepstudio.ziocamstamp.core.i18n.tr
import com.idepstudio.ziocamstamp.core.location.PlaceSearchService
import com.idepstudio.ziocamstamp.core.location.PlaceSuggestion
import com.idepstudio.ziocamstamp.core.media.MediaStorageRepository
import com.idepstudio.ziocamstamp.domain.model.AppLanguage
import com.idepstudio.ziocamstamp.domain.model.AppPreferences
import com.idepstudio.ziocamstamp.domain.model.LogoOverlayConfig
import com.idepstudio.ziocamstamp.domain.model.MapOverlayConfig
import com.idepstudio.ziocamstamp.domain.model.TimestampMode
import com.idepstudio.ziocamstamp.domain.model.TimestampOverlayConfig
import com.idepstudio.ziocamstamp.rendering.map.MapStyleResolver
import com.idepstudio.ziocamstamp.rendering.timestamp.TimestampFormatter
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import org.maplibre.android.camera.CameraPosition
import org.maplibre.android.geometry.LatLng
import org.maplibre.android.maps.MapLibreMap
import org.maplibre.android.maps.MapLibreMapOptions
import org.maplibre.android.maps.MapView
import org.maplibre.android.maps.Style
import java.time.Instant
import java.time.ZoneId
import java.time.ZonedDateTime
import java.util.Locale
import javax.inject.Inject

private val TIMEZONE_PRESETS = listOf(
    "Asia/Jakarta" to "WIB",
    "Asia/Makassar" to "WITA",
    "Asia/Jayapura" to "WIT",
    "UTC" to "UTC",
    "Asia/Singapore" to "SGT",
    "Asia/Tokyo" to "JST"
)

@HiltViewModel
class ManualTimestampViewModel @Inject constructor(
    private val timestampRepository: TimestampOverlayPreferencesRepository,
    private val appPreferencesRepository: AppPreferencesRepository,
    private val logoRepository: LogoOverlayPreferencesRepository,
    private val mapOverlayPreferencesRepository: MapOverlayPreferencesRepository,
    private val mediaStorageRepository: MediaStorageRepository,
    private val placeSearchService: PlaceSearchService,
    val mapStyleResolver: MapStyleResolver
) : ViewModel() {

    val config: StateFlow<TimestampOverlayConfig> = timestampRepository.configFlow
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = TimestampOverlayConfig()
        )

    val mapConfig: StateFlow<MapOverlayConfig> = mapOverlayPreferencesRepository.configFlow
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = MapOverlayConfig()
        )

    private val appPrefs: StateFlow<AppPreferences> = appPreferencesRepository.preferencesFlow
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = AppPreferences()
        )

    private val logoConfig: StateFlow<LogoOverlayConfig> = logoRepository.configFlow
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = LogoOverlayConfig()
        )

    private val _suggestions = MutableStateFlow<List<PlaceSuggestion>>(emptyList())
    val suggestions: StateFlow<List<PlaceSuggestion>> = _suggestions.asStateFlow()

    private val _isSearching = MutableStateFlow(false)
    val isSearching: StateFlow<Boolean> = _isSearching.asStateFlow()

    private val _exportMessage = MutableStateFlow<String?>(null)
    val exportMessage: StateFlow<String?> = _exportMessage.asStateFlow()

    private val _isExporting = MutableStateFlow(false)
    val isExporting: StateFlow<Boolean> = _isExporting.asStateFlow()

    private var searchJob: Job? = null

    fun searchAddress(query: String) {
        searchJob?.cancel()
        if (query.trim().length < 2) {
            _suggestions.value = emptyList()
            _isSearching.value = false
            return
        }
        searchJob = viewModelScope.launch {
            _isSearching.value = true
            delay(220L)
            val biasLat = config.value.manualLatitude ?: -6.2000
            val biasLon = config.value.manualLongitude ?: 106.8167
            _suggestions.value = placeSearchService.searchPlaces(query, biasLat, biasLon)
            _isSearching.value = false
        }
    }

    fun selectSuggestion(suggestion: PlaceSuggestion) {
        _suggestions.value = emptyList()
        update {
            it.copy(
                useManualLocation = true,
                manualLatitude = suggestion.latitude,
                manualLongitude = suggestion.longitude,
                manualAddress = suggestion.fullAddress
            )
        }
    }

    fun onMapPinMoved(lat: Double, lon: Double) {
        update {
            it.copy(
                useManualLocation = true,
                manualLatitude = lat,
                manualLongitude = lon
            )
        }
        viewModelScope.launch {
            val resolved = placeSearchService.reverseGeocodeAddress(lat, lon)
            if (!resolved.isNullOrBlank()) {
                update { it.copy(manualAddress = resolved) }
            }
        }
    }

    fun update(transform: (TimestampOverlayConfig) -> TimestampOverlayConfig) = viewModelScope.launch {
        timestampRepository.update(transform)
    }

    fun exportHistoricalPhoto(sourceUri: Uri) = viewModelScope.launch {
        if (_isExporting.value) return@launch
        _isExporting.value = true
        _exportMessage.value = null
        runCatching {
            val currentCfg = config.value.copy(
                mode = TimestampMode.HISTORICAL,
                displayInstantUtc = config.value.displayInstantUtc ?: System.currentTimeMillis()
            )
            mediaStorageRepository.stampExistingPhoto(
                sourceUri = sourceUri,
                folderName = appPrefs.value.folderName,
                jpegQuality = appPrefs.value.jpegQuality,
                timestampConfig = currentCfg,
                logoOverlayConfig = logoConfig.value,
                locale = appPrefs.value.language.locale
            )
        }.onSuccess { result ->
            _exportMessage.value = if (appPrefs.value.language == AppLanguage.EN) {
                "Exported new photo (${result.width}×${result.height}) to Gallery!"
            } else {
                "Berhasil ekspor foto baru (${result.width}×${result.height}) ke Galeri!"
            }
        }.onFailure { err ->
            _exportMessage.value = if (appPrefs.value.language == AppLanguage.EN) {
                "Export failed: ${err.localizedMessage ?: "error"}"
            } else {
                "Gagal ekspor: ${err.localizedMessage ?: "error"}"
            }
        }
        _isExporting.value = false
    }
}

@Composable
fun ManualTimestampScreen(
    onBack: () -> Unit,
    viewModel: ManualTimestampViewModel = hiltViewModel()
) {
    val config by viewModel.config.collectAsStateWithLifecycle()
    val mapConfig by viewModel.mapConfig.collectAsStateWithLifecycle()
    val suggestions by viewModel.suggestions.collectAsStateWithLifecycle()
    val isSearching by viewModel.isSearching.collectAsStateWithLifecycle()
    val exportMessage by viewModel.exportMessage.collectAsStateWithLifecycle()
    val isExporting by viewModel.isExporting.collectAsStateWithLifecycle()
    val context = LocalContext.current

    var searchQuery by remember { mutableStateOf("") }
    var savedBanner by remember { mutableStateOf(false) }
    var selectedHistoricalUri by remember { mutableStateOf<Uri?>(null) }
    val scope = rememberCoroutineScope()

    val galleryPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            selectedHistoricalUri = uri
            viewModel.update {
                it.copy(
                    mode = TimestampMode.HISTORICAL,
                    displayInstantUtc = it.displayInstantUtc ?: System.currentTimeMillis()
                )
            }
        }
    }

    val activeZone = remember(config.displayZoneId) {
        config.displayZoneId?.let { runCatching { ZoneId.of(it) }.getOrNull() } ?: ZoneId.systemDefault()
    }
    val activeDateTime = remember(config.displayInstantUtc, activeZone) {
        Instant.ofEpochMilli(config.displayInstantUtc ?: System.currentTimeMillis()).atZone(activeZone)
    }

    fun applyDateTime(updated: ZonedDateTime) {
        viewModel.update {
            it.copy(
                mode = if (it.mode == TimestampMode.LIVE) TimestampMode.MANUAL else it.mode,
                displayInstantUtc = updated.toInstant().toEpochMilli(),
                displayZoneId = updated.zone.id
            )
        }
    }

    val appLocale = currentAppLocale()
    val previewBlock = remember(config, activeDateTime, appLocale) {
        TimestampFormatter.format(
            captureInstantUtc = System.currentTimeMillis(),
            captureZoneId = activeZone,
            config = config,
            location = null,
            locale = appLocale
        )
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        Column(
            modifier = Modifier.fillMaxSize()
        ) {
            // Header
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
                        text = tr("Waktu & Lokasi Manual", "Manual & Historical Time"),
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.onBackground
                    )
                    Text(
                        text = tr(
                            "Full Access · Audit Metadata Terpisah",
                            "Full Access · Separate Audit Metadata"
                        ),
                        style = ZioTextStyles.MonoBadge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                ZioStatusBadge(label = config.mode.name, tone = BadgeTone.YELLOW)
            }

            // Regular scrollable Column (NEVER LazyColumn -> MapView never recycles or crashes!)
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 20.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
            // Live Authentic Preview Box
            ZioCard(accentBorder = true) {
                    Text(
                        text = "PREVIEW OVERLAY",
                        style = ZioTextStyles.MonoBadge,
                        color = ZioColors.PrimaryYellow
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    previewBlock.modeTag?.let {
                        Text(it, style = ZioTextStyles.MonoBadge, color = ZioColors.PrimaryYellow)
                    }
                    Text(
                        text = previewBlock.primaryDateTimeLine,
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                        color = Color.White
                    )
                    previewBlock.metadataLine?.let {
                        Text(it, style = MaterialTheme.typography.bodySmall, color = ZioColors.TextSecondary)
                    }
                    previewBlock.noteLine?.let {
                        Text(it, style = MaterialTheme.typography.bodySmall, color = ZioColors.TextSecondary)
                    }
                }

            // 3 Mode Selector
            Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    TimestampMode.entries.forEach { mode ->
                        val selected = config.mode == mode
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(12.dp))
                                .background(if (selected) ZioColors.PrimaryYellow else MaterialTheme.colorScheme.surface)
                                .border(
                                    1.dp,
                                    if (selected) ZioColors.PrimaryYellow else MaterialTheme.colorScheme.outlineVariant,
                                    RoundedCornerShape(12.dp)
                                )
                                .clickable {
                                    viewModel.update {
                                        it.copy(
                                            mode = mode,
                                            displayInstantUtc = if (mode == TimestampMode.LIVE) null
                                            else it.displayInstantUtc ?: System.currentTimeMillis()
                                        )
                                    }
                                }
                                .padding(vertical = 10.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = mode.name,
                                style = MaterialTheme.typography.labelLarge.copy(
                                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
                                ),
                                color = if (selected) ZioColors.OnPrimary else MaterialTheme.colorScheme.onSurface
                            )
                        }
                    }
                }

            // Modern Calendar & Clock Pickers (active in MANUAL / HISTORICAL)
            if (config.mode != TimestampMode.LIVE) {
                ZioCard {
                        Text(
                            text = tr("Pilih Tanggal & Jam Manual", "Select Custom Date & Time"),
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Spacer(modifier = Modifier.height(12.dp))

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            // Modern Calendar Date Picker Card
                            Column(
                                modifier = Modifier
                                    .weight(1f)
                                    .clip(RoundedCornerShape(14.dp))
                                    .background(MaterialTheme.colorScheme.surfaceVariant)
                                    .border(1.dp, ZioColors.PrimaryYellow.copy(alpha = 0.4f), RoundedCornerShape(14.dp))
                                    .clickable {
                                        DatePickerDialog(
                                            context,
                                            { _, year, month, dayOfMonth ->
                                                applyDateTime(
                                                    activeDateTime
                                                        .withYear(year)
                                                        .withMonth(month + 1)
                                                        .withDayOfMonth(dayOfMonth)
                                                )
                                            },
                                            activeDateTime.year,
                                            activeDateTime.monthValue - 1,
                                            activeDateTime.dayOfMonth
                                        ).show()
                                    }
                                    .padding(12.dp),
                                verticalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Icon(Icons.Rounded.CalendarMonth, contentDescription = null, tint = ZioColors.PrimaryYellow, modifier = Modifier.size(16.dp))
                                    Text(tr("TANGGAL", "DATE"), style = ZioTextStyles.MonoBadge, color = ZioColors.TextSecondary)
                                }
                                Text(
                                    text = "%02d / %02d / %d".format(activeDateTime.dayOfMonth, activeDateTime.monthValue, activeDateTime.year),
                                    style = ZioTextStyles.MonoData.copy(fontWeight = FontWeight.Bold),
                                    color = Color.White
                                )
                            }

                            // Modern Clock Time Picker Card
                            Column(
                                modifier = Modifier
                                    .weight(1f)
                                    .clip(RoundedCornerShape(14.dp))
                                    .background(MaterialTheme.colorScheme.surfaceVariant)
                                    .border(1.dp, ZioColors.PrimaryYellow.copy(alpha = 0.4f), RoundedCornerShape(14.dp))
                                    .clickable {
                                        TimePickerDialog(
                                            context,
                                            { _, hourOfDay, minute ->
                                                applyDateTime(
                                                    activeDateTime
                                                        .withHour(hourOfDay)
                                                        .withMinute(minute)
                                                )
                                            },
                                            activeDateTime.hour,
                                            activeDateTime.minute,
                                            true
                                        ).show()
                                    }
                                    .padding(12.dp),
                                verticalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Icon(Icons.Rounded.Schedule, contentDescription = null, tint = ZioColors.PrimaryYellow, modifier = Modifier.size(16.dp))
                                    Text(tr("JAM : MENIT", "HOUR : MIN"), style = ZioTextStyles.MonoBadge, color = ZioColors.TextSecondary)
                                }
                                Text(
                                    text = "%02d : %02d : %02d".format(activeDateTime.hour, activeDateTime.minute, activeDateTime.second),
                                    style = ZioTextStyles.MonoData.copy(fontWeight = FontWeight.Bold),
                                    color = Color.White
                                )
                            }
                        }

                        Spacer(modifier = Modifier.height(14.dp))
                        Text(tr("Zona Waktu", "Timezone"), style = MaterialTheme.typography.titleSmall)
                        Spacer(modifier = Modifier.height(8.dp))
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            TIMEZONE_PRESETS.forEach { (zoneId, shortName) ->
                                val selected = activeZone.id == zoneId
                                Box(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(10.dp))
                                        .background(if (selected) ZioColors.PrimaryYellow else MaterialTheme.colorScheme.surfaceVariant)
                                        .clickable {
                                            applyDateTime(activeDateTime.withZoneSameLocal(ZoneId.of(zoneId)))
                                        }
                                        .padding(horizontal = 12.dp, vertical = 7.dp)
                                ) {
                                    Text(
                                        text = shortName,
                                        style = ZioTextStyles.MonoBadge,
                                        color = if (selected) ZioColors.OnPrimary else MaterialTheme.colorScheme.onSurface
                                    )
                                }
                            }
                        }
                    }
            }

            // Manual Location Picker (Autocomplete Search + Draggable MapLibre Pin)
            ZioCard(accentBorder = config.useManualLocation) {
                    ZioToggleSettingRow(
                        title = tr("Lokasi Manual (Pin & Alamat)", "Manual Location (Pin & Address)"),
                        subtitle = if (config.useManualLocation) {
                            tr(
                                "Aktif · Kamera & foto mengikuti titik lokasi manual",
                                "Active · Camera & photos follow your manual pin"
                            )
                        } else {
                            tr(
                                "Nonaktif · Kamera mengikuti lokasi GPS asli",
                                "Off · Camera uses live device GPS"
                            )
                        },
                        icon = Icons.Rounded.MyLocation,
                        checked = config.useManualLocation,
                        onCheckedChange = { enabled ->
                            viewModel.update {
                                it.copy(
                                    useManualLocation = enabled,
                                    manualLatitude = it.manualLatitude ?: -6.2000,
                                    manualLongitude = it.manualLongitude ?: 106.8167
                                )
                            }
                        }
                    )

                    if (config.useManualLocation) {
                        Spacer(modifier = Modifier.height(10.dp))
                        OutlinedTextField(
                            value = searchQuery,
                            onValueChange = {
                                searchQuery = it
                                viewModel.searchAddress(it)
                            },
                            label = { Text(tr("Cari alamat, jalan, atau tempat...", "Search address, street, or place...")) },
                            leadingIcon = {
                                Icon(Icons.Rounded.Search, contentDescription = null, tint = ZioColors.PrimaryYellow)
                            },
                            trailingIcon = {
                                when {
                                    isSearching -> CircularProgressIndicator(
                                        color = ZioColors.PrimaryYellow,
                                        strokeWidth = 2.dp,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    searchQuery.isNotEmpty() -> IconButton(
                                        onClick = {
                                            searchQuery = ""
                                            viewModel.searchAddress("")
                                        }
                                    ) {
                                        Icon(Icons.Rounded.Close, contentDescription = "Hapus", tint = ZioColors.TextSecondary)
                                    }
                                }
                            },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth(),
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedBorderColor = ZioColors.PrimaryYellow,
                                unfocusedBorderColor = MaterialTheme.colorScheme.outline
                            )
                        )

                        if (suggestions.isNotEmpty()) {
                            Spacer(modifier = Modifier.height(6.dp))
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(MaterialTheme.colorScheme.surfaceVariant)
                                    .border(1.dp, ZioColors.Border, RoundedCornerShape(12.dp))
                            ) {
                                suggestions.forEach { item ->
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clickable {
                                                searchQuery = item.title
                                                viewModel.selectSuggestion(item)
                                            }
                                            .padding(horizontal = 12.dp, vertical = 10.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.LocationOn,
                                            contentDescription = null,
                                            tint = ZioColors.PrimaryYellow,
                                            modifier = Modifier.size(18.dp)
                                        )
                                        Column {
                                            Text(
                                                text = item.title,
                                                style = MaterialTheme.typography.titleSmall,
                                                color = Color.White
                                            )
                                            Text(
                                                text = item.fullAddress,
                                                style = MaterialTheme.typography.bodySmall,
                                                color = ZioColors.TextSecondary,
                                                maxLines = 2
                                            )
                                        }
                                    }
                                }
                            }
                        }

                        Spacer(modifier = Modifier.height(12.dp))
                        Text(
                            text = tr(
                                "Geser peta untuk memindahkan titik pin lokasi:",
                                "Drag the map to reposition the location pin:"
                            ),
                            style = MaterialTheme.typography.bodySmall,
                            color = ZioColors.TextSecondary
                        )
                        Spacer(modifier = Modifier.height(6.dp))

                        val pinLat = config.manualLatitude ?: -6.2000
                        val pinLon = config.manualLongitude ?: 106.8167
                        val styleJson = remember(mapConfig.style, mapConfig.customSatelliteTileUrl) {
                            viewModel.mapStyleResolver.loadStyleJson(mapConfig)
                        }

                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(210.dp)
                                .clip(RoundedCornerShape(14.dp))
                                .border(1.dp, ZioColors.PrimaryYellow.copy(alpha = 0.45f), RoundedCornerShape(14.dp))
                        ) {
                            DraggableManualPinMap(
                                styleJson = styleJson,
                                latitude = pinLat,
                                longitude = pinLon,
                                onPinIdle = { lat, lon -> viewModel.onMapPinMoved(lat, lon) },
                                modifier = Modifier.fillMaxSize()
                            )

                            // Fixed Center Crosshair Pin
                            Icon(
                                imageVector = Icons.Rounded.LocationOn,
                                contentDescription = "Pin lokasi",
                                tint = ZioColors.PrimaryYellow,
                                modifier = Modifier
                                    .align(Alignment.Center)
                                    .size(34.dp)
                            )

                            Box(
                                modifier = Modifier
                                    .align(Alignment.BottomStart)
                                    .padding(8.dp)
                                    .clip(RoundedCornerShape(6.dp))
                                    .background(Color(0xBB090909))
                                    .padding(horizontal = 8.dp, vertical = 4.dp)
                            ) {
                                Text(
                                    text = String.format(Locale.US, "%.6f, %.6f", pinLat, pinLon),
                                    style = ZioTextStyles.MonoBadge,
                                    color = ZioColors.PrimaryYellow
                                )
                            }
                        }

                        Spacer(modifier = Modifier.height(10.dp))
                        StampTextField(
                            label = tr("Alamat Tampilan (Bisa Diedit Manual)", "Display Address (Editable)"),
                            value = config.manualAddress,
                            onValueChange = { v -> viewModel.update { it.copy(manualAddress = v) } }
                        )
                    }
                }

            // Project / Company / Doc Number / Note Metadata
            ZioCard {
                    Text(
                        text = tr("Informasi Dokumentasi (Opsional)", "Documentation Details (Optional)"),
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold)
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    StampTextField(
                        label = tr("Nama Proyek", "Project Name"),
                        value = config.projectName,
                        onValueChange = { v -> viewModel.update { it.copy(projectName = v) } }
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    StampTextField(
                        label = tr("Perusahaan / Tim", "Company / Team"),
                        value = config.companyName,
                        onValueChange = { v -> viewModel.update { it.copy(companyName = v) } }
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    StampTextField(
                        label = tr("Nomor Dokumentasi", "Document Number"),
                        value = config.docNumber,
                        onValueChange = { v -> viewModel.update { it.copy(docNumber = v) } }
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    StampTextField(
                        label = tr("Catatan", "Notes"),
                        value = config.note,
                        onValueChange = { v -> viewModel.update { it.copy(note = v) } }
                    )
                }

            // Historical Photo Import & Export Card
            ZioCard(accentBorder = selectedHistoricalUri != null) {
                    Text(
                        text = tr(
                            "Historical Timestamp — Foto Lama dari Galeri",
                            "Historical Timestamp — Existing Gallery Photo"
                        ),
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                        color = ZioColors.PrimaryYellow
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = tr(
                            "Pilih foto lama dari galeri HP Anda untuk diberi timestamp & logo lalu diekspor sebagai file baru (foto asli tidak pernah ditimpa).",
                            "Pick an existing photo from your gallery to apply timestamp & logo and export as a new copy (original is never overwritten)."
                        ),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(modifier = Modifier.height(12.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        ZioSecondaryButton(
                            text = if (selectedHistoricalUri != null) tr("Ganti Foto", "Change Photo") else tr("Pilih Foto", "Pick Photo"),
                            icon = Icons.Rounded.PhotoLibrary,
                            onClick = {
                                galleryPicker.launch(
                                    PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                )
                            },
                            modifier = Modifier.weight(1f)
                        )
                        ZioPrimaryButton(
                            text = if (isExporting) tr("Menyimpan...", "Saving...") else tr("Ekspor", "Export"),
                            icon = Icons.Rounded.Save,
                            enabled = selectedHistoricalUri != null && !isExporting,
                            onClick = {
                                selectedHistoricalUri?.let { viewModel.exportHistoricalPhoto(it) }
                            },
                            modifier = Modifier.weight(1f)
                        )
                    }
                    if (exportMessage != null) {
                        Spacer(modifier = Modifier.height(10.dp))
                        Text(
                            text = exportMessage!!,
                            style = ZioTextStyles.MonoBadge,
                            color = ZioColors.Success
                        )
                    }
                }

            // Explicit Save Settings CTA
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                ZioPrimaryButton(
                    text = if (savedBanner) tr("Pengaturan Tersimpan!", "Settings Saved!") else tr("Simpan Pengaturan", "Save Settings"),
                    icon = if (savedBanner) Icons.Rounded.CheckCircle else Icons.Rounded.Save,
                    onClick = {
                        scope.launch {
                            savedBanner = true
                            delay(950L)
                            onBack()
                        }
                    },
                    modifier = Modifier.fillMaxWidth()
                )
            }

            Spacer(modifier = Modifier.height(20.dp))
            }
        }

        AnimatedVisibility(
            visible = savedBanner,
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
                Text(tr("Pengaturan Manual Tersimpan!", "Manual Settings Saved!"), style = MaterialTheme.typography.labelLarge, color = Color.Black)
            }
        }
    }
}

@Composable
private fun DateTimeStepper(
    label: String,
    value: String,
    onMinus: () -> Unit,
    onPlus: () -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(12.dp))
            .background(MaterialTheme.colorScheme.surfaceVariant)
            .padding(vertical = 8.dp, horizontal = 6.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        Text(text = label, style = ZioTextStyles.MonoBadge, color = ZioColors.TextSecondary)
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
            modifier = Modifier.fillMaxWidth()
        ) {
            IconButton(onClick = onMinus, modifier = Modifier.size(30.dp)) {
                Icon(Icons.Rounded.Remove, contentDescription = "Decrease $label", tint = Color.White, modifier = Modifier.size(16.dp))
            }
            Text(text = value, style = ZioTextStyles.MonoData, color = ZioColors.PrimaryYellow)
            IconButton(onClick = onPlus, modifier = Modifier.size(30.dp)) {
                Icon(Icons.Rounded.Add, contentDescription = "Increase $label", tint = Color.White, modifier = Modifier.size(16.dp))
            }
        }
    }
}

@Composable
private fun StampTextField(
    label: String,
    value: String,
    onValueChange: (String) -> Unit
) {
    OutlinedTextField(
        value = value,
        onValueChange = onValueChange,
        label = { Text(label) },
        singleLine = true,
        modifier = Modifier.fillMaxWidth(),
        colors = OutlinedTextFieldDefaults.colors(
            focusedBorderColor = ZioColors.PrimaryYellow,
            unfocusedBorderColor = MaterialTheme.colorScheme.outline
        )
    )
}

@Composable
private fun DraggableManualPinMap(
    styleJson: String,
    latitude: Double,
    longitude: Double,
    onPinIdle: (Double, Double) -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val mapView = remember {
        val opts = MapLibreMapOptions.createFromAttributes(context).textureMode(true)
        MapView(context, opts).apply { runCatching { onCreate(null) } }
    }
    var mapRef by remember { mutableStateOf<MapLibreMap?>(null) }
    var lastProgrammaticTarget by remember { mutableStateOf<Pair<Double, Double>?>(null) }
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

    LaunchedEffect(mapRef, latitude, longitude, isDestroyed) {
        if (isDestroyed) return@LaunchedEffect
        val map = mapRef ?: return@LaunchedEffect
        runCatching {
            val cur = map.cameraPosition.target
            if (cur == null ||
                kotlin.math.abs(cur.latitude - latitude) > 0.0005 ||
                kotlin.math.abs(cur.longitude - longitude) > 0.0005
            ) {
                lastProgrammaticTarget = latitude to longitude
                map.cameraPosition = CameraPosition.Builder()
                    .target(LatLng(latitude, longitude))
                    .zoom(14.5)
                    .build()
            }
        }
    }

    AndroidView(
        factory = {
            (mapView.parent as? android.view.ViewGroup)?.removeView(mapView)
            mapView.apply {
                // Prevent parent scroll container from stealing touch events while panning/zooming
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
                        map.setStyle(Style.Builder().fromJson(styleJson))
                        map.cameraPosition = CameraPosition.Builder()
                            .target(LatLng(latitude, longitude))
                            .zoom(14.5)
                            .build()
                        map.addOnCameraIdleListener {
                            if (isDestroyed) return@addOnCameraIdleListener
                            val target = runCatching { map.cameraPosition.target }.getOrNull()
                                ?: return@addOnCameraIdleListener
                            val prog = lastProgrammaticTarget
                            if (prog != null &&
                                kotlin.math.abs(target.latitude - prog.first) < 0.0002 &&
                                kotlin.math.abs(target.longitude - prog.second) < 0.0002
                            ) {
                                lastProgrammaticTarget = null
                                return@addOnCameraIdleListener
                            }
                            onPinIdle(target.latitude, target.longitude)
                        }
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
