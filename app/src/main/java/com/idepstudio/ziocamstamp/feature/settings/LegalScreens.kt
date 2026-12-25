package com.idepstudio.ziocamstamp.feature.settings

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.idepstudio.ziocamstamp.R
import com.idepstudio.ziocamstamp.core.designsystem.components.BadgeTone
import com.idepstudio.ziocamstamp.core.designsystem.components.ZioCard
import com.idepstudio.ziocamstamp.core.designsystem.components.ZioStatusBadge
import com.idepstudio.ziocamstamp.core.designsystem.theme.ZioColors
import com.idepstudio.ziocamstamp.core.designsystem.theme.ZioTextStyles
import com.idepstudio.ziocamstamp.core.i18n.LocalAppLanguage
import com.idepstudio.ziocamstamp.core.i18n.tr
import com.idepstudio.ziocamstamp.domain.model.AppLanguage

private data class LegalSection(val title: String, val body: String)

@Composable
fun PrivacyPolicyScreen(onBack: () -> Unit) {
    val isEn = LocalAppLanguage.current == AppLanguage.EN
    LegalDocumentScreen(
        title = tr("Kebijakan Privasi", "Privacy Policy"),
        subtitle = "ZioCamStamp · IDEP Studio · ${tr("Berlaku 2026", "Effective 2026")}",
        badge = "LOCAL-FIRST",
        sections = if (isEn) {
            listOf(
                LegalSection(
                    "1. Privacy Commitment & Local-First Architecture",
                    "ZioCamStamp is developed by IDEP Studio with a strict local-first philosophy. The app requires no user account, contains no advertisements, includes no tracking SDKs, and never uploads your photos, videos, logos, or location history to external servers."
                ),
                LegalSection(
                    "2. Device Data & Permissions Used",
                    "• Camera (CAMERA): Used exclusively to display the live camera preview and capture documentation photos.\n" +
                        "• Location (ACCESS_FINE_LOCATION / ACCESS_COARSE_LOCATION): Optional. Used only when enabled to render GPS coordinates, accuracy, elevation, address, and the mini map overlay. You can still shoot and export without location permission.\n" +
                        "• Media & Storage: Used to save stamped and optional original photos locally (MediaStore), and to import custom logos or existing gallery photos that you explicitly choose via Android Photo Picker.\n" +
                        "• Internet (INTERNET): Used only to fetch open-source map tiles (OpenFreeMap, AWS Open Data Terrain, NASA GIBS), reverse geocoding, weather data, and app version checks."
                ),
                LegalSection(
                    "3. Local Storage & Metadata Integrity",
                    "• All settings, templates, labels, and preferences are stored locally on your device (Room Database & DataStore).\n" +
                        "• Original photos remain untouched. Stamped and exported files are always written as separate files.\n" +
                        "• ZioCamStamp does not silently falsify original capture EXIF data. In Manual/Historical Timestamp mode, capture time and displayed timestamp are stored separately."
                ),
                LegalSection(
                    "4. Third-Party Map Tile Services",
                    "When Map Studio loads map tiles, your device requests tiles directly from the selected map provider solely for the displayed area. IDEP Studio does not collect or retain your location history."
                ),
                LegalSection(
                    "5. Data Control & Deletion",
                    "You retain full control over your data. You can delete photos, reset app preferences in Settings, or clear all app data in Android system settings at any time."
                ),
                LegalSection(
                    "6. Developer Contact",
                    "If you have any questions regarding privacy or data security in ZioCamStamp, please contact IDEP Studio via our official developer support channels."
                )
            )
        } else {
            listOf(
                LegalSection(
                    "1. Komitmen Privasi & Arsitektur Local-First",
                    "ZioCamStamp dikembangkan oleh IDEP Studio dengan prinsip local-first. Aplikasi ini tidak mewajibkan pembuatan akun, tidak memiliki iklan, tidak menyertakan SDK pelacakan, dan tidak pernah mengunggah foto, video, logo, atau data lokasi Anda ke server kami secara diam-diam."
                ),
                LegalSection(
                    "2. Data & Izin Perangkat yang Digunakan",
                    "• Kamera (CAMERA): Digunakan semata-mata untuk menampilkan preview kamera dan mengambil foto dokumentasi.\n" +
                        "• Lokasi (ACCESS_FINE_LOCATION / ACCESS_COARSE_LOCATION): Bersifat opsional. Digunakan hanya ketika Anda mengaktifkannya untuk menampilkan koordinat GPS, akurasi, elevasi, alamat, serta peta lokasi pada overlay foto. Anda tetap dapat memotret dan mengekspor tanpa izin lokasi.\n" +
                        "• Media & Penyimpanan: Digunakan untuk menyimpan foto hasil stamped dan original ke penyimpanan perangkat (MediaStore), serta mengimpor logo atau foto lama yang Anda pilih secara eksplisit melalui Android Photo Picker.\n" +
                        "• Internet (INTERNET): Digunakan hanya untuk mengunduh map tiles dari provider peta open-source (OpenFreeMap, AWS Open Data Terrain, NASA GIBS), reverse geocoding, data cuaca, dan pengecekan versi aplikasi."
                ),
                LegalSection(
                    "3. Penyimpanan Lokal & Integritas Metadata",
                    "• Seluruh proyek, layer, template, dan preferensi disimpan secara lokal di perangkat Anda (Room Database & DataStore).\n" +
                        "• File foto original bersifat immutable (tidak pernah ditimpa). Hasil stamp dan edit selalu disimpan sebagai file baru.\n" +
                        "• ZioCamStamp tidak mengubah metadata EXIF asli secara diam-diam. Untuk mode Manual/Historical Timestamp, waktu capture asli dan waktu tampilan (display) disimpan secara terpisah."
                ),
                LegalSection(
                    "4. Layanan Pihak Ketiga (Map Tiles)",
                    "Saat Map Studio memuat ubin peta (map tiles), perangkat Anda melakukan permintaan jaringan langsung ke penyedia tile yang dipilih (seperti OpenFreeMap, AWS Open Data, atau NASA GIBS) hanya untuk area koordinat yang sedang ditampilkan. IDEP Studio tidak mengumpulkan atau menyimpan riwayat lokasi Anda."
                ),
                LegalSection(
                    "5. Kontrol & Penghapusan Data",
                    "Anda memiliki kendali penuh atas seluruh data Anda. Anda dapat menghapus proyek, foto hasil export, mereset preferensi di menu Pengaturan, atau menghapus seluruh data aplikasi melalui pengaturan sistem Android kapan saja."
                ),
                LegalSection(
                    "6. Kontak Pengembang",
                    "Jika Anda memiliki pertanyaan terkait privasi atau keamanan data pada ZioCamStamp, silakan hubungi tim IDEP Studio melalui saluran dukungan resmi pengembang."
                )
            )
        },
        onBack = onBack
    )
}

@Composable
fun TermsOfServiceScreen(onBack: () -> Unit) {
    val isEn = LocalAppLanguage.current == AppLanguage.EN
    LegalDocumentScreen(
        title = tr("Ketentuan Layanan", "Terms of Service"),
        subtitle = "ZioCamStamp · IDEP Studio · Version 1.0",
        badge = "FULL ACCESS",
        sections = if (isEn) {
            listOf(
                LegalSection(
                    "1. Application License & Full Access",
                    "ZioCamStamp is provided by IDEP Studio as a professional Full Access documentation camera for field work, construction, inspection, travel, and personal records. All core camera and studio features are unlocked with no recurring subscriptions and no advertisements."
                ),
                LegalSection(
                    "2. Timestamp Transparency & User Responsibility",
                    "• ZioCamStamp offers Live Timestamp, Manual Timestamp, and Historical Timestamp modes for flexible documentation and archiving.\n" +
                        "• This app is not a legal forensic certification tool. Clock and GPS accuracy depend on your device hardware, environment, and OS settings.\n" +
                        "• You are solely responsible for your use of Manual/Historical Timestamp features and must not use the app for document forgery or unlawful purposes."
                ),
                LegalSection(
                    "3. Content Ownership",
                    "All photos, logos, labels, and custom templates you capture or import remain 100% yours. IDEP Studio claims no ownership rights over user content."
                ),
                LegalSection(
                    "4. Map Attributions & Third-Party Availability",
                    "Map features rely on MapLibre and public/open-source map tile providers. Tile availability depends on internet connectivity and upstream providers."
                ),
                LegalSection(
                    "5. Hardware Limitations & Warranty",
                    "Advanced camera capabilities depend on your Android device's hardware support. The application is provided as-is with best-effort engineering for stability and local data integrity."
                )
            )
        } else {
            listOf(
                LegalSection(
                    "1. Lisensi & Akses Penuh Aplikasi",
                    "ZioCamStamp disediakan oleh IDEP Studio sebagai aplikasi kamera dokumentasi profesional berakses penuh (Full Access) untuk kebutuhan lapangan, konstruksi, inspeksi, perjalanan, dan dokumentasi pribadi. Seluruh fitur kamera dan studio terbuka sepenuhnya tanpa biaya langganan bulanan dan tanpa iklan."
                ),
                LegalSection(
                    "2. Transparansi Timestamp & Tanggung Jawab Pengguna",
                    "• ZioCamStamp menyediakan mode Live Timestamp, Manual Timestamp, dan Historical Timestamp untuk fleksibilitas dokumentasi dan pengarsipan.\n" +
                        "• Aplikasi ini bukan alat sertifikasi forensik hukum. Akurasi waktu perangkat dan sinyal GPS bergantung pada perangkat keras, kondisi lingkungan, dan konfigurasi sistem Anda.\n" +
                        "• Anda bertanggung jawab penuh atas penggunaan fitur Manual/Historical Timestamp dan dilarang menggunakan aplikasi untuk pemalsuan dokumen atau tindakan melanggar hukum."
                ),
                LegalSection(
                    "3. Kepemilikan Konten",
                    "Seluruh foto, logo, label, teks, dan template kustom yang Anda buat atau impor tetap sepenuhnya menjadi milik Anda. IDEP Studio tidak mengklaim hak apa pun atas konten pengguna."
                ),
                LegalSection(
                    "4. Atribusi Peta & Ketersediaan Layanan Pihak Ketiga",
                    "Fitur peta menggunakan MapLibre dan sumber data peta open-source/publik. Ketersediaan tile bergantung pada koneksi internet dan layanan penyedia tile."
                ),
                LegalSection(
                    "5. Batasan Jaminan",
                    "Kemampuan kamera lanjutan bergantung pada dukungan perangkat keras masing-masing perangkat Android. Aplikasi disediakan sebagaimana adanya (as-is) dengan upaya terbaik untuk stabilitas dan keamanan data lokal."
                )
            )
        },
        onBack = onBack
    )
}

@Composable
fun AttributionsScreen(onBack: () -> Unit) {
    val isEn = LocalAppLanguage.current == AppLanguage.EN
    LegalDocumentScreen(
        title = tr("Atribusi Peta & Open-Source", "Map & Open-Source Attributions"),
        subtitle = tr(
            "Lisensi renderer, data peta, dan pustaka open-source",
            "Map renderer, tile data, and open-source software licenses"
        ),
        badge = "LICENSES",
        sections = if (isEn) {
            listOf(
                LegalSection(
                    "MapLibre Native Android",
                    "Open-source map rendering engine licensed under BSD 3-Clause.\n© MapLibre Contributors."
                ),
                LegalSection(
                    "OpenFreeMap & OpenStreetMap (Vector Styles)",
                    "Used for Dark Map, Light Map, Street Map, Minimal Map, and Night Grid styles.\nAttribution: OpenFreeMap © OpenMapTiles Data from OpenStreetMap (ODbL)."
                ),
                LegalSection(
                    "AWS Open Data — Mapzen Terrain Tiles",
                    "Used for hillshade & elevation layers in the Terrain style.\nData source: Mapzen / AWS Open Data (USGS 3DEP, SRTM, GMTED2010, ETOPO1)."
                ),
                LegalSection(
                    "NASA GIBS (Satellite Regional Imagery)",
                    "Used as public satellite imagery layer.\nAttribution: Imagery provided by services from NASA's Global Imagery Browse Services (GIBS)."
                ),
                LegalSection(
                    "AndroidX, Kotlin & Jetpack Compose",
                    "Built with Kotlin, Jetpack Compose, CameraX, Room, DataStore, Navigation Compose, and Dagger Hilt under Apache License 2.0."
                )
            )
        } else {
            listOf(
                LegalSection(
                    "MapLibre Native Android",
                    "Map rendering engine open-source di bawah lisensi BSD 3-Clause.\n© MapLibre Contributors."
                ),
                LegalSection(
                    "OpenFreeMap & OpenStreetMap (Vector Styles)",
                    "Digunakan untuk style Dark Map, Light Map, Street Map, Minimal Map, dan Night Grid.\nAtribusi wajib: OpenFreeMap © OpenMapTiles Data from OpenStreetMap (ODbL)."
                ),
                LegalSection(
                    "AWS Open Data — Mapzen Terrain Tiles",
                    "Digunakan untuk layer hillshade & elevasi pada style Terrain.\nSumber data: Mapzen / AWS Open Data (USGS 3DEP, SRTM, GMTED2010, ETOPO1)."
                ),
                LegalSection(
                    "NASA GIBS (Satellite Regional Imagery)",
                    "Digunakan sebagai opsi citra satelit publik.\nAtribusi wajib: Imagery provided by services from NASA's Global Imagery Browse Services (GIBS)."
                ),
                LegalSection(
                    "AndroidX, Kotlin & Jetpack Compose",
                    "Dibangun menggunakan Kotlin, Jetpack Compose, CameraX, Room, DataStore, Navigation Compose, dan Dagger Hilt di bawah lisensi Apache 2.0."
                )
            )
        },
        onBack = onBack
    )
}

@Composable
private fun LegalDocumentScreen(
    title: String,
    subtitle: String,
    badge: String,
    sections: List<LegalSection>,
    onBack: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 12.dp),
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
                    text = title,
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                    color = MaterialTheme.colorScheme.onBackground
                )
                Text(
                    text = subtitle,
                    style = ZioTextStyles.MonoBadge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            ZioStatusBadge(label = badge, tone = BadgeTone.YELLOW)
        }

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(horizontal = 20.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                ZioCard(accentBorder = true) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 8.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Image(
                            painter = painterResource(id = R.drawable.idep_studio_logo),
                            contentDescription = "IDEP Studio Logo",
                            contentScale = ContentScale.Fit,
                            modifier = Modifier.size(width = 160.dp, height = 72.dp)
                        )
                        Text(
                            text = "ZioCamStamp · Official Legal Document",
                            style = ZioTextStyles.MonoBadge,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
            items(sections.size) { index ->
                val section = sections[index]
                ZioCard {
                    Text(
                        text = section.title,
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                        color = ZioColors.PrimaryYellow
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = section.body,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }
            }
            item { Spacer(modifier = Modifier.height(20.dp)) }
        }
    }
}
