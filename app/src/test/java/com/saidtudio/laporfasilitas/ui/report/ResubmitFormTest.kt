package com.saidtudio.laporfasilitas.ui.report

import com.saidtudio.laporfasilitas.data.model.Actor
import com.saidtudio.laporfasilitas.data.model.Category
import com.saidtudio.laporfasilitas.data.model.Location
import com.saidtudio.laporfasilitas.data.model.Report
import com.saidtudio.laporfasilitas.data.model.ResolutionStatus
import com.saidtudio.laporfasilitas.data.model.StatusEvent
import com.saidtudio.laporfasilitas.data.model.StatusType
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/** The revision rules, checked without a phone or a network. */
class ResubmitFormTest {

    private val original = Report(
        id = "r1",
        category = Category(id = "c1", name = "Jalan", slug = "jalan"),
        title = "Jalan berlubang",
        description = "Lubang besar di tengah jalan.",
        location = Location(latitude = -0.5022, longitude = 117.1537, address = "Depan toko"),
        resolutionStatus = ResolutionStatus.NOT_STARTED,
        createdAt = "2026-12-02T10:51:29.000000Z",
    )

    private val valid = ResubmitInput(
        title = "Jalan berlubang",
        description = "Lubang besar di tengah jalan.",
        address = "Depan toko",
        note = "",
        existingPhotoCount = 1,
        newPhotoCount = 0,
    )

    private fun event(
        id: String,
        at: String,
        newStatus: String,
        reason: String?,
        type: String = StatusType.MODERATION,
    ) = StatusEvent(
        id = id,
        statusType = type,
        oldStatus = "pending_review",
        newStatus = newStatus,
        reason = reason,
        actor = Actor(id = "a", name = "Admin"),
        createdAt = at,
    )

    @Test
    fun `an untouched revision has no problems`() {
        assertTrue(validateResubmit(valid).isEmpty())
    }

    @Test
    fun `title and description are required and limited`() {
        val empty = validateResubmit(valid.copy(title = "  ", description = ""))
        assertEquals(ResubmitError.TITLE_REQUIRED, empty[ResubmitField.TITLE])
        assertEquals(ResubmitError.DESCRIPTION_REQUIRED, empty[ResubmitField.DESCRIPTION])

        val tooLong = validateResubmit(
            valid.copy(
                title = "a".repeat(ReportRules.MAX_TITLE_LENGTH + 1),
                description = "a".repeat(ReportRules.MAX_DESCRIPTION_LENGTH + 1),
            ),
        )
        assertEquals(ResubmitError.TITLE_TOO_LONG, tooLong[ResubmitField.TITLE])
        assertEquals(ResubmitError.DESCRIPTION_TOO_LONG, tooLong[ResubmitField.DESCRIPTION])
    }

    @Test
    fun `the note limit is inclusive and counts the trimmed text`() {
        assertTrue(validateResubmit(valid.copy(note = "a".repeat(ResubmitRules.MAX_NOTE_LENGTH))).isEmpty())
        assertTrue(validateResubmit(valid.copy(note = " " + "a".repeat(ResubmitRules.MAX_NOTE_LENGTH) + " ")).isEmpty())
        assertEquals(
            ResubmitError.NOTE_TOO_LONG,
            validateResubmit(valid.copy(note = "a".repeat(ResubmitRules.MAX_NOTE_LENGTH + 1)))[ResubmitField.NOTE],
        )
    }

    @Test
    fun `the address is limited`() {
        val problems = validateResubmit(valid.copy(address = "a".repeat(ReportRules.MAX_ADDRESS_LENGTH + 1)))
        assertEquals(ResubmitError.ADDRESS_TOO_LONG, problems[ResubmitField.ADDRESS])
    }

    @Test
    fun `existing and added photos together cannot pass five`() {
        assertTrue(validateResubmit(valid.copy(existingPhotoCount = 3, newPhotoCount = 2)).isEmpty())
        assertEquals(
            ResubmitError.TOO_MANY_PHOTOS,
            validateResubmit(valid.copy(existingPhotoCount = 3, newPhotoCount = 3))[ResubmitField.PHOTOS],
        )
    }

    @Test
    fun `photos can only be added up to what is left`() {
        assertEquals(4, remainingPhotoSlots(1))
        assertEquals(0, remainingPhotoSlots(5))
        assertEquals(0, remainingPhotoSlots(7))
    }

    @Test
    fun `nothing changed sends no content, only the note`() {
        val changes = resubmitChanges(original, "c1", original.title, original.description, "Depan toko", "")

        assertNull(changes.categoryId)
        assertNull(changes.title)
        assertNull(changes.description)
        assertNull(changes.location)
        assertNull(changes.note)
    }

    @Test
    fun `only what differs is sent, and text is trimmed`() {
        val changes = resubmitChanges(original, "c2", "  Jalan rusak parah ", original.description, "Depan toko", "  Sudah saya foto ulang.  ")

        assertEquals("c2", changes.categoryId)
        assertEquals("Jalan rusak parah", changes.title)
        assertNull(changes.description)
        assertNull(changes.location)
        assertEquals("Sudah saya foto ulang.", changes.note)
    }

    @Test
    fun `whitespace around an unchanged value is not a change`() {
        val changes = resubmitChanges(original, "c1", " Jalan berlubang ", "  Lubang besar di tengah jalan.\n", " Depan toko ", "")

        assertNull(changes.title)
        assertNull(changes.description)
        assertNull(changes.location)
    }

    @Test
    fun `a new address is sent with the original coordinates, never a fresh GPS reading`() {
        val changes = resubmitChanges(original, "c1", original.title, original.description, "Depan toko, dekat tiang listrik", "")

        assertEquals(Location(-0.5022, 117.1537, "Depan toko, dekat tiang listrik"), changes.location)
    }

    @Test
    fun `clearing the address sends the location without one`() {
        val changes = resubmitChanges(original, "c1", original.title, original.description, "   ", "")

        assertEquals(Location(-0.5022, 117.1537, null), changes.location)
    }

    @Test
    fun `an address added to a report that had none is a change`() {
        val bare = original.copy(location = original.location.copy(address = null))

        assertNull(resubmitChanges(bare, "c1", bare.title, bare.description, "", "").location)
        assertEquals(
            Location(-0.5022, 117.1537, "Dekat sekolah"),
            resubmitChanges(bare, "c1", bare.title, bare.description, "Dekat sekolah", "").location,
        )
    }

    @Test
    fun `a report without a category never sends one that was not picked`() {
        val none = original.copy(category = null)

        assertNull(resubmitChanges(none, null, none.title, none.description, "Depan toko", "").categoryId)
        assertEquals("c1", resubmitChanges(none, "c1", none.title, none.description, "Depan toko", "").categoryId)
    }

    @Test
    fun `the note shown is the reason of the latest move to needs revision`() {
        val history = listOf(
            event("1", "2026-12-01T08:00:00.000000Z", "needs_revision", "Foto kurang jelas."),
            event("2", "2026-12-02T08:00:00.000000Z", "pending_review", "Diperbaiki."),
            event("3", "2026-12-03T08:00:00.000000Z", "needs_revision", "  Tambahkan foto dari sudut lain.  "),
        )

        assertEquals("Tambahkan foto dari sudut lain.", latestRevisionNote(history))
    }

    @Test
    fun `history out of order still finds the latest note`() {
        val history = listOf(
            event("late", "2026-12-03T08:00:00.000000Z", "needs_revision", "Yang terbaru."),
            event("early", "2026-12-01T08:00:00.000000Z", "needs_revision", "Yang lama."),
        )

        assertEquals("Yang terbaru.", latestRevisionNote(history))
    }

    @Test
    fun `no revision request, a blank reason, or another status type means no note`() {
        assertNull(latestRevisionNote(emptyList()))
        assertNull(latestRevisionNote(listOf(event("1", "2026-12-01T08:00:00.000000Z", "needs_revision", "   "))))
        assertNull(latestRevisionNote(listOf(event("1", "2026-12-01T08:00:00.000000Z", "needs_revision", null))))
        assertNull(latestRevisionNote(listOf(event("1", "2026-12-01T08:00:00.000000Z", "rejected", "Ditolak."))))
        assertNull(
            latestRevisionNote(
                listOf(event("1", "2026-12-01T08:00:00.000000Z", "needs_revision", "Bukan moderasi.", StatusType.RESOLUTION)),
            ),
        )
    }
}
