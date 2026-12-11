package dev.vane.launcher.ui.settings

import androidx.activity.compose.BackHandler
import androidx.annotation.DrawableRes
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.tv.material3.Border
import androidx.tv.material3.Button
import androidx.tv.material3.ButtonDefaults
import androidx.tv.material3.Icon
import androidx.tv.material3.ListItem
import androidx.tv.material3.ListItemDefaults
import androidx.tv.material3.MaterialTheme
import androidx.tv.material3.Text
import dev.vane.launcher.R
import dev.vane.launcher.model.HiddenAppItem
import dev.vane.launcher.model.LauncherConfig
import dev.vane.launcher.model.ResolvedRow
import dev.vane.launcher.model.RowConfig
import dev.vane.launcher.model.SettingsSection
import dev.vane.launcher.model.StatusMessage
import dev.vane.launcher.model.TileSize
import dev.vane.launcher.ui.dialogs.TextInputDialog
import dev.vane.launcher.ui.theme.VaneColors
import dev.vane.launcher.ui.theme.resolveRowTitle
import dev.vane.launcher.ui.theme.resolveStatusMessage

private val SidebarItemShape = RoundedCornerShape(12.dp)
private val StatusBannerShape = RoundedCornerShape(12.dp)
private val BackPillShape = ButtonDefaults.shape(shape = CircleShape)
private val BackPillPadding = PaddingValues(horizontal = 16.dp, vertical = 9.dp)

private sealed interface RowDialogMode {
    data object Create : RowDialogMode
    data class Rename(val row: RowConfig) : RowDialogMode
}

@Composable
fun SettingsScreen(
    activeSection: SettingsSection,
    isVisible: Boolean,
    config: LauncherConfig,
    resolvedRows: List<ResolvedRow>,
    hiddenApps: List<HiddenAppItem>,
    hasWallpaper: Boolean,
    statusMessage: StatusMessage?,
    onSelectSection: (SettingsSection) -> Unit,
    onCreateRow: (String) -> Unit,
    onRenameRow: (String, String) -> Unit,
    onMoveRowUp: (String) -> Unit,
    onMoveRowDown: (String) -> Unit,
    onDeleteRow: (String) -> Unit,
    onUnhideApp: (String) -> Unit,
    onSelectTileSize: (TileSize) -> Unit,
    onPickWallpaper: () -> Unit,
    onClearWallpaper: () -> Unit,
    onStepWallpaperDim: (Float) -> Unit,
    onExportConfig: () -> Unit,
    onImportConfig: () -> Unit,
    onOpenSystemSettings: () -> Unit,
    onClose: () -> Unit,
    modifier: Modifier = Modifier,
) {
    var rowDialog by remember { mutableStateOf<RowDialogMode?>(null) }
    val firstNavRequester = remember { FocusRequester() }

    BackHandler(enabled = isVisible && rowDialog == null) {
        onClose()
    }

    LaunchedEffect(isVisible) {
        if (isVisible) {
            withFrameNanos { }
            runCatching { firstNavRequester.requestFocus() }
        }
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(VaneColors.Background),
    ) {
        Row(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 52.dp, vertical = 34.dp),
            horizontalArrangement = Arrangement.spacedBy(32.dp),
        ) {
            SettingsSidebar(
                activeSection = activeSection,
                firstNavRequester = firstNavRequester,
                onSelectSection = onSelectSection,
                onOpenSystemSettings = onOpenSystemSettings,
                onClose = onClose,
            )

            Box(
                modifier = Modifier
                    .fillMaxHeight()
                    .width(1.dp)
                    .background(VaneColors.HairlineBorder),
            )

            Column(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight(),
                verticalArrangement = Arrangement.spacedBy(18.dp),
            ) {
                if (statusMessage != null) {
                    StatusBanner(message = statusMessage)
                }

                when (activeSection) {
                    SettingsSection.ROWS -> RowManagerPane(
                        rows = resolvedRows,
                        onAddRowClick = { rowDialog = RowDialogMode.Create },
                        onRenameRowClick = { row -> rowDialog = RowDialogMode.Rename(row) },
                        onMoveRowUp = onMoveRowUp,
                        onMoveRowDown = onMoveRowDown,
                        onDeleteRow = onDeleteRow,
                    )
                    SettingsSection.HIDDEN_APPS -> HiddenAppsPane(
                        hiddenApps = hiddenApps,
                        onUnhideApp = onUnhideApp,
                    )
                    SettingsSection.APPEARANCE -> AppearancePane(
                        selectedTileSize = config.tileSize,
                        hasWallpaper = hasWallpaper,
                        wallpaperDim = config.wallpaperDim,
                        onSelectTileSize = onSelectTileSize,
                        onPickWallpaper = onPickWallpaper,
                        onClearWallpaper = onClearWallpaper,
                        onStepWallpaperDim = onStepWallpaperDim,
                    )
                    SettingsSection.BACKUP -> BackupRestorePane(
                        onExportConfig = onExportConfig,
                        onImportConfig = onImportConfig,
                    )
                    SettingsSection.ABOUT -> AboutPane()
                }
            }
        }

        when (val dialog = rowDialog) {
            RowDialogMode.Create -> TextInputDialog(
                title = stringResource(R.string.rows_dialog_create_title),
                placeholder = stringResource(R.string.rows_dialog_name_hint),
                initialValue = "",
                onConfirm = { title ->
                    onCreateRow(title)
                    rowDialog = null
                },
                onDismiss = { rowDialog = null },
            )
            is RowDialogMode.Rename -> TextInputDialog(
                title = stringResource(R.string.rows_dialog_rename_title),
                placeholder = stringResource(R.string.rows_dialog_name_hint),
                initialValue = resolveRowTitle(dialog.row),
                onConfirm = { newTitle ->
                    onRenameRow(dialog.row.id, newTitle)
                    rowDialog = null
                },
                onDismiss = { rowDialog = null },
            )
            null -> Unit
        }
    }
}

@Composable
private fun SettingsSidebar(
    activeSection: SettingsSection,
    firstNavRequester: FocusRequester,
    onSelectSection: (SettingsSection) -> Unit,
    onOpenSystemSettings: () -> Unit,
    onClose: () -> Unit,
) {
    Column(
        modifier = Modifier
            .width(250.dp)
            .fillMaxHeight()
            .verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        Button(
            onClick = onClose,
            shape = BackPillShape,
            contentPadding = BackPillPadding,
            colors = ButtonDefaults.colors(
                containerColor = VaneColors.SurfaceGlass,
                contentColor = VaneColors.TextSecondary,
                focusedContainerColor = VaneColors.FocusedContainer,
                focusedContentColor = VaneColors.FocusedContent,
            ),
            border = ButtonDefaults.border(
                border = Border.None,
                focusedBorder = Border.None,
                pressedBorder = Border.None,
            ),
        ) {
            Icon(
                painter = painterResource(R.drawable.ic_arrow_back),
                contentDescription = null,
                modifier = Modifier.size(16.dp),
            )
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                text = stringResource(R.string.action_back),
                style = MaterialTheme.typography.labelLarge,
            )
        }

        Spacer(modifier = Modifier.height(4.dp))

        Text(
            text = stringResource(R.string.settings_title),
            style = MaterialTheme.typography.headlineMedium,
            color = VaneColors.TextPrimary,
            modifier = Modifier.padding(bottom = 4.dp),
        )

        SidebarNavItem(
            label = stringResource(R.string.settings_section_rows),
            iconRes = R.drawable.ic_view_list,
            selected = activeSection == SettingsSection.ROWS,
            onClick = { onSelectSection(SettingsSection.ROWS) },
            modifier = Modifier.focusRequester(firstNavRequester),
        )
        SidebarNavItem(
            label = stringResource(R.string.settings_section_hidden),
            iconRes = R.drawable.ic_visibility_off,
            selected = activeSection == SettingsSection.HIDDEN_APPS,
            onClick = { onSelectSection(SettingsSection.HIDDEN_APPS) },
        )
        SidebarNavItem(
            label = stringResource(R.string.settings_section_appearance),
            iconRes = R.drawable.ic_palette,
            selected = activeSection == SettingsSection.APPEARANCE,
            onClick = { onSelectSection(SettingsSection.APPEARANCE) },
        )
        SidebarNavItem(
            label = stringResource(R.string.settings_section_backup),
            iconRes = R.drawable.ic_import_export,
            selected = activeSection == SettingsSection.BACKUP,
            onClick = { onSelectSection(SettingsSection.BACKUP) },
        )
        SidebarNavItem(
            label = stringResource(R.string.settings_section_about),
            iconRes = R.drawable.ic_info,
            selected = activeSection == SettingsSection.ABOUT,
            onClick = { onSelectSection(SettingsSection.ABOUT) },
        )

        Box(
            modifier = Modifier
                .padding(vertical = 4.dp)
                .fillMaxWidth()
                .height(1.dp)
                .background(VaneColors.HairlineBorder),
        )

        SidebarNavItem(
            label = stringResource(R.string.top_bar_system_settings),
            iconRes = R.drawable.ic_system_settings,
            selected = false,
            onClick = onOpenSystemSettings,
        )
    }
}

@Composable
private fun SidebarNavItem(
    label: String,
    @DrawableRes iconRes: Int,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    ListItem(
        selected = selected,
        onClick = onClick,
        modifier = modifier.fillMaxWidth(),
        leadingContent = {
            Icon(
                painter = painterResource(iconRes),
                contentDescription = null,
                modifier = Modifier.size(19.dp),
            )
        },
        headlineContent = {
            Text(
                text = label,
                style = MaterialTheme.typography.titleMedium,
            )
        },
        shape = ListItemDefaults.shape(shape = SidebarItemShape),
        colors = ListItemDefaults.colors(
            containerColor = VaneColors.Background,
            contentColor = VaneColors.TextSecondary,
            selectedContainerColor = VaneColors.SurfaceGlass,
            selectedContentColor = VaneColors.Accent,
            focusedContainerColor = VaneColors.FocusedContainer,
            focusedContentColor = VaneColors.FocusedContent,
            focusedSelectedContainerColor = VaneColors.FocusedContainer,
            focusedSelectedContentColor = VaneColors.FocusedContent,
        ),
        scale = ListItemDefaults.scale(focusedScale = 1.03f, pressedScale = 1.0f),
        border = ListItemDefaults.border(
            border = Border.None,
            focusedBorder = Border.None,
            pressedBorder = Border.None,
            selectedBorder = Border.None,
            focusedSelectedBorder = Border.None,
        ),
    )
}

@Composable
private fun StatusBanner(message: StatusMessage) {
    val isError = when (message) {
        StatusMessage.EXPORT_ERROR,
        StatusMessage.IMPORT_ERROR,
        StatusMessage.WALLPAPER_ERROR,
        StatusMessage.LAUNCH_APP_ERROR,
        StatusMessage.HDMI_SWITCH_ERROR,
        -> true
        else -> false
    }
    val accent = if (isError) VaneColors.Danger else VaneColors.Success

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .background(VaneColors.SurfaceElevated, StatusBannerShape)
            .border(1.dp, accent.copy(alpha = 0.6f), StatusBannerShape)
            .padding(horizontal = 18.dp, vertical = 12.dp),
    ) {
        Text(
            text = resolveStatusMessage(message),
            style = MaterialTheme.typography.bodyMedium,
            color = accent,
        )
    }
}
