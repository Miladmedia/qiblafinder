package com.qiblafinder.app

import android.app.Application
import org.maplibre.android.MapLibre

class QiblaFinderApp : Application() {
    override fun onCreate() {
        super.onCreate()
        MapLibre.getInstance(this)
    }
}
