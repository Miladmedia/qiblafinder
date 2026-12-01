package com.qiblafinder.app.data.preferences

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.doublePreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.qiblafinder.app.domain.model.AppLanguage
import com.qiblafinder.app.domain.model.GeoPoint
import com.qiblafinder.app.domain.model.LocationInfo
import com.qiblafinder.app.domain.model.MapOrientationMode
import com.qiblafinder.app.domain.model.ThemeMode
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import java.util.Locale

private val Context.dataStore: DataStore<Preferences> by preferencesDataStore(name = "qibla_prefs")

data class UserPreferences(
    val language: AppLanguage,
    val themeMode: ThemeMode,
    val mapOrientationMode: MapOrientationMode,
    val cachedLocation: LocationInfo?
)

class UserPreferencesRepository(private val context: Context) {

    private object Keys {
        val LANGUAGE = stringPreferencesKey("language")
        val THEME_MODE = stringPreferencesKey("theme_mode")
        val MAP_MODE = stringPreferencesKey("map_mode")
        val CACHED_LAT = doublePreferencesKey("cached_lat")
        val CACHED_LON = doublePreferencesKey("cached_lon")
        val CACHED_ALT = doublePreferencesKey("cached_alt")
        val CACHED_CITY = stringPreferencesKey("cached_city")
        val CACHED_TIME = longPreferencesKey("cached_time")
    }

    val preferencesFlow: Flow<UserPreferences> = context.dataStore.data.map { prefs ->
        val defaultLang = if (Locale.getDefault().language == "fa") AppLanguage.FA else AppLanguage.EN
        val language = prefs[Keys.LANGUAGE]?.let { code ->
            AppLanguage.entries.firstOrNull { it.code == code }
        } ?: defaultLang

        val themeMode = prefs[Keys.THEME_MODE]?.let { name ->
            runCatching { ThemeMode.valueOf(name) }.getOrNull()
        } ?: ThemeMode.SYSTEM

        val mapMode = prefs[Keys.MAP_MODE]?.let { name ->
            runCatching { MapOrientationMode.valueOf(name) }.getOrNull()
        } ?: MapOrientationMode.NORTH_UP

        val lat = prefs[Keys.CACHED_LAT]
        val lon = prefs[Keys.CACHED_LON]
        val cachedLocation = if (lat != null && lon != null) {
            LocationInfo(
                point = GeoPoint(lat, lon),
                altitudeMeters = prefs[Keys.CACHED_ALT] ?: 0.0,
                accuracyMeters = 0f,
                cityName = prefs[Keys.CACHED_CITY],
                isCachedOffline = true,
                timestampMillis = prefs[Keys.CACHED_TIME] ?: System.currentTimeMillis()
            )
        } else {
            null
        }

        UserPreferences(
            language = language,
            themeMode = themeMode,
            mapOrientationMode = mapMode,
            cachedLocation = cachedLocation
        )
    }

    suspend fun setLanguage(language: AppLanguage) {
        context.dataStore.edit { it[Keys.LANGUAGE] = language.code }
    }

    suspend fun setThemeMode(mode: ThemeMode) {
        context.dataStore.edit { it[Keys.THEME_MODE] = mode.name }
    }

    suspend fun setMapOrientationMode(mode: MapOrientationMode) {
        context.dataStore.edit { it[Keys.MAP_MODE] = mode.name }
    }

    suspend fun saveCachedLocation(location: LocationInfo) {
        context.dataStore.edit { prefs ->
            prefs[Keys.CACHED_LAT] = location.point.latitude
            prefs[Keys.CACHED_LON] = location.point.longitude
            prefs[Keys.CACHED_ALT] = location.altitudeMeters
            prefs[Keys.CACHED_TIME] = location.timestampMillis
            if (!location.cityName.isNullOrBlank()) {
                prefs[Keys.CACHED_CITY] = location.cityName
            }
        }
    }
}
