package com.idepstudio.ziocamstamp.feature.studio

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.material.icons.automirrored.rounded.FactCheck
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Apartment
import androidx.compose.material.icons.rounded.BookmarkBorder
import androidx.compose.material.icons.rounded.Brush
import androidx.compose.material.icons.rounded.Build
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Construction
import androidx.compose.material.icons.rounded.Explore
import androidx.compose.material.icons.rounded.Flight
import androidx.compose.material.icons.rounded.HistoryToggleOff
import androidx.compose.material.icons.rounded.LocalShipping
import androidx.compose.material.icons.rounded.LocationOn
import androidx.compose.material.icons.rounded.Map
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.Terrain
import androidx.compose.material.icons.rounded.TextFields
import androidx.compose.material.icons.rounded.Thermostat
import androidx.compose.material.icons.rounded.WbSunny
import androidx.compose.material.icons.rounded.WorkOutline
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import com.idepstudio.ziocamstamp.core.datastore.AppPreferencesRepository
import com.idepstudio.ziocamstamp.core.datastore.LogoOverlayPreferencesRepository
import com.idepstudio.ziocamstamp.core.datastore.MapOverlayPreferencesRepository
import com.idepstudio.ziocamstamp.core.datastore.TimestampOverlayPreferencesRepository
import com.idepstudio.ziocamstamp.core.designsystem.components.BadgeTone
import com.idepstudio.ziocamstamp.core.designsystem.components.ZioSectionHeader
import com.idepstudio.ziocamstamp.core.designsystem.components.ZioStatusBadge
import com.idepstudio.ziocamstamp.core.designsystem.theme.ZioColors
import com.idepstudio.ziocamstamp.core.designsystem.theme.ZioTextStyles
import com.idepstudio.ziocamstamp.core.i18n.LocalAppLanguage
import com.idepstudio.ziocamstamp.core.i18n.tr
import com.idepstudio.ziocamstamp.core.location.LocationTracker
import com.idepstudio.ziocamstamp.domain.model.ActivityBadgeStyle
import com.idepstudio.ziocamstamp.domain.model.AppLanguage
import com.idepstudio.ziocamstamp.domain.model.AppPreferences
import com.idepstudio.ziocamstamp.domain.model.DEFAULT_ACTIVITY_LABELS
import com.idepstudio.ziocamstamp.domain.model.DEFAULT_ACTIVITY_LABELS_EN
import com.idepstudio.ziocamstamp.domain.model.LocationSnapshot
import com.idepstudio.ziocamstamp.domain.model.LogoOverlayConfig
import com.idepstudio.ziocamstamp.domain.model.MapCardShape
import com.idepstudio.ziocamstamp.domain.model.MapOverlayConfig
import com.idepstudio.ziocamstamp.domain.model.MapStyleId
import com.idepstudio.ziocamstamp.domain.model.TimestampMode
import com.idepstudio.ziocamstamp.domain.model.TimestampOverlayConfig
import com.idepstudio.ziocamstamp.feature.camera.ActivityPurposeBadgeView
import com.idepstudio.ziocamstamp.rendering.map.MapSnapshotEngine
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class StudioViewModel @Inject constructor(
    private val preferencesRepository: AppPreferencesRepository,
    private val mapOverlayPreferencesRepository: MapOverlayPreferencesRepository,
    private val timestampOverlayPreferencesRepository: TimestampOverlayPreferencesRepository,
    private val logoOverlayPreferencesRepository: LogoOverlayPreferencesRepository,
    private val mapSnapshotEngine: MapSnapshotEngine,
    private val locationTracker: LocationTracker
) : ViewModel() {

    val preferences: StateFlow<AppPreferences> = preferencesRepository.preferencesFlow
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = AppPreferences()
        )

    val timestampConfig: StateFlow<TimestampOverlayConfig> = timestampOverlayPreferencesRepository.configFlow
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

    val logoConfig: StateFlow<LogoOverlayConfig> = logoOverlayPreferencesRepository.configFlow
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = LogoOverlayConfig()
        )

    val locationSnapshot = locationTracker.latestSnapshot

    private val _stylePreviews = MutableStateFlow<Map<MapStyleId, ImageBitmap>>(emptyMap())
    val stylePreviews: StateFlow<Map<MapStyleId, ImageBitmap>> = _stylePreviews.asStateFlow()

    init {
        loadRealMapStylePreviews()
    }

    private fun loadRealMapStylePreviews() {
        viewModelScope.launch {
            val anchor = locationTracker.latestSnapshot.value
                ?: LocationSnapshot(latitude = -6.175392, longitude = 106.827153)
            MapStyleId.entries.forEach { style ->
                if (_stylePreviews.value.containsKey(style)) return@forEach
                val bmp = runCatching {
                    mapSnapshotEngine.captureMapCard(
                        location = anchor,
                        config = MapOverlayConfig(
                            enabled = true,
                            style = style,
                            shape = MapCardShape.LANDSCAPE,
                            zoomLevel = 14.2,
                            opacity = 1.0f,
                            showMiniCompass = false,
                            showScaleBar = false
                        ),
                        widthPx = 304,
                        heightPx = 160
                    )
                }.getOrNull()
                if (bmp != null) {
                    _stylePreviews.update { current -> current + (style to bmp.asImageBitmap()) }
                }
            }
        }
    }

    fun selectMapStyle(style: MapStyleId) {
        viewModelScope.launch {
            preferencesRepository.setActiveMapStyle(style)
            mapOverlayPreferencesRepository.update { it.copy(enabled = true, style = style) }
        }
    }

    fun selectTemplate(name: String) {
        viewModelScope.launch {
            preferencesRepository.setActiveTemplateName(name)
            when (name) {
                "Construction" -> {
                    timestampOverlayPreferencesRepository.update {
                        it.copy(showDate = true, showDayOfWeek = true, showSeconds = true, showAddress = true, showCoordinates = true, showAccuracy = true, showWeather = true, showAccentBar = true, showScrimBackground = true)
                    }
                    mapOverlayPreferencesRepository.update { it.copy(enabled = true, style = MapStyleId.STREET) }
                    preferencesRepository.setActiveMapStyle(MapStyleId.STREET)
                }
                "Inspection" -> {
                    timestampOverlayPreferencesRepository.update {
                        it.copy(showDate = true, showDayOfWeek = true, showSeconds = true, showAddress = true, showCoordinates = true, showAccuracy = true, showCompass = true, showAccentBar = true, showScrimBackground = true)
                    }
                    mapOverlayPreferencesRepository.update { it.copy(enabled = true, style = MapStyleId.DARK_MAP) }
                    preferencesRepository.setActiveMapStyle(MapStyleId.DARK_MAP)
                }
                "Travel" -> {
                    timestampOverlayPreferencesRepository.update {
                        it.copy(showDate = true, showDayOfWeek = true, showSeconds = false, showAddress = true, showCoordinates = false, showWeather = true, showAccentBar = false, showScrimBackground = true)
                    }
                    mapOverlayPreferencesRepository.update { it.copy(enabled = true, style = MapStyleId.MINIMAL) }
                    preferencesRepository.setActiveMapStyle(MapStyleId.MINIMAL)
                }
                "Survey" -> {
                    timestampOverlayPreferencesRepository.update {
                        it.copy(showDate = true, showDayOfWeek = true, showSeconds = true, showAddress = true, showCoordinates = true, showAccuracy = true, showAltitude = true, showCompass = true, showWeather = true, showAccentBar = true, showScrimBackground = true)
                    }
                    mapOverlayPreferencesRepository.update { it.copy(enabled = true, style = MapStyleId.TERRAIN) }
                    preferencesRepository.setActiveMapStyle(MapStyleId.TERRAIN)
                }
                "Delivery" -> {
                    timestampOverlayPreferencesRepository.update {
                        it.copy(showDate = true, showDayOfWeek = true, showSeconds = true, showAddress = true, showCoordinates = true, showWeather = false, showAccentBar = true, showScrimBackground = true)
                    }
                    mapOverlayPreferencesRepository.update { it.copy(enabled = true, style = MapStyleId.STREET) }
                    preferencesRepository.setActiveMapStyle(MapStyleId.STREET)
                }
                "Real Estate" -> {
                    timestampOverlayPreferencesRepository.update {
                        it.copy(showDate = true, showDayOfWeek = true, showSeconds = false, showAddress = true, showCoordinates = true, showWeather = true, showAccentBar = true, showScrimBackground = true)
                    }
                    mapOverlayPreferencesRepository.update { it.copy(enabled = true, style = MapStyleId.LIGHT_MAP) }
                    preferencesRepository.setActiveMapStyle(MapStyleId.LIGHT_MAP)
                }
                "Personal" -> {
                    timestampOverlayPreferencesRepository.update {
                        it.copy(showDate = true, showDayOfWeek = true, showSeconds = false, showAddress = true, showCoordinates = false, showWeather = true, showAccentBar = false, showScrimBackground = false)
                    }
                    mapOverlayPreferencesRepository.update { it.copy(enabled = false) }
                }
                else -> {
                    timestampOverlayPreferencesRepository.update {
                        it.copy(showDate = true, showDayOfWeek = true, showSeconds = true, showAddress = true, showCoordinates = true, showWeather = true, showAccentBar = true, showScrimBackground = true)
                    }
                    mapOverlayPreferencesRepository.update { it.copy(enabled = true, style = MapStyleId.DARK_MAP) }
                    preferencesRepository.setActiveMapStyle(MapStyleId.DARK_MAP)
                }
            }
        }
    }

    fun applyTextPreset(preset: String) {
        viewModelScope.launch {
            timestampOverlayPreferencesRepository.update { cur ->
                when (preset) {
                    "Modern Minimal" -> cur.copy(showAccentBar = false, showScrimBackground = false)
                    "Professional Report" -> cur.copy(showAccentBar = true, showScrimBackground = true, showDayOfWeek = false)
                    "Documentary" -> cur.copy(showAccentBar = true, showScrimBackground = true, showDayOfWeek = true)
                    "Travel Journal" -> cur.copy(showAccentBar = false, showScrimBackground = true, showDayOfWeek = true)
                    "Industrial" -> cur.copy(showAccentBar = true, showScrimBackground = true, showSeconds = true)
                    "Clean White" -> cur.copy(showAccentBar = false, showScrimBackground = false, showSeconds = false)
                    "Black Label" -> cur.copy(showAccentBar = false, showScrimBackground = true)
                    "Yellow Accent" -> cur.copy(showAccentBar = true, showScrimBackground = true)
                    else -> cur
                }
            }
            preferencesRepository.setActiveTemplateName(preset)
        }
    }

    fun setActivityBadgeEnabled(enabled: Boolean) {
        viewModelScope.launch {
            timestampOverlayPreferencesRepository.update {
                it.copy(activityBadgeEnabled = enabled)
            }
        }
    }

    fun selectActivityBadgeStyle(style: ActivityBadgeStyle) {
        viewModelScope.launch {
            timestampOverlayPreferencesRepository.update {
                it.copy(activityBadgeStyle = style)
            }
        }
    }

    fun setActivityBadgeOpacity(opacity: Float) {
        viewModelScope.launch {
            timestampOverlayPreferencesRepository.update {
                it.copy(activityBadgeOpacity = opacity.coerceIn(0.35f, 1.0f))
            }
        }
    }

    fun selectActivityLabel(label: String) {
        val cleaned = label.trim()
        viewModelScope.launch {
            timestampOverlayPreferencesRepository.update {
                if (cleaned.isEmpty()) {
                    it.copy(activityBadgeEnabled = false, activityLabel = "")
                } else {
                    it.copy(activityBadgeEnabled = true, activityLabel = cleaned)
                }
            }
        }
    }

    fun saveCustomActivityLabel(rawLabel: String) {
        val cleaned = rawLabel.trim().take(24)
        if (cleaned.isEmpty()) return
        viewModelScope.launch {
            timestampOverlayPreferencesRepository.update { cur ->
                val updated = (listOf(cleaned) + cur.savedCustomActivityLabels)
                    .distinctBy { it.lowercase() }
                    .take(12)
                cur.copy(
                    activityBadgeEnabled = true,
                    activityLabel = cleaned,
                    savedCustomActivityLabels = updated
                )
            }
        }
    }

    fun deleteCustomActivityLabel(label: String) {
        viewModelScope.launch {
            timestampOverlayPreferencesRepository.update { cur ->
                val updated = cur.savedCustomActivityLabels.filterNot { it.equals(label, ignoreCase = true) }
                val nextActive = if (cur.activityLabel.equals(label, ignoreCase = true)) "" else cur.activityLabel
                cur.copy(activityLabel = nextActive, savedCustomActivityLabels = updated)
            }
        }
    }
}

private data class StudioTemplateItem(
    val name: String,
    val tagId: String,
    val tagEn: String,
    val icon: ImageVector
)

private val BUILT_IN_TEMPLATES = listOf(
    StudioTemplateItem("Construction", "Street · GPS", "Street · GPS", Icons.Rounded.Construction),
    StudioTemplateItem("Inspection", "Dark · Kompas", "Dark · Compass", Icons.AutoMirrored.Rounded.FactCheck),
    StudioTemplateItem("Field Work", "Dark · Akurasi", "Dark · Accuracy", Icons.Rounded.WorkOutline),
    StudioTemplateItem("Delivery", "Street · Bukti", "Street · Proof", Icons.Rounded.LocalShipping),
    StudioTemplateItem("Survey", "Terrain · Alt", "Terrain · Alt", Icons.Rounded.Terrain),
    StudioTemplateItem("Real Estate", "Light · Cuaca", "Light · Weather", Icons.Rounded.Apartment),
    StudioTemplateItem("Maintenance", "Dark · Proyek", "Dark · Project", Icons.Rounded.Build),
    StudioTemplateItem("Travel", "Minimal · Rapi", "Minimal · Clean", Icons.Rounded.Flight),
    StudioTemplateItem("Personal", "Tanpa Peta", "No Map", Icons.Rounded.Person)
)

private data class TextPresetItem(
    val name: String,
    val sampleStyleId: String,
    val sampleStyleEn: String,
    val mono: Boolean = false,
    val yellowTitle: Boolean = false
)

private val TEXT_PRESETS = listOf(
    TextPresetItem("Modern Minimal", "Bersih tanpa kotak", "Clean without box"),
    TextPresetItem("Professional Report", "Garis kuning + latar", "Yellow bar + backdrop"),
    TextPresetItem("Documentary", "Lengkap hari & detik", "Full day & seconds"),
    TextPresetItem("Travel Journal", "Santai & estetik", "Relaxed & aesthetic"),
    TextPresetItem("Industrial", "Monospace teknis", "Technical monospace", mono = true),
    TextPresetItem("Clean White", "Teks putih transparan", "Transparent white text"),
    TextPresetItem("Black Label", "Matte gelap elegan", "Sleek dark matte"),
    TextPresetItem("Yellow Accent", "Judul kuning tegas", "Bold yellow headline", yellowTitle = true)
)

@Composable
fun StudioScreen(
    onOpenMapStudio: () -> Unit = {},
    onOpenLogoStudio: () -> Unit = {},
    onOpenManualTimestamp: () -> Unit = {},
    viewModel: StudioViewModel = hiltViewModel()
) {
    val prefs by viewModel.preferences.collectAsStateWithLifecycle()
    val tsConfig by viewModel.timestampConfig.collectAsStateWithLifecycle()
    val mapConfig by viewModel.mapConfig.collectAsStateWithLifecycle()
    val logoConfig by viewModel.logoConfig.collectAsStateWithLifecycle()
    val location by viewModel.locationSnapshot.collectAsStateWithLifecycle()
    val stylePreviews by viewModel.stylePreviews.collectAsStateWithLifecycle()

    var selectedTab by rememberSaveable { mutableIntStateOf(0) } // 0 = Template Proyek, 1 = Gaya Teks

    val isManualActive = tsConfig.mode != TimestampMode.LIVE || tsConfig.useManualLocation
    val hasActiveLogo = logoConfig.enabled && !logoConfig.logoFilePath.isNullOrBlank()

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
        contentPadding = PaddingValues(top = 16.dp, bottom = 24.dp),
        verticalArrangement = Arrangement.spacedBy(20.dp)
    ) {
        // 1. Crisp Editorial Header
        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                        text = tr("RUANG KREATIF", "CREATIVE WORKSPACE"),
                        style = ZioTextStyles.MonoBadge.copy(letterSpacing = 1.4.sp),
                        color = ZioColors.PrimaryYellow
                    )
                    Text(
                        text = "Studio",
                        style = MaterialTheme.typography.headlineMedium.copy(fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.onBackground
                    )
                }
                ZioStatusBadge(
                    label = if (isManualActive) tr("Manual Aktif", "Manual Active") else "Live GPS",
                    tone = if (isManualActive) BadgeTone.YELLOW else BadgeTone.SUCCESS,
                    showDot = true
                )
            }
        }

        // 2. Unified Live Overlay Hero Preview Card (reflects active Map + Template + Text + Logo in real time)
        item {
            StudioLiveHeroPreviewCard(
                activeMapStyle = prefs.activeMapStyle,
                activeTemplateName = prefs.activeTemplateName,
                mapEnabled = mapConfig.enabled,
                tsConfig = tsConfig,
                hasActiveLogo = hasActiveLogo,
                location = location,
                mapBitmap = stylePreviews[prefs.activeMapStyle],
                onClick = onOpenMapStudio,
                modifier = Modifier.padding(horizontal = 20.dp)
            )
        }

        // 3. Structured Bento Workspace Hub (Manual Time & Location Hero + Map Studio & Logo Studio 2-col)
        item {
            Column(
                modifier = Modifier.padding(horizontal = 20.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                ZioSectionHeader(title = tr("Editor Utama", "Core Editors"))

                // Featured Full-Width Card: Manual & Historical Time + Location
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(18.dp))
                        .background(
                            Brush.linearGradient(
                                colors = listOf(Color(0xFF1F1C10), Color(0xFF161618))
                            )
                        )
                        .border(
                            width = 1.dp,
                            color = if (isManualActive) ZioColors.PrimaryYellow.copy(alpha = 0.7f)
                            else ZioColors.PrimaryYellow.copy(alpha = 0.28f),
                            shape = RoundedCornerShape(18.dp)
                        )
                        .clickable(onClick = onOpenManualTimestamp)
                        .padding(16.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(44.dp)
                                .clip(RoundedCornerShape(13.dp))
                                .background(ZioColors.YellowMuted)
                                .border(1.dp, ZioColors.PrimaryYellow.copy(alpha = 0.35f), RoundedCornerShape(13.dp)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.HistoryToggleOff,
                                contentDescription = null,
                                tint = ZioColors.PrimaryYellow,
                                modifier = Modifier.size(22.dp)
                            )
                        }
                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(2.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Text(
                                    text = tr("Manual Jam & Lokasi", "Manual Time & Location"),
                                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                    color = Color.White,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                if (isManualActive) {
                                    ZioStatusBadge(label = "ON", tone = BadgeTone.YELLOW)
                                }
                            }
                            Text(
                                text = tr(
                                    "Atur tanggal, jam, pin peta & foto lama galeri",
                                    "Set custom date, time, map pin & stamp gallery photos"
                                ),
                                style = MaterialTheme.typography.bodySmall,
                                color = ZioColors.TextSecondary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                            contentDescription = tr("Buka Manual Studio", "Open Manual Studio"),
                            tint = ZioColors.PrimaryYellow,
                            modifier = Modifier.size(22.dp)
                        )
                    }
                }

                // 2-Column Symmetrical Bento Row: Map Studio & Logo Studio
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    StudioToolBentoCard(
                        title = "Map Studio",
                        subtitle = if (mapConfig.enabled) prefs.activeMapStyle.displayName else tr("Peta Nonaktif", "Map Off"),
                        badge = tr("7 Gaya", "7 Styles"),
                        icon = Icons.Rounded.Map,
                        highlighted = mapConfig.enabled,
                        onClick = onOpenMapStudio,
                        modifier = Modifier.weight(1f)
                    )
                    StudioToolBentoCard(
                        title = "Logo Studio",
                        subtitle = if (hasActiveLogo) tr("Logo Terpasang", "Logo Active") else tr("Bebas Geser", "Free Drag"),
                        badge = if (hasActiveLogo) tr("Aktif", "Active") else tr("Unggah", "Upload"),
                        icon = Icons.Rounded.Brush,
                        highlighted = hasActiveLogo,
                        onClick = onOpenLogoStudio,
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }

        // 3.5 Dedicated Activity / Purpose Badge Studio (ON/OFF, 5 Preview Models, Opacity, Quick & Custom Labels)
        item {
            ActivityBadgeStudioSection(
                tsConfig = tsConfig,
                onToggleEnabled = viewModel::setActivityBadgeEnabled,
                onSelectStyle = viewModel::selectActivityBadgeStyle,
                onOpacityChange = viewModel::setActivityBadgeOpacity,
                onSelectLabel = viewModel::selectActivityLabel,
                onSaveCustomLabel = viewModel::saveCustomActivityLabel,
                onDeleteCustomLabel = viewModel::deleteCustomActivityLabel,
                modifier = Modifier.padding(horizontal = 20.dp)
            )
        }

        // 4. Real MapLibre Styles Horizontal Carousel
        item {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                ZioSectionHeader(
                    title = tr("Gaya Peta · 7 Style", "Map Styles · 7 Styles"),
                    actionLabel = tr("Kustomisasi", "Customize"),
                    onActionClick = onOpenMapStudio,
                    modifier = Modifier.padding(horizontal = 20.dp)
                )
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState())
                        .padding(horizontal = 20.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    MapStyleId.entries.forEach { style ->
                        MapStylePreviewCard(
                            style = style,
                            selected = prefs.activeMapStyle == style && mapConfig.enabled,
                            previewBitmap = stylePreviews[style],
                            onClick = { viewModel.selectMapStyle(style) }
                        )
                    }
                }
            }
        }

        // 5. Clean Segmented Switcher: Template Proyek (3x3 Grid) | Gaya Teks (2-Col Presets)
        item {
            Column(
                modifier = Modifier.padding(horizontal = 20.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                // Modern Pill Segmented Control
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(14.dp))
                        .background(MaterialTheme.colorScheme.surface)
                        .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(14.dp))
                        .padding(4.dp),
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    StudioSegmentTab(
                        label = tr("Template Proyek", "Project Templates"),
                        selected = selectedTab == 0,
                        onClick = { selectedTab = 0 },
                        modifier = Modifier.weight(1f)
                    )
                    StudioSegmentTab(
                        label = tr("Gaya Teks", "Text Styles"),
                        selected = selectedTab == 1,
                        onClick = { selectedTab = 1 },
                        modifier = Modifier.weight(1f)
                    )
                }

                AnimatedContent(
                    targetState = selectedTab,
                    transitionSpec = {
                        fadeIn(tween(180)) togetherWith fadeOut(tween(140))
                    },
                    label = "studio_customizer_tabs"
                ) { tab ->
                    if (tab == 0) {
                        // Crisp 3x3 Template Grid
                        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            BUILT_IN_TEMPLATES.chunked(3).forEach { rowItems ->
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    rowItems.forEach { item ->
                                        val isSelected = prefs.activeTemplateName == item.name
                                        TemplateCompactTile(
                                            item = item,
                                            selected = isSelected,
                                            onClick = { viewModel.selectTemplate(item.name) },
                                            modifier = Modifier.weight(1f)
                                        )
                                    }
                                }
                            }
                        }
                    } else {
                        // Crisp 2-Column Typography Preset Grid
                        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            TEXT_PRESETS.chunked(2).forEach { pair ->
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    pair.forEach { preset ->
                                        val isSelected = prefs.activeTemplateName == preset.name
                                        TextPresetCompactCard(
                                            preset = preset,
                                            selected = isSelected,
                                            onClick = { viewModel.applyTextPreset(preset.name) },
                                            modifier = Modifier.weight(1f)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun StudioLiveHeroPreviewCard(
    activeMapStyle: MapStyleId,
    activeTemplateName: String,
    mapEnabled: Boolean,
    tsConfig: TimestampOverlayConfig,
    hasActiveLogo: Boolean,
    location: LocationSnapshot?,
    mapBitmap: ImageBitmap?,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val isMono = activeTemplateName == "Industrial"
    val isYellowHeadline = activeTemplateName == "Yellow Accent"

    Box(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(20.dp))
            .background(
                Brush.linearGradient(
                    colors = listOf(Color(0xFF1D222B), Color(0xFF121418), Color(0xFF0C0D10))
                )
            )
            .border(1.dp, Color.White.copy(alpha = 0.12f), RoundedCornerShape(20.dp))
            .clickable(onClick = onClick)
            .padding(14.dp)
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            // Top Status Strip inside Hero Card
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    ZioStatusBadge(label = activeTemplateName, tone = BadgeTone.YELLOW)
                    if (hasActiveLogo) {
                        ZioStatusBadge(label = "Logo ON", tone = BadgeTone.SUCCESS)
                    }
                }
                Text(
                    text = if (mapEnabled) activeMapStyle.displayName else tr("Tanpa Peta", "No Map"),
                    style = ZioTextStyles.MonoBadge,
                    color = ZioColors.TextSecondary
                )
            }

            // Live Activity/Purpose Badge Preview inside Hero Card (matches Camera & Export 1:1!)
            if (tsConfig.activityBadgeEnabled && tsConfig.activityLabel.isNotBlank()) {
                ActivityPurposeBadgeView(
                    label = tsConfig.activityLabel,
                    timeText = "14:30",
                    style = tsConfig.activityBadgeStyle,
                    opacity = tsConfig.activityBadgeOpacity,
                    isLandscape = false
                )
            }

            // Realistic Unified Overlay Strip Preview (matches Camera & Exported Photo)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(13.dp))
                    .background(if (tsConfig.showScrimBackground || mapEnabled) Color(0xCC09090B) else Color.Transparent)
                    .border(
                        width = if (tsConfig.showScrimBackground || mapEnabled) 1.dp else 0.dp,
                        color = Color.White.copy(alpha = 0.14f),
                        shape = RoundedCornerShape(13.dp)
                    )
                    .padding(10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                if (mapEnabled) {
                    Box(
                        modifier = Modifier
                            .size(58.dp)
                            .clip(RoundedCornerShape(9.dp))
                            .background(Color(0xFF141820))
                            .border(1.dp, Color.White.copy(alpha = 0.22f), RoundedCornerShape(9.dp)),
                        contentAlignment = Alignment.Center
                    ) {
                        if (mapBitmap != null) {
                            Image(
                                bitmap = mapBitmap,
                                contentDescription = activeMapStyle.displayName,
                                contentScale = ContentScale.Crop,
                                modifier = Modifier.fillMaxSize()
                            )
                        } else {
                            Icon(
                                imageVector = Icons.Rounded.LocationOn,
                                contentDescription = null,
                                tint = ZioColors.PrimaryYellow,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                        Box(
                            modifier = Modifier
                                .align(Alignment.TopEnd)
                                .padding(3.dp)
                                .size(14.dp)
                                .clip(CircleShape)
                                .background(Color(0xB3090909)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Explore,
                                contentDescription = null,
                                tint = ZioColors.PrimaryYellow,
                                modifier = Modifier.size(10.dp)
                            )
                        }
                    }
                }

                if (tsConfig.showAccentBar) {
                    Box(
                        modifier = Modifier
                            .width(2.5.dp)
                            .height(46.dp)
                            .clip(RoundedCornerShape(2.dp))
                            .background(ZioColors.PrimaryYellow)
                    )
                }

                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    val dateLabel = if (tsConfig.showDayOfWeek) {
                        if (tsConfig.showSeconds) tr("Kamis, 25 Des 2026  14:30:12 WIB", "Thursday, 25 Dec 2026  14:30:12")
                        else tr("Kamis, 25 Des 2026  14:30 WIB", "Thursday, 25 Dec 2026  14:30")
                    } else {
                        tr("25 Des 2026  14:30:12 WIB", "25 Dec 2026  14:30:12")
                    }
                    Text(
                        text = dateLabel,
                        style = if (isMono) ZioTextStyles.MonoData.copy(fontSize = 11.5.sp)
                        else MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold, fontSize = 12.sp),
                        color = if (isYellowHeadline) ZioColors.PrimaryYellow else Color.White,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = location?.formattedAddressLine() ?: "Jl. Sudirman, Jakarta Pusat",
                        style = MaterialTheme.typography.bodySmall.copy(fontSize = 10.5.sp),
                        color = ZioColors.TextSecondary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        if (tsConfig.showWeather) {
                            Icon(Icons.Rounded.Thermostat, contentDescription = null, tint = ZioColors.PrimaryYellow, modifier = Modifier.size(11.dp))
                            Icon(Icons.Rounded.WbSunny, contentDescription = null, tint = Color.White, modifier = Modifier.size(11.dp))
                            Text(
                                text = "${location?.temperatureCelsius ?: 29}°C ${location?.weatherLabel ?: tr("Cerah", "Clear")}",
                                style = ZioTextStyles.MonoBadge,
                                color = Color(0xFFE5E7EB),
                                maxLines = 1
                            )
                        }
                        if (tsConfig.showCoordinates) {
                            Text(
                                text = if (tsConfig.showWeather) "· -6.175, 106.827" else "-6.175392, 106.827153",
                                style = ZioTextStyles.MonoBadge,
                                color = ZioColors.TextTertiary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun StudioToolBentoCard(
    title: String,
    subtitle: String,
    badge: String,
    icon: ImageVector,
    highlighted: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(18.dp))
            .background(MaterialTheme.colorScheme.surface)
            .border(
                width = 1.dp,
                color = if (highlighted) ZioColors.PrimaryYellow.copy(alpha = 0.38f)
                else MaterialTheme.colorScheme.outlineVariant,
                shape = RoundedCornerShape(18.dp)
            )
            .clickable(onClick = onClick)
            .padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(38.dp)
                    .clip(RoundedCornerShape(11.dp))
                    .background(if (highlighted) ZioColors.YellowMuted else MaterialTheme.colorScheme.surfaceVariant),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = ZioColors.PrimaryYellow,
                    modifier = Modifier.size(20.dp)
                )
            }
            ZioStatusBadge(
                label = badge,
                tone = if (highlighted) BadgeTone.YELLOW else BadgeTone.NEUTRAL
            )
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Icon(
                imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                contentDescription = null,
                tint = ZioColors.TextTertiary,
                modifier = Modifier.size(18.dp)
            )
        }
    }
}

@Composable
private fun StudioSegmentTab(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(10.dp))
            .background(if (selected) ZioColors.PrimaryYellow else Color.Transparent)
            .clickable(onClick = onClick)
            .padding(vertical = 10.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelLarge.copy(
                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
            ),
            color = if (selected) ZioColors.OnPrimary else MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1
        )
    }
}

@Composable
private fun TemplateCompactTile(
    item: StudioTemplateItem,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(14.dp))
            .background(if (selected) Color(0xFF1F1C10) else MaterialTheme.colorScheme.surface)
            .border(
                width = if (selected) 1.5.dp else 1.dp,
                color = if (selected) ZioColors.PrimaryYellow else MaterialTheme.colorScheme.outlineVariant,
                shape = RoundedCornerShape(14.dp)
            )
            .clickable(onClick = onClick)
            .padding(horizontal = 10.dp, vertical = 12.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Box(
            modifier = Modifier
                .size(34.dp)
                .clip(RoundedCornerShape(10.dp))
                .background(if (selected) ZioColors.PrimaryYellow else MaterialTheme.colorScheme.surfaceVariant),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = item.icon,
                contentDescription = item.name,
                tint = if (selected) ZioColors.OnPrimary else ZioColors.PrimaryYellow,
                modifier = Modifier.size(18.dp)
            )
        }
        Text(
            text = item.name,
            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
            color = if (selected) ZioColors.PrimaryYellow else MaterialTheme.colorScheme.onSurface,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        Text(
            text = tr(item.tagId, item.tagEn),
            style = ZioTextStyles.MonoBadge.copy(fontSize = 9.sp),
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
private fun TextPresetCompactCard(
    preset: TextPresetItem,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(14.dp))
            .background(if (selected) Color(0xFF1F1C10) else MaterialTheme.colorScheme.surface)
            .border(
                width = if (selected) 1.5.dp else 1.dp,
                color = if (selected) ZioColors.PrimaryYellow else MaterialTheme.colorScheme.outlineVariant,
                shape = RoundedCornerShape(14.dp)
            )
            .clickable(onClick = onClick)
            .padding(12.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = Icons.Rounded.TextFields,
                contentDescription = null,
                tint = if (selected) ZioColors.PrimaryYellow else ZioColors.TextSecondary,
                modifier = Modifier.size(16.dp)
            )
            if (selected) {
                Icon(
                    imageVector = Icons.Rounded.CheckCircle,
                    contentDescription = "Aktif",
                    tint = ZioColors.PrimaryYellow,
                    modifier = Modifier.size(16.dp)
                )
            }
        }
        Text(
            text = preset.name,
            style = if (preset.mono) ZioTextStyles.MonoData.copy(fontWeight = FontWeight.Bold)
            else MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
            color = when {
                selected || preset.yellowTitle -> ZioColors.PrimaryYellow
                else -> MaterialTheme.colorScheme.onSurface
            },
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        Text(
            text = tr(preset.sampleStyleId, preset.sampleStyleEn),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
private fun MapStylePreviewCard(
    style: MapStyleId,
    selected: Boolean,
    previewBitmap: ImageBitmap?,
    onClick: () -> Unit
) {
    val (bgColor, blockColor, waterColor, minorRoadColor, majorRoadColor) = when (style) {
        MapStyleId.DARK_MAP -> Quint(Color(0xFF0D1117), Color(0xFF1E2532), Color(0xFF162C44), Color(0xFF374459), Color(0xFFF5C400))
        MapStyleId.LIGHT_MAP -> Quint(Color(0xFFF4F5F2), Color(0xFFE2E4DE), Color(0xFFBBD8EE), Color(0xFFFFFFFF), Color(0xFF94A3B8))
        MapStyleId.SATELLITE -> Quint(Color(0xFF13261E), Color(0xFF233A2E), Color(0xFF122B3B), Color(0x66FFFFFF), Color(0xFFF5C400))
        MapStyleId.TERRAIN -> Quint(Color(0xFF2B3126), Color(0xFF3E4636), Color(0xFF1E3A54), Color(0xFF747A67), Color(0xFFE2C98A))
        MapStyleId.STREET -> Quint(Color(0xFFF2EFE9), Color(0xFFDFDBD3), Color(0xFF9CC9EC), Color(0xFFFFFFFF), Color(0xFFF8B24B))
        MapStyleId.MINIMAL -> Quint(Color(0xFF141414), Color(0xFF1D1D21), Color(0xFF1E2229), Color(0xFF323236), Color(0xFF64646B))
        MapStyleId.NIGHT_GRID -> Quint(Color(0xFF090909), Color(0xFF151410), Color(0xFF12151C), Color(0xFF36301A), Color(0xFFF5C400))
    }

    Column(
        modifier = Modifier
            .width(152.dp)
            .clip(RoundedCornerShape(16.dp))
            .background(MaterialTheme.colorScheme.surface)
            .border(
                width = if (selected) 1.8.dp else 1.dp,
                color = if (selected) ZioColors.PrimaryYellow else MaterialTheme.colorScheme.outlineVariant,
                shape = RoundedCornerShape(16.dp)
            )
            .clickable(onClick = onClick)
            .padding(8.dp)
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(86.dp)
                .clip(RoundedCornerShape(11.dp))
                .background(bgColor),
            contentAlignment = Alignment.Center
        ) {
            if (previewBitmap != null) {
                Image(
                    bitmap = previewBitmap,
                    contentDescription = style.displayName,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
            } else {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val w = size.width
                    val h = size.height
                    val river = Path().apply {
                        moveTo(0f, h * 0.78f)
                        cubicTo(w * 0.35f, h * 0.62f, w * 0.65f, h * 0.92f, w, h * 0.70f)
                        lineTo(w, h)
                        lineTo(0f, h)
                        close()
                    }
                    drawPath(river, color = waterColor)

                    drawRect(blockColor, Offset(w * 0.08f, h * 0.14f), Size(w * 0.22f, h * 0.24f))
                    drawRect(blockColor, Offset(w * 0.38f, h * 0.12f), Size(w * 0.20f, h * 0.18f))
                    drawRect(blockColor, Offset(w * 0.68f, h * 0.16f), Size(w * 0.24f, h * 0.26f))
                    drawRect(blockColor, Offset(w * 0.14f, h * 0.48f), Size(w * 0.18f, h * 0.18f))
                    drawRect(blockColor, Offset(w * 0.56f, h * 0.46f), Size(w * 0.22f, h * 0.20f))

                    drawLine(minorRoadColor, Offset(0f, h * 0.42f), Offset(w, h * 0.38f), strokeWidth = 2.5f)
                    drawLine(minorRoadColor, Offset(w * 0.33f, 0f), Offset(w * 0.30f, h), strokeWidth = 2.5f)
                    drawLine(minorRoadColor, Offset(w * 0.64f, 0f), Offset(w * 0.72f, h), strokeWidth = 2.2f)

                    if (style == MapStyleId.TERRAIN) {
                        val contour = Path().apply {
                            moveTo(0f, h * 0.30f)
                            cubicTo(w * 0.3f, h * 0.12f, w * 0.7f, h * 0.52f, w, h * 0.26f)
                        }
                        drawPath(contour, color = majorRoadColor, style = Stroke(width = 3.2f))
                    } else {
                        drawLine(majorRoadColor, Offset(0f, h * 0.62f), Offset(w, h * 0.22f), strokeWidth = 4.2f)
                    }
                }
                Box(
                    modifier = Modifier
                        .size(24.dp)
                        .clip(CircleShape)
                        .background(ZioColors.PrimaryYellow.copy(alpha = 0.28f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Rounded.LocationOn,
                        contentDescription = null,
                        tint = ZioColors.PrimaryYellow,
                        modifier = Modifier.size(15.dp)
                    )
                }
            }

            if (selected) {
                Box(
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(6.dp)
                        .size(20.dp)
                        .clip(CircleShape)
                        .background(Color(0xDD09090B)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Rounded.CheckCircle,
                        contentDescription = "Aktif",
                        tint = ZioColors.PrimaryYellow,
                        modifier = Modifier.size(16.dp)
                    )
                }
            }
        }
        Spacer(modifier = Modifier.height(8.dp))
        Text(
            text = style.displayName,
            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
            color = if (selected) ZioColors.PrimaryYellow else MaterialTheme.colorScheme.onSurface,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        Text(
            text = localizedMapStyleSubtitle(style),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
private fun localizedMapStyleSubtitle(style: MapStyleId): String = when (style) {
    MapStyleId.DARK_MAP -> tr("Peta gelap premium", "Sleek dark map")
    MapStyleId.LIGHT_MAP -> tr("Peta terang minimalis", "Clean light map")
    MapStyleId.SATELLITE -> tr("Citra satelit detail", "Detailed satellite")
    MapStyleId.TERRAIN -> tr("Kontur & elevasi", "Contour & relief")
    MapStyleId.STREET -> tr("Detail jalan lengkap", "Detailed street map")
    MapStyleId.MINIMAL -> tr("Bersih fokus pada pin", "Minimal pin focus")
    MapStyleId.NIGHT_GRID -> tr("Gelap aksen kuning", "Dark yellow grid")
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ActivityBadgeStudioSection(
    tsConfig: TimestampOverlayConfig,
    onToggleEnabled: (Boolean) -> Unit,
    onSelectStyle: (ActivityBadgeStyle) -> Unit,
    onOpacityChange: (Float) -> Unit,
    onSelectLabel: (String) -> Unit,
    onSaveCustomLabel: (String) -> Unit,
    onDeleteCustomLabel: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    var customInput by remember { mutableStateOf("") }
    val appLang = LocalAppLanguage.current
    val presets = if (appLang == AppLanguage.EN) DEFAULT_ACTIVITY_LABELS_EN else DEFAULT_ACTIVITY_LABELS
    val previewLabel = tsConfig.activityLabel.ifBlank { tr("Absensi", "Attendance") }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(20.dp))
            .background(MaterialTheme.colorScheme.surface)
            .border(
                width = 1.dp,
                color = if (tsConfig.activityBadgeEnabled) ZioColors.PrimaryYellow.copy(alpha = 0.35f)
                else MaterialTheme.colorScheme.outlineVariant,
                shape = RoundedCornerShape(20.dp)
            )
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // Header + Master ON/OFF Switch
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.weight(1f)
            ) {
                Box(
                    modifier = Modifier
                        .size(40.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(if (tsConfig.activityBadgeEnabled) ZioColors.YellowMuted else MaterialTheme.colorScheme.surfaceVariant),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Rounded.BookmarkBorder,
                        contentDescription = null,
                        tint = ZioColors.PrimaryYellow,
                        modifier = Modifier.size(21.dp)
                    )
                }
                Column {
                    Text(
                        text = tr("Label Kegiatan & Laporan", "Activity & Report Badge"),
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = tr(
                            "5 model · transparansi · tersinkron ke kamera",
                            "5 models · opacity · synced with camera"
                        ),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
            Switch(
                checked = tsConfig.activityBadgeEnabled,
                onCheckedChange = onToggleEnabled,
                colors = SwitchDefaults.colors(
                    checkedThumbColor = ZioColors.OnPrimary,
                    checkedTrackColor = ZioColors.PrimaryYellow
                )
            )
        }

        if (tsConfig.activityBadgeEnabled) {
            // 5 Selectable Model Preview Cards (Horizontal Scroll with Live Badge Render!)
            Text(
                text = tr("PILIH MODEL TAMPILAN (5 MODEL)", "SELECT BADGE MODEL (5 STYLES)"),
                style = ZioTextStyles.MonoBadge,
                color = ZioColors.PrimaryYellow
            )
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                ActivityBadgeStyle.entries.forEach { model ->
                    val isSelected = tsConfig.activityBadgeStyle == model
                    Column(
                        modifier = Modifier
                            .width(178.dp)
                            .clip(RoundedCornerShape(14.dp))
                            .background(if (isSelected) Color(0xFF1F1C10) else MaterialTheme.colorScheme.surfaceVariant)
                            .border(
                                width = if (isSelected) 1.6.dp else 1.dp,
                                color = if (isSelected) ZioColors.PrimaryYellow else MaterialTheme.colorScheme.outlineVariant,
                                shape = RoundedCornerShape(14.dp)
                            )
                            .clickable { onSelectStyle(model) }
                            .padding(10.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        // Mini Photo Backdrop Showing Live Model Preview
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(54.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .background(
                                    Brush.linearGradient(
                                        colors = listOf(Color(0xFF28303D), Color(0xFF151820))
                                    )
                                )
                                .padding(horizontal = 8.dp),
                            contentAlignment = Alignment.CenterStart
                        ) {
                            ActivityPurposeBadgeView(
                                label = previewLabel,
                                timeText = "16:11",
                                style = model,
                                opacity = tsConfig.activityBadgeOpacity,
                                isLandscape = false
                            )
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = model.displayName,
                                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                color = if (isSelected) ZioColors.PrimaryYellow else MaterialTheme.colorScheme.onSurface,
                                maxLines = 1
                            )
                            if (isSelected) {
                                Icon(
                                    imageVector = Icons.Rounded.CheckCircle,
                                    contentDescription = tr("Aktif", "Active"),
                                    tint = ZioColors.PrimaryYellow,
                                    modifier = Modifier.size(15.dp)
                                )
                            }
                        }
                        Text(
                            text = tr(model.descId, model.descEn),
                            style = MaterialTheme.typography.bodySmall.copy(fontSize = 11.sp),
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }

            // Opacity / Transparency Slider
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = tr("TINGKAT TRANSPARANSI", "BADGE TRANSPARENCY"),
                        style = ZioTextStyles.MonoBadge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text(
                        text = "${(tsConfig.activityBadgeOpacity * 100).toInt()}%",
                        style = ZioTextStyles.MonoBadge.copy(fontWeight = FontWeight.Bold),
                        color = ZioColors.PrimaryYellow
                    )
                }
                Slider(
                    value = tsConfig.activityBadgeOpacity,
                    onValueChange = onOpacityChange,
                    valueRange = 0.35f..1.0f,
                    colors = SliderDefaults.colors(
                        thumbColor = ZioColors.PrimaryYellow,
                        activeTrackColor = ZioColors.PrimaryYellow,
                        inactiveTrackColor = MaterialTheme.colorScheme.surfaceVariant
                    )
                )
            }

            // Quick Label Chips
            Text(
                text = tr("LABEL CEPAT", "QUICK LABELS"),
                style = ZioTextStyles.MonoBadge,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(7.dp),
                verticalArrangement = Arrangement.spacedBy(7.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                presets.forEach { preset ->
                    val selected = tsConfig.activityLabel.equals(preset, ignoreCase = true)
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(9.dp))
                            .background(if (selected) ZioColors.PrimaryYellow else MaterialTheme.colorScheme.surfaceVariant)
                            .border(
                                1.dp,
                                if (selected) ZioColors.PrimaryYellow else MaterialTheme.colorScheme.outlineVariant,
                                RoundedCornerShape(9.dp)
                            )
                            .clickable { onSelectLabel(preset) }
                            .padding(horizontal = 11.dp, vertical = 6.dp)
                    ) {
                        Text(
                            text = preset,
                            style = MaterialTheme.typography.labelMedium.copy(
                                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
                            ),
                            color = if (selected) ZioColors.OnPrimary else MaterialTheme.colorScheme.onSurface
                        )
                    }
                }
            }

            // Saved Custom Labels
            if (tsConfig.savedCustomActivityLabels.isNotEmpty()) {
                Text(
                    text = tr("TERSIMPAN (CUSTOM)", "SAVED CUSTOM"),
                    style = ZioTextStyles.MonoBadge,
                    color = ZioColors.PrimaryYellow
                )
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(7.dp),
                    verticalArrangement = Arrangement.spacedBy(7.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    tsConfig.savedCustomActivityLabels.forEach { saved ->
                        val selected = tsConfig.activityLabel.equals(saved, ignoreCase = true)
                        Row(
                            modifier = Modifier
                                .clip(RoundedCornerShape(9.dp))
                                .background(if (selected) ZioColors.PrimaryYellow else Color(0xFF1F1D14))
                                .border(
                                    1.dp,
                                    if (selected) ZioColors.PrimaryYellow else ZioColors.PrimaryYellow.copy(alpha = 0.42f),
                                    RoundedCornerShape(9.dp)
                                )
                                .clickable { onSelectLabel(saved) }
                                .padding(start = 10.dp, end = 6.dp, top = 6.dp, bottom = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(5.dp)
                        ) {
                            Text(
                                text = saved,
                                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                color = if (selected) ZioColors.OnPrimary else ZioColors.PrimaryYellow
                            )
                            Icon(
                                imageVector = Icons.Rounded.Close,
                                contentDescription = tr("Hapus $saved", "Delete $saved"),
                                tint = if (selected) ZioColors.OnPrimary.copy(alpha = 0.75f) else ZioColors.TextSecondary,
                                modifier = Modifier
                                    .size(15.dp)
                                    .clip(CircleShape)
                                    .clickable { onDeleteCustomLabel(saved) }
                            )
                        }
                    }
                }
            }

            // Custom Label Input + Save
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedTextField(
                    value = customInput,
                    onValueChange = { if (it.length <= 24) customInput = it },
                    placeholder = {
                        Text(
                            tr("Ketik label sendiri (mis. Patroli, QC)", "Type custom label (e.g. Patrol, QC)"),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    },
                    singleLine = true,
                    modifier = Modifier.weight(1f),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = ZioColors.PrimaryYellow,
                        unfocusedBorderColor = MaterialTheme.colorScheme.outlineVariant
                    )
                )
                Box(
                    modifier = Modifier
                        .height(52.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(if (customInput.isNotBlank()) ZioColors.PrimaryYellow else MaterialTheme.colorScheme.surfaceVariant)
                        .clickable(enabled = customInput.isNotBlank()) {
                            onSaveCustomLabel(customInput)
                            customInput = ""
                        }
                        .padding(horizontal = 13.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Add,
                            contentDescription = tr("Simpan", "Save"),
                            tint = if (customInput.isNotBlank()) ZioColors.OnPrimary else MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(18.dp)
                        )
                        Text(
                            text = tr("Simpan", "Save"),
                            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                            color = if (customInput.isNotBlank()) ZioColors.OnPrimary else MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }
    }
}

private data class Quint<A, B, C, D, E>(val first: A, val second: B, val third: C, val fourth: D, val fifth: E)
