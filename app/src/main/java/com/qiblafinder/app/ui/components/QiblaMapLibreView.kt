package com.qiblafinder.app.ui.components

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.Path as AndroidPath
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CloseFullscreen
import androidx.compose.material.icons.rounded.Explore
import androidx.compose.material.icons.rounded.MyLocation
import androidx.compose.material.icons.rounded.Navigation
import androidx.compose.material.icons.rounded.OpenInFull
import androidx.compose.material.icons.rounded.Route
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.qiblafinder.app.R
import com.qiblafinder.app.domain.model.GeoPoint
import com.qiblafinder.app.domain.model.MapOrientationMode
import com.qiblafinder.app.ui.theme.LocalQiblaColors
import org.maplibre.android.camera.CameraPosition
import org.maplibre.android.camera.CameraUpdateFactory
import org.maplibre.android.geometry.LatLng
import org.maplibre.android.geometry.LatLngBounds
import org.maplibre.android.maps.MapLibreMap
import org.maplibre.android.maps.MapView
import org.maplibre.android.maps.Style
import org.maplibre.android.style.layers.LineLayer
import org.maplibre.android.style.layers.Property
import org.maplibre.android.style.layers.PropertyFactory
import org.maplibre.android.style.layers.SymbolLayer
import org.maplibre.android.style.sources.GeoJsonSource
import org.maplibre.geojson.Feature
import org.maplibre.geojson.LineString
import org.maplibre.geojson.Point

private const val STYLE_LIGHT_URL = "https://tiles.openfreemap.org/styles/positron"
private const val STYLE_DARK_URL = "https://tiles.openfreemap.org/styles/dark"

private const val SOURCE_ROUTE = "qibla-route-source"
private const val LAYER_ROUTE = "qibla-route-layer"
private const val SOURCE_KAABA = "kaaba-source"
private const val LAYER_KAABA = "kaaba-layer"
private const val SOURCE_USER = "user-source"
private const val LAYER_USER = "user-layer"
private const val ICON_KAABA = "icon-kaaba"
private const val ICON_USER_HEADING = "icon-user-heading"

@Composable
fun QiblaMapLibreView(
    userLocation: GeoPoint?,
    greatCirclePath: List<GeoPoint>,
    mapOrientationMode: MapOrientationMode,
    mapCameraBearing: Double,
    userHeadingIconRotation: Double,
    isDarkTheme: Boolean,
    isExpanded: Boolean,
    onToggleOrientationMode: () -> Unit,
    onToggleExpand: () -> Unit,
    onMapLoadFailed: (Boolean) -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val colors = LocalQiblaColors.current

    var mapLibreMap by remember { mutableStateOf<MapLibreMap?>(null) }
    var activeStyle by remember { mutableStateOf<Style?>(null) }
    var followUserCamera by remember { mutableStateOf(true) }

    val mapView = remember {
        MapView(context).apply {
            onCreate(null)
        }
    }

    // Lifecycle management for MapLibre MapView
    DisposableEffect(lifecycleOwner, mapView) {
        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_START -> mapView.onStart()
                Lifecycle.Event.ON_RESUME -> mapView.onResume()
                Lifecycle.Event.ON_PAUSE -> mapView.onPause()
                Lifecycle.Event.ON_STOP -> mapView.onStop()
                Lifecycle.Event.ON_DESTROY -> mapView.onDestroy()
                else -> Unit
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
            mapView.onDestroy()
        }
    }

    val styleUrl = if (isDarkTheme) STYLE_DARK_URL else STYLE_LIGHT_URL

    // Load or switch MapLibre style when theme changes
    LaunchedEffect(mapLibreMap, styleUrl) {
        val map = mapLibreMap ?: return@LaunchedEffect
        map.setStyle(Style.Builder().fromUri(styleUrl)) { style ->
            onMapLoadFailed(false)
            setupStyleLayers(style)
            activeStyle = style
        }
    }

    // Update GeoJSON sources whenever location, geodesic path, or heading changes
    LaunchedEffect(activeStyle, userLocation, greatCirclePath, userHeadingIconRotation) {
        val style = activeStyle ?: return@LaunchedEffect
        updateGeoJsonLayers(
            style = style,
            userLocation = userLocation,
            greatCirclePath = greatCirclePath,
            userRotation = userHeadingIconRotation.toFloat()
        )
    }

    // Update camera bearing for NORTH_UP vs HEADING_UP smoothly
    LaunchedEffect(mapLibreMap, mapCameraBearing, mapOrientationMode, userLocation, followUserCamera) {
        val map = mapLibreMap ?: return@LaunchedEffect
        val target = userLocation?.let { LatLng(it.latitude, it.longitude) }
            ?: map.cameraPosition.target
            ?: LatLng(GeoPoint.KAABA.latitude, GeoPoint.KAABA.longitude)

        if (followUserCamera) {
            val currentZoom = map.cameraPosition.zoom.coerceAtLeast(14.0)
            val position = CameraPosition.Builder()
                .target(target)
                .zoom(currentZoom)
                .bearing(mapCameraBearing)
                .build()
            map.moveCamera(CameraUpdateFactory.newCameraPosition(position))
        } else {
            val position = CameraPosition.Builder(map.cameraPosition)
                .bearing(mapCameraBearing)
                .build()
            map.moveCamera(CameraUpdateFactory.newCameraPosition(position))
        }
    }

    Box(modifier = modifier) {
        AndroidView(
            factory = {
                mapView.apply {
                    addOnDidFailLoadingMapListener {
                        onMapLoadFailed(true)
                    }
                    getMapAsync { map ->
                        mapLibreMap = map
                        map.uiSettings.isCompassEnabled = false
                        map.uiSettings.isRotateGesturesEnabled = (mapOrientationMode == MapOrientationMode.NORTH_UP)
                        map.uiSettings.isAttributionEnabled = true
                        map.uiSettings.isLogoEnabled = false

                        val initialTarget = userLocation?.let { LatLng(it.latitude, it.longitude) }
                            ?: LatLng(GeoPoint.KAABA.latitude, GeoPoint.KAABA.longitude)
                        map.cameraPosition = CameraPosition.Builder()
                            .target(initialTarget)
                            .zoom(if (userLocation != null) 15.0 else 4.5)
                            .bearing(mapCameraBearing)
                            .build()
                    }
                }
            },
            update = {
                mapLibreMap?.uiSettings?.isRotateGesturesEnabled =
                    (mapOrientationMode == MapOrientationMode.NORTH_UP)
            },
            modifier = Modifier.fillMaxSize()
        )

        // True North indicator on map (always points to Geographic North)
        Surface(
            modifier = Modifier
                .align(Alignment.TopStart)
                .padding(10.dp),
            shape = CircleShape,
            color = colors.glassSurface
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.Navigation,
                    contentDescription = stringResource(R.string.true_north_badge),
                    tint = colors.northCrimson,
                    modifier = Modifier
                        .size(16.dp)
                        .graphicsLayer { rotationZ = -mapCameraBearing.toFloat() }
                )
                Text(
                    text = stringResource(R.string.dir_n),
                    style = MaterialTheme.typography.labelMedium,
                    color = colors.northCrimson
                )
            }
        }

        // Top-right Expand/Collapse + Mode Toggle
        Row(
            modifier = Modifier
                .align(Alignment.TopEnd)
                .padding(10.dp),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Surface(
                onClick = onToggleOrientationMode,
                shape = RoundedCornerShape(20.dp),
                color = colors.glassSurface
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Explore,
                        contentDescription = null,
                        tint = colors.qiblaGreen,
                        modifier = Modifier.size(16.dp)
                    )
                    Text(
                        text = if (mapOrientationMode == MapOrientationMode.NORTH_UP) {
                            stringResource(R.string.map_mode_north_up)
                        } else {
                            stringResource(R.string.map_mode_heading_up)
                        },
                        style = MaterialTheme.typography.labelMedium,
                        color = colors.textPrimary
                    )
                }
            }

            FilledTonalIconButton(
                onClick = onToggleExpand,
                colors = IconButtonDefaults.filledTonalIconButtonColors(
                    containerColor = colors.glassSurface,
                    contentColor = colors.textPrimary
                ),
                modifier = Modifier.size(34.dp)
            ) {
                Icon(
                    imageVector = if (isExpanded) Icons.Rounded.CloseFullscreen else Icons.Rounded.OpenInFull,
                    contentDescription = stringResource(
                        if (isExpanded) R.string.collapse_map else R.string.expand_map
                    ),
                    modifier = Modifier.size(18.dp)
                )
            }
        }

        // Bottom-end one-handed action buttons (Center on me & Show full great-circle route)
        Column(
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(10.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            if (userLocation != null) {
                FilledTonalIconButton(
                    onClick = {
                        followUserCamera = false
                        val bounds = LatLngBounds.Builder()
                            .include(LatLng(userLocation.latitude, userLocation.longitude))
                            .include(LatLng(GeoPoint.KAABA.latitude, GeoPoint.KAABA.longitude))
                            .build()
                        mapLibreMap?.animateCamera(
                            CameraUpdateFactory.newLatLngBounds(bounds, 96),
                            700
                        )
                    },
                    colors = IconButtonDefaults.filledTonalIconButtonColors(
                        containerColor = colors.glassSurface,
                        contentColor = colors.qiblaGreen
                    ),
                    modifier = Modifier.size(40.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Route,
                        contentDescription = stringResource(R.string.show_full_route),
                        modifier = Modifier.size(20.dp)
                    )
                }

                FilledTonalIconButton(
                    onClick = {
                        followUserCamera = true
                        val cam = CameraPosition.Builder()
                            .target(LatLng(userLocation.latitude, userLocation.longitude))
                            .zoom(15.5)
                            .bearing(mapCameraBearing)
                            .build()
                        mapLibreMap?.animateCamera(CameraUpdateFactory.newCameraPosition(cam), 500)
                    },
                    colors = IconButtonDefaults.filledTonalIconButtonColors(
                        containerColor = colors.glassSurface,
                        contentColor = colors.textPrimary
                    ),
                    modifier = Modifier.size(40.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.MyLocation,
                        contentDescription = stringResource(R.string.center_on_user),
                        modifier = Modifier.size(20.dp)
                    )
                }
            }
        }
    }
}

private fun setupStyleLayers(style: Style) {
    style.addImage(ICON_KAABA, createKaabaMarkerBitmap())
    style.addImage(ICON_USER_HEADING, createUserHeadingBitmap())

    if (style.getSource(SOURCE_ROUTE) == null) {
        style.addSource(GeoJsonSource(SOURCE_ROUTE))
    }
    if (style.getLayer(LAYER_ROUTE) == null) {
        style.addLayer(
            LineLayer(LAYER_ROUTE, SOURCE_ROUTE).withProperties(
                PropertyFactory.lineColor("#10B981"),
                PropertyFactory.lineWidth(3.5f),
                PropertyFactory.lineCap(Property.LINE_CAP_ROUND),
                PropertyFactory.lineJoin(Property.LINE_JOIN_ROUND),
                PropertyFactory.lineOpacity(0.9f)
            )
        )
    }

    if (style.getSource(SOURCE_KAABA) == null) {
        style.addSource(
            GeoJsonSource(
                SOURCE_KAABA,
                Feature.fromGeometry(Point.fromLngLat(GeoPoint.KAABA.longitude, GeoPoint.KAABA.latitude))
            )
        )
    }
    if (style.getLayer(LAYER_KAABA) == null) {
        style.addLayer(
            SymbolLayer(LAYER_KAABA, SOURCE_KAABA).withProperties(
                PropertyFactory.iconImage(ICON_KAABA),
                PropertyFactory.iconAllowOverlap(true),
                PropertyFactory.iconIgnorePlacement(true)
            )
        )
    }

    if (style.getSource(SOURCE_USER) == null) {
        style.addSource(GeoJsonSource(SOURCE_USER))
    }
    if (style.getLayer(LAYER_USER) == null) {
        style.addLayer(
            SymbolLayer(LAYER_USER, SOURCE_USER).withProperties(
                PropertyFactory.iconImage(ICON_USER_HEADING),
                PropertyFactory.iconAllowOverlap(true),
                PropertyFactory.iconIgnorePlacement(true),
                PropertyFactory.iconRotationAlignment(Property.ICON_ROTATION_ALIGNMENT_MAP)
            )
        )
    }
}

private fun updateGeoJsonLayers(
    style: Style,
    userLocation: GeoPoint?,
    greatCirclePath: List<GeoPoint>,
    userRotation: Float
) {
    val routeSource = style.getSourceAs<GeoJsonSource>(SOURCE_ROUTE)
    if (routeSource != null && greatCirclePath.size >= 2) {
        val points = greatCirclePath.map { Point.fromLngLat(it.longitude, it.latitude) }
        routeSource.setGeoJson(Feature.fromGeometry(LineString.fromLngLats(points)))
    }

    val userSource = style.getSourceAs<GeoJsonSource>(SOURCE_USER)
    if (userSource != null && userLocation != null) {
        userSource.setGeoJson(
            Feature.fromGeometry(Point.fromLngLat(userLocation.longitude, userLocation.latitude))
        )
    }

    val userLayer = style.getLayerAs<SymbolLayer>(LAYER_USER)
    userLayer?.setProperties(PropertyFactory.iconRotate(userRotation))
}

private fun createKaabaMarkerBitmap(): Bitmap {
    val size = 64
    val bitmap = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
    val canvas = Canvas(bitmap)
    val center = size / 2f

    // Emerald glow halo
    val haloPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = android.graphics.Color.argb(70, 16, 185, 129)
    }
    canvas.drawCircle(center, center, 28f, haloPaint)

    // Kaaba dark square with gold trim
    val boxPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = android.graphics.Color.rgb(15, 23, 22)
    }
    canvas.drawRect(center - 15f, center - 15f, center + 15f, center + 15f, boxPaint)

    val goldPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = android.graphics.Color.rgb(251, 191, 36)
        style = Paint.Style.STROKE
        strokeWidth = 3f
    }
    canvas.drawRect(center - 15f, center - 15f, center + 15f, center + 15f, goldPaint)
    canvas.drawLine(center - 15f, center - 5f, center + 15f, center - 5f, goldPaint)

    return bitmap
}

private fun createUserHeadingBitmap(): Bitmap {
    val size = 72
    val bitmap = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
    val canvas = Canvas(bitmap)
    val center = size / 2f

    // Field-of-view look cone
    val conePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = android.graphics.Color.argb(85, 16, 185, 129)
    }
    val cone = AndroidPath().apply {
        moveTo(center, center)
        lineTo(center - 22f, 6f)
        lineTo(center + 22f, 6f)
        close()
    }
    canvas.drawPath(cone, conePaint)

    // Outer white ring
    val ringPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = android.graphics.Color.WHITE
    }
    canvas.drawCircle(center, center, 13f, ringPaint)

    // Inner emerald dot
    val dotPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = android.graphics.Color.rgb(16, 185, 129)
    }
    canvas.drawCircle(center, center, 9f, dotPaint)

    return bitmap
}
