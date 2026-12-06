package com.saidtudio.laporfasilitas.ui.report

import com.saidtudio.laporfasilitas.data.model.Actor
import com.saidtudio.laporfasilitas.data.model.StatusEvent
import com.saidtudio.laporfasilitas.data.model.StatusType
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/** How the server's status events become the rows the author reads. */
class HistoryEntriesTest {

    private val author = Actor(id = "u1", name = "Said")
    private val admin = Actor(id = "a1", name = "Admin")

    private fun initial(type: String, newStatus: String, actor: Actor? = author, at: String = CREATED_AT) = StatusEvent(
        id = "initial-$type",
        statusType = type,
        oldStatus = null,
        newStatus = newStatus,
        reason = "Initial report submission",
        actor = actor,
        createdAt = at,
    )

    private fun change(id: String, at: String) = StatusEvent(
        id = id,
        statusType = StatusType.MODERATION,
        oldStatus = "pending_review",
        newStatus = "needs_revision",
        reason = "Tambahkan foto dari sudut lain.",
        actor = admin,
        createdAt = at,
    )

    private val ownerInitial = listOf(
        initial(StatusType.MODERATION, "pending_review"),
        initial(StatusType.PUBLICATION, "unpublished"),
        initial(StatusType.RESOLUTION, "not_started"),
    )

    @Test
    fun `the three events written when a report is created become one entry`() {
        val entries = historyEntries(ownerInitial)

        assertEquals(listOf<HistoryEntry>(HistoryEntry.Submitted(CREATED_AT, author)), entries)
    }

    @Test
    fun `later changes follow the submission in order`() {
        val first = change("c1", "2026-12-05T15:39:28.853545Z")
        val second = change("c2", "2026-12-06T08:00:00.000000Z")

        val entries = historyEntries(ownerInitial + first + second)

        assertEquals(
            listOf(
                HistoryEntry.Submitted(CREATED_AT, author),
                HistoryEntry.Change(first, "pending_review"),
                HistoryEntry.Change(second, "pending_review"),
            ),
            entries,
        )
    }

    @Test
    fun `a visitor sees one submission without an actor`() {
        val publicEvents = listOf(
            initial(StatusType.PUBLICATION, "unpublished", actor = null),
            initial(StatusType.RESOLUTION, "not_started", actor = null),
        )

        val entries = historyEntries(publicEvents)

        assertEquals(listOf<HistoryEntry>(HistoryEntry.Submitted(CREATED_AT, null)), entries)
    }

    @Test
    fun `the submission takes the earliest time and the first actor that was sent`() {
        val events = listOf(
            initial(StatusType.MODERATION, "pending_review", actor = null, at = "2026-12-02T10:51:30.000000Z"),
            initial(StatusType.PUBLICATION, "unpublished", actor = author, at = "2026-12-02T10:51:29.000000Z"),
        )

        val entry = historyEntries(events).single() as HistoryEntry.Submitted

        assertEquals("2026-12-02T10:51:29.000000Z", entry.createdAt)
        assertEquals(author, entry.actor)
    }

    @Test
    fun `the submission stands where the first initial event stood`() {
        val early = change("c0", "2026-12-01T00:00:00.000000Z")
        val late = change("c1", "2026-12-05T15:39:28.853545Z")

        val entries = historyEntries(listOf(early) + ownerInitial + late)

        assertEquals(3, entries.size)
        assertTrue(entries[0] is HistoryEntry.Change)
        assertTrue(entries[1] is HistoryEntry.Submitted)
        assertTrue(entries[2] is HistoryEntry.Change)
    }

    @Test
    fun `without initial events every row is a change`() {
        val only = change("c1", "2026-12-05T15:39:28.853545Z")

        assertEquals(listOf<HistoryEntry>(HistoryEntry.Change(only, "pending_review")), historyEntries(listOf(only)))
    }

    @Test
    fun `no events give no entries`() {
        assertEquals(emptyList<HistoryEntry>(), historyEntries(emptyList()))
    }

    private companion object {
        const val CREATED_AT = "2026-12-02T10:51:29.168550Z"
    }
}
