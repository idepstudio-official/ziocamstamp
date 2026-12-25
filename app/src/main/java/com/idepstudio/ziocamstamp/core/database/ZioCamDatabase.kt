package com.idepstudio.ziocamstamp.core.database

import androidx.room.Database
import androidx.room.RoomDatabase
import com.idepstudio.ziocamstamp.core.database.dao.CaptureMetadataDao
import com.idepstudio.ziocamstamp.core.database.dao.EditHistoryDao
import com.idepstudio.ziocamstamp.core.database.dao.ExportJobDao
import com.idepstudio.ziocamstamp.core.database.dao.LayerDao
import com.idepstudio.ziocamstamp.core.database.dao.LogoAssetDao
import com.idepstudio.ziocamstamp.core.database.dao.MediaAssetDao
import com.idepstudio.ziocamstamp.core.database.dao.ProjectDao
import com.idepstudio.ziocamstamp.core.database.dao.TemplateDao
import com.idepstudio.ziocamstamp.core.database.entity.CaptureMetadataEntity
import com.idepstudio.ziocamstamp.core.database.entity.EditHistoryEntity
import com.idepstudio.ziocamstamp.core.database.entity.ExportJobEntity
import com.idepstudio.ziocamstamp.core.database.entity.LayerEntity
import com.idepstudio.ziocamstamp.core.database.entity.LogoAssetEntity
import com.idepstudio.ziocamstamp.core.database.entity.MediaAssetEntity
import com.idepstudio.ziocamstamp.core.database.entity.ProjectEntity
import com.idepstudio.ziocamstamp.core.database.entity.TemplateEntity

@Database(
    entities = [
        MediaAssetEntity::class,
        CaptureMetadataEntity::class,
        ProjectEntity::class,
        LayerEntity::class,
        TemplateEntity::class,
        LogoAssetEntity::class,
        EditHistoryEntity::class,
        ExportJobEntity::class
    ],
    version = 1,
    exportSchema = true
)
abstract class ZioCamDatabase : RoomDatabase() {
    abstract fun mediaAssetDao(): MediaAssetDao
    abstract fun captureMetadataDao(): CaptureMetadataDao
    abstract fun projectDao(): ProjectDao
    abstract fun layerDao(): LayerDao
    abstract fun templateDao(): TemplateDao
    abstract fun logoAssetDao(): LogoAssetDao
    abstract fun editHistoryDao(): EditHistoryDao
    abstract fun exportJobDao(): ExportJobDao

    companion object {
        const val DATABASE_NAME = "ziocamstamp.db"
    }
}
