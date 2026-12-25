package com.idepstudio.ziocamstamp.feature.settings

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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.AspectRatio
import androidx.compose.material.icons.rounded.CameraAlt
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.Explore
import androidx.compose.material.icons.rounded.FlipCameraAndroid
import androidx.compose.material.icons.rounded.Folder
import androidx.compose.material.icons.rounded.GpsFixed
import androidx.compose.material.icons.rounded.GridOn
import androidx.compose.material.icons.rounded.HighQuality
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Map
import androidx.compose.material.icons.rounded.MyLocation
import androidx.compose.material.icons.rounded.PrivacyTip
import androidx.compose.material.icons.rounded.RestartAlt
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.ScreenRotation
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.idepstudio.ziocamstamp.BuildConfig
import com.idepstudio.ziocamstamp.core.designsystem.components.BadgeTone
import com.idepstudio.ziocamstamp.core.designsystem.components.ZioCard
import com.idepstudio.ziocamstamp.core.designsystem.components.ZioSectionHeader
import com.idepstudio.ziocamstamp.core.designsystem.components.ZioSettingRow
import com.idepstudio.ziocamstamp.core.designsystem.components.ZioStatusBadge
import com.idepstudio.ziocamstamp.core.designsystem.components.ZioToggleSettingRow
import com.idepstudio.ziocamstamp.core.designsystem.theme.ZioColors
import com.idepstudio.ziocamstamp.core.designsystem.theme.ZioTextStyles
import com.idepstudio.ziocamstamp.core.i18n.tr
import com.idepstudio.ziocamstamp.domain.model.AppLanguage
import com.idepstudio.ziocamstamp.domain.model.ThemeMode

@Composable
fun SettingsScreen(
    onOpenPrivacyPolicy: () -> Unit,
    onOpenTermsOfService: () -> Unit,
    onOpenAttributions: () -> Unit,
    viewModel: SettingsViewModel = hiltViewModel()
) {
    val prefs by viewModel.preferences.collectAsStateWithLifecycle()

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
        contentPadding = PaddingValues(horizontal = 20.dp, vertical = 18.dp),
        verticalArrangement = Arrangement.spacedBy(18.dp)
    ) {
        // Header
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(
                        text = tr("Pengaturan", "Settings"),
                        style = MaterialTheme.typography.headlineMedium,
                        color = MaterialTheme.colorScheme.onBackground
                    )
                    Text(
                        text = tr(
                            "Konfigurasi kamera, timestamp, bahasa & privasi",
                            "Configure camera, timestamp, language & privacy"
                        ),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                ZioStatusBadge(label = "v${BuildConfig.VERSION_NAME}", tone = BadgeTone.YELLOW)
            }
        }

        // Camera Settings
        item {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                ZioSectionHeader(title = tr("Kamera", "Camera"))
                ZioCard(contentPadding = PaddingValues(vertical = 4.dp)) {
                    ZioToggleSettingRow(
                        title = tr("Simpan Foto Original", "Save Original Photo"),
                        subtitle = tr(
                            "Simpan foto asli tanpa overlay sebagai file terpisah",
                            "Save clean original photo separately without overlays"
                        ),
                        icon = Icons.Rounded.CameraAlt,
                        checked = prefs.saveOriginalPhoto,
                        onCheckedChange = viewModel::setSaveOriginalPhoto
                    )
                    SettingsDivider()
                    ZioSettingRow(
                        title = tr("Rasio Aspek Default", "Default Aspect Ratio"),
                        subtitle = tr(
                            "Ketuk untuk mengubah rasio tangkapan default",
                            "Tap to change the default capture aspect ratio"
                        ),
                        icon = Icons.Rounded.AspectRatio,
                        valueText = prefs.defaultAspectRatio.label,
                        onClick = { viewModel.cycleAspectRatio(prefs.defaultAspectRatio) }
                    )
                    SettingsDivider()
                    ZioToggleSettingRow(
                        title = tr("Cermin Selfie", "Mirror Selfie"),
                        subtitle = tr(
                            "Balik hasil foto kamera depan seperti cermin",
                            "Flip front camera photos horizontally like a mirror"
                        ),
                        icon = Icons.Rounded.FlipCameraAndroid,
                        checked = prefs.mirrorSelfie,
                        onCheckedChange = viewModel::setMirrorSelfie
                    )
                    SettingsDivider()
                    ZioToggleSettingRow(
                        title = tr("Tombol Volume Shutter", "Volume Shutter"),
                        subtitle = tr(
                            "Gunakan tombol volume untuk mengambil foto",
                            "Use physical volume buttons to capture photos"
                        ),
                        icon = Icons.AutoMirrored.Rounded.VolumeUp,
                        checked = prefs.volumeShutter,
                        onCheckedChange = viewModel::setVolumeShutter
                    )
                    SettingsDivider()
                    ZioToggleSettingRow(
                        title = tr("Garis Grid 3×3", "Rule of Thirds Grid"),
                        subtitle = tr(
                            "Tampilkan garis bantu komposisi pada viewfinder",
                            "Show composition guidelines on the viewfinder"
                        ),
                        icon = Icons.Rounded.GridOn,
                        checked = prefs.showGrid,
                        onCheckedChange = viewModel::setShowGrid
                    )
                    SettingsDivider()
                    ZioToggleSettingRow(
                        title = tr("Indikator Level Horizontal", "Horizontal Level"),
                        subtitle = tr(
                            "Indikator kemiringan perangkat saat memotret",
                            "Show device tilt level indicator while shooting"
                        ),
                        icon = Icons.Rounded.ScreenRotation,
                        checked = prefs.showLevelIndicator,
                        onCheckedChange = viewModel::setShowLevelIndicator
                    )
                }
            }
        }

        // Timestamp & Location Settings
        item {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                ZioSectionHeader(title = tr("Timestamp & Lokasi", "Timestamp & Location"))
                ZioCard(contentPadding = PaddingValues(vertical = 4.dp)) {
                    ZioToggleSettingRow(
                        title = tr("Format Jam 24-Jam", "24-Hour Time Format"),
                        subtitle = tr(
                            "Gunakan format 24 jam (HH:mm:ss) pada overlay",
                            "Use 24-hour clock format (HH:mm:ss) on overlays"
                        ),
                        icon = Icons.Rounded.Schedule,
                        checked = prefs.use24HourFormat,
                        onCheckedChange = viewModel::setUse24HourFormat
                    )
                    SettingsDivider()
                    ZioToggleSettingRow(
                        title = tr("Sertakan Lokasi GPS", "Include GPS Location"),
                        subtitle = tr(
                            "Sertakan koordinat & alamat jika izin lokasi aktif",
                            "Embed coordinates & address when location is permitted"
                        ),
                        icon = Icons.Rounded.GpsFixed,
                        checked = prefs.includeLocationInOverlay,
                        onCheckedChange = viewModel::setIncludeLocation
                    )
                    SettingsDivider()
                    ZioSettingRow(
                        title = tr("Format Koordinat", "Coordinate Format"),
                        subtitle = tr(
                            "Ketuk untuk beralih antara Decimal dan DMS",
                            "Tap to switch between Decimal and DMS degrees"
                        ),
                        icon = Icons.Rounded.MyLocation,
                        valueText = if (prefs.coordinateFormat.name == "DECIMAL") "DEC" else "DMS",
                        onClick = { viewModel.cycleCoordinateFormat(prefs.coordinateFormat) }
                    )
                    SettingsDivider()
                    ZioToggleSettingRow(
                        title = tr("Arah Kompas", "Compass Heading"),
                        subtitle = tr(
                            "Tampilkan arah kompas & sorot kamera bila sensor tersedia",
                            "Show compass heading & camera direction cone when supported"
                        ),
                        icon = Icons.Rounded.Explore,
                        checked = prefs.showCompassHeading,
                        onCheckedChange = viewModel::setShowCompass
                    )
                }
            }
        }

        // Storage Settings
        item {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                ZioSectionHeader(title = tr("Penyimpanan & Ekspor", "Storage & Export"))
                ZioCard(contentPadding = PaddingValues(vertical = 4.dp)) {
                    ZioSettingRow(
                        title = tr("Kualitas Ekspor JPEG", "JPEG Export Quality"),
                        subtitle = tr(
                            "Ketuk untuk memilih kualitas (85 / 90 / 95 / 100%)",
                            "Tap to cycle output quality (85 / 90 / 95 / 100%)"
                        ),
                        icon = Icons.Rounded.HighQuality,
                        valueText = "${prefs.jpegQuality}%",
                        onClick = { viewModel.cycleJpegQuality(prefs.jpegQuality) }
                    )
                    SettingsDivider()
                    ZioSettingRow(
                        title = tr("Folder Penyimpanan", "Output Folder"),
                        subtitle = "Pictures/${prefs.folderName} (MediaStore)",
                        icon = Icons.Rounded.Folder,
                        valueText = tr("LOKAL", "LOCAL")
                    )
                }
            }
        }

        // Appearance & Language
        item {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                ZioSectionHeader(title = tr("Tampilan & Bahasa", "Appearance & Language"))
                ZioCard {
                    Text(
                        text = tr("Bahasa Aplikasi", "App Language"),
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        AppLanguage.entries.forEach { lang ->
                            val selected = prefs.language == lang
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(
                                        if (selected) ZioColors.PrimaryYellow
                                        else MaterialTheme.colorScheme.surfaceVariant
                                    )
                                    .border(
                                        1.dp,
                                        if (selected) ZioColors.PrimaryYellow else MaterialTheme.colorScheme.outlineVariant,
                                        RoundedCornerShape(12.dp)
                                    )
                                    .clickable { viewModel.setLanguage(lang) }
                                    .padding(vertical = 10.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = lang.displayName,
                                    style = MaterialTheme.typography.labelLarge.copy(
                                        fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
                                    ),
                                    color = if (selected) ZioColors.OnPrimary else MaterialTheme.colorScheme.onSurface
                                )
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(16.dp))
                    Text(
                        text = tr("Tema Aplikasi", "App Theme"),
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        ThemeMode.entries.forEach { mode ->
                            val selected = prefs.themeMode == mode
                            val modeLabel = when (mode) {
                                ThemeMode.DARK -> tr("Gelap", "Dark")
                                ThemeMode.LIGHT -> tr("Terang", "Light")
                                ThemeMode.SYSTEM -> tr("Sistem", "System")
                            }
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(
                                        if (selected) ZioColors.PrimaryYellow
                                        else MaterialTheme.colorScheme.surfaceVariant
                                    )
                                    .border(
                                        1.dp,
                                        if (selected) ZioColors.PrimaryYellow else MaterialTheme.colorScheme.outlineVariant,
                                        RoundedCornerShape(12.dp)
                                    )
                                    .clickable { viewModel.setThemeMode(mode) }
                                    .padding(vertical = 10.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = modeLabel,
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
        }

        // Privacy, Legal & About
        item {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                ZioSectionHeader(title = tr("Privasi, Legal & Tentang", "Privacy, Legal & About"))
                ZioCard(contentPadding = PaddingValues(vertical = 4.dp)) {
                    ZioSettingRow(
                        title = tr("Kebijakan Privasi", "Privacy Policy"),
                        subtitle = tr(
                            "Kebijakan privasi local-first & transparansi izin",
                            "Local-first privacy policy & permission transparency"
                        ),
                        icon = Icons.Rounded.PrivacyTip,
                        onClick = onOpenPrivacyPolicy
                    )
                    SettingsDivider()
                    ZioSettingRow(
                        title = tr("Ketentuan Layanan", "Terms of Service"),
                        subtitle = tr(
                            "Ketentuan penggunaan ZioCamStamp & integritas timestamp",
                            "ZioCamStamp terms of use & timestamp integrity"
                        ),
                        icon = Icons.Rounded.Description,
                        onClick = onOpenTermsOfService
                    )
                    SettingsDivider()
                    ZioSettingRow(
                        title = tr("Atribusi Peta & Open-Source", "Map & Open-Source Attributions"),
                        subtitle = "MapLibre, OpenFreeMap, OSM, AWS Open Data & NASA GIBS",
                        icon = Icons.Rounded.Map,
                        onClick = onOpenAttributions
                    )
                    SettingsDivider()
                    ZioSettingRow(
                        title = tr("Reset Pengaturan", "Reset Preferences"),
                        subtitle = tr(
                            "Kembalikan semua pengaturan ke nilai default",
                            "Restore all app settings to factory defaults"
                        ),
                        icon = Icons.Rounded.RestartAlt,
                        onClick = viewModel::resetPreferences
                    )
                    SettingsDivider()
                    ZioSettingRow(
                        title = tr("Pengembang", "Developer"),
                        subtitle = tr("IDEP Studio · Full Access", "IDEP Studio · Full Access"),
                        icon = Icons.Rounded.Info,
                        valueText = "v${BuildConfig.VERSION_NAME}"
                    )
                }
            }
        }

        item {
            Text(
                text = "ZioCamStamp by IDEP Studio · Local-First · No Ads · Full Access",
                style = ZioTextStyles.MonoBadge,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 8.dp)
            )
        }
    }
}

@Composable
private fun SettingsDivider() {
    HorizontalDivider(
        modifier = Modifier.padding(horizontal = 14.dp),
        thickness = 1.dp,
        color = MaterialTheme.colorScheme.outlineVariant
    )
}
