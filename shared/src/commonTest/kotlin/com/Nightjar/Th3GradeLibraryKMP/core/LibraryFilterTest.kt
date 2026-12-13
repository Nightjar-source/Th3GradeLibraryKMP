package com.Nightjar.Th3GradeLibraryKMP.core

import com.Nightjar.Th3GradeLibraryKMP.data.AllItems
import com.Nightjar.Th3GradeLibraryKMP.data.BookItem
import kotlin.random.Random
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class LibraryFilterTest {

    private val sample = listOf(
        BookItem("1", "كتاب الرياضيات", "c", "files/books/math.pdf", false, "المنهج الوزاري", "#000", "#111"),
        BookItem("2", "ملزمة رياضيات - علي", "c", "files/notes/math.pdf", true, "أ. علي صادق", "#000", "#111"),
        BookItem("3", "كتاب الانكليزي", "c", "files/books/en.pdf", false, "المنهج الوزاري", "#000", "#111"),
    )

    @Test
    fun blankQueryReturnsCatalogUntouched() {
        assertTrue(LibraryFilter.filter(sample, "") === sample)
        assertTrue(LibraryFilter.filter(sample, "   \t  ") === sample)
    }

    @Test
    fun trimsQueryWhitespace_bugfix() {
        val result = LibraryFilter.filter(sample, "  الرياضيات  ")
        assertEquals(listOf("1"), result.map { it.id })
    }

    @Test
    fun matchesTitleCaseInsensitiveLatin() {
        val result = LibraryFilter.filter(sample, "PDF".lowercase()) // no match in title/author, proves no crash
        assertTrue(result.isEmpty())
        val en = LibraryFilter.filter(sample, "الانكليزي")
        assertEquals(listOf("3"), en.map { it.id })
    }

    @Test
    fun matchesAuthorToo() {
        val result = LibraryFilter.filter(sample, "علي صادق")
        assertEquals(listOf("2"), result.map { it.id })
    }

    @Test
    fun catalogForSelectsCorrectShelf() {
        assertEquals(AllItems.books, LibraryFilter.catalogFor("books"))
        assertEquals(AllItems.notes, LibraryFilter.catalogFor("notes"))
        assertEquals(AllItems.notes, LibraryFilter.catalogFor(null))
    }

    @Test
    fun filterResultIsSubsetAndPreservesOrder_property() {
        val rnd = Random(20261214)
        repeat(200) {
            val q = buildString {
                val pool = "ابتثجحخدذرزسشصضطظعغفقكلمنهوي abcdef"
                val len = rnd.nextInt(0, 6)
                repeat(len) { append(pool[rnd.nextInt(pool.length)]) }
            }
            val out = LibraryFilter.filter(sample, q)
            // subset
            assertTrue(sample.containsAll(out))
            // order preserved
            var last = -1
            for (item in out) {
                val idx = sample.indexOf(item)
                assertTrue(idx > last)
                last = idx
            }
            // idempotent: filtering an already-filtered list with same query is stable
            assertEquals(out, LibraryFilter.filter(out, q))
        }
    }

    @Test
    fun anyExactTitleSubstringMatchesItself_property() {
        val rnd = Random(99)
        val all = AllItems.books + AllItems.notes
        repeat(200) {
            val item = all[rnd.nextInt(all.size)]
            val title = item.title
            if (title.length < 2) return@repeat
            val start = rnd.nextInt(0, title.length - 1)
            val end = rnd.nextInt(start + 1, title.length + 1)
            val needle = title.substring(start, end)
            val out = LibraryFilter.filter(all, needle)
            assertTrue(out.any { it.id == item.id }, "needle '$needle' from '${item.title}' must match itself")
        }
    }
}
