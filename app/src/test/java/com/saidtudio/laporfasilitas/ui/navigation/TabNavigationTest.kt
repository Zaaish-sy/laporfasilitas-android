package com.saidtudio.laporfasilitas.ui.navigation

import androidx.navigation3.runtime.NavKey
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/** How the signed-in back stack changes when the user taps a tab. */
class TabNavigationTest {

    private val home = MainScreen.ReportList
    private val map = MainScreen.ReportMap
    private val reports = MainScreen.MyReports
    private val profile = MainScreen.Profile

    private fun detail(id: String) = MainScreen.ReportDetail(id)

    @Test
    fun `a tab that was not open yet is added at the end`() {
        val stack: List<NavKey> = listOf(home)

        assertEquals(listOf(home, map), stack.switchedTo(map))
    }

    @Test
    fun `going back to a tab moves it to the end instead of adding it twice`() {
        val stack: List<NavKey> = listOf(home, map, profile)

        assertEquals(listOf(map, profile, home), stack.switchedTo(home))
    }

    @Test
    fun `tapping the tab that is already open changes nothing`() {
        val stack: List<NavKey> = listOf(home, map)

        assertEquals(stack, stack.switchedTo(map))
    }

    @Test
    fun `a tab keeps the screens that were opened inside it`() {
        val stack: List<NavKey> = listOf(home, detail("1"), map)

        assertEquals(listOf(map, home, detail("1")), stack.switchedTo(home))
    }

    @Test
    fun `the current tab is the last tab in the stack, whatever is open on top of it`() {
        assertEquals(map, listOf<NavKey>(home, map, detail("1")).currentTab())
        assertEquals(home, listOf<NavKey>(home).currentTab())
        assertNull(emptyList<NavKey>().currentTab())
    }

    @Test
    fun `the bottom bar shows only while a tab itself is on top`() {
        assertTrue(listOf<NavKey>(home, reports).isShowingTab())
        assertFalse(listOf<NavKey>(home, detail("1")).isShowingTab())
        assertFalse(listOf<NavKey>(home, MainScreen.CreateReport).isShowingTab())
    }

    @Test
    fun `switching on a real back stack rewrites it in place`() {
        val stack = mutableListOf<NavKey>(home, map)

        stack.switchToTab(home)

        assertEquals(listOf<NavKey>(map, home), stack)
    }
}
