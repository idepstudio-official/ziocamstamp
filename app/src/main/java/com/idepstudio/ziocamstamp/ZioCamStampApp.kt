package com.idepstudio.ziocamstamp

import android.app.Application
import dagger.hilt.android.HiltAndroidApp
import org.maplibre.android.MapLibre
import org.maplibre.android.WellKnownTileServer

@HiltAndroidApp
class ZioCamStampApp : Application() {
    override fun onCreate() {
        super.onCreate()
        runCatching {
            MapLibre.getInstance(this, null, WellKnownTileServer.MapLibre)
        }
    }
}
