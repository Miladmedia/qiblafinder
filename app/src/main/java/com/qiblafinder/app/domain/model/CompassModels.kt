package com.qiblafinder.app.domain.model

enum class MapOrientationMode {
    NORTH_UP,
    HEADING_UP
}

enum class AppLanguage(val code: String, val isRtl: Boolean) {
    FA("fa", true),
    EN("en", false)
}

enum class ThemeMode {
    SYSTEM,
    LIGHT,
    DARK
}

enum class SensorAccuracyStatus {
    HIGH,
    MEDIUM,
    LOW_NEEDS_CALIBRATION,
    UNRELIABLE,
    NO_COMPASS_SENSOR
}

data class CompassReading(
    val magneticHeadingDegrees: Double = 0.0,
    val accuracyStatus: SensorAccuracyStatus = SensorAccuracyStatus.HIGH,
    val isUsingRotationVector: Boolean = true,
    val hasSensorData: Boolean = false
)

data class LocationInfo(
    val point: GeoPoint,
    val altitudeMeters: Double = 0.0,
    val accuracyMeters: Float = 0f,
    val cityName: String? = null,
    val isCachedOffline: Boolean = false,
    val timestampMillis: Long = System.currentTimeMillis()
)
