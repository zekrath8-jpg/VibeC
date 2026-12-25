package com.vibecomics.app

import com.vibecomics.app.data.EnhanceLogic
import com.vibecomics.app.data.Net
import com.vibecomics.app.data.OnlineApi
import com.vibecomics.app.data.Translator
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

class V15LogicTest {

    @Test
    fun parsesComickSearchList() {
        val json = """
            [{"id":27095,"hid":"71gMd0vF","slug":"00-solo-leveling","title":"Solo Leveling","rating":"9.2",
              "desc":"A weak hunter rises.","status":2,"year":2018,"country":"kr","media_type":"manga",
              "user_follow_count":195750,"genres":[5,7],
              "md_covers":[{"w":800,"h":1080,"b2key":"0GRgd.jpg"}]}]
        """.trimIndent()
        val list = OnlineApi.parseComickList(json)
        assertEquals(1, list.size)
        val m = list[0]
        assertEquals("00-solo-leveling", m.id)
        assertEquals("Solo Leveling", m.title)
        assertEquals("https://meo.comick.pictures/0GRgd.jpg", m.coverUrl)
        assertEquals("completed", m.status)
        assertEquals(2018, m.year)
        assertEquals(9.2f, m.rating ?: 0f, 0.01f)
        assertEquals(195750, m.follows)
        assertEquals(OnlineApi.SRC_COMICK, m.sourceId)
        assertTrue(m.tags.contains("Manhwa"))
    }

    @Test
    fun parsesComickChaptersAndPages() {
        val chaptersJson = """
            {"chapters":[
              {"hid":"c2","chap":"2","title":"Two","lang":"en","group_name":"Team","pages":0},
              {"hid":"c1","chap":"1.5","title":"","lang":"en","group_name":"Team"}
            ],"total":2}
        """.trimIndent()
        val chapters = OnlineApi.parseComickChapters(chaptersJson)
        assertEquals(2, chapters.size)
        assertEquals("1.5", chapters[0].number)
        assertEquals("2", chapters[1].number)
        assertEquals("Team", chapters[0].group)
        assertEquals(OnlineApi.SRC_COMICK, chapters[0].sourceId)

        val pagesJson = """{"chapter":{"md_images":[{"b2key":"aa.jpg"},{"b2key":"bb.jpg"}]}}"""
        assertEquals(
            listOf("https://meo.comick.pictures/aa.jpg", "https://meo.comick.pictures/bb.jpg"),
            OnlineApi.parseComickPages(pagesJson),
        )
        val arrayJson = """[{"b2key":"cc.jpg"},{"url":"https://cdn.example/dd.jpg"}]"""
        assertEquals(
            listOf("https://meo.comick.pictures/cc.jpg", "https://cdn.example/dd.jpg"),
            OnlineApi.parseComickPages(arrayJson),
        )
    }

    @Test
    fun parsesAsuraListChaptersAndPages() {
        val listJson = """
            {"data":[{"id":6182,"slug":"omniscient-first-person-s-viewpoint","title":"Omniscient",
              "description":"<p>Hello <strong>world</strong></p>","cover":"https://cdn.asurascans.com/x.webp",
              "status":"ongoing","type":"manhwa","author":"Gosok Doru","release_year":2026,
              "bookmark_count":5148,"rating":7,
              "genres":[{"id":1,"name":"Action","slug":"action"}]}],"meta":{"total":434,"has_more":true}}
        """.trimIndent()
        val list = OnlineApi.parseAsuraList(listJson)
        assertEquals(1, list.size)
        val m = list[0]
        assertEquals("omniscient-first-person-s-viewpoint", m.id)
        assertEquals("Hello world", m.description)
        assertEquals("https://cdn.asurascans.com/x.webp", m.coverUrl)
        assertEquals("ongoing", m.status)
        assertEquals(2026, m.year)
        assertEquals(listOf("Gosok Doru"), m.authors)
        assertEquals(listOf("Action"), m.tags)
        assertEquals(OnlineApi.SRC_ASURA, m.sourceId)

        val chaptersJson = """
            {"data":[
              {"id":1,"number":20,"page_count":20,"is_premium":false},
              {"id":2,"number":19,"page_count":17,"is_premium":false},
              {"id":3,"number":21,"page_count":12,"is_premium":true},
              {"id":4,"number":1.5,"page_count":9,"is_locked":false}
            ]}
        """.trimIndent()
        val chapters = OnlineApi.parseAsuraChapters(chaptersJson, "omniscient-first-person-s-viewpoint")
        assertEquals(3, chapters.size)
        assertEquals("1.5", chapters[0].number)
        assertEquals("19", chapters[1].number)
        assertEquals("20", chapters[2].number)
        assertEquals("omniscient-first-person-s-viewpoint|19", chapters[1].id)
        assertEquals(17, chapters[1].pages)

        val pagesJson = """
            {"data":{"is_locked":false,"chapter":{"pages":[
              {"url":"https://cdn.asurascans.com/a.webp","width":900,"height":13000},
              {"url":"https://cdn.asurascans.com/b.webp","width":900,"height":1200}
            ]}}}
        """.trimIndent()
        assertEquals(
            listOf("https://cdn.asurascans.com/a.webp", "https://cdn.asurascans.com/b.webp"),
            OnlineApi.parseAsuraPages(pagesJson),
        )
    }

    @Test
    fun interleavesSourcesRoundRobin() {
        fun m(src: String, id: String) = com.vibecomics.app.data.OnlineManga(
            id = id, title = id, coverUrl = null, sourceId = src,
        )
        val a = listOf(m("mangadex", "a1"), m("mangadex", "a2"))
        val b = listOf(m("comick", "b1"), m("comick", "b2"))
        val c = listOf(m("asura", "c1"))
        val merged = OnlineApi.interleave(listOf(a, b, c), 24)
        assertEquals(listOf("a1", "b1", "c1", "a2", "b2"), merged.map { it.id })
    }

    @Test
    fun detectsLanguagesAndChecksScripts() {
        assertEquals("ja", Translator.detectLanguage("こんにちは世界"))
        assertEquals("ko", Translator.detectLanguage("안녕하세요"))
        assertEquals("zh-CN", Translator.detectLanguage("你好世界"))
        assertEquals("en", Translator.detectLanguage("Hello world"))
        assertTrue(Translator.scriptOk("سلام دنیا", "fa"))
        assertFalse(Translator.scriptOk("Hello world", "fa"))
        assertTrue(Translator.scriptOk("Hello", "en"))
    }

    @Test
    fun cleansOcrTextForRealSentences() {
        // Japanese wrapped lines join without spaces.
        assertEquals("今日はとてもいい天気ですね", Translator.cleanText("今日はとても\nいい天気ですね", "ja"))
        // English wrapped lines keep one space and fix hyphenation.
        assertEquals("This is an example sentence.", Translator.cleanText("This is an exam-\nple   sentence.", "en"))
        // Korean keeps spaces between lines.
        assertEquals("안녕 하세요", Translator.cleanText("안녕\n하세요", "ko"))
        // Duplicate consecutive lines are removed.
        assertEquals("Hello there", Translator.cleanText("Hello there\nHello there", "en"))
        assertEquals("", Translator.cleanText("   \n  ", "en"))
    }

    @Test
    fun parsesTranslationProviders() {
        val google = """[[["سلام دنیا","hello world",null,null,3]],null,"en"]"""
        assertEquals("سلام دنیا", Translator.parseResponse(google))
        val mm = """{"responseData":{"translatedText":"سلام"}}"""
        assertEquals("سلام", Translator.parseMyMemory(mm))
        val warn = """{"responseData":{"translatedText":"MYMEMORY WARNING: YOU USED ALL AVAILABLE FREE TRANSLATIONS"}}"""
        assertEquals(null, Translator.parseMyMemory(warn))
        val lingva = """{"translation":"درود"}"""
        assertEquals("درود", Translator.parseLingva(lingva))
    }

    @Test
    fun chunksLongTextOnBoundaries() {
        val text = "First sentence. Second sentence! Third sentence? Fourth sentence."
        val parts = Translator.chunk(text, 40)
        assertTrue(parts.size >= 2)
        assertTrue(parts.all { it.length <= 40 })
        assertEquals(text, parts.joinToString(" "))
    }

    @Test
    fun autoLevelsStretchesFadedImageAndKeepsFlat() {
        val w = 16
        val h = 8
        val flat = IntArray(w * h) { (0xFF shl 24) or (120 shl 16) or (120 shl 8) or 120 }
        assertTrue(EnhanceLogic.autoLevels(flat, w, h).contentEquals(flat))

        // Faded gradient living between 90 and 170 becomes wider and stays in range.
        val faded = IntArray(w * h) { i ->
            val v = 90 + (i % w) * 5
            (0xFF shl 24) or (v shl 16) or (v shl 8) or v
        }
        val out = EnhanceLogic.autoLevels(faded, w, h)
        val beforeRange = (0 until w).map { (faded[it] and 0xFF) }.let { it.max() - it.min() }
        val afterRange = (0 until w).map { (out[it] and 0xFF) }.let { it.max() - it.min() }
        assertTrue("range should widen", afterRange > beforeRange)
        assertTrue(out.all { ((it shr 16) and 0xFF) in 0..255 })
    }

    @Test
    fun fastBoxBlurAndDetailBoostAreSafe() {
        val w = 12
        val h = 12
        val flat = IntArray(w * h) { (0xFF shl 24) or (100 shl 16) or (100 shl 8) or 100 }
        val blur = EnhanceLogic.boxBlurLuma(flat, w, h, 2)
        assertTrue(blur.all { kotlin.math.abs(it - 100f) < 0.01f })
        assertTrue(EnhanceLogic.detailBoost(flat, w, h, 0.8f).contentEquals(flat))

        val noisy = IntArray(w * h) { i ->
            val x = i % w
            val v = if (x % 2 == 0) 40 else 220
            (0xFF shl 24) or (v shl 16) or (v shl 8) or v
        }
        val boosted = EnhanceLogic.detailBoost(noisy, w, h, 1f)
        assertTrue(boosted.all { ((it shr 16) and 0xFF) in 0..255 })
    }

    @Test
    fun parsesNhentaiListDetailAndPages() {
        val listJson = """
            {"result":[{"id":707878,"media_id":"4421911","english_title":"Sample Manhwa",
              "japanese_title":null,"thumbnail":"galleries/4421911/thumb.webp","num_pages":33,
              "num_favorites":12,"tag_ids":[171254]}],"num_pages":1,"per_page":25,"total":1}
        """.trimIndent()
        val list = OnlineApi.parseNhentaiList(listJson)
        assertEquals(1, list.size)
        val m = list[0]
        assertEquals("707878", m.id)
        assertEquals("Sample Manhwa", m.title)
        assertEquals("https://t.nhentai.net/galleries/4421911/thumb.webp", m.coverUrl)
        assertEquals(OnlineApi.SRC_NHENTAI, m.sourceId)
        assertEquals(12, m.follows)

        val detailJson = """
            {"id":707878,"media_id":"4421911","title":{"english":"Sample Manhwa","pretty":"S"},
             "num_pages":2,"num_favorites":20,"tags":[
               {"type":"tag","name":"big breasts"},{"type":"language","name":"english"},
               {"type":"artist","name":"Some Artist"}],
             "pages":[{"number":1,"path":"galleries/4421911/1.webp"},
                       {"number":2,"path":"galleries/4421911/2.png"}]}
        """.trimIndent()
        val detail = OnlineApi.parseNhentaiDetail(detailJson, m)
        assertEquals(20, detail.follows)
        assertTrue(detail.tags.contains("big breasts"))
        assertFalse(detail.tags.contains("english"))
        assertEquals(listOf("Some Artist"), detail.authors)
        assertEquals(
            listOf(
                "https://i.nhentai.net/galleries/4421911/1.webp",
                "https://i.nhentai.net/galleries/4421911/2.png",
            ),
            OnlineApi.parseNhentaiPages(detailJson),
        )
    }

    @Test
    fun parsesClients5GoogleReply() {
        assertEquals("سلام", Translator.parseClients5("[\"سلام\"]"))
        assertEquals("سلام", Translator.parseClients5("[[\"سلام\",\"hello\"]]"))
        assertEquals(null, Translator.parseClients5("not json"))
    }

    @Test
    fun detectsCloudflareChallengePages() {
        val html = "<!DOCTYPE html><html><head><title>Just a moment...</title></head></html>".toByteArray()
        assertTrue(Net.looksLikeBlockPage(html))
        val json = "{\"result\":\"ok\"}".toByteArray()
        assertFalse(Net.looksLikeBlockPage(json))
        assertNotNull(Net.encode("a b"))
    }

    @Test
    fun prefersPersianTitlesAndChapters() {
        val mangaJson = """
            {"data":[{"id":"m1","attributes":{
              "title":{"en":"Solo Leveling","fa":"تک‌رو"},
              "description":{"en":"English desc","fa":"توضیح فارسی"},
              "status":"ongoing"
            },"relationships":[]}]}
        """.trimIndent()
        val faList = OnlineApi.parseMangaList(mangaJson, sourceId = OnlineApi.SRC_MANGADEX_FA, preferFa = true)
        assertEquals(1, faList.size)
        assertEquals("تک‌رو", faList[0].title)
        assertEquals("توضیح فارسی", faList[0].description)
        assertEquals(OnlineApi.SRC_MANGADEX_FA, faList[0].sourceId)

        // Persian chapter must win even when English appears AFTER it in the JSON feed.
        val chaptersJson = """
            {"data":[
              {"id":"ch-fa","attributes":{"chapter":"1","title":"اول","translatedLanguage":"fa","pages":20,"externalUrl":null},"relationships":[]},
              {"id":"ch-en","attributes":{"chapter":"1","title":"One","translatedLanguage":"en","pages":20,"externalUrl":null},"relationships":[]},
              {"id":"ch-en2","attributes":{"chapter":"2","title":"Two","translatedLanguage":"en","pages":18,"externalUrl":null},"relationships":[]}
            ]}
        """.trimIndent()
        val chapters = OnlineApi.parseChapters(chaptersJson, sourceId = OnlineApi.SRC_MANGADEX_FA)
        assertEquals(2, chapters.size)
        assertEquals("fa", chapters[0].lang)
        assertEquals("ch-fa", chapters[0].id)
        assertEquals("en", chapters[1].lang)

        val merged = OnlineApi.mergeComickChapters(
            faChapters = listOf(com.vibecomics.app.data.OnlineChapter("fa1", "1", "فصل ۱", "fa", 10, "FA Group", OnlineApi.SRC_COMICK)),
            enChapters = listOf(
                com.vibecomics.app.data.OnlineChapter("en1", "1", "Ch 1", "en", 10, "EN Group", OnlineApi.SRC_COMICK),
                com.vibecomics.app.data.OnlineChapter("en2", "2", "Ch 2", "en", 12, "EN Group", OnlineApi.SRC_COMICK),
            ),
        )
        assertEquals(2, merged.size)
        assertEquals("fa", merged[0].lang)
        assertEquals("en", merged[1].lang)
    }

    @Test
    fun notesSerializationClampsAndOrdersBounds() {
        val stroke = com.vibecomics.app.data.NoteStroke(
            notebookId = "nb1",
            color = 0xFFFFD54F,
            width = 5f,
            points = listOf(
                com.vibecomics.app.data.NotePoint(-0.25f, 1.4f),
                com.vibecomics.app.data.NotePoint(0.5f, 0.75f),
            ),
        )
        val restoredStroke = com.vibecomics.app.data.NoteStroke.fromJson(stroke.toJson())
        assertEquals(2, restoredStroke.points.size)
        assertEquals(0f, restoredStroke.points[0].x, 0.0001f)
        assertEquals(1f, restoredStroke.points[0].y, 0.0001f)
        assertEquals(0.5f, restoredStroke.points[1].x, 0.0001f)
        assertEquals(0.75f, restoredStroke.points[1].y, 0.0001f)

        val text = com.vibecomics.app.data.NoteText("nb1", -0.5f, 2.0f, "سلام", 0xFFFFFFFF, 14f)
        val restoredText = com.vibecomics.app.data.NoteText.fromJson(text.toJson())
        assertEquals(0f, restoredText.x, 0.0001f)
        assertEquals(1f, restoredText.y, 0.0001f)
        assertEquals("سلام", restoredText.text)

        val hl = com.vibecomics.app.data.Highlight("h1", "nb1", "/a", "Title", 0, 2, 0.9f, 1.3f, -0.1f, 0.2f, "text")
        val restoredHl = com.vibecomics.app.data.Highlight.fromJson(hl.toJson())
        assertEquals(0f, restoredHl.left, 0.0001f)
        assertEquals(0.9f, restoredHl.right, 0.0001f)
        assertEquals(0.2f, restoredHl.top, 0.0001f)
        assertEquals(1f, restoredHl.bottom, 0.0001f)
    }

    @Test
    fun pickReelPanelsSelectsSpreadAndSkipsCreditPage() {
        assertEquals(emptyList<String>(), com.vibecomics.app.ui.online.pickReelPanels(emptyList()))

        val shortList = listOf("p0", "p1", "p2")
        assertEquals(shortList, com.vibecomics.app.ui.online.pickReelPanels(shortList, maxCount = 5))

        val longList = (0 until 20).map { "p$it" }
        val picked = com.vibecomics.app.ui.online.pickReelPanels(longList, maxCount = 5)
        assertEquals(5, picked.size)
        assertFalse("should skip index 0 credit banner when >= 8 pages", picked.contains("p0"))
        assertEquals("p1", picked.first())
        assertEquals(picked.size, picked.distinct().size)
    }

    @Test
    fun chapterNormalizationAndDeduplicationPreventsMixing() {
        assertEquals("308", OnlineApi.normalizeChapterNumber("308.0"))
        assertEquals("308", OnlineApi.normalizeChapterNumber("00308"))
        assertEquals("308.5", OnlineApi.normalizeChapterNumber("308.50"))
        assertEquals("309", OnlineApi.normalizeChapterNumber(" 309 "))

        val dupComickJson = """
            {"chapters":[
              {"hid":"c308-short","chap":"308.0","title":"Old","lang":"en","group_name":"GrpA","pages":10},
              {"hid":"c308-full","chap":"308","title":"Full","lang":"en","group_name":"GrpB","pages":22},
              {"hid":"c309-en","chap":"309","title":"Next","lang":"en","group_name":"GrpB","pages":19},
              {"hid":"c309-fa","chap":"309.0","title":"بعدی","lang":"fa","group_name":"Persian","pages":18}
            ]}
        """.trimIndent()
        val parsed = OnlineApi.parseComickChapters(dupComickJson)
        assertEquals(2, parsed.size)
        assertEquals("c308-full", parsed[0].id)
        assertEquals(22, parsed[0].pages)
        assertEquals("c309-fa", parsed[1].id)
        assertEquals("fa", parsed[1].lang)
    }

    @Test
    fun parsePagesFallsBackToDataSaverWhenDataEmpty() {
        val json = """
            {"baseUrl":"https://uploads.example","chapter":{"hash":"abc","data":[],"dataSaver":["1.jpg","2.jpg"]}}
        """.trimIndent()
        assertEquals(
            listOf(
                "https://uploads.example/data-saver/abc/1.jpg",
                "https://uploads.example/data-saver/abc/2.jpg",
            ),
            OnlineApi.parsePages(json),
        )
    }

    @Test
    fun onlineRecentPersistsPageIndexAndDefaultsLegacyJson() {
        val recent = com.vibecomics.app.data.OnlineRecent(
            sourceId = OnlineApi.SRC_MANGADEX,
            mangaId = "m42",
            title = "Test Series",
            coverUrl = "https://example.com/c.jpg",
            chapterId = "ch-12",
            chapterLabel = "Ch. 12",
            updatedAt = 123456L,
            pageIndex = 7,
        )
        val restored = com.vibecomics.app.data.OnlineRecent.fromJson(recent.toJson())
        assertEquals(7, restored.pageIndex)
        assertEquals("ch-12", restored.chapterId)

        val legacy = org.json.JSONObject()
            .put("sourceId", OnlineApi.SRC_COMICK)
            .put("mangaId", "old-1")
            .put("title", "Legacy")
            .put("chapterId", "c1")
            .put("chapterLabel", "Ch. 1")
            .put("updatedAt", 99L)
        val restoredLegacy = com.vibecomics.app.data.OnlineRecent.fromJson(legacy)
        assertEquals(0, restoredLegacy.pageIndex)
    }

    @Test
    fun filterChapterBatchFiltersByRangeAndUnread() {
        fun ch(num: String, id: String = "id-$num") = com.vibecomics.app.data.OnlineChapter(
            id = id, number = num, title = "", lang = "en", pages = 10, group = "", sourceId = OnlineApi.SRC_MANGADEX,
        )
        val list = listOf(ch("1"), ch("2.5"), ch("3"), ch("4.0"), ch("5"), ch("extra"))
        val readIds = setOf("id-3")

        val range = com.vibecomics.app.ui.online.filterChapterBatch(
            chapters = list,
            fromNum = 4.0,
            toNum = 2.0,
            unreadOnly = false,
            isRead = { it.id in readIds },
        )
        assertEquals(listOf("2.5", "3", "4.0"), range.map { it.number })

        val unreadRange = com.vibecomics.app.ui.online.filterChapterBatch(
            chapters = list,
            fromNum = 2.0,
            toNum = 5.0,
            unreadOnly = true,
            isRead = { it.id in readIds },
        )
        assertEquals(listOf("2.5", "4.0", "5"), unreadRange.map { it.number })

        val unreadOnlyAll = com.vibecomics.app.ui.online.filterChapterBatch(
            chapters = list,
            fromNum = null,
            toNum = null,
            unreadOnly = true,
            isRead = { it.id in readIds },
        )
        assertEquals(listOf("1", "2.5", "4.0", "5", "extra"), unreadOnlyAll.map { it.number })
    }

    @Test
    fun groupDownloadsBySeriesGroupsAndOrdersChaptersNaturally() {
        fun task(
            id: String,
            sourceId: String,
            mangaId: String,
            title: String,
            chapterNumber: String,
            bytes: Long,
            updatedAt: Long,
        ) = com.vibecomics.app.data.DownloadTask(
            id = id,
            sourceId = sourceId,
            mangaId = mangaId,
            title = title,
            coverUrl = null,
            chapterId = "ch-$id",
            chapterLabel = "Ch. $chapterNumber",
            chapterNumber = chapterNumber,
            status = com.vibecomics.app.data.DownloadStatus.DONE,
            bytes = bytes,
            updatedAt = updatedAt,
        )

        val tasks = listOf(
            task("a1", OnlineApi.SRC_MANGADEX, "m1", "Alpha", "10", 100L, 1000L),
            task("a2", OnlineApi.SRC_MANGADEX, "m1", "Alpha", "2", 200L, 1200L),
            task("a3", OnlineApi.SRC_MANGADEX, "m1", "Alpha", "extra", 50L, 1100L),
            task("b1", OnlineApi.SRC_COMICK, "m2", "Beta", "1", 500L, 2000L),
            task("c1", OnlineApi.SRC_COMICK, "m1", "Alpha Mirror", "1", 300L, 1500L),
        )

        val groups = com.vibecomics.app.data.groupDownloadsBySeries(tasks)
        assertEquals(3, groups.size)
        // Ordered by latest updatedAt descending
        assertEquals(listOf("Beta", "Alpha Mirror", "Alpha"), groups.map { it.title })

        val alpha = groups.last()
        assertEquals(listOf("2", "10", "extra"), alpha.chapters.map { it.chapterNumber })
        assertEquals(350L, alpha.totalBytes)
    }

    @Test
    fun filterAndSortFavoritesFiltersByShelfAndSortsCorrectly() {
        fun manga(id: String) = com.vibecomics.app.data.OnlineManga(
            id = id, title = id, coverUrl = null, sourceId = OnlineApi.SRC_MANGADEX, sourceName = "MangaDex",
        )
        val m1 = manga("m1")
        val m2 = manga("m2")
        val m3 = manga("m3")
        val all = listOf(m1, m2, m3)

        val statuses = mapOf(
            "m1" to com.vibecomics.app.data.ReadingStatus.READING,
            "m2" to com.vibecomics.app.data.ReadingStatus.PLAN,
            "m3" to com.vibecomics.app.data.ReadingStatus.READING,
        )
        val updates = mapOf("m1" to 1, "m2" to 5, "m3" to 4)
        val unread = mapOf("m1" to 10, "m2" to 2, "m3" to 6)
        val recent = mapOf("m1" to 300L, "m2" to 100L, "m3" to 200L)

        val readingByUpdates = com.vibecomics.app.data.filterAndSortFavorites(
            favorites = all,
            statusFilter = com.vibecomics.app.data.ReadingStatus.READING,
            favSort = com.vibecomics.app.data.FavSort.UPDATES,
            statusOf = { statuses[it.id] },
            updatesOf = { updates[it.id] ?: 0 },
            unreadOf = { unread[it.id] ?: 0 },
            lastReadOf = { recent[it.id] ?: 0L },
        )
        assertEquals(listOf("m3", "m1"), readingByUpdates.map { it.id })

        val allByUnread = com.vibecomics.app.data.filterAndSortFavorites(
            favorites = all,
            statusFilter = null,
            favSort = com.vibecomics.app.data.FavSort.UNREAD,
            statusOf = { statuses[it.id] },
            updatesOf = { updates[it.id] ?: 0 },
            unreadOf = { unread[it.id] ?: 0 },
            lastReadOf = { recent[it.id] ?: 0L },
        )
        assertEquals(listOf("m1", "m3", "m2"), allByUnread.map { it.id })

        val allByRecent = com.vibecomics.app.data.filterAndSortFavorites(
            favorites = all,
            statusFilter = null,
            favSort = com.vibecomics.app.data.FavSort.RECENT,
            statusOf = { statuses[it.id] },
            updatesOf = { updates[it.id] ?: 0 },
            unreadOf = { unread[it.id] ?: 0 },
            lastReadOf = { recent[it.id] ?: 0L },
        )
        assertEquals(listOf("m1", "m3", "m2"), allByRecent.map { it.id })
    }

    @Test
    fun geminiBatchPayloadAndResponsePreserveExactIdAlignment() {
        val inputs = listOf("Stop right there!", "What the hell are you doing?", "No way...")
        val payload = com.vibecomics.app.data.GeminiTranslator.buildBatchPayload(
            texts = inputs,
            targetName = "Persian",
            sourceLang = "en",
            customPrompt = "",
            context = "Hero confronts villain",
            glossary = "Hero=قهرمان",
        )
        assertTrue(payload.contains(com.vibecomics.app.data.GeminiTranslator.DEFAULT_PROMPT.take(24)))
        assertTrue(payload.contains("Hero=قهرمان"))
        assertTrue(payload.contains("\"id\":2"))

        // Out-of-order JSON items must map back strictly to their original indices.
        val responseJson = """
            {"translations":[
                {"id":2,"translated":"امکان نداره..."},
                {"id":0,"translated":"همون‌جا وایسا!"},
                {"id":1,"translated":"چه غلطی داری می‌کنی؟"}
            ]}
        """.trimIndent()
        val parsed = com.vibecomics.app.data.GeminiTranslator.parseBatchResponse(responseJson, 3)
        assertEquals(
            listOf("همون‌جا وایسا!", "چه غلطی داری می‌کنی؟", "امکان نداره..."),
            parsed,
        )
        org.junit.Assert.assertNull(com.vibecomics.app.data.GeminiTranslator.parseBatchResponse("", 3))
    }

    @Test
    fun translationStableKeyIgnoresDimensionsAndSeparatesEngines() {
        val a = com.vibecomics.app.data.TranslationPipeline.cacheKey(
            path = "https://img/p1.jpg",
            index = 0,
            w = 1080,
            h = 4200,
            script = com.vibecomics.app.core.OcrScript.AUTO,
            target = "fa",
        )
        val b = com.vibecomics.app.data.TranslationPipeline.cacheKey(
            path = "https://img/p1.jpg",
            index = 0,
            w = 720,
            h = 2800,
            script = com.vibecomics.app.core.OcrScript.AUTO,
            target = "fa",
        )
        assertEquals(a, b)

        val geminiKey = com.vibecomics.app.data.TranslationPipeline.stableKey(
            "https://img/p1.jpg", 0, com.vibecomics.app.core.OcrScript.AUTO, "fa", com.vibecomics.app.core.TranslationEngine.GEMINI_AI
        )
        val googleKey = com.vibecomics.app.data.TranslationPipeline.stableKey(
            "https://img/p1.jpg", 0, com.vibecomics.app.core.OcrScript.AUTO, "fa", com.vibecomics.app.core.TranslationEngine.ONLINE_GOOGLE
        )
        org.junit.Assert.assertNotEquals(geminiKey, googleKey)
    }

    @Test
    fun mangaDexIgnoresNullAndVolumeFallbackAndNeverOverwritesRealChapter() {
        val json = """
            {"data":[
              {"id":"real-ch3","attributes":{"chapter":"3","volume":"3","title":"Real Three","translatedLanguage":"en","pages":18,"externalUrl":null},"relationships":[]},
              {"id":"extra-vol3","attributes":{"chapter":null,"volume":"3","title":null,"translatedLanguage":"en","pages":26,"externalUrl":null},"relationships":[]},
              {"id":"oneshot-null","attributes":{"chapter":null,"volume":null,"title":"Bonus","translatedLanguage":"en","pages":12,"externalUrl":null},"relationships":[]},
              {"id":"ch309","attributes":{"chapter":"309","volume":"30","title":"Three Oh Nine","translatedLanguage":"en","pages":20,"externalUrl":null},"relationships":[]},
              {"id":"ch308","attributes":{"chapter":"308","volume":"30","title":"Three Oh Eight","translatedLanguage":"en","pages":20,"externalUrl":null},"relationships":[]}
            ]}
        """.trimIndent()
        val chapters = OnlineApi.parseChapters(json, sourceId = OnlineApi.SRC_MANGADEX)
        // Must keep ALL 5 distinct chapters: real ch3, ch308, ch309, plus both unnumbered extras!
        assertEquals(5, chapters.size)
        val ch3 = chapters.first { it.id == "real-ch3" }
        assertEquals("3", ch3.number)
        assertEquals(18, ch3.pages)
        assertEquals("Real Three", ch3.title)

        val extraVol3 = chapters.first { it.id == "extra-vol3" }
        assertEquals("", extraVol3.number)
        assertEquals("Vol. 3", extraVol3.title)

        val oneshot = chapters.first { it.id == "oneshot-null" }
        assertEquals("", oneshot.number)
        assertEquals("Bonus", oneshot.title)

        // Numbered chapters strictly precede unnumbered extras in ascending order.
        assertEquals(listOf("real-ch3", "ch308", "ch309"), chapters.take(3).map { it.id })
        assertEquals(309.0, OnlineApi.parseChapterOrder("309a"), 0.0001)
    }

    @Test
    fun comickHandlesNullFieldsAndArrayGroupName() {
        val json = """
            {"chapters":[
              {"hid":"c1","chap":"308","title":null,"lang":"en","group_name":["Asura Scans","Alt"],"pages":15},
              {"hid":"c-extra-a","chap":null,"title":"Omake A","lang":"en","group_name":null,"pages":6},
              {"hid":"c-extra-b","chap":"null","title":"Omake B","lang":"en","group_name":"Grp","pages":8},
              {"hid":"c2","chap":"309","title":"Final","lang":"en","group_name":["Team X"],"pages":20}
            ]}
        """.trimIndent()
        val chapters = OnlineApi.parseComickChapters(json)
        assertEquals(4, chapters.size)
        assertEquals("308", chapters[0].number)
        assertEquals("", chapters[0].title)
        assertEquals("Asura Scans, Alt", chapters[0].group)
        assertEquals("309", chapters[1].number)
        assertEquals("Team X", chapters[1].group)
        assertEquals(setOf("c-extra-a", "c-extra-b"), chapters.drop(2).map { it.id }.toSet())
        assertTrue(chapters.drop(2).all { it.number.isBlank() })
    }

    @Test
    fun compareComicPathsAndBuildPagesKeepChaptersSeparatedAndNormalizeBackslashes() {
        val rawNames = listOf(
            "Ch10\\01.jpg",
            "Ch1-Extra\\01.jpg",
            "Ch1\\02.jpg",
            "Ch1\\01.jpg",
            "Ch2/01.jpg",
        )
        val sorted = rawNames.sortedWith { a, b -> com.vibecomics.app.data.compareComicPaths(a, b) }
        assertEquals(
            listOf(
                "Ch1\\01.jpg",
                "Ch1\\02.jpg",
                "Ch1-Extra\\01.jpg",
                "Ch2/01.jpg",
                "Ch10\\01.jpg",
            ),
            sorted,
        )
        val (pages, chapters) = com.vibecomics.app.data.buildPages(sorted)
        assertEquals(5, pages.size)
        assertEquals(4, chapters.size)
        assertEquals(listOf("Ch1", "Ch1-Extra", "Ch2", "Ch10"), chapters.map { it.title })
        assertEquals(listOf(0, 2, 3, 4), chapters.map { it.startPage })
        assertEquals(listOf("01.jpg", "02.jpg", "01.jpg", "01.jpg", "01.jpg"), pages.map { it.name })
        assertEquals(listOf(0, 0, 1, 2, 3), pages.map { it.chapter })
    }
}

