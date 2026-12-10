package dev.vane.launcher.model

import androidx.compose.runtime.Immutable
import kotlinx.serialization.Serializable

@Serializable
enum class RowType {
    FAVORITES,
    ALL_APPS,
    CUSTOM,
}

@Serializable
enum class TileSize {
    COMPACT,
    MEDIUM,
    LARGE,
}

@Immutable
@Serializable
data class RowConfig(
    val id: String,
    val type: RowType,
    val customTitle: String? = null,
    val packageOrder: List<String> = emptyList(),
)

@Immutable
@Serializable
data class LauncherConfig(
    val schemaVersion: Int = CURRENT_SCHEMA_VERSION,
    val rows: List<RowConfig> = defaultRows(),
    val hiddenPackages: Set<String> = emptySet(),
    val tileSize: TileSize = TileSize.MEDIUM,
    val wallpaperDim: Float = DEFAULT_WALLPAPER_DIM,
) {
    companion object {
        const val CURRENT_SCHEMA_VERSION = 1
        const val FAVORITES_ROW_ID = "favorites"
        const val MIN_WALLPAPER_DIM = 0.0f
        const val MAX_WALLPAPER_DIM = 0.9f
        const val DEFAULT_WALLPAPER_DIM = 0.55f

        fun defaultRows(): List<RowConfig> = listOf(
            RowConfig(id = FAVORITES_ROW_ID, type = RowType.FAVORITES),
        )
    }
}
