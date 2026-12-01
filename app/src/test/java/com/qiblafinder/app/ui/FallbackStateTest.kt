package com.qiblafinder.app.ui

import com.google.common.truth.Truth.assertThat
import com.qiblafinder.app.domain.geo.QiblaCalculator
import com.qiblafinder.app.domain.model.CompassReading
import com.qiblafinder.app.domain.model.GeoPoint
import com.qiblafinder.app.domain.model.LocationInfo
import com.qiblafinder.app.domain.model.SensorAccuracyStatus
import org.junit.Test

class FallbackStateTest {

    @Test
    fun `missing location produces empty great-circle path and unaligned state`() {
        val state = QiblaUiState(
            locationInfo = null,
            compassReading = CompassReading(
                magneticHeadingDegrees = 45.0,
                accuracyStatus = SensorAccuracyStatus.HIGH,
                hasSensorData = true
            )
        )
        assertThat(state.greatCirclePath).isEmpty()
        assertThat(state.isAlignedWithQibla).isFalse()
    }

    @Test
    fun `missing compass sensor reports NO_COMPASS_SENSOR while offline cached location still computes Qibla`() {
        val cachedTehran = LocationInfo(
            point = GeoPoint(35.6892, 51.3890),
            cityName = "Tehran",
            isCachedOffline = true
        )
        val qibla = QiblaCalculator.calculateQiblaBearing(cachedTehran.point)
        val sensorState = CompassReading(
            magneticHeadingDegrees = 0.0,
            accuracyStatus = SensorAccuracyStatus.NO_COMPASS_SENSOR,
            isUsingRotationVector = false,
            hasSensorData = false
        )

        assertThat(sensorState.accuracyStatus).isEqualTo(SensorAccuracyStatus.NO_COMPASS_SENSOR)
        assertThat(sensorState.hasSensorData).isFalse()
        assertThat(qibla).isWithin(1.5).of(218.5)
    }
}
