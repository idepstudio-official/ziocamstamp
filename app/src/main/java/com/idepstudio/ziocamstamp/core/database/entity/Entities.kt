package com.idepstudio.ziocamstamp.core.database.entity

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(
    tableName = "media_assets",
    indices = [Index("parentAssetId"), Index("sourceType"), Index("createdAt")]
)
data class MediaAssetEntity(
    @PrimaryKey val id: String,
    val uri: String,
    val mediaType: String, // PHOTO, VIDEO
    val sourceType: String, // ORIGINAL, STAMPED, EDITED, IMPORTED
    val createdAt: Long,
    val width: Int,
    val height: Int,
    val fileSizeBytes: Long,
    val checksum: String? = null,
    val parentAssetId: String? = null,
    val isFavorite: Boolean = false
)

@Entity(
    tableName = "capture_metadata",
    foreignKeys = [
        ForeignKey(
            entity = MediaAssetEntity::class,
            parentColumns = ["id"],
            childColumns = ["assetId"],
            onDelete = ForeignKey.CASCADE
        )
    ]
)
data class CaptureMetadataEntity(
    @PrimaryKey val assetId: String,
    val captureInstantUtc: Long,
    val captureZoneId: String,
    val deviceLocalDateTime: String,
    val cameraId: String? = null,
    val lensFacing: String? = null,
    val resolutionWidth: Int,
    val resolutionHeight: Int,
    val locationFixTimeUtc: Long? = null,
    val latitude: Double? = null,
    val longitude: Double? = null,
    val accuracyMeters: Float? = null,
    val altitudeMeters: Double? = null,
    val headingDegrees: Float? = null
)

@Entity(
    tableName = "projects",
    indices = [Index("sourceAssetId"), Index("updatedAt")]
)
data class ProjectEntity(
    @PrimaryKey val id: String,
    val name: String,
    val sourceAssetId: String,
    val outputAssetId: String? = null,
    val templateId: String? = null,
    val timestampMode: String, // LIVE, MANUAL, HISTORICAL
    val displayInstantUtc: Long? = null,
    val displayZoneId: String? = null,
    val editedAtUtc: Long? = null,
    val createdAt: Long,
    val updatedAt: Long,
    val exportState: String // DRAFT, EXPORTED, FAILED
)

@Entity(
    tableName = "layers",
    foreignKeys = [
        ForeignKey(
            entity = ProjectEntity::class,
            parentColumns = ["id"],
            childColumns = ["projectId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index("projectId")]
)
data class LayerEntity(
    @PrimaryKey val id: String,
    val projectId: String,
    val type: String,
    val zIndex: Int,
    val visible: Boolean,
    val locked: Boolean,
    val normalizedX: Float,
    val normalizedY: Float,
    val normalizedWidth: Float,
    val normalizedHeight: Float,
    val rotationDegrees: Float,
    val opacity: Float,
    val payloadJson: String,
    val schemaVersion: Int = 1
)

@Entity(tableName = "templates")
data class TemplateEntity(
    @PrimaryKey val id: String,
    val name: String,
    val category: String,
    val isBuiltIn: Boolean,
    val version: Int = 1,
    val configurationJson: String,
    val createdAt: Long,
    val updatedAt: Long
)

@Entity(tableName = "logo_assets")
data class LogoAssetEntity(
    @PrimaryKey val id: String,
    val uri: String,
    val mimeType: String,
    val width: Int,
    val height: Int,
    val displayName: String,
    val createdAt: Long
)

@Entity(
    tableName = "edit_history",
    foreignKeys = [
        ForeignKey(
            entity = ProjectEntity::class,
            parentColumns = ["id"],
            childColumns = ["projectId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index("projectId")]
)
data class EditHistoryEntity(
    @PrimaryKey val id: String,
    val projectId: String,
    val actionType: String,
    val beforeStateJson: String,
    val afterStateJson: String,
    val createdAt: Long
)

@Entity(
    tableName = "export_jobs",
    indices = [Index("projectId"), Index("status")]
)
data class ExportJobEntity(
    @PrimaryKey val id: String,
    val projectId: String,
    val status: String, // QUEUED, RUNNING, SUCCEEDED, FAILED, CANCELLED
    val progressPercent: Int,
    val outputUri: String? = null,
    val errorCode: String? = null,
    val createdAt: Long,
    val completedAt: Long? = null
)
