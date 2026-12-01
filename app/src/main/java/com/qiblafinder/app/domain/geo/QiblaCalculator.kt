package com.qiblafinder.app.domain.geo

import com.qiblafinder.app.domain.model.GeoPoint
import kotlin.math.PI
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.sin
import kotlin.math.sqrt

/**
 * Pure geodesic & spherical trigonometry calculations for Qibla direction,
 * great-circle paths, and magnetic-to-true-north angle normalization.
 */
object QiblaCalculator {

    private const val EARTH_RADIUS_METERS = 6_371_000.0
    private const val DEG_TO_RAD = PI / 180.0
    private const val RAD_TO_DEG = 180.0 / PI

    /**
     * Calculates the initial great-circle bearing (forward azimuth) in degrees [0, 360)
     * from [from] to [target] (defaulting to the exact coordinates of the Kaaba).
     */
    fun calculateQiblaBearing(
        from: GeoPoint,
        target: GeoPoint = GeoPoint.KAABA
    ): Double {
        val lat1 = from.latitude * DEG_TO_RAD
        val lon1 = from.longitude * DEG_TO_RAD
        val lat2 = target.latitude * DEG_TO_RAD
        val lon2 = target.longitude * DEG_TO_RAD

        val dLon = lon2 - lon1
        if (kotlin.math.abs(lat2 - lat1) < 1e-9 && kotlin.math.abs(dLon) < 1e-9) {
            return 0.0
        }

        val y = sin(dLon) * cos(lat2)
        val x = cos(lat1) * sin(lat2) - sin(lat1) * cos(lat2) * cos(dLon)
        val initialBearingRad = atan2(y, x)
        return normalizeAngle(initialBearingRad * RAD_TO_DEG)
    }

    /**
     * Calculates the great-circle distance in meters using the Haversine formula.
     */
    fun calculateDistanceMeters(
        from: GeoPoint,
        to: GeoPoint = GeoPoint.KAABA
    ): Double {
        val lat1 = from.latitude * DEG_TO_RAD
        val lat2 = to.latitude * DEG_TO_RAD
        val dLat = (to.latitude - from.latitude) * DEG_TO_RAD
        val dLon = (to.longitude - from.longitude) * DEG_TO_RAD

        val a = sin(dLat / 2.0) * sin(dLat / 2.0) +
            cos(lat1) * cos(lat2) * sin(dLon / 2.0) * sin(dLon / 2.0)
        val c = 2.0 * atan2(sqrt(a), sqrt(1.0 - a))
        return EARTH_RADIUS_METERS * c
    }

    /**
     * Generates [segments] + 1 points along the spherical great-circle (geodesic)
     * path between [from] and [to], so map projections (like Web Mercator) render
     * the true shortest Earth-surface path rather than a distorted straight rhumb line.
     */
    fun generateGreatCirclePath(
        from: GeoPoint,
        to: GeoPoint = GeoPoint.KAABA,
        segments: Int = 64
    ): List<GeoPoint> {
        require(segments >= 1) { "segments must be >= 1" }

        val lat1 = from.latitude * DEG_TO_RAD
        val lon1 = from.longitude * DEG_TO_RAD
        val lat2 = to.latitude * DEG_TO_RAD
        val lon2 = to.longitude * DEG_TO_RAD

        // Central angle using Haversine for numerical stability at small distances
        val dLat = lat2 - lat1
        val dLon = lon2 - lon1
        val a = sin(dLat / 2.0) * sin(dLat / 2.0) +
            cos(lat1) * cos(lat2) * sin(dLon / 2.0) * sin(dLon / 2.0)
        val angularDistance = 2.0 * atan2(sqrt(a), sqrt(1.0 - a))

        if (angularDistance < 1e-7) {
            return listOf(from, to)
        }

        val sinDelta = sin(angularDistance)
        // Guard against near-antipodal singularity
        if (kotlin.math.abs(sinDelta) < 1e-9) {
            return listOf(from, to)
        }

        val points = ArrayList<GeoPoint>(segments + 1)
        for (i in 0..segments) {
            val f = i.toDouble() / segments.toDouble()
            val coeffA = sin((1.0 - f) * angularDistance) / sinDelta
            val coeffB = sin(f * angularDistance) / sinDelta

            val x = coeffA * cos(lat1) * cos(lon1) + coeffB * cos(lat2) * cos(lon2)
            val y = coeffA * cos(lat1) * sin(lon1) + coeffB * cos(lat2) * sin(lon2)
            val z = coeffA * sin(lat1) + coeffB * sin(lat2)

            val lat = atan2(z, sqrt(x * x + y * y)) * RAD_TO_DEG
            val lon = atan2(y, x) * RAD_TO_DEG
            points.add(GeoPoint(lat, lon))
        }
        return points
    }

    /**
     * Converts Magnetic North heading to True (Geographic) North heading
     * using magnetic declination (East positive, West negative).
     */
    fun magneticToTrueNorth(magneticHeadingDegrees: Double, declinationDegrees: Float): Double {
        return normalizeAngle(magneticHeadingDegrees + declinationDegrees.toDouble())
    }

    /**
     * Normalizes an angle in degrees to [0.0, 360.0).
     */
    fun normalizeAngle(degrees: Double): Double {
        val mod = degrees % 360.0
        return if (mod < 0.0) mod + 360.0 else mod
    }

    /**
     * Returns the signed shortest angular difference from [fromDegrees] to [toDegrees]
     * in the range [-180.0, 180.0).
     * Example: shortestAngleDelta(359.0, 1.0) == +2.0
     * Example: shortestAngleDelta(1.0, 359.0) == -2.0
     */
    fun shortestAngleDelta(fromDegrees: Double, toDegrees: Double): Double {
        val diff = normalizeAngle(toDegrees - fromDegrees)
        return if (diff >= 180.0) diff - 360.0 else diff
    }
}
