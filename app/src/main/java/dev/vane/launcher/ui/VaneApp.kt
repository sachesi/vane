package dev.vane.launcher.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.compose.ui.zIndex
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.tv.material3.MaterialTheme
import androidx.tv.material3.Text
import dev.vane.launcher.data.AppArtCache
import dev.vane.launcher.model.ActiveOverlay
import dev.vane.launcher.model.AppEntry
import dev.vane.launcher.model.HdmiInput
import dev.vane.launcher.model.SettingsSection
import dev.vane.launcher.ui.allapps.AllAppsOverlay
import dev.vane.launcher.ui.components.RetainedOverlaySlot
import dev.vane.launcher.ui.components.WallpaperBackdrop
import dev.vane.launcher.ui.dialogs.AppContextMenuDialog
import dev.vane.launcher.ui.dialogs.HdmiInputDialog
import dev.vane.launcher.ui.home.HomeScreen
import dev.vane.launcher.ui.settings.SettingsScreen
import dev.vane.launcher.ui.theme.VaneColors
import dev.vane.launcher.ui.theme.VaneTheme
import dev.vane.launcher.ui.theme.resolveStatusMessage
import kotlinx.coroutines.delay

interface SystemActions {
    fun launchApp(app: AppEntry)
    fun openAppInfo(packageName: String)
    fun openSystemSettings()
    fun uninstallApp(packageName: String)
    fun switchHdmiInput(input: HdmiInput)
    fun requestWallpaperPick()
    fun requestConfigExport()
    fun requestConfigImport()
}

private val ToastShape = RoundedCornerShape(12.dp)
private const val STATUS_DISMISS_MS = 3_500L
private const val PREWARM_ALL_APPS_DELAY_MS = 350L
private const val PREWARM_SETTINGS_DELAY_MS = 350L

@Composable
fun VaneApp(
    viewModel: LauncherViewModel,
    artCache: AppArtCache,
    systemActions: SystemActions,
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val ambientColorState = remember { mutableStateOf(VaneColors.BackgroundAmbient) }
    val onAmbientColorChanged = remember {
        { color: Color -> ambientColorState.value = color }
    }

    var prewarmAllApps by remember { mutableStateOf(false) }
    var prewarmSettings by remember { mutableStateOf(false) }

    LaunchedEffect(Unit) {
        delay(PREWARM_ALL_APPS_DELAY_MS)
        prewarmAllApps = true
        delay(PREWARM_SETTINGS_DELAY_MS)
        prewarmSettings = true
    }

    val onLaunchApp = remember(systemActions) { systemActions::launchApp }
    val onOpenSystemSettings = remember(systemActions) { systemActions::openSystemSettings }
    val onOpenContextMenuFromRow = remember(viewModel) { viewModel::openContextMenu }
    val onOpenContextMenuFromAllApps = remember(viewModel) {
        { app: AppEntry -> viewModel.openContextMenu(app, sourceRowId = null) }
    }
    val onOpenSettings = remember(viewModel) { { viewModel.openSettings() } }

    LaunchedEffect(state.statusMessage) {
        if (state.statusMessage != null) {
            delay(STATUS_DISMISS_MS)
            viewModel.clearStatus()
        }
    }

    val showHome = state.activeOverlay == ActiveOverlay.None ||
        state.activeOverlay == ActiveOverlay.HdmiInputs
    val showAllApps = state.activeOverlay == ActiveOverlay.AllApps
    val settingsOverlay = state.activeOverlay as? ActiveOverlay.Settings
    val showSettings = settingsOverlay != null

    VaneTheme {
        Box(modifier = Modifier.fillMaxSize()) {
            WallpaperBackdrop(
                wallpaper = state.wallpaper,
                wallpaperDim = state.config.wallpaperDim,
                ambientColorState = ambientColorState,
            )

            RetainedOverlaySlot(visible = showHome, prewarm = true) {
                HomeScreen(
                    rows = state.rows,
                    tileSize = state.config.tileSize,
                    systemStatusFlow = viewModel.systemStatus,
                    artCache = artCache,
                    isHomeFocused = state.activeOverlay == ActiveOverlay.None && state.contextMenuTarget == null,
                    reorderTarget = state.reorderTarget,
                    onLaunchApp = onLaunchApp,
                    onOpenContextMenu = onOpenContextMenuFromRow,
                    onAmbientColorChanged = onAmbientColorChanged,
                    onReorderMoveHorizontal = viewModel::moveReorderingTileHorizontal,
                    onReorderMoveVertical = viewModel::moveReorderingTileVertical,
                    onFinishReorder = viewModel::finishReordering,
                    onOpenInputs = viewModel::openHdmiInputs,
                    onOpenAllApps = viewModel::openAllApps,
                    onOpenSettings = onOpenSettings,
                    onOpenSystemSettings = onOpenSystemSettings,
                )
            }

            RetainedOverlaySlot(visible = showAllApps, prewarm = prewarmAllApps) {
                AllAppsOverlay(
                    apps = state.allVisibleApps,
                    tileSize = state.config.tileSize,
                    artCache = artCache,
                    isVisible = showAllApps,
                    isContextMenuOpen = state.contextMenuTarget != null,
                    onLaunchApp = onLaunchApp,
                    onOpenContextMenu = onOpenContextMenuFromAllApps,
                    onClose = viewModel::closeOverlay,
                )
            }

            RetainedOverlaySlot(visible = showSettings, prewarm = prewarmSettings) {
                SettingsScreen(
                    activeSection = settingsOverlay?.section ?: SettingsSection.ROWS,
                    isVisible = showSettings,
                    config = state.config,
                    resolvedRows = state.rows,
                    hiddenApps = state.hiddenApps,
                    hasWallpaper = state.hasWallpaper,
                    statusMessage = state.statusMessage,
                    onSelectSection = viewModel::selectSettingsSection,
                    onCreateRow = viewModel::createRow,
                    onRenameRow = viewModel::renameRow,
                    onMoveRowUp = viewModel::moveRowUp,
                    onMoveRowDown = viewModel::moveRowDown,
                    onDeleteRow = viewModel::deleteRow,
                    onUnhideApp = viewModel::unhideApp,
                    onSelectTileSize = viewModel::setTileSize,
                    onPickWallpaper = systemActions::requestWallpaperPick,
                    onClearWallpaper = viewModel::clearWallpaper,
                    onStepWallpaperDim = viewModel::stepWallpaperDim,
                    onExportConfig = systemActions::requestConfigExport,
                    onImportConfig = systemActions::requestConfigImport,
                    onOpenSystemSettings = onOpenSystemSettings,
                    onClose = viewModel::closeOverlay,
                )
            }

            if (state.activeOverlay == ActiveOverlay.HdmiInputs) {
                val systemStatus by viewModel.systemStatus.collectAsStateWithLifecycle()
                Box(modifier = Modifier.fillMaxSize().zIndex(10f)) {
                    HdmiInputDialog(
                        inputs = systemStatus.hdmiInputs,
                        onSelectInput = { input ->
                            viewModel.closeOverlay()
                            systemActions.switchHdmiInput(input)
                        },
                        onDismiss = viewModel::closeOverlay,
                    )
                }
            }

            state.contextMenuTarget?.let { target ->
                Box(modifier = Modifier.fillMaxSize().zIndex(20f)) {
                    AppContextMenuDialog(
                        target = target,
                        availableRows = state.config.rows,
                        onTogglePin = { viewModel.togglePin(target.app.packageName) },
                        onStartReorder = {
                            target.sourceRowId?.let { rowId ->
                                viewModel.startReordering(rowId, target.app.packageName)
                            }
                        },
                        onMoveToRow = { targetRowId ->
                            viewModel.moveTileToRow(
                                packageName = target.app.packageName,
                                sourceRowId = target.sourceRowId,
                                targetRowId = targetRowId,
                            )
                        },
                        onHideApp = { viewModel.hideApp(target.app.packageName) },
                        onAppInfo = {
                            viewModel.dismissContextMenu()
                            systemActions.openAppInfo(target.app.packageName)
                        },
                        onUninstall = {
                            viewModel.dismissContextMenu()
                            systemActions.uninstallApp(target.app.packageName)
                        },
                        onDismiss = viewModel::dismissContextMenu,
                    )
                }
            }

            val statusMessage = state.statusMessage
            if (statusMessage != null && !showSettings) {
                Box(
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .zIndex(30f)
                        .padding(bottom = 32.dp)
                        .background(VaneColors.SheetBackground, ToastShape)
                        .border(1.dp, VaneColors.Accent.copy(alpha = 0.6f), ToastShape)
                        .padding(horizontal = 20.dp, vertical = 10.dp),
                ) {
                    Text(
                        text = resolveStatusMessage(statusMessage),
                        style = MaterialTheme.typography.bodyMedium,
                        color = VaneColors.TextPrimary,
                    )
                }
            }
        }
    }
}
