package com.qiblafinder.app.ui

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.qiblafinder.app.data.location.LocationRepository
import com.qiblafinder.app.data.preferences.UserPreferencesRepository
import com.qiblafinder.app.data.sensor.CompassSensorManager
import com.qiblafinder.app.domain.geo.AndroidMagneticDeclinationProvider
import com.qiblafinder.app.domain.geo.MagneticDeclinationProvider
import com.qiblafinder.app.domain.geo.QiblaCalculator
import com.qiblafinder.app.domain.map.MapOrientationController
import com.qiblafinder.app.domain.map.MapOrientationState
import com.qiblafinder.app.domain.model.AppLanguage
import com.qiblafinder.app.domain.model.CompassReading
import com.qiblafinder.app.domain.model.GeoPoint
import com.qiblafinder.app.domain.model.LocationInfo
import com.qiblafinder.app.domain.model.MapOrientationMode
import com.qiblafinder.app.domain.model.SensorAccuracyStatus
import com.qiblafinder.app.domain.model.ThemeMode
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlin.math.abs

data class QiblaUiState(
    val language: AppLanguage = AppLanguage.FA,
    val themeMode: ThemeMode = ThemeMode.SYSTEM,
    val mapOrientationMode: MapOrientationMode = MapOrientationMode.NORTH_UP,
    val hasLocationPermission: Boolean = false,
    val permissionPermanentlyDenied: Boolean = false,
    val locationInfo: LocationInfo? = null,
    val isOnline: Boolean = true,
    val mapLoadFailed: Boolean = false,
    val isMapExpanded: Boolean = false,
    val compassReading: CompassReading = CompassReading(),
    val magneticDeclinationDegrees: Float = 0f,
    val deviceTrueHeading: Double = 0.0,
    val qiblaBearingTrueNorth: Double = 0.0,
    val distanceToKaabaMeters: Double = 0.0,
    val greatCirclePath: List<GeoPoint> = emptyList(),
    val orientationState: MapOrientationState = MapOrientationState(0.0, 0.0, 0.0, 0.0),
    val isAlignedWithQibla: Boolean = false
)

class QiblaViewModel(application: Application) : AndroidViewModel(application) {

    private val prefsRepo = UserPreferencesRepository(application)
    private val locationRepo = LocationRepository(application)
    private val sensorManager = CompassSensorManager(application)
    private val declinationProvider: MagneticDeclinationProvider = AndroidMagneticDeclinationProvider()

    private val hasLocationPermission = MutableStateFlow(false)
    private val permissionPermanentlyDenied = MutableStateFlow(false)
    private val liveLocation = MutableStateFlow<LocationInfo?>(null)
    private val resolvedCityName = MutableStateFlow<String?>(null)
    private val isMapExpanded = MutableStateFlow(false)
    private val mapLoadFailed = MutableStateFlow(false)

    private var locationJob: Job? = null
    private var lastGeocodedPoint: GeoPoint? = null
    private var lastGeocodedLang: AppLanguage? = null

    private val compassFlow = sensorManager.observeCompass()
    private val networkFlow = locationRepo.observeNetworkAvailability()

    val uiState: StateFlow<QiblaUiState> = combine(
        prefsRepo.preferencesFlow,
        compassFlow,
        liveLocation,
        resolvedCityName,
        networkFlow,
        hasLocationPermission,
        permissionPermanentlyDenied,
        isMapExpanded,
        mapLoadFailed
    ) { values ->
        val prefs = values[0] as com.qiblafinder.app.data.preferences.UserPreferences
        val compass = values[1] as CompassReading
        val liveLoc = values[2] as LocationInfo?
        val city = values[3] as String?
        val online = values[4] as Boolean
        val hasPerm = values[5] as Boolean
        val permDenied = values[6] as Boolean
        val expanded = values[7] as Boolean
        val mapError = values[8] as Boolean

        val activeLocation = (liveLoc ?: prefs.cachedLocation)?.let { loc ->
            val effectiveCity = city ?: loc.cityName
            loc.copy(cityName = effectiveCity)
        }

        val declination = if (activeLocation != null) {
            declinationProvider.getDeclinationDegrees(
                point = activeLocation.point,
                altitudeMeters = activeLocation.altitudeMeters,
                timestampMillis = System.currentTimeMillis()
            )
        } else {
            0f
        }

        val trueHeading = QiblaCalculator.magneticToTrueNorth(
            magneticHeadingDegrees = compass.magneticHeadingDegrees,
            declinationDegrees = declination
        )

        val qiblaBearing = activeLocation?.let {
            QiblaCalculator.calculateQiblaBearing(it.point)
        } ?: 0.0

        val distanceMeters = activeLocation?.let {
            QiblaCalculator.calculateDistanceMeters(it.point)
        } ?: 0.0

        val path = activeLocation?.let {
            QiblaCalculator.generateGreatCirclePath(it.point, GeoPoint.KAABA, segments = 64)
        } ?: emptyList()

        val orientationState = MapOrientationController.compute(
            mode = prefs.mapOrientationMode,
            deviceTrueHeading = trueHeading,
            qiblaBearingTrueNorth = qiblaBearing
        )

        val aligned = compass.hasSensorData &&
            compass.accuracyStatus != SensorAccuracyStatus.NO_COMPASS_SENSOR &&
            activeLocation != null &&
            abs(orientationState.qiblaRelativeToDevice) <= 3.0

        QiblaUiState(
            language = prefs.language,
            themeMode = prefs.themeMode,
            mapOrientationMode = prefs.mapOrientationMode,
            hasLocationPermission = hasPerm,
            permissionPermanentlyDenied = permDenied,
            locationInfo = activeLocation,
            isOnline = online,
            mapLoadFailed = mapError,
            isMapExpanded = expanded,
            compassReading = compass,
            magneticDeclinationDegrees = declination,
            deviceTrueHeading = trueHeading,
            qiblaBearingTrueNorth = qiblaBearing,
            distanceToKaabaMeters = distanceMeters,
            greatCirclePath = path,
            orientationState = orientationState,
            isAlignedWithQibla = aligned
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = QiblaUiState()
    )

    fun onPermissionResult(granted: Boolean, permanentlyDenied: Boolean = false) {
        hasLocationPermission.value = granted
        permissionPermanentlyDenied.value = permanentlyDenied
        if (granted && locationJob == null) {
            startLocationUpdates()
        }
    }

    private fun startLocationUpdates() {
        locationJob = viewModelScope.launch {
            locationRepo.observeLocationUpdates().collect { info ->
                liveLocation.value = info
                val lang = uiState.value.language
                val shouldGeocode = lastGeocodedPoint == null ||
                    lastGeocodedLang != lang ||
                    QiblaCalculator.calculateDistanceMeters(lastGeocodedPoint!!, info.point) > 1_000.0

                if (shouldGeocode) {
                    val city = locationRepo.resolveCityName(info.point, lang)
                    if (!city.isNullOrBlank()) {
                        resolvedCityName.value = city
                        lastGeocodedPoint = info.point
                        lastGeocodedLang = lang
                        prefsRepo.saveCachedLocation(info.copy(cityName = city))
                    } else {
                        prefsRepo.saveCachedLocation(info)
                    }
                } else {
                    prefsRepo.saveCachedLocation(info.copy(cityName = resolvedCityName.value))
                }
            }
        }
    }

    fun toggleLanguage() {
        val next = if (uiState.value.language == AppLanguage.FA) AppLanguage.EN else AppLanguage.FA
        viewModelScope.launch {
            prefsRepo.setLanguage(next)
            uiState.value.locationInfo?.point?.let { pt ->
                val city = locationRepo.resolveCityName(pt, next)
                if (!city.isNullOrBlank()) {
                    resolvedCityName.value = city
                    lastGeocodedLang = next
                }
            }
        }
    }

    fun toggleTheme() {
        val next = if (uiState.value.themeMode == ThemeMode.DARK) ThemeMode.LIGHT else ThemeMode.DARK
        viewModelScope.launch {
            prefsRepo.setThemeMode(next)
        }
    }

    fun toggleMapOrientationMode() {
        val next = if (uiState.value.mapOrientationMode == MapOrientationMode.NORTH_UP) {
            MapOrientationMode.HEADING_UP
        } else {
            MapOrientationMode.NORTH_UP
        }
        viewModelScope.launch {
            prefsRepo.setMapOrientationMode(next)
        }
    }

    fun toggleMapExpanded() {
        isMapExpanded.value = !isMapExpanded.value
    }

    fun onMapLoadFailed(failed: Boolean) {
        mapLoadFailed.value = failed
    }
}
