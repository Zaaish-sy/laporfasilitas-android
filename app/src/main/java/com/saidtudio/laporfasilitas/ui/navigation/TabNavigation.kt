package com.saidtudio.laporfasilitas.ui.navigation

import androidx.navigation3.runtime.NavKey

/*
 * The signed-in back stack is one flat list. Each tab owns the part of the list that starts at its own
 * screen and runs up to the next tab. Switching tabs moves that part to the end, so a tab keeps
 * whatever was open inside it, and the screen on top of the list is the one shown.
 */

/** The new back stack after the user taps [tab]: its part moves to the end, or is added when new. */
internal fun List<NavKey>.switchedTo(tab: TabScreen): List<NavKey> {
    val start = indexOf(tab)
    if (start == -1) return this + tab
    val end = (start + 1 until size).firstOrNull { this[it] is TabScreen } ?: size
    return subList(0, start) + subList(end, size) + subList(start, end)
}

/** The tab the user is in, even while a detail or form is open on top of it. */
internal fun List<NavKey>.currentTab(): TabScreen? = lastOrNull { it is TabScreen } as TabScreen?

/** True while a tab itself is on top, which is when the bottom navigation is shown. */
internal fun List<NavKey>.isShowingTab(): Boolean = lastOrNull() is TabScreen

internal fun MutableList<NavKey>.switchToTab(tab: TabScreen) {
    val updated = switchedTo(tab)
    clear()
    addAll(updated)
}
