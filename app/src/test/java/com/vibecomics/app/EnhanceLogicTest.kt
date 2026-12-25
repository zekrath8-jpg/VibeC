package com.vibecomics.app

import com.vibecomics.app.core.ComicKind
import com.vibecomics.app.data.EnhanceLogic
import com.vibecomics.app.data.Translator
import com.vibecomics.app.data.findSiblings
import com.vibecomics.app.data.siblingIndex
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder

class EnhanceLogicTest {
    @Test
    fun clampLimitsValues() {
        assertEquals(0, EnhanceLogic.clamp(-20))
        assertEquals(255, EnhanceLogic.clamp(300))
        assertEquals(128, EnhanceLogic.clamp(128))
    }

    @Test
    fun unsharpKeepsFlatImageUnchanged() {
        val w = 8
        val h = 8
        val gray = (0xFF shl 24) or (120 shl 16) or (120 shl 8) or 120
        val pixels = IntArray(w * h) { gray }
        val out = EnhanceLogic.unsharp(pixels, w, h, 0.5f)
        assertTrue(out.all { it == gray })
    }

    @Test
    fun unsharpIncreasesEdgeContrast() {
        val w = 5
        val h = 5
        val pixels = IntArray(w * h) { i ->
            val x = i % w
            val v = if (x < 2) 60 else 200
            (0xFF shl 24) or (v shl 16) or (v shl 8) or v
        }
        val out = EnhanceLogic.unsharp(pixels, w, h, 0.6f)
        assertEquals(pixels.size, out.size)
        // Alpha is preserved.
        assertEquals(0xFF, (out[0] ushr 24) and 0xFF)
        // The bright side of the edge gets brighter on a sharpen pass.
        val brightBefore = pixels[2] and 0xFF
        val brightAfter = out[2] and 0xFF
        assertTrue("bright edge should get brighter", brightAfter >= brightBefore)
        // Far pixels stay close to the original.
        assertEquals(pixels[0] and 0xFF, out[0] and 0xFF)
    }

    @Test
    fun toneBoostsSaturationAndKeepsAlpha() {
        val color = (0x80 shl 24) or (150 shl 16) or (100 shl 8) or 100
        val out = EnhanceLogic.tone(intArrayOf(color), 1.0f, 1.4f)
        assertEquals(0x80, (out[0] ushr 24) and 0xFF)
        val r = (out[0] shr 16) and 0xFF
        val g = (out[0] shr 8) and 0xFF
        assertTrue("red channel should separate from green", r - g > 150 - 100)
    }

    @Test
    fun toneContrastAroundMidGray() {
        val dark = (0xFF shl 24) or (80 shl 16) or (80 shl 8) or 80
        val light = (0xFF shl 24) or (180 shl 16) or (180 shl 8) or 180
        val out = EnhanceLogic.tone(intArrayOf(dark, light), 1.2f, 1.0f)
        assertTrue((out[0] shr 16 and 0xFF) < 80)
        assertTrue((out[1] shr 16 and 0xFF) > 180)
    }

    @Test
    fun enhancePixelsKeepsSize() {
        val pixels = IntArray(16) { i ->
            val v = i * 10
            (0xFF shl 24) or (v shl 16) or (v shl 8) or v
        }
        val out = EnhanceLogic.enhancePixels(pixels, 4, 4, 1.1f, 1.15f, 0.3f)
        assertEquals(16, out.size)
    }

    @Test
    fun parseTranslationResponseJoinsSegments() {
        val raw = "[[[\"سلام دنیا\\n\",\"Hello world\\n\",null],[\"چطوری؟\",\"How are you?\",null]],null,\"en\"]"
        assertEquals("سلام دنیا\nچطوری؟", Translator.parseResponse(raw))
        assertNull(Translator.parseResponse("not json"))
    }

    @Test
    fun chunkSplitsLongText() {
        val text = (1..40).joinToString(" ") { "sentence number $it is here." }
        val chunks = Translator.chunk(text, max = 120)
        assertTrue(chunks.size > 1)
        assertTrue(chunks.all { it.length <= 120 })
        assertEquals(text.replace(" ", ""), chunks.joinToString("").replace(" ", "").replace("\n", ""))
    }

    @Test
    fun chunkKeepsShortTextWhole() {
        assertEquals(listOf("hello"), Translator.chunk("  hello  ", max = 100))
        assertTrue(Translator.chunk("   ").isEmpty())
    }

    @Test
    fun siblingsListComicFilesInNaturalOrder() {
        val dir = TemporaryFolder()
        dir.create()
        try {
            val folder = dir.root
            listOf("ch10.cbz", "ch2.cbz", "ch1.pdf", "notes.txt", "cover.jpg").forEach { name ->
                java.io.File(folder, name).writeText("x")
            }
            java.io.File(folder, "sub").mkdir()
            val siblings = findSiblings(java.io.File(folder, "ch2.cbz").absolutePath, ComicKind.ARCHIVE)
            val names = siblings.map { java.io.File(it.path).name }
            assertEquals(listOf("ch1.pdf", "ch2.cbz", "ch10.cbz", "cover.jpg"), names)
            assertEquals(ComicKind.PDF, siblings[0].kind)
            assertEquals("ch1", siblings[0].title)
            val idx = siblingIndex(siblings, java.io.File(folder, "ch2.cbz").absolutePath)
            assertEquals(1, idx)
            assertNotNull(siblings.getOrNull(idx + 1))
            assertEquals(-1, siblingIndex(siblings, java.io.File(folder, "missing.cbz").absolutePath))
            // Folders produce sibling folders.
            val folderSiblings = findSiblings(java.io.File(folder, "sub").absolutePath, ComicKind.FOLDER)
            assertFalse(folderSiblings.isEmpty())
        } finally {
            dir.delete()
        }
    }

    @Test
    fun autoLevelsDoesNotBlowOutDarkScene() {
        val w = 16
        val h = 16
        // Intentional dark night panel: median ~32, highlights ~120
        val pixels = IntArray(w * h) { i ->
            val v = if (i % 10 == 0) 120 else 32
            (0xFF shl 24) or (v shl 16) or (v shl 8) or v
        }
        val stats = EnhanceLogic.analyze(pixels, w, h)
        assertTrue("night panel should be detected as dark scene", stats.isDarkScene)
        val out = EnhanceLogic.autoLevels(pixels, w, h)
        assertTrue("dark scene pixels must remain untouched", out.contentEquals(pixels))
    }

    @Test
    fun unsharpLimitsHaloOvershoot() {
        val w = 7
        val h = 7
        val pixels = IntArray(w * h) { i ->
            val x = i % w
            val v = if (x < 3) 40 else 210
            (0xFF shl 24) or (v shl 16) or (v shl 8) or v
        }
        val out = EnhanceLogic.unsharp(pixels, w, h, 1.0f)
        val brightEdge = out[3] and 0xFF
        val darkEdge = out[2] and 0xFF
        assertTrue("bright halo overshoot must stay tiny (<=218), got $brightEdge", brightEdge <= 218)
        assertTrue("dark halo overshoot must stay tiny (>=32), got $darkEdge", darkEdge >= 32)
    }

    @Test
    fun bilateralDenoisePreservesSharpEdge() {
        val w = 7
        val h = 7
        val pixels = IntArray(w * h) { i ->
            val x = i % w
            val v = if (x < 3) 20 else 235
            (0xFF shl 24) or (v shl 16) or (v shl 8) or v
        }
        val out = EnhanceLogic.bilateralDenoise(pixels, w, h, 0.7f, smoothChroma = true)
        val leftEdge = out[2] and 0xFF
        val rightEdge = out[3] and 0xFF
        assertTrue("left side of sharp edge must remain dark ($leftEdge)", leftEdge <= 25)
        assertTrue("right side of sharp edge must remain bright ($rightEdge)", rightEdge >= 230)
    }
}
