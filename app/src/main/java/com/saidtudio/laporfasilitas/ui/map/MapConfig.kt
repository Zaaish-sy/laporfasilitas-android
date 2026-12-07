package com.saidtudio.laporfasilitas.ui.map

/**
 * Single source for the numbers and the map provider behind the map screen. The style address is
 * the only place that names the tile provider, so changing provider means changing one line.
 */
object MapConfig {
    /** OpenFreeMap, "Liberty" style: OpenStreetMap data, no API key. A public service that may change. */
    const val STYLE_URL = "https://tiles.openfreemap.org/styles/liberty"

    /** The map opens on Samarinda. */
    const val INITIAL_LATITUDE = -0.5022
    const val INITIAL_LONGITUDE = 117.1536
    const val INITIAL_ZOOM = 12.0

    const val MARKER_RADIUS = 8f
    const val SELECTED_RADIUS = 13f
    const val USER_RADIUS = 7f
    const val MARKER_STROKE_WIDTH = 2f

    /** A tap this close to a marker (in dp) counts as a tap on that marker. */
    const val TAP_RADIUS_DP = 28f
}
