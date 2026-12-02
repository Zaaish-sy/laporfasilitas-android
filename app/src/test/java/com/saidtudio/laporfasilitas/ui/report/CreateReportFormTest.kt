package com.saidtudio.laporfasilitas.ui.report

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/** The create-report rules, checked without a phone or a network. */
class CreateReportFormTest {

    private val valid = CreateReportInput(
        categoryId = "cat-1",
        title = "Jalan berlubang",
        description = "Lubang besar di tengah jalan.",
        address = "",
        photoCount = 1,
        hasLocation = true,
    )

    @Test
    fun `a complete report has no problems`() {
        assertTrue(validate(valid).isEmpty())
    }

    @Test
    fun `an empty report reports every required field`() {
        val empty = CreateReportInput(null, "", "", "", photoCount = 0, hasLocation = false)

        assertEquals(
            setOf(
                CreateField.CATEGORY, CreateField.TITLE, CreateField.DESCRIPTION,
                CreateField.PHOTOS, CreateField.LOCATION,
            ),
            validate(empty).keys,
        )
    }

    @Test
    fun `a title of only spaces counts as missing`() {
        assertEquals(
            mapOf(CreateField.TITLE to CreateError.TITLE_REQUIRED),
            validate(valid.copy(title = "   ")),
        )
    }

    @Test
    fun `a title is too long only past the limit, and spaces around it do not count`() {
        val atLimit = "a".repeat(ReportRules.MAX_TITLE_LENGTH)

        assertTrue(validate(valid.copy(title = " $atLimit ")).isEmpty())
        assertEquals(
            mapOf(CreateField.TITLE to CreateError.TITLE_TOO_LONG),
            validate(valid.copy(title = atLimit + "a")),
        )
    }

    @Test
    fun `a description is too long only past the limit`() {
        val atLimit = "a".repeat(ReportRules.MAX_DESCRIPTION_LENGTH)

        assertTrue(validate(valid.copy(description = atLimit)).isEmpty())
        assertEquals(
            mapOf(CreateField.DESCRIPTION to CreateError.DESCRIPTION_TOO_LONG),
            validate(valid.copy(description = atLimit + "a")),
        )
    }

    @Test
    fun `the address is optional but limited`() {
        val atLimit = "a".repeat(ReportRules.MAX_ADDRESS_LENGTH)

        assertTrue(validate(valid.copy(address = "")).isEmpty())
        assertTrue(validate(valid.copy(address = atLimit)).isEmpty())
        assertEquals(
            mapOf(CreateField.ADDRESS to CreateError.ADDRESS_TOO_LONG),
            validate(valid.copy(address = atLimit + "a")),
        )
    }

    @Test
    fun `without a photo or a position the report is not ready`() {
        assertEquals(
            mapOf(CreateField.PHOTOS to CreateError.PHOTO_REQUIRED),
            validate(valid.copy(photoCount = 0)),
        )
        assertEquals(
            mapOf(CreateField.LOCATION to CreateError.LOCATION_REQUIRED),
            validate(valid.copy(hasLocation = false)),
        )
    }

    @Test
    fun `every error belongs to the field it is shown under`() {
        assertEquals(CreateField.PHOTOS, CreateError.PHOTO_REQUIRED.field)
        assertEquals(CreateField.DESCRIPTION, CreateError.DESCRIPTION_TOO_LONG.field)
    }

    @Test
    fun `photos are added in order up to the limit`() {
        val update = mergePhotos(current = listOf("a"), added = listOf("b", "c"), max = 5)

        assertEquals(listOf("a", "b", "c"), update.photos)
        assertEquals(0, update.droppedCount)
    }

    @Test
    fun `photos past the limit are dropped and counted`() {
        val update = mergePhotos(current = listOf("a", "b", "c"), added = listOf("d", "e", "f"), max = 5)

        assertEquals(listOf("a", "b", "c", "d", "e"), update.photos)
        assertEquals(1, update.droppedCount)
    }

    @Test
    fun `a photo already chosen is not added twice and is not counted as dropped`() {
        val update = mergePhotos(current = listOf("a", "b"), added = listOf("b", "c", "c"), max = 5)

        assertEquals(listOf("a", "b", "c"), update.photos)
        assertEquals(0, update.droppedCount)
    }

    @Test
    fun `a full list takes nothing and drops everything new`() {
        val full = listOf("a", "b", "c", "d", "e")
        val update = mergePhotos(current = full, added = listOf("f"), max = 5)

        assertEquals(full, update.photos)
        assertEquals(1, update.droppedCount)
    }
}
