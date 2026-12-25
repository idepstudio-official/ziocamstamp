package com.idepstudio.ziocamstamp.feature.home

import android.Manifest
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesomeMosaic
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.Brush
import androidx.compose.material.icons.rounded.CameraAlt
import androidx.compose.material.icons.rounded.GpsFixed
import androidx.compose.material.icons.rounded.GpsOff
import androidx.compose.material.icons.rounded.HistoryToggleOff
import androidx.compose.material.icons.rounded.Map
import androidx.compose.material.icons.rounded.PhotoLibrary
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Storage
import androidx.compose.material.icons.rounded.TextFields
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.idepstudio.ziocamstamp.core.designsystem.components.BadgeTone
import com.idepstudio.ziocamstamp.core.designsystem.components.ZioCard
import com.idepstudio.ziocamstamp.core.designsystem.components.ZioPrimaryButton
import com.idepstudio.ziocamstamp.core.designsystem.components.ZioSecondaryButton
import com.idepstudio.ziocamstamp.core.designsystem.components.ZioSectionHeader
import com.idepstudio.ziocamstamp.core.designsystem.components.ZioStatusBadge
import com.idepstudio.ziocamstamp.core.designsystem.theme.ZioColors
import com.idepstudio.ziocamstamp.core.designsystem.theme.ZioTextStyles
import com.idepstudio.ziocamstamp.core.i18n.currentAppLocale
import com.idepstudio.ziocamstamp.core.i18n.tr
import com.idepstudio.ziocamstamp.domain.model.AppLanguage
import com.idepstudio.ziocamstamp.domain.model.GpsFixState
import kotlinx.coroutines.delay
import java.time.ZonedDateTime
import java.time.format.DateTimeFormatter
import java.util.Locale

@Composable
fun HomeScreen(
    onOpenCamera: () -> Unit,
    onOpenStudio: () -> Unit,
    onOpenGallery: () -> Unit,
    onOpenSettings: () -> Unit,
    viewModel: HomeViewModel = hiltViewModel()
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()

    val locationPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions()
    ) {
        viewModel.refreshLocationPermissionState()
    }

    var now by remember { mutableStateOf(ZonedDateTime.now()) }
    LaunchedEffect(Unit) {
        while (true) {
            now = ZonedDateTime.now()
            delay(1_000L)
        }
    }

    val appLocale = currentAppLocale()
    val timePattern = if (uiState.preferences.use24HourFormat) "HH:mm:ss" else "hh:mm:ss a"
    val timeText = remember(now, timePattern, appLocale) {
        now.format(DateTimeFormatter.ofPattern(timePattern, appLocale))
    }
    val dateText = remember(now, appLocale) {
        now.format(DateTimeFormatter.ofPattern("EEEE, dd MMM yyyy", appLocale))
    }
    val zoneText = remember(now) { now.zone.id }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
        contentPadding = PaddingValues(horizontal = 20.dp, vertical = 18.dp),
        verticalArrangement = Arrangement.spacedBy(18.dp)
    ) {
        // Brand Header
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = "IDEP STUDIO",
                            style = ZioTextStyles.MonoBadge,
                            color = ZioColors.PrimaryYellow
                        )
                        ZioStatusBadge(
                            label = "FULL ACCESS",
                            tone = BadgeTone.SUCCESS,
                            showDot = true
                        )
                    }
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = buildAnnotatedString {
                            withStyle(SpanStyle(color = ZioColors.PrimaryYellow, fontWeight = FontWeight.ExtraBold)) {
                                append("Zio")
                            }
                            withStyle(SpanStyle(color = MaterialTheme.colorScheme.onBackground, fontWeight = FontWeight.Bold)) {
                                append("CamStamp")
                            }
                        },
                        style = MaterialTheme.typography.headlineMedium
                    )
                    Text(
                        text = tr(
                            "Abadikan Setiap Momen. Stempel Setiap Cerita.",
                            "Capture Every Moment. Stamp Every Story."
                        ),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    // Quick ID | EN Language Switcher right beside Settings gear
                    Row(
                        modifier = Modifier
                            .height(44.dp)
                            .clip(RoundedCornerShape(13.dp))
                            .background(MaterialTheme.colorScheme.surface)
                            .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(13.dp))
                            .padding(3.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        AppLanguage.entries.forEach { lang ->
                            val isSelected = uiState.preferences.language == lang
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(if (isSelected) ZioColors.PrimaryYellow else Color.Transparent)
                                    .clickable { viewModel.setLanguage(lang) }
                                    .padding(horizontal = 9.dp, vertical = 8.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = lang.name,
                                    style = ZioTextStyles.MonoBadge.copy(
                                        fontWeight = if (isSelected) FontWeight.ExtraBold else FontWeight.SemiBold,
                                        fontSize = 11.sp
                                    ),
                                    color = if (isSelected) ZioColors.OnPrimary else MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }

                    IconButton(
                        onClick = onOpenSettings,
                        modifier = Modifier
                            .size(44.dp)
                            .clip(RoundedCornerShape(13.dp))
                            .background(MaterialTheme.colorScheme.surface)
                            .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(13.dp))
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Settings,
                            contentDescription = tr("Pengaturan", "Settings"),
                            tint = MaterialTheme.colorScheme.onSurface
                        )
                    }
                }
            }
        }

        // Hero Camera Command Card
        item {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(22.dp))
                    .background(
                        Brush.linearGradient(
                            colors = listOf(
                                Color(0xFF1D1B12),
                                Color(0xFF141414),
                                Color(0xFF0E0E0E)
                            )
                        )
                    )
                    .border(
                        width = 1.dp,
                        color = ZioColors.PrimaryYellow.copy(alpha = 0.35f),
                        shape = RoundedCornerShape(22.dp)
                    )
                    .padding(20.dp)
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        ZioStatusBadge(
                            label = tr("Jam Aktif · $zoneText", "Live Clock · $zoneText"),
                            tone = BadgeTone.YELLOW,
                            showDot = true
                        )
                        Text(
                            text = uiState.preferences.activeTemplateName,
                            style = ZioTextStyles.MonoBadge,
                            color = ZioColors.TextSecondary
                        )
                    }

                    Column {
                        Text(
                            text = timeText,
                            style = ZioTextStyles.MonoTimestampLarge.copy(fontSize = 30.sp),
                            color = ZioColors.TextPrimary
                        )
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = dateText,
                            style = MaterialTheme.typography.bodyMedium,
                            color = ZioColors.TextSecondary
                        )
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        ZioPrimaryButton(
                            text = tr("Buka Kamera", "Open Camera"),
                            icon = Icons.Rounded.CameraAlt,
                            onClick = onOpenCamera,
                            modifier = Modifier.weight(1.35f)
                        )
                        ZioSecondaryButton(
                            text = tr("Cepat", "Quick"),
                            icon = Icons.Rounded.Bolt,
                            onClick = onOpenCamera,
                            modifier = Modifier.weight(0.85f)
                        )
                    }
                }
            }
        }

        // GPS & Location Status Card (Honest state, never faking fix)
        item {
            val gps = uiState.gpsStatus
            val (badgeLabel, badgeTone, icon, description) = when (gps.state) {
                GpsFixState.FIXED -> Quad(
                    tr("GPS Terkunci", "GPS Fixed"),
                    BadgeTone.SUCCESS,
                    Icons.Rounded.GpsFixed,
                    "${gps.placeLabel ?: tr("Koordinat siap", "Coordinates ready")} · ±${gps.accuracyMeters?.toInt() ?: 0}m"
                )
                GpsFixState.SEARCHING -> Quad(
                    tr("Mencari", "Searching"),
                    BadgeTone.YELLOW,
                    Icons.Rounded.GpsFixed,
                    tr("Mencari sinyal satelit GPS...", "Searching for GPS satellite signal...")
                )
                GpsFixState.NO_FIX -> Quad(
                    tr("Siap · Belum Terkunci", "Ready · No Fix"),
                    BadgeTone.NEUTRAL,
                    Icons.Rounded.GpsFixed,
                    tr(
                        "Izin lokasi aktif. Fix GPS akan diambil saat kamera dibuka.",
                        "Location permission active. GPS fix will lock when camera opens."
                    )
                )
                GpsFixState.PERMISSION_REQUIRED -> Quad(
                    tr("Lokasi Nonaktif", "Location Off"),
                    BadgeTone.DANGER,
                    Icons.Rounded.GpsOff,
                    tr(
                        "Izin lokasi belum aktif. Kamera tetap bisa dipakai tanpa GPS.",
                        "Location permission is off. Camera can still be used without GPS."
                    )
                )
            }

            ZioCard(elevated = false) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(38.dp)
                                .clip(RoundedCornerShape(11.dp))
                                .background(MaterialTheme.colorScheme.surfaceVariant),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = icon,
                                contentDescription = null,
                                tint = if (gps.state == GpsFixState.PERMISSION_REQUIRED) ZioColors.Danger else ZioColors.PrimaryYellow,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                        Column {
                            Text(
                                text = tr("GPS & Lokasi", "GPS & Location"),
                                style = MaterialTheme.typography.titleSmall,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Spacer(modifier = Modifier.height(2.dp))
                            ZioStatusBadge(label = badgeLabel, tone = badgeTone, showDot = true)
                        }
                    }

                    IconButton(
                        onClick = {
                            if (gps.state == GpsFixState.PERMISSION_REQUIRED) {
                                locationPermissionLauncher.launch(
                                    arrayOf(
                                        Manifest.permission.ACCESS_FINE_LOCATION,
                                        Manifest.permission.ACCESS_COARSE_LOCATION
                                    )
                                )
                            } else {
                                viewModel.refreshLocationPermissionState()
                            }
                        },
                        modifier = Modifier
                            .size(44.dp)
                            .clip(CircleShape)
                            .background(MaterialTheme.colorScheme.surfaceVariant)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Refresh,
                            contentDescription = tr("Segarkan GPS", "Refresh GPS"),
                            tint = ZioColors.PrimaryYellow,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
                Spacer(modifier = Modifier.height(10.dp))
                Text(
                    text = description,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        // Studio Quick Shortcuts
        item {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                ZioSectionHeader(
                    title = tr("Studio Kreatif", "Creative Studio"),
                    actionLabel = tr("Buka Studio", "Open Studio"),
                    onActionClick = onOpenStudio
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    StudioShortcutTile(
                        title = "Map Studio",
                        subtitle = uiState.preferences.activeMapStyle.displayName,
                        icon = Icons.Rounded.Map,
                        onClick = onOpenStudio,
                        modifier = Modifier.weight(1f)
                    )
                    StudioShortcutTile(
                        title = "Logo Studio",
                        subtitle = tr("Bebas Geser & Putar", "Free Drag & Drop"),
                        icon = Icons.Rounded.Brush,
                        onClick = onOpenStudio,
                        modifier = Modifier.weight(1f)
                    )
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    StudioShortcutTile(
                        title = tr("Teks & Label", "Text & Badges"),
                        subtitle = tr("5 Model · 8 Gaya", "5 Models · 8 Styles"),
                        icon = Icons.Rounded.TextFields,
                        onClick = onOpenStudio,
                        modifier = Modifier.weight(1f)
                    )
                    StudioShortcutTile(
                        title = tr("Waktu Manual", "Manual Time"),
                        subtitle = tr("Live & Historis", "Live & Historical"),
                        icon = Icons.Rounded.HistoryToggleOff,
                        onClick = onOpenStudio,
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }

        // Compact Stats & Storage Overview
        item {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                ZioSectionHeader(
                    title = tr("Ringkasan Dokumentasi", "Documentation Overview"),
                    actionLabel = tr("Galeri", "Gallery"),
                    onActionClick = onOpenGallery
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    StatMiniCard(
                        label = tr("Media Tersimpan", "Saved Media"),
                        value = "${uiState.storage.totalPhotos}",
                        hint = "${uiState.storage.projectCount} ${tr("proyek", "projects")}",
                        icon = Icons.Rounded.PhotoLibrary,
                        modifier = Modifier.weight(1f)
                    )
                    StatMiniCard(
                        label = tr("Penyimpanan", "Free Storage"),
                        value = formatBytesCompact(uiState.storage.availableDeviceBytes),
                        hint = "Folder: ${uiState.preferences.folderName}",
                        icon = Icons.Rounded.Storage,
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }

        // Recent Capture Card
        item {
            val hasPhotos = uiState.storage.totalPhotos > 0
            ZioCard(onClick = if (hasPhotos) onOpenGallery else onOpenCamera) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(56.dp)
                            .clip(RoundedCornerShape(14.dp))
                            .background(MaterialTheme.colorScheme.surfaceVariant)
                            .border(1.dp, MaterialTheme.colorScheme.outline, RoundedCornerShape(14.dp)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.AutoAwesomeMosaic,
                            contentDescription = null,
                            tint = ZioColors.PrimaryYellow,
                            modifier = Modifier.size(26.dp)
                        )
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = if (hasPhotos) {
                                tr(
                                    "${uiState.storage.totalPhotos} Foto Dokumentasi Tersimpan",
                                    "${uiState.storage.totalPhotos} Documentation Photos Saved"
                                )
                            } else {
                                tr("Belum ada foto dokumentasi", "No documentation photos yet")
                            },
                            style = MaterialTheme.typography.titleSmall,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = if (hasPhotos) {
                                tr(
                                    "Ketuk untuk membuka galeri dan kelola hasil foto bertimestamp Anda.",
                                    "Tap to open gallery and manage your timestamped photos."
                                )
                            } else {
                                tr(
                                    "Ambil foto pertama Anda dengan kualitas HD asli, peta modern & timestamp akurat.",
                                    "Capture your first photo in native HD quality with modern map & accurate timestamp."
                                )
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }

        item { Spacer(modifier = Modifier.height(12.dp)) }
    }
}

@Composable
private fun StudioShortcutTile(
    title: String,
    subtitle: String,
    icon: ImageVector,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    ZioCard(
        modifier = modifier,
        onClick = onClick,
        contentPadding = PaddingValues(14.dp)
    ) {
        Box(
            modifier = Modifier
                .size(38.dp)
                .clip(RoundedCornerShape(11.dp))
                .background(ZioColors.YellowMuted),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = ZioColors.PrimaryYellow,
                modifier = Modifier.size(20.dp)
            )
        }
        Spacer(modifier = Modifier.height(12.dp))
        Text(
            text = title,
            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
            color = MaterialTheme.colorScheme.onSurface
        )
        Spacer(modifier = Modifier.height(2.dp))
        Text(
            text = subtitle,
            style = ZioTextStyles.MonoBadge,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

@Composable
private fun StatMiniCard(
    label: String,
    value: String,
    hint: String,
    icon: ImageVector,
    modifier: Modifier = Modifier
) {
    ZioCard(
        modifier = modifier,
        elevated = false,
        contentPadding = PaddingValues(14.dp)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = ZioColors.PrimaryYellow,
                modifier = Modifier.size(16.dp)
            )
            Text(
                text = label,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        Spacer(modifier = Modifier.height(8.dp))
        Text(
            text = value,
            style = ZioTextStyles.MonoTimestampLarge,
            color = MaterialTheme.colorScheme.onSurface
        )
        Spacer(modifier = Modifier.height(2.dp))
        Text(
            text = hint,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

private data class Quad<A, B, C, D>(val first: A, val second: B, val third: C, val fourth: D)

private fun formatBytesCompact(bytes: Long): String {
    if (bytes <= 0L) return "—"
    val gb = bytes / (1024.0 * 1024.0 * 1024.0)
    return if (gb >= 1.0) {
        String.format(Locale.US, "%.1f GB", gb)
    } else {
        val mb = bytes / (1024.0 * 1024.0)
        String.format(Locale.US, "%.0f MB", mb)
    }
}
