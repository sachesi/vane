package dev.vane.launcher.domain

import dev.vane.launcher.model.RawAppCandidate
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class AppDeduplicatorTest {

    @Test
    fun mergesLeanbackAndStandardLaunchersWithoutDuplicates() {
        val leanback = listOf(
            candidate("com.media.player", ".TvActivity", "Media Player"),
            candidate("com.tv.only", ".MainTv", "TV Only"),
        )
        val launcher = listOf(
            candidate("com.media.player", ".PhoneActivity", "Media Player Mobile"),
            candidate("com.sideload.browser", ".BrowserActivity", "Browser"),
        )

        val result = AppDeduplicator.deduplicate(
            leanbackCandidates = leanback,
            launcherCandidates = launcher,
            excludedPackage = "dev.vane.launcher",
        )

        assertEquals(3, result.size)
        assertEquals(listOf("com.sideload.browser", "com.media.player", "com.tv.only"), result.map { it.packageName })

        val mediaEntry = result.first { it.packageName == "com.media.player" }
        assertTrue(mediaEntry.isLeanback)
        assertEquals(".TvActivity", mediaEntry.activityName)
        assertEquals("Media Player", mediaEntry.label)

        val browserEntry = result.first { it.packageName == "com.sideload.browser" }
        assertFalse(browserEntry.isLeanback)
        assertEquals(".BrowserActivity", browserEntry.activityName)
    }

    @Test
    fun excludesSelfPackageAndBlankEntries() {
        val leanback = listOf(
            candidate("dev.vane.launcher", ".MainActivity", "Vane"),
            candidate("", ".Empty", "Empty"),
            candidate("com.valid.app", "", "No Activity"),
            candidate("com.valid.app", ".Main", "Valid App"),
        )

        val result = AppDeduplicator.deduplicate(
            leanbackCandidates = leanback,
            launcherCandidates = emptyList(),
            excludedPackage = "dev.vane.launcher",
        )

        assertEquals(1, result.size)
        assertEquals("com.valid.app", result.first().packageName)
    }

    @Test
    fun deduplicatesRepeatedActivitiesWithinSameCategoryAndFallsBackToPackageLabel() {
        val launcher = listOf(
            candidate("com.alpha.tool", ".First", "   "),
            candidate("com.alpha.tool", ".Second", "Ignored Duplicate"),
            candidate("com.beta.tool", ".Main", "alpha tool"),
        )

        val result = AppDeduplicator.deduplicate(
            leanbackCandidates = emptyList(),
            launcherCandidates = launcher,
            excludedPackage = "dev.vane.launcher",
        )

        assertEquals(2, result.size)
        assertEquals("com.beta.tool", result[0].packageName)
        assertEquals("com.alpha.tool", result[1].packageName)
        assertEquals("com.alpha.tool", result[1].label)
        assertEquals(".First", result[1].activityName)
    }

    @Test
    fun sanitizesControlCharsAndCapsOversizedThirdPartyLabels() {
        val maliciousLabel = "App\u0000\n\u202E" + "X".repeat(300)
        val result = AppDeduplicator.deduplicate(
            leanbackCandidates = listOf(candidate("com.third.party", ".Main", maliciousLabel)),
            launcherCandidates = emptyList(),
            excludedPackage = "dev.vane.launcher",
        )

        assertEquals(1, result.size)
        val sanitized = result.single().label
        assertEquals(128, sanitized.length)
        assertTrue(sanitized.none { it.isISOControl() || it.category == CharCategory.FORMAT })
    }

    private fun candidate(pkg: String, activity: String, label: String): RawAppCandidate {
        return RawAppCandidate(
            packageName = pkg,
            activityName = activity,
            label = label,
            versionCode = 1L,
            lastUpdateTime = 1000L,
        )
    }
}
