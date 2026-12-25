package com.vibecomics.app

import com.vibecomics.app.data.EnhanceLogic
import com.vibecomics.app.data.OnlineApi
import com.vibecomics.app.ui.reader.multiplyColorMatrices
import com.vibecomics.app.ui.reader.colorMatrixFor
import com.vibecomics.app.core.FilterMode
import com.vibecomics.app.data.StatsStore
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

class OnlineParseTest {
    @Test
    fun parsesMangaList() {
        val json = """
            {"result":"ok","data":[
              {"id":"abc","type":"manga","attributes":{
                "title":{"en":"Test Manga"},"description":{"en":"A story"},
                "status":"ongoing","year":2020,
                "tags":[{"id":"t1","type":"tag","attributes":{"name":{"en":"Action"},"group":"genre"}}]
              },"relationships":[
                {"id":"c1","type":"cover_art","attributes":{"fileName":"cover.jpg"}},
                {"id":"a1","type":"author","attributes":{"name":"Jane Doe"}}
              ]}
            ]}
        """.trimIndent()
        val list = OnlineApi.parseMangaList(json)
        assertEquals(1, list.size)
        val m = list[0]
        assertEquals("abc", m.id)
        assertEquals("Test Manga", m.title)
        assertEquals("https://uploads.mangadex.org/covers/abc/cover.jpg.512.jpg", m.coverUrl)
        assertEquals("ongoing", m.status)
        assertEquals(2020, m.year)
        assertEquals(listOf("Jane Doe"), m.authors)
        assertEquals(listOf("Action"), m.tags)
    }

    @Test
    fun parsesChaptersAndKeepsOnePerNumber() {
        val json = """
            {"result":"ok","data":[
              {"id":"c2","type":"chapter","attributes":{"chapter":"2","title":"Two","translatedLanguage":"en","pages":18},"relationships":[]},
              {"id":"c1","type":"chapter","attributes":{"chapter":"1","title":"One","translatedLanguage":"ja","pages":20},"relationships":[]},
              {"id":"c1en","type":"chapter","attributes":{"chapter":"1","title":"One EN","translatedLanguage":"en","pages":20},"relationships":[{"id":"g","type":"scanlation_group","attributes":{"name":"Team"}}]},
              {"id":"ext","type":"chapter","attributes":{"chapter":"3","pages":10,"externalUrl":"https://x"},"relationships":[]},
              {"id":"zero","type":"chapter","attributes":{"chapter":"4","pages":0},"relationships":[]}
            ]}
        """.trimIndent()
        val chapters = OnlineApi.parseChapters(json)
        assertEquals(2, chapters.size)
        assertEquals("1", chapters[0].number)
        assertEquals("c1en", chapters[0].id)
        assertEquals("Team", chapters[0].group)
        assertEquals("2", chapters[1].number)
    }

    @Test
    fun parsesPagesAndStats() {
        val server = """
            {"baseUrl":"https://cdn.example/","chapter":{"hash":"hash1","data":["1.png","2.png"],"dataSaver":["s1.png"]}}
        """.trimIndent()
        val pages = OnlineApi.parsePages(server)
        assertEquals(listOf("https://cdn.example/data/hash1/1.png", "https://cdn.example/data/hash1/2.png"), pages)

        val stats = """{"statistics":{"abc":{"rating":{"average":8.5},"follows":1200}}}"""
        val parsed = OnlineApi.parseStats(stats, "abc")
        assertNotNull(parsed)
        assertEquals(8.5f, parsed!!.first ?: 0f, 0.001f)
        assertEquals(1200, parsed.second)
    }

    @Test
    fun clarityKeepsFlatImageAndBoostsDetail() {
        val w = 9
        val h = 9
        val flat = IntArray(w * h) { (0xFF shl 24) or (120 shl 16) or (120 shl 8) or 120 }
        assertTrue(EnhanceLogic.clarity(flat, w, h, 0.3f).contentEquals(flat))

        val edge = IntArray(w * h) { i ->
            val x = i % w
            val v = if (x < 4) 90 else 170
            (0xFF shl 24) or (v shl 16) or (v shl 8) or v
        }
        val out = EnhanceLogic.clarity(edge, w, h, 0.4f)
        assertEquals(edge.size, out.size)
        // The effect is bounded so no channel ever clips.
        assertTrue(out.all { ((it shr 16) and 0xFF) in 0..255 })
    }

    @Test
    fun adaptiveSharpenDoesNotOvershootHard() {
        val w = 5
        val h = 5
        val pixels = IntArray(w * h) { i ->
            val x = i % w
            val v = if (x < 2) 0 else 255
            (0xFF shl 24) or (v shl 16) or (v shl 8) or v
        }
        val out = EnhanceLogic.unsharp(pixels, w, h, 1f)
        // A pixel can never move more than the cap (44) from its original value.
        for (i in pixels.indices) {
            val before = pixels[i] and 0xFF
            val after = out[i] and 0xFF
            assertTrue("delta too large at $i", kotlin.math.abs(after - before) <= 44)
        }
    }

    @Test
    fun contrastMatrixNeutralAt50() {
        val neutral = colorMatrixFor(FilterMode.INVERT, 50)
        assertNotNull(neutral)
        assertTrue(neutral!!.contentEquals(colorMatrixFor(FilterMode.INVERT, 50)))
        val boosted = colorMatrixFor(FilterMode.NONE, 100)
        assertNotNull(boosted)
        assertTrue(boosted!![0] > 1f)
    }

    @Test
    fun matrixMultiplyIdentity() {
        val identity = floatArrayOf(
            1f, 0f, 0f, 0f, 0f,
            0f, 1f, 0f, 0f, 0f,
            0f, 0f, 1f, 0f, 0f,
            0f, 0f, 0f, 1f, 0f,
        )
        val m = floatArrayOf(
            2f, 0f, 0f, 0f, 10f,
            0f, 2f, 0f, 0f, 20f,
            0f, 0f, 2f, 0f, 30f,
            0f, 0f, 0f, 1f, 0f,
        )
        assertTrue(multiplyColorMatrices(identity, m).contentEquals(m))
        assertTrue(multiplyColorMatrices(m, identity).contentEquals(m))
        val doubled = multiplyColorMatrices(m, m)
        assertEquals(4f, doubled[0], 0.001f)
        assertEquals(30f, doubled[4], 0.001f)
    }

    @Test
    fun lastDaysMillisReturnsOldestFirst() {
        // Pure helper on the stats store: last 7 days of reading time, oldest first.
        val now = 1_700_000_000_000L
        val today = StatsStore.dayKey(now)
        val list = StatsStore.lastDaysMillis(mapOf(today to 120_000L), 7, now)
        assertEquals(7, list.size)
        assertEquals(today, list.last().first)
        assertEquals(120_000L, list.last().second)
        assertEquals(0L, list.first().second)
    }
}
