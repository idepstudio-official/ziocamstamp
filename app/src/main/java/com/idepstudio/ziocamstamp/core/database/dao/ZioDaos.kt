package com.idepstudio.ziocamstamp.core.database.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import com.idepstudio.ziocamstamp.core.database.entity.CaptureMetadataEntity
import com.idepstudio.ziocamstamp.core.database.entity.EditHistoryEntity
import com.idepstudio.ziocamstamp.core.database.entity.ExportJobEntity
import com.idepstudio.ziocamstamp.core.database.entity.LayerEntity
import com.idepstudio.ziocamstamp.core.database.entity.LogoAssetEntity
import com.idepstudio.ziocamstamp.core.database.entity.MediaAssetEntity
import com.idepstudio.ziocamstamp.core.database.entity.ProjectEntity
import com.idepstudio.ziocamstamp.core.database.entity.TemplateEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface MediaAssetDao {
    @Query("SELECT * FROM media_assets ORDER BY createdAt DESC")
    fun observeAll(): Flow<List<MediaAssetEntity>>

    @Query("SELECT * FROM media_assets WHERE sourceType = :sourceType ORDER BY createdAt DESC")
    fun observeBySourceType(sourceType: String): Flow<List<MediaAssetEntity>>

    @Query("SELECT * FROM media_assets WHERE isFavorite = 1 ORDER BY createdAt DESC")
    fun observeFavorites(): Flow<List<MediaAssetEntity>>

    @Query("SELECT COUNT(*) FROM media_assets")
    fun observeTotalCount(): Flow<Int>

    @Query("SELECT COALESCE(SUM(fileSizeBytes), 0) FROM media_assets")
    fun observeTotalSizeBytes(): Flow<Long>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(asset: MediaAssetEntity)

    @Query("UPDATE media_assets SET isFavorite = :isFavorite WHERE id = :id")
    suspend fun setFavorite(id: String, isFavorite: Boolean)

    @Query("DELETE FROM media_assets WHERE id = :id")
    suspend fun deleteById(id: String)
}

@Dao
interface CaptureMetadataDao {
    @Query("SELECT * FROM capture_metadata WHERE assetId = :assetId")
    suspend fun getByAssetId(assetId: String): CaptureMetadataEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(metadata: CaptureMetadataEntity)
}

@Dao
interface ProjectDao {
    @Query("SELECT * FROM projects ORDER BY updatedAt DESC")
    fun observeAll(): Flow<List<ProjectEntity>>

    @Query("SELECT COUNT(*) FROM projects")
    fun observeCount(): Flow<Int>

    @Query("SELECT * FROM projects WHERE id = :id")
    suspend fun getById(id: String): ProjectEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(project: ProjectEntity)

    @Query("DELETE FROM projects WHERE id = :id")
    suspend fun deleteById(id: String)
}

@Dao
interface LayerDao {
    @Query("SELECT * FROM layers WHERE projectId = :projectId ORDER BY zIndex ASC, id ASC")
    fun observeByProjectId(projectId: String): Flow<List<LayerEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAll(layers: List<LayerEntity>)

    @Query("DELETE FROM layers WHERE projectId = :projectId")
    suspend fun deleteByProjectId(projectId: String)
}

@Dao
interface TemplateDao {
    @Query("SELECT * FROM templates ORDER BY isBuiltIn DESC, name ASC")
    fun observeAll(): Flow<List<TemplateEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAll(templates: List<TemplateEntity>)

    @Query("DELETE FROM templates WHERE id = :id AND isBuiltIn = 0")
    suspend fun deleteCustomById(id: String)
}

@Dao
interface LogoAssetDao {
    @Query("SELECT * FROM logo_assets ORDER BY createdAt DESC")
    fun observeAll(): Flow<List<LogoAssetEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(logo: LogoAssetEntity)

    @Query("DELETE FROM logo_assets WHERE id = :id")
    suspend fun deleteById(id: String)
}

@Dao
interface EditHistoryDao {
    @Query("SELECT * FROM edit_history WHERE projectId = :projectId ORDER BY createdAt DESC")
    fun observeByProjectId(projectId: String): Flow<List<EditHistoryEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(entry: EditHistoryEntity)
}

@Dao
interface ExportJobDao {
    @Query("SELECT * FROM export_jobs ORDER BY createdAt DESC")
    fun observeAll(): Flow<List<ExportJobEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(job: ExportJobEntity)
}
