package com.Nightjar.Th3GradeLibraryKMP.data

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class AllItemsInvariantTest {

    @Test
    fun idsAreUniqueAcrossBooksAndNotes() {
        val all = AllItems.books + AllItems.notes
        val ids = all.map { it.id }
        assertEquals(ids.size, ids.toSet().size, "duplicate IDs: ${ids.groupBy { it }.filter { it.value.size > 1 }.keys}")
    }

    @Test
    fun everyItemHasNonBlankEssentialFields() {
        val all = AllItems.books + AllItems.notes
        for (item in all) {
            assertTrue(item.id.isNotBlank(), "blank id")
            assertTrue(item.title.isNotBlank(), "blank title for ${item.id}")
            assertTrue(item.coverResName.isNotBlank(), "blank cover for ${item.id}")
            assertTrue(item.pdfPath.startsWith("files/"), "pdfPath must be under files/ for ${item.id}: ${item.pdfPath}")
            assertTrue(item.pdfPath.endsWith(".pdf"), "pdfPath must end with .pdf for ${item.id}: ${item.pdfPath}")
            assertTrue(item.author.isNotBlank(), "blank author for ${item.id}")
            assertTrue(item.colorStart.matches(Regex("#[0-9a-fA-F]{6}")), "bad colorStart for ${item.id}")
            assertTrue(item.colorEnd.matches(Regex("#[0-9a-fA-F]{6}")), "bad colorEnd for ${item.id}")
        }
    }

    @Test
    fun booksAndNotesFlagsAreConsistent() {
        assertTrue(AllItems.books.all { !it.isNote })
        assertTrue(AllItems.notes.all { it.isNote })
    }

    @Test
    fun getItemByIdResolvesEveryItem() {
        val all = AllItems.books + AllItems.notes
        for (item in all) {
            assertEquals(item, AllItems.getItemById(item.id))
        }
        assertEquals(null, AllItems.getItemById("does-not-exist"))
    }
}
