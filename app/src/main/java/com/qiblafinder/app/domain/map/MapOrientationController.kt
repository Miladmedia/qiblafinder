package com.qiblafinder.app.domain.map

import com.qiblafinder.app.domain.geo.QiblaCalculator
import com.qiblafinder.app.domain.model.MapOrientationMode

data class MapOrientationState(
    val mapCameraBearing: Double,
    val userHeadingIconRotation: Double,
    val compassDialRotation: Double,
    val qiblaRelativeToDevice: Double
)

/**
 * Pure orientation state calculator decoupled from Compose/MapLibre UI.
 */
object MapOrientationController {

    fun compute(
        mode: MapOrientationMode,
        deviceTrueHeading: Double,
        qiblaBearingTrueNorth: Double
    ): MapOrientationState {
        val normalizedHeading = QiblaCalculator.normalizeAngle(deviceTrueHeading)
        val normalizedQibla = QiblaCalculator.normalizeAngle(qiblaBearingTrueNorth)

        val mapBearing = when (mode) {
            MapOrientationMode.NORTH_UP -> 0.0
            MapOrientationMode.HEADING_UP -> normalizedHeading
        }

        // In NORTH_UP, user arrow rotates with heading; in HEADING_UP, map rotates so user arrow points up (0°)
        val userIconRotation = QiblaCalculator.normalizeAngle(normalizedHeading - mapBearing)

        // Compass dial rotates counter-clockwise by heading so "N" points toward real True North
        val dialRotation = QiblaCalculator.normalizeAngle(-normalizedHeading)

        // Signed shortest turn angle from device heading to Qibla in [-180, 180)
        val qiblaDelta = QiblaCalculator.shortestAngleDelta(normalizedHeading, normalizedQibla)

        return MapOrientationState(
            mapCameraBearing = mapBearing,
            userHeadingIconRotation = userIconRotation,
            compassDialRotation = dialRotation,
            qiblaRelativeToDevice = qiblaDelta
        )
    }

    /**
     * Low-pass circular interpolation across 359° <-> 0° without wrap-around jumps.
     */
    fun smoothAngle(currentDegrees: Double, targetDegrees: Double, alpha: Double): Double {
        val clampedAlpha = alpha.coerceIn(0.0, 1.0)
        val delta = QiblaCalculator.shortestAngleDelta(currentDegrees, targetDegrees)
        return QiblaCalculator.normalizeAngle(currentDegrees + delta * clampedAlpha)
    }
}
