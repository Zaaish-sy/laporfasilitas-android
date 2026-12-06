package com.saidtudio.laporfasilitas.ui.report

import com.saidtudio.laporfasilitas.data.model.Actor
import com.saidtudio.laporfasilitas.data.model.StatusEvent

/** One row of the history list, as the report's author should read it. */
internal sealed interface HistoryEntry {

    /** The report was sent. Stands for all the events the server writes when it creates a report. */
    data class Submitted(val createdAt: String, val actor: Actor?) : HistoryEntry

    /** A status that moved from [oldStatus] to the one in [event]. */
    data class Change(val event: StatusEvent, val oldStatus: String) : HistoryEntry
}

/**
 * The server records a new report as one event per kind of status, none with an old status, each
 * with the same English reason (API contract 4.8). They say one thing three times, so they become
 * a single [HistoryEntry.Submitted] where the first of them stood. Its time is the earliest of
 * them, and its actor the first one the server sent: visitors are sent none.
 */
internal fun historyEntries(events: List<StatusEvent>): List<HistoryEntry> {
    val initial = events.filter { it.oldStatus == null }
    var submitted = initial.takeIf { it.isNotEmpty() }?.let {
        HistoryEntry.Submitted(
            createdAt = it.minOf { event -> event.createdAt },
            actor = it.firstNotNullOfOrNull { event -> event.actor },
        )
    }
    return buildList {
        for (event in events) {
            val oldStatus = event.oldStatus
            if (oldStatus != null) {
                add(HistoryEntry.Change(event, oldStatus))
            } else {
                submitted?.let { add(it) }
                submitted = null
            }
        }
    }
}
