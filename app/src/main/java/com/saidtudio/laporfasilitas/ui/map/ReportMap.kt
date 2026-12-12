package com.saidtudio.laporfasilitas.ui.map

import android.graphics.PointF
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.viewinterop.AndroidView
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.saidtudio.laporfasilitas.data.location.Coordinates
import com.saidtudio.laporfasilitas.data.model.Report
import org.maplibre.android.MapLibre
import org.maplibre.android.camera.CameraPosition
import org.maplibre.android.camera.CameraUpdateFactory
import org.maplibre.android.geometry.LatLng
import org.maplibre.android.maps.MapLibreMap
import org.maplibre.android.maps.MapView
import org.maplibre.android.maps.Style
import org.maplibre.android.style.layers.CircleLayer
import org.maplibre.android.style.layers.PropertyFactory
import org.maplibre.android.style.sources.GeoJsonSource
import org.maplibre.geojson.Feature
import org.maplibre.geojson.FeatureCollection
import org.maplibre.geojson.Point

/** Colors as ARGB ints, because the map library draws with its own styling, not with Compose. */
data class MapPalette(val marker: Int, val selected: Int, val user: Int, val outline: Int)

private const val REPORTS_SOURCE = "reports-source"
private const val SELECTED_SOURCE = "selected-source"
private const val USER_SOURCE = "user-source"
private const val REPORTS_LAYER = "reports-layer"
private const val SELECTED_LAYER = "selected-layer"
private const val USER_LAYER = "user-layer"

private class MapSources(val reports: GeoJsonSource, val selected: GeoJsonSource, val user: GeoJsonSource)

/**
 * The only composable that knows the map library. Everything else talks to it with plain data:
 * the reports to mark, the selected one, the user's position, and two callbacks.
 */
@Composable
fun ReportMap(
    reports: List<Report>,
    selected: Report?,
    userLocation: Coordinates?,
    palette: MapPalette,
    onMarkerTap: (String) -> Unit,
    onEmptyTap: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val lifecycle = LocalLifecycleOwner.current.lifecycle
    val density = LocalDensity.current.density
    val mapView = remember {
        MapLibre.getInstance(context.applicationContext)
        MapView(context)
    }

    // Latitude, longitude and zoom where the user left the map. Saved with the screen, so the view
    // comes back to the same place after a tab switch or a rotation, which both rebuild the MapView.
    var savedCamera by rememberSaveable { mutableStateOf<DoubleArray?>(null) }
    var map by remember { mutableStateOf<MapLibreMap?>(null) }
    var sources by remember { mutableStateOf<MapSources?>(null) }
    val latestReports by rememberUpdatedState(reports)
    val latestPalette by rememberUpdatedState(palette)
    val latestOnMarkerTap by rememberUpdatedState(onMarkerTap)
    val latestOnEmptyTap by rememberUpdatedState(onEmptyTap)

    // The map view must be told about every lifecycle step, or it leaks and keeps drawing.
    DisposableEffect(lifecycle, mapView) {
        var destroyed = false
        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_CREATE -> mapView.onCreate(null)
                Lifecycle.Event.ON_START -> mapView.onStart()
                Lifecycle.Event.ON_RESUME -> mapView.onResume()
                Lifecycle.Event.ON_PAUSE -> mapView.onPause()
                Lifecycle.Event.ON_STOP -> mapView.onStop()
                Lifecycle.Event.ON_DESTROY -> {
                    destroyed = true
                    mapView.onDestroy()
                }
                else -> Unit
            }
        }
        lifecycle.addObserver(observer)
        onDispose {
            lifecycle.removeObserver(observer)
            if (!destroyed) {
                val state = lifecycle.currentState
                if (state.isAtLeast(Lifecycle.State.RESUMED)) mapView.onPause()
                if (state.isAtLeast(Lifecycle.State.STARTED)) mapView.onStop()
                mapView.onDestroy()
            }
        }
    }

    DisposableEffect(mapView) {
        mapView.getMapAsync { readyMap ->
            map = readyMap
            val saved = savedCamera
            readyMap.cameraPosition = CameraPosition.Builder()
                .target(
                    if (saved != null) LatLng(saved[0], saved[1]) else LatLng(MapConfig.INITIAL_LATITUDE, MapConfig.INITIAL_LONGITUDE),
                )
                .zoom(saved?.get(2) ?: MapConfig.INITIAL_ZOOM)
                .build()
            readyMap.addOnCameraIdleListener {
                val camera = readyMap.cameraPosition
                camera.target?.let { target -> savedCamera = doubleArrayOf(target.latitude, target.longitude, camera.zoom) }
            }
            readyMap.setStyle(MapConfig.STYLE_URL) { style ->
                sources = installLayers(style, latestPalette)
            }
            readyMap.addOnMapClickListener { tapped ->
                val projection = readyMap.projection
                val hit = nearestMarker(
                    tap = projection.toScreenLocation(tapped).toScreenPoint(),
                    markers = latestReports.map { report ->
                        val position = LatLng(report.location.latitude, report.location.longitude)
                        MarkerPosition(report.id, projection.toScreenLocation(position).toScreenPoint())
                    },
                    maxDistance = MapConfig.TAP_RADIUS_DP * density,
                )
                if (hit != null) latestOnMarkerTap(hit) else latestOnEmptyTap()
                true
            }
        }
        onDispose { }
    }

    LaunchedEffect(sources, reports) {
        sources?.reports?.setGeoJson(pointsOf(reports.map { Coordinates(it.location.latitude, it.location.longitude) }))
    }

    LaunchedEffect(sources, selected?.id) {
        val current = selected
        sources?.selected?.setGeoJson(
            pointsOf(listOfNotNull(current?.let { Coordinates(it.location.latitude, it.location.longitude) })),
        )
        if (current != null) {
            map?.animateCamera(CameraUpdateFactory.newLatLng(LatLng(current.location.latitude, current.location.longitude)))
        }
    }

    LaunchedEffect(sources, userLocation) {
        sources?.user?.setGeoJson(pointsOf(listOfNotNull(userLocation)))
    }

    AndroidView(factory = { mapView }, modifier = modifier)
}

private fun PointF.toScreenPoint() = ScreenPoint(x, y)

private fun pointsOf(coordinates: List<Coordinates>): FeatureCollection =
    FeatureCollection.fromFeatures(
        coordinates.map { Feature.fromGeometry(Point.fromLngLat(it.longitude, it.latitude)) }.toTypedArray(),
    )

/** Adds the three point layers, drawn in this order: reports, the selected report, the user. */
private fun installLayers(style: Style, palette: MapPalette): MapSources {
    val reports = GeoJsonSource(REPORTS_SOURCE, pointsOf(emptyList()))
    val selected = GeoJsonSource(SELECTED_SOURCE, pointsOf(emptyList()))
    val user = GeoJsonSource(USER_SOURCE, pointsOf(emptyList()))
    style.addSource(reports)
    style.addSource(selected)
    style.addSource(user)
    style.addLayer(circleLayer(REPORTS_LAYER, REPORTS_SOURCE, palette.marker, palette.outline, MapConfig.MARKER_RADIUS))
    style.addLayer(circleLayer(SELECTED_LAYER, SELECTED_SOURCE, palette.selected, palette.outline, MapConfig.SELECTED_RADIUS))
    style.addLayer(circleLayer(USER_LAYER, USER_SOURCE, palette.user, palette.outline, MapConfig.USER_RADIUS))
    return MapSources(reports, selected, user)
}

private fun circleLayer(id: String, sourceId: String, color: Int, outline: Int, radius: Float) =
    CircleLayer(id, sourceId).withProperties(
        PropertyFactory.circleColor(color),
        PropertyFactory.circleRadius(radius),
        PropertyFactory.circleStrokeColor(outline),
        PropertyFactory.circleStrokeWidth(MapConfig.MARKER_STROKE_WIDTH),
    )
