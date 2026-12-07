package com.saidtudio.laporfasilitas.ui.map

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class NearestMarkerTest {

    private val markers = listOf(
        MarkerPosition("a", ScreenPoint(100f, 100f)),
        MarkerPosition("b", ScreenPoint(130f, 100f)),
    )

    @Test
    fun `a tap on a marker hits it`() {
        assertEquals("a", nearestMarker(ScreenPoint(100f, 100f), markers, maxDistance = 20f))
    }

    @Test
    fun `a tap within the limit hits the marker`() {
        assertEquals("a", nearestMarker(ScreenPoint(110f, 105f), markers, maxDistance = 20f))
    }

    @Test
    fun `a tap beyond the limit hits nothing`() {
        assertNull(nearestMarker(ScreenPoint(100f, 200f), markers, maxDistance = 20f))
    }

    @Test
    fun `a tap exactly at the limit still hits`() {
        assertEquals("a", nearestMarker(ScreenPoint(80f, 100f), markers, maxDistance = 20f))
    }

    @Test
    fun `between two markers the closer one wins`() {
        assertEquals("b", nearestMarker(ScreenPoint(120f, 100f), markers, maxDistance = 40f))
    }

    @Test
    fun `no markers means no hit`() {
        assertNull(nearestMarker(ScreenPoint(0f, 0f), emptyList(), maxDistance = 20f))
    }
}
