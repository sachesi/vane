package dev.vane.launcher.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class WallpaperBoundsTest {

    @Test
    fun validatesNormalWallpapersAndRejectsPixelFloodsAndInvalidBounds() {
        assertTrue(WallpaperBounds.isValidSourceDimensions(1920, 1080))
        assertTrue(WallpaperBounds.isValidSourceDimensions(3840, 2160))
        assertTrue(WallpaperBounds.isValidSourceDimensions(7680, 4320))

        assertFalse(WallpaperBounds.isValidSourceDimensions(0, 1080))
        assertFalse(WallpaperBounds.isValidSourceDimensions(-100, 1080))
        assertFalse(WallpaperBounds.isValidSourceDimensions(20_000, 1080))
        assertFalse(WallpaperBounds.isValidSourceDimensions(10_000, 10_000))
        assertFalse(WallpaperBounds.isValidSourceDimensions(Int.MAX_VALUE, Int.MAX_VALUE))
    }

    @Test
    fun calculatesDownsampleWithoutOverflow() {
        assertEquals(1, WallpaperBounds.calculateSampleSize(1920, 1080))
        assertEquals(2, WallpaperBounds.calculateSampleSize(3840, 2160))
        assertEquals(4, WallpaperBounds.calculateSampleSize(7680, 4320))
        assertEquals(
            WallpaperBounds.MAX_SAMPLE_SIZE,
            WallpaperBounds.calculateSampleSize(Int.MAX_VALUE, Int.MAX_VALUE),
        )
        assertEquals(1, WallpaperBounds.calculateSampleSize(0, 0))
    }
}
