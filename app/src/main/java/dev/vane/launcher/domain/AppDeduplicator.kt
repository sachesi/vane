package dev.vane.launcher.domain

import dev.vane.launcher.model.AppEntry
import dev.vane.launcher.model.RawAppCandidate

object AppDeduplicator {

    fun deduplicate(
        leanbackCandidates: List<RawAppCandidate>,
        launcherCandidates: List<RawAppCandidate>,
        excludedPackage: String,
    ): List<AppEntry> {
        val entriesByPackage = LinkedHashMap<String, AppEntry>()

        for (candidate in leanbackCandidates) {
            if (isValidCandidate(candidate, excludedPackage)) {
                entriesByPackage.putIfAbsent(candidate.packageName, candidate.toEntry(isLeanback = true))
            }
        }

        for (candidate in launcherCandidates) {
            if (isValidCandidate(candidate, excludedPackage)) {
                entriesByPackage.putIfAbsent(candidate.packageName, candidate.toEntry(isLeanback = false))
            }
        }

        return entriesByPackage.values.sortedWith(
            compareBy<AppEntry> { it.label.lowercase() }
                .thenBy { it.packageName.lowercase() },
        )
    }

    private fun isValidCandidate(candidate: RawAppCandidate, excludedPackage: String): Boolean {
        return candidate.packageName.isNotBlank() &&
            candidate.activityName.isNotBlank() &&
            candidate.packageName != excludedPackage
    }

    private fun RawAppCandidate.toEntry(isLeanback: Boolean): AppEntry {
        val sanitizedLabel = LauncherConfigCodec.sanitizeText(label, MAX_LABEL_LENGTH)
        val resolvedLabel = sanitizedLabel.ifEmpty { packageName }
        return AppEntry(
            packageName = packageName,
            activityName = activityName,
            label = resolvedLabel,
            isLeanback = isLeanback,
            versionCode = versionCode,
            lastUpdateTime = lastUpdateTime,
        )
    }

    private const val MAX_LABEL_LENGTH = 128
}
