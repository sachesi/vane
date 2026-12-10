package dev.vane.launcher.domain

import kotlin.math.abs
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt

object DominantColorExtractor {

    const val DEFAULT_AMBIENT_ARGB: Int = 0xFF1B2E4B.toInt()
    private const val HUE_BINS = 18

    fun extractAmbientArgb(argbPixels: IntArray, fallbackArgb: Int = DEFAULT_AMBIENT_ARGB): Int {
        if (argbPixels.isEmpty()) return fallbackArgb

        val binWeight = FloatArray(HUE_BINS)
        val binR = FloatArray(HUE_BINS)
        val binG = FloatArray(HUE_BINS)
        val binB = FloatArray(HUE_BINS)

        for (pixel in argbPixels) {
            val alpha = (pixel ushr 24) and 0xFF
            if (alpha < 128) continue

            val r = ((pixel ushr 16) and 0xFF) / 255f
            val g = ((pixel ushr 8) and 0xFF) / 255f
            val b = (pixel and 0xFF) / 255f

            val maxC = max(r, max(g, b))
            val minC = min(r, min(g, b))
            val delta = maxC - minC
            if (maxC < 0.12f || delta < 0.08f) continue

            val sat = delta / maxC
            if (sat < 0.18f) continue

            val hue = computeHueDegrees(r, g, b, maxC, delta)
            val bin = ((hue / 360f) * HUE_BINS).toInt().coerceIn(0, HUE_BINS - 1)
            val luminanceWeight = 1f - abs(maxC - 0.62f)
            val weight = sat * sat * luminanceWeight.coerceAtLeast(0.15f)

            binWeight[bin] += weight
            binR[bin] += r * weight
            binG[bin] += g * weight
            binB[bin] += b * weight
        }

        var bestBin = -1
        var bestWeight = 0f
        for (i in 0 until HUE_BINS) {
            if (binWeight[i] > bestWeight) {
                bestWeight = binWeight[i]
                bestBin = i
            }
        }
        if (bestBin < 0 || bestWeight < 0.5f) return fallbackArgb

        val avgR = (binR[bestBin] / bestWeight).coerceIn(0f, 1f)
        val avgG = (binG[bestBin] / bestWeight).coerceIn(0f, 1f)
        val avgB = (binB[bestBin] / bestWeight).coerceIn(0f, 1f)

        return toTamedAmbientArgb(avgR, avgG, avgB)
    }

    private fun computeHueDegrees(r: Float, g: Float, b: Float, maxC: Float, delta: Float): Float {
        val raw = when (maxC) {
            r -> ((g - b) / delta) % 6f
            g -> ((b - r) / delta) + 2f
            else -> ((r - g) / delta) + 4f
        }
        val degrees = raw * 60f
        return if (degrees < 0f) degrees + 360f else degrees
    }

    private fun toTamedAmbientArgb(r: Float, g: Float, b: Float): Int {
        val maxC = max(r, max(g, b)).coerceAtLeast(0.001f)
        // Normalize peak brightness into a rich, non-glaring ambient glow (0.28..0.44)
        val targetPeak = maxC.coerceIn(0.28f, 0.44f)
        val scale = targetPeak / maxC
        val outR = (r * scale * 255f).roundToInt().coerceIn(0, 255)
        val outG = (g * scale * 255f).roundToInt().coerceIn(0, 255)
        val outB = (b * scale * 255f).roundToInt().coerceIn(0, 255)
        return (0xFF shl 24) or (outR shl 16) or (outG shl 8) or outB
    }
}
