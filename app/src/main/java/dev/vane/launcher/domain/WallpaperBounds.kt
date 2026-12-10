package dev.vane.launcher.domain

object WallpaperBounds {
    const val MAX_OUTPUT_WIDTH_PX = 1920
    const val MAX_OUTPUT_HEIGHT_PX = 1080
    const val MAX_SOURCE_DIMENSION_PX = 16_384
    const val MAX_SOURCE_PIXELS = 64_000_000L
    const val MAX_SAMPLE_SIZE = 1024

    fun isValidSourceDimensions(width: Int, height: Int): Boolean {
        if (width !in 1..MAX_SOURCE_DIMENSION_PX || height !in 1..MAX_SOURCE_DIMENSION_PX) {
            return false
        }
        return width.toLong() * height.toLong() <= MAX_SOURCE_PIXELS
    }

    fun calculateSampleSize(width: Int, height: Int): Int {
        if (width <= 0 || height <= 0) return 1
        var sample = 1
        while (sample < MAX_SAMPLE_SIZE &&
            (width / sample > MAX_OUTPUT_WIDTH_PX || height / sample > MAX_OUTPUT_HEIGHT_PX)
        ) {
            sample *= 2
        }
        return sample
    }
}
