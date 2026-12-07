package com.saidtudio.laporfasilitas.ui.map

/** A position on the screen in pixels. Not android.graphics.PointF, so it can be used in plain unit tests. */
data class ScreenPoint(val x: Float, val y: Float)

data class MarkerPosition(val id: String, val point: ScreenPoint)

/**
 * The marker closest to [tap], when it is within [maxDistance] pixels (the limit itself counts).
 * Null when nothing is that close. Done here, not by asking the map library which feature was
 * drawn under the finger, so the rule is the same for every map library and can be tested.
 */
fun nearestMarker(tap: ScreenPoint, markers: List<MarkerPosition>, maxDistance: Float): String? {
    val limit = maxDistance * maxDistance
    return markers
        .map { marker -> marker to squaredDistance(tap, marker.point) }
        .filter { (_, distance) -> distance <= limit }
        .minByOrNull { (_, distance) -> distance }
        ?.first
        ?.id
}

private fun squaredDistance(a: ScreenPoint, b: ScreenPoint): Float {
    val dx = a.x - b.x
    val dy = a.y - b.y
    return dx * dx + dy * dy
}
