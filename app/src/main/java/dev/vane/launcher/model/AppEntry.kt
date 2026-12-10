package dev.vane.launcher.model

import androidx.compose.runtime.Immutable

@Immutable
data class AppEntry(
    val packageName: String,
    val activityName: String,
    val label: String,
    val isLeanback: Boolean,
    val versionCode: Long,
    val lastUpdateTime: Long,
) {
    val artCacheKey: String
        get() = "${packageName}_${versionCode}_${lastUpdateTime}"
}

data class RawAppCandidate(
    val packageName: String,
    val activityName: String,
    val label: String,
    val versionCode: Long,
    val lastUpdateTime: Long,
)
