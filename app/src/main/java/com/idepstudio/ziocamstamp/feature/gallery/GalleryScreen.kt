package com.idepstudio.ziocamstamp.feature.gallery

import android.Manifest
import android.content.ContentUris
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.provider.MediaStore
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.core.content.ContextCompat
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CameraAlt
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Collections
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.FavoriteBorder
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import coil.compose.AsyncImage
import com.idepstudio.ziocamstamp.core.database.dao.CaptureMetadataDao
import com.idepstudio.ziocamstamp.core.database.dao.MediaAssetDao
import com.idepstudio.ziocamstamp.core.database.entity.CaptureMetadataEntity
import com.idepstudio.ziocamstamp.core.database.entity.MediaAssetEntity
import com.idepstudio.ziocamstamp.core.designsystem.components.BadgeTone
import com.idepstudio.ziocamstamp.core.designsystem.components.ZioCard
import com.idepstudio.ziocamstamp.core.designsystem.components.ZioPrimaryButton
import com.idepstudio.ziocamstamp.core.designsystem.components.ZioStatusBadge
import com.idepstudio.ziocamstamp.core.designsystem.theme.ZioColors
import com.idepstudio.ziocamstamp.core.designsystem.theme.ZioTextStyles
import com.idepstudio.ziocamstamp.core.i18n.tr
import com.idepstudio.ziocamstamp.core.media.MediaStorageRepository
import com.idepstudio.ziocamstamp.domain.model.GalleryCategory
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.util.Locale
import javax.inject.Inject

@HiltViewModel
class GalleryViewModel @Inject constructor(
    @ApplicationContext private val context: Context,
    private val mediaAssetDao: MediaAssetDao,
    private val captureMetadataDao: CaptureMetadataDao,
    private val mediaStorageRepository: MediaStorageRepository
) : ViewModel() {

    private val deviceGalleryPhotos = MutableStateFlow<List<MediaAssetEntity>>(emptyList())

    val assets: StateFlow<List<MediaAssetEntity>> = combine(
        mediaAssetDao.observeAll(),
        deviceGalleryPhotos
    ) { roomAssets, phonePhotos ->
        val roomUris = roomAssets.map { it.uri }.toSet()
        val merged = roomAssets + phonePhotos.filterNot { it.uri in roomUris }
        merged.sortedByDescending { it.createdAt }
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = emptyList()
    )

    private val _selectedMetadata = MutableStateFlow<CaptureMetadataEntity?>(null)
    val selectedMetadata: StateFlow<CaptureMetadataEntity?> = _selectedMetadata.asStateFlow()

    fun syncDeviceGallery() = viewModelScope.launch {
        val loaded = withContext(Dispatchers.IO) {
            val result = mutableListOf<MediaAssetEntity>()
            val projection = arrayOf(
                MediaStore.Images.Media._ID,
                MediaStore.Images.Media.DISPLAY_NAME,
                MediaStore.Images.Media.DATE_ADDED,
                MediaStore.Images.Media.WIDTH,
                MediaStore.Images.Media.HEIGHT,
                MediaStore.Images.Media.SIZE
            )
            runCatching {
                context.contentResolver.query(
                    MediaStore.Images.Media.EXTERNAL_CONTENT_URI,
                    projection,
                    null,
                    null,
                    "${MediaStore.Images.Media.DATE_ADDED} DESC"
                )?.use { cursor ->
                    val idCol = cursor.getColumnIndexOrThrow(MediaStore.Images.Media._ID)
                    val nameCol = cursor.getColumnIndexOrThrow(MediaStore.Images.Media.DISPLAY_NAME)
                    val dateCol = cursor.getColumnIndexOrThrow(MediaStore.Images.Media.DATE_ADDED)
                    val widthCol = cursor.getColumnIndexOrThrow(MediaStore.Images.Media.WIDTH)
                    val heightCol = cursor.getColumnIndexOrThrow(MediaStore.Images.Media.HEIGHT)
                    val sizeCol = cursor.getColumnIndexOrThrow(MediaStore.Images.Media.SIZE)
                    var count = 0
                    while (cursor.moveToNext() && count < 120) {
                        val id = cursor.getLong(idCol)
                        val name = cursor.getString(nameCol) ?: ""
                        val uri = ContentUris.withAppendedId(
                            MediaStore.Images.Media.EXTERNAL_CONTENT_URI,
                            id
                        )
                        val isZioStamped = name.startsWith("ZIO_") && !name.startsWith("ZIO_ORIG_")
                        result += MediaAssetEntity(
                            id = "device_$id",
                            uri = uri.toString(),
                            mediaType = "PHOTO",
                            sourceType = if (isZioStamped) "STAMPED" else "DEVICE",
                            createdAt = cursor.getLong(dateCol) * 1000L,
                            width = cursor.getInt(widthCol),
                            height = cursor.getInt(heightCol),
                            fileSizeBytes = cursor.getLong(sizeCol)
                        )
                        count++
                    }
                }
            }
            result
        }
        deviceGalleryPhotos.value = loaded
    }

    fun loadMetadata(assetId: String) = viewModelScope.launch {
        _selectedMetadata.value = captureMetadataDao.getByAssetId(assetId)
    }

    fun toggleFavorite(asset: MediaAssetEntity) = viewModelScope.launch {
        if (asset.id.startsWith("device_")) {
            mediaAssetDao.upsert(asset.copy(isFavorite = !asset.isFavorite))
        } else {
            mediaAssetDao.setFavorite(asset.id, !asset.isFavorite)
        }
    }

    fun deleteAsset(asset: MediaAssetEntity) = viewModelScope.launch {
        mediaStorageRepository.deleteAssetSafely(asset.id, asset.uri)
        syncDeviceGallery()
    }

    fun deleteMultiple(targets: List<MediaAssetEntity>) = viewModelScope.launch {
        targets.forEach { asset ->
            mediaStorageRepository.deleteAssetSafely(asset.id, asset.uri)
        }
        syncDeviceGallery()
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun GalleryScreen(
    onOpenCamera: () -> Unit,
    viewModel: GalleryViewModel = hiltViewModel()
) {
    val context = LocalContext.current
    val galleryPermission = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
        Manifest.permission.READ_MEDIA_IMAGES
    } else {
        Manifest.permission.READ_EXTERNAL_STORAGE
    }

    var hasGalleryPermission by remember {
        mutableStateOf(
            ContextCompat.checkSelfPermission(context, galleryPermission) == PackageManager.PERMISSION_GRANTED
        )
    }

    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        hasGalleryPermission = granted
        if (granted) viewModel.syncDeviceGallery()
    }

    LaunchedEffect(hasGalleryPermission) {
        if (hasGalleryPermission) {
            viewModel.syncDeviceGallery()
        }
    }

    val allAssets by viewModel.assets.collectAsStateWithLifecycle()
    val selectedMetadata by viewModel.selectedMetadata.collectAsStateWithLifecycle()

    var selectedCategory by remember { mutableStateOf(GalleryCategory.ALL) }
    var previewAssetId by remember { mutableStateOf<String?>(null) }
    var showMetadataSheet by remember { mutableStateOf(false) }
    var confirmDeleteAsset by remember { mutableStateOf<MediaAssetEntity?>(null) }
    var selectedIds by remember { mutableStateOf<Set<String>>(emptySet()) }
    var confirmBatchDelete by remember { mutableStateOf(false) }
    val isSelectionMode = selectedIds.isNotEmpty()

    val activePreview = remember(allAssets, previewAssetId) {
        allAssets.firstOrNull { it.id == previewAssetId }
    }

    LaunchedEffect(previewAssetId) {
        if (previewAssetId != null) {
            viewModel.loadMetadata(previewAssetId!!)
        }
    }

    val filteredAssets = remember(allAssets, selectedCategory) {
        when (selectedCategory) {
            GalleryCategory.ALL -> allAssets
            GalleryCategory.TIMESTAMP -> allAssets.filter { it.sourceType == "STAMPED" }
            GalleryCategory.ORIGINAL -> allAssets.filter { it.sourceType == "ORIGINAL" }
            GalleryCategory.EDITED -> allAssets.filter { it.sourceType == "EDITED" }
            GalleryCategory.VIDEOS -> allAssets.filter { it.mediaType == "VIDEO" }
            GalleryCategory.FAVORITES -> allAssets.filter { it.isFavorite }
            GalleryCategory.PROJECTS -> allAssets.filter { it.parentAssetId != null }
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .padding(top = 18.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // Header (switches to Multi-Select contextual bar when photos are selected)
        if (isSelectionMode) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .background(ZioColors.Surface)
                    .border(1.dp, ZioColors.PrimaryYellow.copy(alpha = 0.5f), RoundedCornerShape(14.dp))
                    .padding(horizontal = 12.dp, vertical = 10.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    IconButton(
                        onClick = { selectedIds = emptySet() },
                        modifier = Modifier.size(32.dp)
                    ) {
                        Icon(Icons.Rounded.Close, contentDescription = tr("Batal", "Cancel"), tint = Color.White)
                    }
                    Text(
                        text = tr("${selectedIds.size} dipilih", "${selectedIds.size} selected"),
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                        color = ZioColors.PrimaryYellow
                    )
                }
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    TextButton(
                        onClick = {
                            selectedIds = if (selectedIds.size == filteredAssets.size) {
                                emptySet()
                            } else {
                                filteredAssets.map { it.id }.toSet()
                            }
                        }
                    ) {
                        Text(
                            text = if (selectedIds.size == filteredAssets.size) {
                                tr("Batal Semua", "Clear All")
                            } else {
                                tr("Pilih Semua", "Select All")
                            },
                            color = Color.White,
                            style = ZioTextStyles.MonoBadge
                        )
                    }
                    TextButton(onClick = { confirmBatchDelete = true }) {
                        Text(
                            text = tr("Hapus (${selectedIds.size})", "Delete (${selectedIds.size})"),
                            color = ZioColors.Danger,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }
        } else {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(
                        text = tr("Galeri", "Gallery"),
                        style = MaterialTheme.typography.headlineMedium,
                        color = MaterialTheme.colorScheme.onBackground
                    )
                    Text(
                        text = tr(
                            "Tekan lama foto untuk menandai & hapus sekaligus",
                            "Long-press photos to select & delete in batch"
                        ),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                ZioStatusBadge(
                    label = "${filteredAssets.size} ${tr("Item", "Items")}",
                    tone = if (filteredAssets.isNotEmpty()) BadgeTone.YELLOW else BadgeTone.NEUTRAL
                )
            }
        }

        // Category Filter Chips
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState())
                .padding(horizontal = 20.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            GalleryCategory.entries.forEach { category ->
                val selected = category == selectedCategory
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(12.dp))
                        .background(
                            if (selected) ZioColors.PrimaryYellow
                            else MaterialTheme.colorScheme.surface
                        )
                        .border(
                            width = 1.dp,
                            color = if (selected) ZioColors.PrimaryYellow else MaterialTheme.colorScheme.outlineVariant,
                            shape = RoundedCornerShape(12.dp)
                        )
                        .clickable { selectedCategory = category }
                        .padding(horizontal = 14.dp, vertical = 9.dp)
                ) {
                    Text(
                        text = localizedGalleryCategory(category),
                        style = MaterialTheme.typography.labelLarge.copy(
                            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
                        ),
                        color = if (selected) ZioColors.OnPrimary else MaterialTheme.colorScheme.onSurface
                    )
                }
            }
        }

        if (!hasGalleryPermission && filteredAssets.isEmpty()) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
                    .padding(horizontal = 20.dp, vertical = 8.dp),
                contentAlignment = Alignment.Center
            ) {
                ZioCard(
                    modifier = Modifier.fillMaxWidth(),
                    accentBorder = true,
                    contentPadding = PaddingValues(24.dp)
                ) {
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(64.dp)
                                .clip(CircleShape)
                                .background(ZioColors.YellowMuted),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Collections,
                                contentDescription = null,
                                tint = ZioColors.PrimaryYellow,
                                modifier = Modifier.size(30.dp)
                            )
                        }
                        Text(
                            text = tr("Izinkan Sinkronisasi Galeri Ponsel", "Allow Phone Gallery Sync"),
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurface,
                            textAlign = TextAlign.Center
                        )
                        Text(
                            text = tr(
                                "Berikan izin akses foto agar ZioCamStamp dapat menampilkan seluruh foto dari Galeri ponsel Anda secara otomatis.",
                                "Grant photo access so ZioCamStamp can automatically display photos from your device gallery."
                            ),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            textAlign = TextAlign.Center
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        ZioPrimaryButton(
                            text = tr("Izinkan Akses Galeri", "Allow Gallery Access"),
                            icon = Icons.Rounded.Collections,
                            onClick = { permissionLauncher.launch(galleryPermission) },
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }
            }
        } else if (filteredAssets.isEmpty()) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
                    .padding(horizontal = 20.dp, vertical = 8.dp),
                contentAlignment = Alignment.Center
            ) {
                ZioCard(
                    modifier = Modifier.fillMaxWidth(),
                    contentPadding = PaddingValues(24.dp)
                ) {
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(64.dp)
                                .clip(CircleShape)
                                .background(MaterialTheme.colorScheme.surfaceVariant),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Collections,
                                contentDescription = null,
                                tint = ZioColors.PrimaryYellow,
                                modifier = Modifier.size(30.dp)
                            )
                        }

                        val catLabel = localizedGalleryCategory(selectedCategory)
                        Text(
                            text = tr("Belum ada item di $catLabel", "No items in $catLabel yet"),
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurface,
                            textAlign = TextAlign.Center
                        )

                        Text(
                            text = tr(
                                "Foto yang diambil di ZioCamStamp langsung tersimpan bertimestamp siap pakai di Galeri.",
                                "Photos taken with ZioCamStamp are saved stamped and ready to share in your Gallery."
                            ),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            textAlign = TextAlign.Center
                        )

                        Spacer(modifier = Modifier.height(6.dp))

                        ZioPrimaryButton(
                            text = tr("Mulai Memotret", "Start Capturing"),
                            icon = Icons.Rounded.CameraAlt,
                            onClick = onOpenCamera,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }
            }
        } else {
            LazyVerticalGrid(
                columns = GridCells.Fixed(2),
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f),
                contentPadding = PaddingValues(horizontal = 18.dp, vertical = 6.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                items(filteredAssets, key = { it.id }) { asset ->
                    val isSelected = asset.id in selectedIds
                    Box(
                        modifier = Modifier
                            .aspectRatio(0.85f)
                            .clip(RoundedCornerShape(16.dp))
                            .background(MaterialTheme.colorScheme.surface)
                            .border(
                                width = if (isSelected) 2.5.dp else 1.dp,
                                color = if (isSelected) ZioColors.PrimaryYellow else Color.White.copy(alpha = 0.08f),
                                shape = RoundedCornerShape(16.dp)
                            )
                            .combinedClickable(
                                onClick = {
                                    if (isSelectionMode) {
                                        selectedIds = if (isSelected) selectedIds - asset.id else selectedIds + asset.id
                                    } else {
                                        previewAssetId = asset.id
                                        showMetadataSheet = false
                                    }
                                },
                                onLongClick = {
                                    selectedIds = if (isSelected) selectedIds - asset.id else selectedIds + asset.id
                                }
                            )
                    ) {
                        AsyncImage(
                            model = asset.uri,
                            contentDescription = asset.sourceType,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxSize()
                        )
                        // Subtle bottom gradient scrim for modern editorial card look
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(36.dp)
                                .align(Alignment.BottomCenter)
                                .background(
                                    androidx.compose.ui.graphics.Brush.verticalGradient(
                                        listOf(Color.Transparent, Color(0xCC09090B))
                                    )
                                )
                        )
                        if (isSelected) {
                            Box(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .background(Color(0x66000000))
                            )
                            Icon(
                                imageVector = Icons.Rounded.CheckCircle,
                                contentDescription = "Selected",
                                tint = ZioColors.PrimaryYellow,
                                modifier = Modifier
                                    .align(Alignment.TopStart)
                                    .padding(8.dp)
                                    .size(22.dp)
                            )
                        }
                        if (asset.isFavorite) {
                            Icon(
                                imageVector = Icons.Rounded.Favorite,
                                contentDescription = "Favorite",
                                tint = ZioColors.PrimaryYellow,
                                modifier = Modifier
                                    .align(Alignment.TopEnd)
                                    .padding(8.dp)
                                    .size(16.dp)
                            )
                        }
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .align(Alignment.BottomCenter)
                                .padding(horizontal = 8.dp, vertical = 6.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = if (asset.sourceType == "STAMPED") "STAMP" else asset.sourceType,
                                style = ZioTextStyles.MonoBadge,
                                color = if (asset.sourceType == "STAMPED") ZioColors.PrimaryYellow else Color.White
                            )
                            if (asset.width > 0 && asset.height > 0) {
                                Text(
                                    text = "${asset.width}×${asset.height}",
                                    style = ZioTextStyles.MonoBadge,
                                    color = Color.White.copy(alpha = 0.72f)
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    // Full-screen Photo Preview + Share / Favorite / Metadata / Delete Actions
    if (activePreview != null) {
        Dialog(
            onDismissRequest = { previewAssetId = null },
            properties = DialogProperties(usePlatformDefaultWidth = false)
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color.Black)
            ) {
                AsyncImage(
                    model = activePreview.uri,
                    contentDescription = "Photo preview",
                    contentScale = ContentScale.Fit,
                    modifier = Modifier.fillMaxSize()
                )

                // Top Bar
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .align(Alignment.TopCenter)
                        .background(Color(0xB8090909))
                        .padding(horizontal = 14.dp, vertical = 14.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    ZioStatusBadge(
                        label = "${activePreview.sourceType} · ${activePreview.width}×${activePreview.height}",
                        tone = BadgeTone.YELLOW
                    )
                    IconButton(onClick = { previewAssetId = null }) {
                        Icon(
                            imageVector = Icons.Rounded.Close,
                            contentDescription = "Close preview",
                            tint = Color.White
                        )
                    }
                }

                // Metadata Overlay Card (when Info toggled)
                if (showMetadataSheet) {
                    ZioCard(
                        modifier = Modifier
                            .fillMaxWidth()
                            .align(Alignment.BottomCenter)
                            .padding(start = 16.dp, end = 16.dp, bottom = 92.dp),
                        accentBorder = true
                    ) {
                        Text(
                            text = tr("METADATA FOTO", "PHOTO METADATA"),
                            style = ZioTextStyles.MonoBadge,
                            color = ZioColors.PrimaryYellow
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        MetadataRow(tr("Tipe Aset", "Asset Type"), activePreview.sourceType)
                        MetadataRow(tr("Resolusi", "Resolution"), "${activePreview.width} × ${activePreview.height} px")
                        MetadataRow(tr("Ukuran File", "File Size"), formatFileSize(activePreview.fileSizeBytes))
                        selectedMetadata?.let { meta ->
                            MetadataRow(tr("Waktu Capture", "Capture Time"), meta.deviceLocalDateTime.replace("T", " "))
                            MetadataRow(tr("Zona Waktu", "Timezone"), meta.captureZoneId)
                            meta.lensFacing?.let { MetadataRow(tr("Kamera", "Camera"), it) }
                            if (meta.latitude != null && meta.longitude != null) {
                                MetadataRow(
                                    tr("Koordinat GPS", "GPS Coordinates"),
                                    String.format(Locale.US, "%.6f, %.6f", meta.latitude, meta.longitude)
                                )
                            }
                            meta.accuracyMeters?.let {
                                MetadataRow(tr("Akurasi GPS", "GPS Accuracy"), "±${it.toInt()} m")
                            }
                            meta.altitudeMeters?.let {
                                MetadataRow(tr("Elevasi", "Altitude"), "${it.toInt()} m ASL")
                            }
                        }
                    }
                }

                // Bottom Action Deck: Share, Favorite, Metadata, Delete
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .align(Alignment.BottomCenter)
                        .background(Color(0xCC090909))
                        .padding(horizontal = 20.dp, vertical = 14.dp),
                    horizontalArrangement = Arrangement.SpaceEvenly,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    val shareChooserTitle = tr("Bagikan Foto ZioCamStamp", "Share ZioCamStamp Photo")
                    GalleryActionButton(
                        icon = Icons.Rounded.Share,
                        label = tr("Bagikan", "Share"),
                        onClick = {
                            val shareIntent = Intent(Intent.ACTION_SEND).apply {
                                type = "image/jpeg"
                                putExtra(Intent.EXTRA_STREAM, Uri.parse(activePreview.uri))
                                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                            }
                            context.startActivity(Intent.createChooser(shareIntent, shareChooserTitle))
                        }
                    )
                    GalleryActionButton(
                        icon = if (activePreview.isFavorite) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder,
                        label = tr("Favorit", "Favorite"),
                        tint = if (activePreview.isFavorite) ZioColors.PrimaryYellow else Color.White,
                        onClick = { viewModel.toggleFavorite(activePreview) }
                    )
                    GalleryActionButton(
                        icon = Icons.Rounded.Info,
                        label = "Info",
                        tint = if (showMetadataSheet) ZioColors.PrimaryYellow else Color.White,
                        onClick = { showMetadataSheet = !showMetadataSheet }
                    )
                    GalleryActionButton(
                        icon = Icons.Rounded.DeleteOutline,
                        label = tr("Hapus", "Delete"),
                        tint = ZioColors.Danger,
                        onClick = { confirmDeleteAsset = activePreview }
                    )
                }
            }
        }
    }

    // Batch Delete Confirmation Dialog
    if (confirmBatchDelete && selectedIds.isNotEmpty()) {
        val count = selectedIds.size
        AlertDialog(
            onDismissRequest = { confirmBatchDelete = false },
            containerColor = ZioColors.Surface,
            titleContentColor = Color.White,
            textContentColor = ZioColors.TextSecondary,
            title = { Text(tr("Hapus $count Foto Terpilih?", "Delete $count Selected Photos?")) },
            text = {
                Text(
                    tr(
                        "Semua $count foto yang ditandai akan dihapus dari Galeri perangkat dan daftar ZioCamStamp.",
                        "All $count selected photos will be deleted from your device gallery and ZioCamStamp."
                    )
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        val targets = filteredAssets.filter { it.id in selectedIds }
                        viewModel.deleteMultiple(targets)
                        selectedIds = emptySet()
                        confirmBatchDelete = false
                    }
                ) {
                    Text(tr("Hapus Semua", "Delete All"), color = ZioColors.Danger, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { confirmBatchDelete = false }) {
                    Text(tr("Batal", "Cancel"), color = Color.White)
                }
            }
        )
    }

    // Safe Delete Confirmation Dialog
    val pendingDelete = confirmDeleteAsset
    if (pendingDelete != null) {
        AlertDialog(
            onDismissRequest = { confirmDeleteAsset = null },
            containerColor = ZioColors.Surface,
            titleContentColor = Color.White,
            textContentColor = ZioColors.TextSecondary,
            title = { Text(tr("Hapus Foto ${pendingDelete.sourceType}?", "Delete ${pendingDelete.sourceType} Photo?")) },
            text = {
                Text(
                    tr(
                        "Foto ini (${pendingDelete.width}×${pendingDelete.height}) akan dihapus dari Galeri perangkat dan daftar ZioCamStamp.",
                        "This photo (${pendingDelete.width}×${pendingDelete.height}) will be deleted from your device gallery and ZioCamStamp."
                    )
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        viewModel.deleteAsset(pendingDelete)
                        confirmDeleteAsset = null
                        previewAssetId = null
                    }
                ) {
                    Text(tr("Hapus", "Delete"), color = ZioColors.Danger, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { confirmDeleteAsset = null }) {
                    Text(tr("Batal", "Cancel"), color = Color.White)
                }
            }
        )
    }
}

@Composable
private fun localizedGalleryCategory(category: GalleryCategory): String = when (category) {
    GalleryCategory.ALL -> tr("Semua", "All")
    GalleryCategory.TIMESTAMP -> "Timestamp"
    GalleryCategory.ORIGINAL -> "Original"
    GalleryCategory.EDITED -> tr("Diedit", "Edited")
    GalleryCategory.VIDEOS -> "Video"
    GalleryCategory.FAVORITES -> tr("Favorit", "Favorites")
    GalleryCategory.PROJECTS -> tr("Proyek", "Projects")
}

@Composable
private fun GalleryActionButton(
    icon: ImageVector,
    label: String,
    tint: Color = Color.White,
    onClick: () -> Unit
) {
    Column(
        modifier = Modifier
            .clip(RoundedCornerShape(12.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 6.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        Icon(imageVector = icon, contentDescription = label, tint = tint, modifier = Modifier.size(22.dp))
        Text(text = label, style = ZioTextStyles.MonoBadge, color = tint)
    }
}

@Composable
private fun MetadataRow(label: String, value: String) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 3.dp),
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(text = label, style = MaterialTheme.typography.bodySmall, color = ZioColors.TextSecondary)
        Text(text = value, style = ZioTextStyles.MonoBadge, color = Color.White)
    }
}

private fun formatFileSize(bytes: Long): String {
    if (bytes <= 0L) return "—"
    val mb = bytes / (1024.0 * 1024.0)
    return if (mb >= 1.0) {
        String.format(Locale.US, "%.2f MB", mb)
    } else {
        String.format(Locale.US, "%.0f KB", bytes / 1024.0)
    }
}
