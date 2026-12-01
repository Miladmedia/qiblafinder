package com.qiblafinder.app.domain.geo

import com.google.common.truth.Truth.assertThat
import com.qiblafinder.app.domain.model.GeoPoint
import org.junit.Test

class QiblaCalculatorTest {

    @Test
    fun `qibla bearing from Tehran is south-southwest around 218 degrees`() {
        val tehran = GeoPoint(35.6892, 51.3890)
        val bearing = QiblaCalculator.calculateQiblaBearing(tehran)
        assertThat(bearing).isWithin(1.5).of(218.5)
    }

    @Test
    fun `qibla bearing from London is southeast around 119 degrees`() {
        val london = GeoPoint(51.5074, -0.1278)
        val bearing = QiblaCalculator.calculateQiblaBearing(london)
        assertThat(bearing).isWithin(1.5).of(119.0)
    }

    @Test
    fun `qibla bearing from New York is northeast around 58_5 degrees`() {
        val newYork = GeoPoint(40.7128, -74.0060)
        val bearing = QiblaCalculator.calculateQiblaBearing(newYork)
        assertThat(bearing).isWithin(1.5).of(58.5)
    }

    @Test
    fun `qibla bearing from Jakarta is west-northwest around 295 degrees`() {
        val jakarta = GeoPoint(-6.2088, 106.8456)
        val bearing = QiblaCalculator.calculateQiblaBearing(jakarta)
        assertThat(bearing).isWithin(1.5).of(295.1)
    }

    @Test
    fun `qibla bearing at exact Kaaba coordinates returns zero without NaN`() {
        val bearing = QiblaCalculator.calculateQiblaBearing(GeoPoint.KAABA)
        assertThat(bearing).isEqualTo(0.0)
    }

    @Test
    fun `shortestAngleDelta handles 359 to 0 degree wrap-around cleanly`() {
        assertThat(QiblaCalculator.shortestAngleDelta(359.0, 0.0)).isWithin(1e-6).of(1.0)
        assertThat(QiblaCalculator.shortestAngleDelta(359.0, 1.0)).isWithin(1e-6).of(2.0)
        assertThat(QiblaCalculator.shortestAngleDelta(1.0, 359.0)).isWithin(1e-6).of(-2.0)
        assertThat(QiblaCalculator.shortestAngleDelta(0.0, 359.0)).isWithin(1e-6).of(-1.0)
    }

    @Test
    fun `magneticToTrueNorth applies declination across 360 degree boundary`() {
        assertThat(QiblaCalculator.magneticToTrueNorth(358.0, 4.5f)).isWithin(1e-5).of(2.5)
        assertThat(QiblaCalculator.magneticToTrueNorth(2.0, -5.0f)).isWithin(1e-5).of(357.0)
    }

    @Test
    fun `great circle path from New York to Kaaba curves northward compared to linear midpoint`() {
        val newYork = GeoPoint(40.7128, -74.0060)
        val path = QiblaCalculator.generateGreatCirclePath(newYork, GeoPoint.KAABA, segments = 64)

        assertThat(path).hasSize(65)
        assertThat(path.first().latitude).isWithin(1e-4).of(newYork.latitude)
        assertThat(path.last().latitude).isWithin(1e-4).of(GeoPoint.KAABA.latitude)

        val midPoint = path[32]
        val linearMidLat = (newYork.latitude + GeoPoint.KAABA.latitude) / 2.0
        assertThat(midPoint.latitude).isGreaterThan(linearMidLat + 5.0)
    }
}
