package dev.vane.launcher.model

import androidx.compose.runtime.Immutable

@Immutable
data class ResolvedRow(
    val config: RowConfig,
    val apps: List<AppEntry>,
)

@Immutable
data class HiddenAppItem(
    val packageName: String,
    val label: String?,
)

@Immutable
data class ContextMenuTarget(
    val app: AppEntry,
    val sourceRowId: String?,
    val canReorder: Boolean,
    val isPinned: Boolean,
)

@Immutable
data class ReorderTarget(
    val rowId: String,
    val packageName: String,
)

enum class SettingsSection {
    ROWS,
    HIDDEN_APPS,
    APPEARANCE,
    BACKUP,
    ABOUT,
}

enum class StatusMessage {
    EXPORT_SUCCESS,
    EXPORT_ERROR,
    IMPORT_SUCCESS,
    IMPORT_ERROR,
    WALLPAPER_SET,
    WALLPAPER_CLEARED,
    WALLPAPER_ERROR,
    LAUNCH_APP_ERROR,
    HDMI_SWITCH_ERROR,
}

@Immutable
sealed interface ActiveOverlay {
    data object None : ActiveOverlay
    data object AllApps : ActiveOverlay
    data class Settings(val section: SettingsSection = SettingsSection.ROWS) : ActiveOverlay
    data object HdmiInputs : ActiveOverlay
}
