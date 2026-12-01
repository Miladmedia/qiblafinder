package com.qiblafinder.app.domain.geo

import android.hardware.GeomagneticField
import com.qiblafinder.app.domain.model.GeoPoint

fun interface MagneticDeclinationProvider {
    fun getDeclinationDegrees(
        point: GeoPoint,
        altitudeMeters: Double,
        timestampMillis: Long
    ): Float
}

class AndroidMagneticDeclinationProvider : MagneticDeclinationProvider {
    override fun getDeclinationDegrees(
        point: GeoPoint,
        altitudeMeters: Double,
        timestampMillis: Long
    ): Float {
        return GeomagneticField(
            point.latitude.toFloat(),
            point.longitude.toFloat(),
            altitudeMeters.toFloat(),
            timestampMillis
        ).declination
    }
}
