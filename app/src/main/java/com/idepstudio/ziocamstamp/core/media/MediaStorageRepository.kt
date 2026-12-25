package com.idepstudio.ziocamstamp.core.media

import android.content.ContentValues
import android.content.Context
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import androidx.exifinterface.media.ExifInterface
import com.idepstudio.ziocamstamp.core.database.dao.CaptureMetadataDao
import com.idepstudio.ziocamstamp.core.database.dao.MediaAssetDao
import com.idepstudio.ziocamstamp.core.database.entity.CaptureMetadataEntity
import com.idepstudio.ziocamstamp.core.database.entity.MediaAssetEntity
import com.idepstudio.ziocamstamp.domain.model.CameraFilterOption
import com.idepstudio.ziocamstamp.domain.model.CameraLensFacing
import com.idepstudio.ziocamstamp.domain.model.LocationSnapshot
import com.idepstudio.ziocamstamp.domain.model.LogoOverlayConfig
import com.idepstudio.ziocamstamp.domain.model.MapOverlayConfig
import com.idepstudio.ziocamstamp.domain.model.TimestampOverlayConfig
import com.idepstudio.ziocamstamp.rendering.map.MapSnapshotEngine
import com.idepstudio.ziocamstamp.rendering.timestamp.StampedPhotoRenderer
import com.idepstudio.ziocamstamp.rendering.timestamp.TimestampFormatter
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.time.Instant
import java.time.ZoneId
import java.time.ZonedDateTime
import java.time.format.DateTimeFormatter
import java.util.Locale
import java.util.UUID
import javax.inject.Inject
import javax.inject.Singleton

data class SavedCaptureResult(
    val assetId: String,
    val uri: Uri,
    val width: Int,
    val height: Int,
    val fileSizeBytes: Long
)

/**
 * Handles photo capture persistence via MediaStore + Room indexing.
 * Default behavior: saves ONLY the authentic stamped photo to the user's Gallery.
 * Optionally saves a separate original copy if user explicitly enables `saveOriginalPhoto` in Settings.
 */
@Singleton
class MediaStorageRepository @Inject constructor(
    @ApplicationContext private val context: Context,
    private val mediaAssetDao: MediaAssetDao,
    private val captureMetadataDao: CaptureMetadataDao,
    private val stampedPhotoRenderer: StampedPhotoRenderer,
    private val mapSnapshotEngine: MapSnapshotEngine
) {
    fun createTempCaptureFile(): File {
        val dir = File(context.cacheDir, "camera_captures").apply { mkdirs() }
        return File(dir, "tmp_${System.currentTimeMillis()}.jpg")
    }

    suspend fun processAndSaveStampedCapture(
        tempRawFile: File,
        folderName: String,
        jpegQuality: Int,
        saveOriginalCopy: Boolean,
        mirrorHorizontal: Boolean,
        cameraId: String?,
        lensFacing: CameraLensFacing,
        timestampConfig: TimestampOverlayConfig,
        locationSnapshot: LocationSnapshot?,
        mapOverlayConfig: MapOverlayConfig? = null,
        logoOverlayConfig: LogoOverlayConfig? = null,
        targetAspectRatio: Float? = null,
        cameraFilter: CameraFilterOption = CameraFilterOption.NONE,
        locale: Locale = Locale.getDefault(),
        captureInstantUtc: Long = Instant.now().toEpochMilli()
    ): SavedCaptureResult = withContext(Dispatchers.IO) {
        val zoneId = ZoneId.systemDefault()
        val nowZoned = Instant.ofEpochMilli(captureInstantUtc).atZone(zoneId)
        val fileStamp = nowZoned.format(DateTimeFormatter.ofPattern("yyyyMMdd_HHmmss_SSS", Locale.US))

        try {
            var parentOriginalId: String? = null

            // Optional: save separate original ONLY when explicitly enabled in Settings
            if (saveOriginalCopy) {
                val origUri = insertMediaStoreImage(
                    displayName = "ZIO_ORIG_$fileStamp.jpg",
                    relativePath = "${Environment.DIRECTORY_PICTURES}/$folderName/Originals"
                )
                if (origUri != null) {
                    context.contentResolver.openOutputStream(origUri)?.use { out ->
                        tempRawFile.inputStream().use { input -> input.copyTo(out) }
                    }
                    val origId = UUID.randomUUID().toString()
                    parentOriginalId = origId
                    val (origW, origH) = readExifDimensions(tempRawFile)
                    mediaAssetDao.upsert(
                        MediaAssetEntity(
                            id = origId,
                            uri = origUri.toString(),
                            mediaType = "PHOTO",
                            sourceType = "ORIGINAL",
                            createdAt = captureInstantUtc,
                            width = origW,
                            height = origH,
                            fileSizeBytes = tempRawFile.length()
                        )
                    )
                }
            }

            // Always render and save the single clean Stamped photo to public Gallery
            val formattedBlock = TimestampFormatter.format(
                captureInstantUtc = captureInstantUtc,
                captureZoneId = zoneId,
                config = timestampConfig,
                location = locationSnapshot,
                locale = locale
            )

            val stampedUri = insertMediaStoreImage(
                displayName = "ZIO_$fileStamp.jpg",
                relativePath = "${Environment.DIRECTORY_PICTURES}/$folderName"
            ) ?: error("Gagal membuat entry MediaStore untuk foto")

            // Capture 2x crisp MapLibre static map card (square 340dp @ 2x = 680px)
            val mapCardBitmap = if (locationSnapshot != null && mapOverlayConfig != null && mapOverlayConfig.enabled) {
                mapSnapshotEngine.captureMapCard(
                    location = locationSnapshot,
                    config = mapOverlayConfig,
                    widthPx = 340,
                    heightPx = 340
                )
            } else {
                null
            }

            val renderedInfo = try {
                context.contentResolver.openOutputStream(stampedUri)?.use { out ->
                    stampedPhotoRenderer.renderAndCompress(
                        sourceFile = tempRawFile,
                        outputStream = out,
                        block = formattedBlock,
                        config = timestampConfig,
                        mirrorHorizontal = mirrorHorizontal,
                        jpegQuality = jpegQuality,
                        mapCardBitmap = mapCardBitmap,
                        logoConfig = logoOverlayConfig,
                        targetAspectRatio = targetAspectRatio,
                        cameraFilter = cameraFilter
                    )
                } ?: error("Gagal membuka output stream MediaStore")
            } finally {
                mapCardBitmap?.recycle()
            }

            val fileSize = runCatching {
                context.contentResolver.openAssetFileDescriptor(stampedUri, "r")?.use { it.length }
            }.getOrNull()?.coerceAtLeast(0L) ?: 0L

            val stampedAssetId = UUID.randomUUID().toString()
            val localDateTime = nowZoned.toLocalDateTime().toString()

            mediaAssetDao.upsert(
                MediaAssetEntity(
                    id = stampedAssetId,
                    uri = stampedUri.toString(),
                    mediaType = "PHOTO",
                    sourceType = "STAMPED",
                    createdAt = captureInstantUtc,
                    width = renderedInfo.width,
                    height = renderedInfo.height,
                    fileSizeBytes = fileSize,
                    parentAssetId = parentOriginalId
                )
            )

            captureMetadataDao.upsert(
                CaptureMetadataEntity(
                    assetId = stampedAssetId,
                    captureInstantUtc = captureInstantUtc,
                    captureZoneId = zoneId.id,
                    deviceLocalDateTime = localDateTime,
                    cameraId = cameraId,
                    lensFacing = lensFacing.name,
                    resolutionWidth = renderedInfo.width,
                    resolutionHeight = renderedInfo.height,
                    locationFixTimeUtc = locationSnapshot?.fixTimeUtc,
                    latitude = locationSnapshot?.latitude,
                    longitude = locationSnapshot?.longitude,
                    accuracyMeters = locationSnapshot?.accuracyMeters,
                    altitudeMeters = locationSnapshot?.altitudeMeters,
                    headingDegrees = locationSnapshot?.headingDegrees
                )
            )

            SavedCaptureResult(
                assetId = stampedAssetId,
                uri = stampedUri,
                width = renderedInfo.width,
                height = renderedInfo.height,
                fileSizeBytes = fileSize
            )
        } finally {
            runCatching { tempRawFile.delete() }
        }
    }

    /**
     * Historical Timestamp export: copies an existing gallery photo to a temp file,
     * renders the chosen Historical/Manual timestamp + logo, and saves as a NEW file in Gallery.
     * Original source photo is never overwritten.
     */
    suspend fun stampExistingPhoto(
        sourceUri: Uri,
        folderName: String,
        jpegQuality: Int,
        timestampConfig: TimestampOverlayConfig,
        logoOverlayConfig: LogoOverlayConfig? = null,
        locale: Locale = Locale.getDefault()
    ): SavedCaptureResult = withContext(Dispatchers.IO) {
        val tempFile = createTempCaptureFile()
        context.contentResolver.openInputStream(sourceUri)?.use { input ->
            tempFile.outputStream().use { output -> input.copyTo(output) }
        } ?: error("Gagal membaca foto dari galeri")

        processAndSaveStampedCapture(
            tempRawFile = tempFile,
            folderName = folderName,
            jpegQuality = jpegQuality,
            saveOriginalCopy = false,
            mirrorHorizontal = false,
            cameraId = null,
            lensFacing = CameraLensFacing.BACK,
            timestampConfig = timestampConfig,
            locationSnapshot = null,
            mapOverlayConfig = null,
            logoOverlayConfig = logoOverlayConfig,
            locale = locale
        )
    }

    private fun insertMediaStoreImage(displayName: String, relativePath: String): Uri? {
        val values = ContentValues().apply {
            put(MediaStore.MediaColumns.DISPLAY_NAME, displayName)
            put(MediaStore.MediaColumns.MIME_TYPE, "image/jpeg")
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                put(MediaStore.Images.Media.RELATIVE_PATH, relativePath)
            }
        }
        return context.contentResolver.insert(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, values)
    }

    private fun readExifDimensions(file: File): Pair<Int, Int> {
        return runCatching {
            val exif = ExifInterface(file.absolutePath)
            val w = exif.getAttributeInt(ExifInterface.TAG_IMAGE_WIDTH, 0)
            val h = exif.getAttributeInt(ExifInterface.TAG_IMAGE_LENGTH, 0)
            w to h
        }.getOrDefault(0 to 0)
    }

    suspend fun deleteAssetSafely(assetId: String, uriString: String) = withContext(Dispatchers.IO) {
        runCatching {
            val uri = Uri.parse(uriString)
            if (uri.scheme == "content") {
                context.contentResolver.delete(uri, null, null)
            } else if (uri.scheme == "file" && uri.path != null) {
                File(uri.path!!).delete()
            }
        }
        mediaAssetDao.deleteById(assetId)
    }
}
