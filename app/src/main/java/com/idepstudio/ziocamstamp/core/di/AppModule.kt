package com.idepstudio.ziocamstamp.core.di

import android.content.Context
import androidx.room.Room
import com.idepstudio.ziocamstamp.core.database.ZioCamDatabase
import com.idepstudio.ziocamstamp.core.database.dao.CaptureMetadataDao
import com.idepstudio.ziocamstamp.core.database.dao.EditHistoryDao
import com.idepstudio.ziocamstamp.core.database.dao.ExportJobDao
import com.idepstudio.ziocamstamp.core.database.dao.LayerDao
import com.idepstudio.ziocamstamp.core.database.dao.LogoAssetDao
import com.idepstudio.ziocamstamp.core.database.dao.MediaAssetDao
import com.idepstudio.ziocamstamp.core.database.dao.ProjectDao
import com.idepstudio.ziocamstamp.core.database.dao.TemplateDao
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
object AppModule {

    @Provides
    @Singleton
    fun provideDatabase(@ApplicationContext context: Context): ZioCamDatabase {
        return Room.databaseBuilder(
            context,
            ZioCamDatabase::class.java,
            ZioCamDatabase.DATABASE_NAME
        )
            .fallbackToDestructiveMigration()
            .build()
    }

    @Provides fun provideMediaAssetDao(db: ZioCamDatabase): MediaAssetDao = db.mediaAssetDao()
    @Provides fun provideCaptureMetadataDao(db: ZioCamDatabase): CaptureMetadataDao = db.captureMetadataDao()
    @Provides fun provideProjectDao(db: ZioCamDatabase): ProjectDao = db.projectDao()
    @Provides fun provideLayerDao(db: ZioCamDatabase): LayerDao = db.layerDao()
    @Provides fun provideTemplateDao(db: ZioCamDatabase): TemplateDao = db.templateDao()
    @Provides fun provideLogoAssetDao(db: ZioCamDatabase): LogoAssetDao = db.logoAssetDao()
    @Provides fun provideEditHistoryDao(db: ZioCamDatabase): EditHistoryDao = db.editHistoryDao()
    @Provides fun provideExportJobDao(db: ZioCamDatabase): ExportJobDao = db.exportJobDao()
}
