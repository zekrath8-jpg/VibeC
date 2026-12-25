package com.vibecomics.app

import com.vibecomics.app.core.NaturalOrder
import com.vibecomics.app.core.isJunkEntry
import com.vibecomics.app.data.sampleSizeFor
import com.vibecomics.app.ui.reader.TapZone
import com.vibecomics.app.ui.reader.buildSpreads
import com.vibecomics.app.ui.reader.pageDeltaForZone
import com.vibecomics.app.ui.reader.spreadIndexOfPage
import com.vibecomics.app.ui.reader.tapZoneFor
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ReaderLogicTest {

    @Test
    fun naturalOrderSortsPageNumbersNumerically() {
        val names = listOf("page10.jpg", "page2.jpg", "page1.jpg", "page20.jpg", "page3.jpg")
        val sorted = names.sortedWith(NaturalOrder)
        assertEquals(listOf("page1.jpg", "page2.jpg", "page3.jpg", "page10.jpg", "page20.jpg"), sorted)
    }

    @Test
    fun naturalOrderHandlesNestedPathsAndLeadingZeros() {
        val names = listOf("ch2/001.jpg", "ch1/010.jpg", "ch1/002.jpg", "ch10/1.jpg")
        val sorted = names.sortedWith(NaturalOrder)
        assertEquals(listOf("ch1/002.jpg", "ch1/010.jpg", "ch2/001.jpg", "ch10/1.jpg"), sorted)
    }

    @Test
    fun junkEntriesAreIgnored() {
        assertTrue(isJunkEntry("__MACOSX/._page1.jpg"))
        assertTrue(isJunkEntry("folder/._page1.jpg"))
        assertTrue(isJunkEntry("folder/.hidden.png"))
        assertFalse(isJunkEntry("chapter1/page_001.jpg"))
    }

    @Test
    fun sampleSizePicksPowerOfTwo() {
        assertEquals(1, sampleSizeFor(1080, 1920, 1080, 1000))
        assertEquals(2, sampleSizeFor(4000, 6000, 1080, 2400))
        assertEquals(4, sampleSizeFor(8000, 12000, 1080, 2400))
        assertEquals(1, sampleSizeFor(600, 800, 1080, 2400))
    }

    @Test
    fun spreadsWithCoverAlone() {
        assertEquals(emptyList<List<Int>>(), buildSpreads(0, true))
        assertEquals(listOf(listOf(0)), buildSpreads(1, true))
        assertEquals(listOf(listOf(0), listOf(1, 2), listOf(3, 4)), buildSpreads(5, true))
        assertEquals(listOf(listOf(0), listOf(1, 2), listOf(3)), buildSpreads(4, true))
    }

    @Test
    fun spreadsWithoutCoverAlone() {
        assertEquals(listOf(listOf(0, 1), listOf(2, 3)), buildSpreads(4, false))
        assertEquals(listOf(listOf(0, 1), listOf(2, 3), listOf(4)), buildSpreads(5, false))
        assertEquals(listOf(listOf(0, 1)), buildSpreads(2, false))
    }

    @Test
    fun spreadIndexOfPageFindsTheRightSpread() {
        val spreads = buildSpreads(6, true)
        assertEquals(0, spreadIndexOfPage(spreads, 0))
        assertEquals(1, spreadIndexOfPage(spreads, 2))
        assertEquals(2, spreadIndexOfPage(spreads, 4))
        assertEquals(0, spreadIndexOfPage(emptyList(), 3))
    }

    @Test
    fun tapZonesRespectDirection() {
        assertEquals(TapZone.LEFT, tapZoneFor(0.1f))
        assertEquals(TapZone.CENTER, tapZoneFor(0.5f))
        assertEquals(TapZone.RIGHT, tapZoneFor(0.9f))
        assertEquals(0, pageDeltaForZone(TapZone.CENTER, false))
        assertEquals(-1, pageDeltaForZone(TapZone.LEFT, false))
        assertEquals(1, pageDeltaForZone(TapZone.RIGHT, false))
        assertEquals(1, pageDeltaForZone(TapZone.LEFT, true))
        assertEquals(-1, pageDeltaForZone(TapZone.RIGHT, true))
    }
}
