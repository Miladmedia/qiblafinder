package com.qiblafinder.app.ui

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.DarkMode
import androidx.compose.material.icons.rounded.LightMode
import androidx.compose.material.icons.rounded.LocationOn
import androidx.compose.material.icons.rounded.Translate
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.qiblafinder.app.R
import com.qiblafinder.app.domain.model.SensorAccuracyStatus
import com.qiblafinder.app.ui.components.BannerSeverity
import com.qiblafinder.app.ui.components.GlassCard
import com.qiblafinder.app.ui.components.PersianGeometricBackdrop
import com.qiblafinder.app.ui.components.QiblaCompass
import com.qiblafinder.app.ui.components.QiblaMapLibreView
import com.qiblafinder.app.ui.components.StatusNoticeBanner
import com.qiblafinder.app.ui.theme.LocalQiblaColors
import kotlin.math.roundToInt

@Composable
fun QiblaScreen(
    uiState: QiblaUiState,
    onRequestLocationPermission: () -> Unit,
    onOpenAppSettings: () -> Unit,
    onToggleLanguage: () -> Unit,
    onToggleTheme: () -> Unit,
    onToggleMapMode: () -> Unit,
    onToggleMapExpanded: () -> Unit,
    onMapLoadFailed: (Boolean) -> Unit
) {
    val colors = LocalQiblaColors.current
    val hasLocation = uiState.locationInfo != null
    val hasCompassSensor = uiState.compassReading.accuracyStatus != SensorAccuracyStatus.NO_COMPASS_SENSOR

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    colors = listOf(colors.bgTop, colors.bgBottom)
                )
            )
    ) {
        PersianGeometricBackdrop()

        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .padding(horizontal = 16.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            // Top Header: Title + Small City Label + Language & Theme Toggles
            TopHeaderBar(
                cityName = uiState.locationInfo?.cityName,
                isCachedOffline = uiState.locationInfo?.isCachedOffline == true && !uiState.isOnline,
                hasLocation = hasLocation,
                isDark = colors.isDark,
                onToggleLanguage = onToggleLanguage,
                onToggleTheme = onToggleTheme
            )

            // Honest Status Banners
            if (!uiState.hasLocationPermission && !hasLocation) {
                PermissionPromptCard(
                    permanentlyDenied = uiState.permissionPermanentlyDenied,
                    onRequestPermission = onRequestLocationPermission,
                    onOpenSettings = onOpenAppSettings
                )
            } else {
                StatusBannersSection(uiState = uiState)
            }

            // Main Content: Compass + Map
            if (uiState.isMapExpanded) {
                GlassCard(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f),
                    cornerRadius = 24.dp
                ) {
                    QiblaMapLibreView(
                        userLocation = uiState.locationInfo?.point,
                        greatCirclePath = uiState.greatCirclePath,
                        mapOrientationMode = uiState.mapOrientationMode,
                        mapCameraBearing = uiState.orientationState.mapCameraBearing,
                        userHeadingIconRotation = uiState.orientationState.userHeadingIconRotation,
                        isDarkTheme = colors.isDark,
                        isExpanded = true,
                        onToggleOrientationMode = onToggleMapMode,
                        onToggleExpand = onToggleMapExpanded,
                        onMapLoadFailed = onMapLoadFailed,
                        modifier = Modifier
                            .fillMaxSize()
                            .clip(RoundedCornerShape(24.dp))
                    )
                }
            } else {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f)
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    // Compass & Readouts Card
                    GlassCard(
                        modifier = Modifier.fillMaxWidth(),
                        cornerRadius = 28.dp,
                        borderColor = if (uiState.isAlignedWithQibla) colors.qiblaGreen else null
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 14.dp, vertical = 12.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            QiblaCompass(
                                compassDialRotation = uiState.orientationState.compassDialRotation.toFloat(),
                                qiblaBearingTrueNorth = uiState.qiblaBearingTrueNorth.toFloat(),
                                qiblaRelativeToDevice = uiState.orientationState.qiblaRelativeToDevice,
                                hasLocation = hasLocation,
                                hasSensor = hasCompassSensor && uiState.compassReading.hasSensorData,
                                isAligned = uiState.isAlignedWithQibla,
                                modifier = Modifier.widthIn(max = 270.dp)
                            )

                            Spacer(modifier = Modifier.height(8.dp))

                            CompassMetricsRow(
                                qiblaBearing = uiState.qiblaBearingTrueNorth,
                                deviceHeading = uiState.deviceTrueHeading,
                                distanceMeters = uiState.distanceToKaabaMeters,
                                hasLocation = hasLocation,
                                hasSensor = hasCompassSensor && uiState.compassReading.hasSensorData
                            )

                            if (hasLocation) {
                                Spacer(modifier = Modifier.height(6.dp))
                                Text(
                                    text = "${stringResource(R.string.true_north_badge)} • ${
                                        stringResource(
                                            R.string.declination_fmt,
                                            uiState.magneticDeclinationDegrees
                                        )
                                    }",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = colors.textSecondary
                                )
                            }
                        }
                    }

                    // Interactive MapLibre Card
                    GlassCard(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(235.dp),
                        cornerRadius = 24.dp
                    ) {
                        QiblaMapLibreView(
                            userLocation = uiState.locationInfo?.point,
                            greatCirclePath = uiState.greatCirclePath,
                            mapOrientationMode = uiState.mapOrientationMode,
                            mapCameraBearing = uiState.orientationState.mapCameraBearing,
                            userHeadingIconRotation = uiState.orientationState.userHeadingIconRotation,
                            isDarkTheme = colors.isDark,
                            isExpanded = false,
                            onToggleOrientationMode = onToggleMapMode,
                            onToggleExpand = onToggleMapExpanded,
                            onMapLoadFailed = onMapLoadFailed,
                            modifier = Modifier
                                .fillMaxSize()
                                .clip(RoundedCornerShape(24.dp))
                        )
                    }
                }
            }

            // Centered Footer Credit inside a rounded pill
            FooterCreditBadge(
                modifier = Modifier.align(Alignment.CenterHorizontally)
            )
        }
    }
}

@Composable
private fun FooterCreditBadge(modifier: Modifier = Modifier) {
    val colors = LocalQiblaColors.current
    Surface(
        modifier = modifier,
        shape = CircleShape,
        color = colors.glassSurface,
        border = BorderStroke(1.dp, colors.glassBorder)
    ) {
        Text(
            text = stringResource(R.string.footer_credit),
            style = MaterialTheme.typography.labelSmall,
            color = colors.textSecondary,
            textAlign = TextAlign.Center,
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 6.dp)
        )
    }
}

@Composable
private fun TopHeaderBar(
    cityName: String?,
    isCachedOffline: Boolean,
    hasLocation: Boolean,
    isDark: Boolean,
    onToggleLanguage: () -> Unit,
    onToggleTheme: () -> Unit
) {
    val colors = LocalQiblaColors.current
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = stringResource(R.string.app_name),
                style = MaterialTheme.typography.headlineMedium,
                color = colors.textPrimary
            )
            if (hasLocation) {
                val cityText = when {
                    !cityName.isNullOrBlank() && isCachedOffline ->
                        stringResource(R.string.offline_cached_city_fmt, cityName)
                    !cityName.isNullOrBlank() ->
                        stringResource(R.string.current_city_fmt, cityName)
                    else -> stringResource(R.string.city_unknown)
                }
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.LocationOn,
                        contentDescription = null,
                        tint = colors.qiblaGreen,
                        modifier = Modifier.size(12.dp)
                    )
                    Text(
                        text = cityText,
                        style = MaterialTheme.typography.labelSmall,
                        color = colors.textSecondary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }

        Row(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Surface(
                onClick = onToggleLanguage,
                shape = CircleShape,
                color = colors.glassSurface
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Translate,
                        contentDescription = null,
                        tint = colors.qiblaGreen,
                        modifier = Modifier.size(16.dp)
                    )
                    Text(
                        text = stringResource(R.string.language_toggle),
                        style = MaterialTheme.typography.labelMedium,
                        color = colors.textPrimary
                    )
                }
            }

            FilledTonalIconButton(
                onClick = onToggleTheme,
                colors = IconButtonDefaults.filledTonalIconButtonColors(
                    containerColor = colors.glassSurface,
                    contentColor = colors.textPrimary
                ),
                modifier = Modifier.size(36.dp)
            ) {
                Icon(
                    imageVector = if (isDark) Icons.Rounded.LightMode else Icons.Rounded.DarkMode,
                    contentDescription = stringResource(
                        if (isDark) R.string.theme_light else R.string.theme_dark
                    ),
                    modifier = Modifier.size(18.dp)
                )
            }
        }
    }
}

@Composable
private fun CompassMetricsRow(
    qiblaBearing: Double,
    deviceHeading: Double,
    distanceMeters: Double,
    hasLocation: Boolean,
    hasSensor: Boolean
) {
    val colors = LocalQiblaColors.current
    val distanceText = if (!hasLocation) {
        "—"
    } else if (distanceMeters >= 1_000.0) {
        stringResource(R.string.km_fmt, (distanceMeters / 1_000.0).roundToInt())
    } else {
        stringResource(R.string.meters_fmt, distanceMeters.roundToInt())
    }

    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceEvenly
    ) {
        MetricColumn(
            label = stringResource(R.string.qibla_bearing_label),
            value = if (hasLocation) "${qiblaBearing.roundToInt()}°" else "—",
            valueColor = colors.qiblaGreen
        )
        MetricColumn(
            label = stringResource(R.string.device_heading_label),
            value = if (hasSensor) "${deviceHeading.roundToInt()}°" else "—",
            valueColor = colors.textPrimary
        )
        MetricColumn(
            label = stringResource(R.string.distance_to_kaaba_label),
            value = distanceText,
            valueColor = colors.kaabaGold
        )
    }
}

@Composable
private fun MetricColumn(
    label: String,
    value: String,
    valueColor: androidx.compose.ui.graphics.Color
) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = LocalQiblaColors.current.textSecondary
        )
        Text(
            text = value,
            style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
            color = valueColor
        )
    }
}

@Composable
private fun StatusBannersSection(uiState: QiblaUiState) {
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        AnimatedVisibility(
            visible = uiState.compassReading.accuracyStatus == SensorAccuracyStatus.NO_COMPASS_SENSOR
        ) {
            StatusNoticeBanner(
                message = stringResource(R.string.status_no_compass_sensor),
                severity = BannerSeverity.INFO
            )
        }

        AnimatedVisibility(
            visible = uiState.compassReading.accuracyStatus == SensorAccuracyStatus.LOW_NEEDS_CALIBRATION ||
                uiState.compassReading.accuracyStatus == SensorAccuracyStatus.UNRELIABLE
        ) {
            StatusNoticeBanner(
                message = stringResource(R.string.status_calibration_needed),
                severity = BannerSeverity.WARNING
            )
        }

        val gpsAccuracy = uiState.locationInfo?.accuracyMeters ?: 0f
        AnimatedVisibility(visible = uiState.locationInfo != null && gpsAccuracy > 65f) {
            StatusNoticeBanner(
                message = stringResource(R.string.status_low_gps_accuracy, gpsAccuracy.roundToInt()),
                severity = BannerSeverity.WARNING
            )
        }

        AnimatedVisibility(visible = !uiState.isOnline) {
            StatusNoticeBanner(
                message = stringResource(R.string.status_offline_mode),
                severity = BannerSeverity.OFFLINE
            )
        }

        AnimatedVisibility(visible = uiState.isOnline && uiState.mapLoadFailed) {
            StatusNoticeBanner(
                message = stringResource(R.string.status_map_load_error),
                severity = BannerSeverity.INFO
            )
        }
    }
}

@Composable
private fun PermissionPromptCard(
    permanentlyDenied: Boolean,
    onRequestPermission: () -> Unit,
    onOpenSettings: () -> Unit
) {
    val colors = LocalQiblaColors.current
    GlassCard(
        modifier = Modifier.fillMaxWidth(),
        cornerRadius = 20.dp
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Text(
                text = stringResource(R.string.permission_title),
                style = MaterialTheme.typography.titleMedium,
                color = colors.textPrimary
            )
            Text(
                text = if (permanentlyDenied) {
                    stringResource(R.string.permission_denied_banner)
                } else {
                    stringResource(R.string.permission_rationale)
                },
                style = MaterialTheme.typography.bodyMedium,
                color = colors.textSecondary
            )
            Button(
                onClick = if (permanentlyDenied) onOpenSettings else onRequestPermission,
                colors = ButtonDefaults.buttonColors(containerColor = colors.qiblaGreen),
                shape = RoundedCornerShape(14.dp)
            ) {
                Text(
                    text = stringResource(
                        if (permanentlyDenied) R.string.permission_open_settings
                        else R.string.permission_grant_button
                    )
                )
            }
        }
    }
}
