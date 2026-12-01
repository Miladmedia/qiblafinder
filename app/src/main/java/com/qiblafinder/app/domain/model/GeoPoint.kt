package com.qiblafinder.app.domain.model

/**
 * Immutable geographic coordinate in decimal degrees.
 */
data class GeoPoint(
    val latitude: Double,
    val longitude: Double
) {
    companion object {
        /**
         * Exact coordinates of the Holy Kaaba in Masjid al-Haram, Mecca.
         * (21.422487° N, 39.826206° E)
         */
        val KAABA = GeoPoint(
            latitude = 21.422487,
            longitude = 39.826206
        )
    }
}
