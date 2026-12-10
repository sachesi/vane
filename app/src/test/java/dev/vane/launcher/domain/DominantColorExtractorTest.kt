package dev.vane.launcher.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class DominantColorExtractorTest {

    @Test
    fun extractsWarmOrangeFromOrangeBanner() {
        val orange = 0xFFFF7A00.toInt()
        val white = 0xFFFFFFFF.toInt()
        val pixels = IntArray(100) { idx -> if (idx % 4 == 0) white else orange }

        val result = DominantColorExtractor.extractAmbientArgb(pixels)
        val r = (result ushr 16) and 0xFF
        val g = (result ushr 8) and 0xFF
        val b = result and 0xFF

        assertTrue("Expected red > green ($r vs $g)", r > g)
        assertTrue("Expected green > blue ($g vs $b)", g > b)
        assertTrue("Expected tamed brightness (r=$r)", r in 65..120)
    }

    @Test
    fun extractsBlueFromBlueBanner() {
        val blue = 0xFF2962FF.toInt()
        val pixels = IntArray(80) { blue }

        val result = DominantColorExtractor.extractAmbientArgb(pixels)
        val r = (result ushr 16) and 0xFF
        val g = (result ushr 8) and 0xFF
        val b = result and 0xFF

        assertTrue("Expected blue dominant ($r, $g, $b)", b > g && b > r)
    }

    @Test
    fun fallsBackForMonochromeOrTransparentPixels() {
        val grayPixels = IntArray(60) { 0xFF888888.toInt() }
        val transparentPixels = IntArray(60) { 0x00FF0000 }

        assertEquals(
            DominantColorExtractor.DEFAULT_AMBIENT_ARGB,
            DominantColorExtractor.extractAmbientArgb(grayPixels),
        )
        assertEquals(
            DominantColorExtractor.DEFAULT_AMBIENT_ARGB,
            DominantColorExtractor.extractAmbientArgb(transparentPixels),
        )
        assertEquals(
            DominantColorExtractor.DEFAULT_AMBIENT_ARGB,
            DominantColorExtractor.extractAmbientArgb(IntArray(0)),
        )
    }
}
