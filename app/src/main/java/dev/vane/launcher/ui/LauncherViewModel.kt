package dev.vane.launcher.ui

import androidx.compose.runtime.Immutable
import androidx.compose.ui.graphics.ImageBitmap
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import dev.vane.launcher.data.AppCatalogSource
import dev.vane.launcher.data.ConfigStore
import dev.vane.launcher.data.SystemStatusSource
import dev.vane.launcher.data.WallpaperSource
import dev.vane.launcher.domain.LauncherConfigMutations
import dev.vane.launcher.model.ActiveOverlay
import dev.vane.launcher.model.AppEntry
import dev.vane.launcher.model.ContextMenuTarget
import dev.vane.launcher.model.HiddenAppItem
import dev.vane.launcher.model.LauncherConfig
import dev.vane.launcher.model.ReorderTarget
import dev.vane.launcher.model.ResolvedRow
import dev.vane.launcher.model.SettingsSection
import dev.vane.launcher.model.StatusMessage
import dev.vane.launcher.model.SystemStatus
import dev.vane.launcher.model.TileSize
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.util.UUID

@Immutable
data class LauncherUiState(
    val rows: List<ResolvedRow> = emptyList(),
    val allVisibleApps: List<AppEntry> = emptyList(),
    val hiddenApps: List<HiddenAppItem> = emptyList(),
    val config: LauncherConfig = LauncherConfig(),
    val wallpaper: ImageBitmap? = null,
    val hasWallpaper: Boolean = false,
    val activeOverlay: ActiveOverlay = ActiveOverlay.None,
    val contextMenuTarget: ContextMenuTarget? = null,
    val reorderTarget: ReorderTarget? = null,
    val statusMessage: StatusMessage? = null,
)

private data class CatalogSnapshot(
    val rows: List<ResolvedRow>,
    val allVisibleApps: List<AppEntry>,
    val hiddenApps: List<HiddenAppItem>,
    val config: LauncherConfig,
)

private data class LocalUiState(
    val activeOverlay: ActiveOverlay = ActiveOverlay.None,
    val contextMenuTarget: ContextMenuTarget? = null,
    val reorderTarget: ReorderTarget? = null,
    val statusMessage: StatusMessage? = null,
)

class LauncherViewModel(
    private val appCatalog: AppCatalogSource,
    private val configStore: ConfigStore,
    systemStatusSource: SystemStatusSource,
    private val wallpaperSource: WallpaperSource,
    private val idGenerator: () -> String = { "row_${UUID.randomUUID()}" },
) : ViewModel() {

    private val localUiState = MutableStateFlow(LocalUiState())

    val systemStatus: StateFlow<SystemStatus> = systemStatusSource.status

    private val catalogState = combine(
        appCatalog.apps,
        configStore.config,
    ) { installedApps, config ->
        CatalogSnapshot(
            rows = LauncherConfigMutations.resolveRows(config, installedApps),
            allVisibleApps = LauncherConfigMutations.resolveVisibleApps(config, installedApps),
            hiddenApps = LauncherConfigMutations.resolveHiddenApps(config, installedApps),
            config = config,
        )
    }

    private val wallpaperState = combine(
        wallpaperSource.wallpaper,
        wallpaperSource.hasWallpaper,
    ) { bitmap, hasWallpaper -> bitmap to hasWallpaper }

    val uiState: StateFlow<LauncherUiState> = combine(
        catalogState,
        wallpaperState,
        localUiState,
    ) { catalog, (wallpaper, hasWallpaper), local ->
        LauncherUiState(
            rows = catalog.rows,
            allVisibleApps = catalog.allVisibleApps,
            hiddenApps = catalog.hiddenApps,
            config = catalog.config,
            wallpaper = wallpaper,
            hasWallpaper = hasWallpaper,
            activeOverlay = local.activeOverlay,
            contextMenuTarget = local.contextMenuTarget,
            reorderTarget = local.reorderTarget,
            statusMessage = local.statusMessage,
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000L),
        initialValue = LauncherUiState(),
    )

    init {
        viewModelScope.launch { configStore.load() }
        viewModelScope.launch { wallpaperSource.loadSaved() }
    }

    fun openAllApps() {
        localUiState.value = localUiState.value.copy(
            activeOverlay = ActiveOverlay.AllApps,
            contextMenuTarget = null,
            reorderTarget = null,
        )
    }

    fun openSettings(section: SettingsSection = SettingsSection.ROWS) {
        localUiState.value = localUiState.value.copy(
            activeOverlay = ActiveOverlay.Settings(section),
            contextMenuTarget = null,
            reorderTarget = null,
            statusMessage = null,
        )
    }

    fun selectSettingsSection(section: SettingsSection) {
        localUiState.value = localUiState.value.copy(
            activeOverlay = ActiveOverlay.Settings(section),
            statusMessage = null,
        )
    }

    fun openHdmiInputs() {
        localUiState.value = localUiState.value.copy(
            activeOverlay = ActiveOverlay.HdmiInputs,
            contextMenuTarget = null,
            reorderTarget = null,
        )
    }

    fun closeOverlay() {
        localUiState.value = localUiState.value.copy(
            activeOverlay = ActiveOverlay.None,
            contextMenuTarget = null,
            reorderTarget = null,
            statusMessage = null,
        )
    }

    fun openContextMenu(app: AppEntry, sourceRowId: String?) {
        val currentConfig = configStore.config.value
        val installed = appCatalog.apps.value
        val resolvedRows = LauncherConfigMutations.resolveRows(currentConfig, installed)
        val resolvedRow = sourceRowId?.let { id ->
            resolvedRows.firstOrNull { it.config.id == id }
        }
        val canReorder = resolvedRow != null &&
            (resolvedRow.apps.size > 1 || resolvedRows.size > 1)
        val pinned = LauncherConfigMutations.isPinned(currentConfig, app.packageName)

        localUiState.value = localUiState.value.copy(
            reorderTarget = null,
            contextMenuTarget = ContextMenuTarget(
                app = app,
                sourceRowId = sourceRowId,
                canReorder = canReorder,
                isPinned = pinned,
            ),
        )
    }

    fun dismissContextMenu() {
        localUiState.value = localUiState.value.copy(contextMenuTarget = null)
    }

    fun startReordering(rowId: String, packageName: String) {
        localUiState.value = localUiState.value.copy(
            contextMenuTarget = null,
            reorderTarget = ReorderTarget(rowId = rowId, packageName = packageName),
        )
    }

    fun moveReorderingTileHorizontal(delta: Int) {
        val target = localUiState.value.reorderTarget ?: return
        viewModelScope.launch {
            val installed = appCatalog.apps.value
            configStore.update { current ->
                LauncherConfigMutations.moveTileInRow(
                    config = current,
                    rowId = target.rowId,
                    packageName = target.packageName,
                    delta = delta,
                    installedApps = installed,
                )
            }
        }
    }

    fun moveReorderingTileVertical(rowDelta: Int) {
        val target = localUiState.value.reorderTarget ?: return
        viewModelScope.launch {
            var movedRowId: String? = null
            configStore.update { current ->
                val (updated, destinationId) = LauncherConfigMutations.moveTileToAdjacentRow(
                    config = current,
                    sourceRowId = target.rowId,
                    packageName = target.packageName,
                    rowDelta = rowDelta,
                )
                movedRowId = destinationId
                updated
            }
            val newRowId = movedRowId
            if (newRowId != null && localUiState.value.reorderTarget == target) {
                localUiState.value = localUiState.value.copy(
                    reorderTarget = target.copy(rowId = newRowId),
                )
            }
        }
    }

    fun finishReordering() {
        if (localUiState.value.reorderTarget != null) {
            localUiState.value = localUiState.value.copy(reorderTarget = null)
        }
    }

    fun togglePin(packageName: String) {
        dismissContextMenu()
        viewModelScope.launch {
            configStore.update { LauncherConfigMutations.togglePin(it, packageName) }
        }
    }

    fun moveTileToRow(packageName: String, sourceRowId: String?, targetRowId: String) {
        dismissContextMenu()
        viewModelScope.launch {
            configStore.update {
                LauncherConfigMutations.moveTileToRow(it, packageName, sourceRowId, targetRowId)
            }
        }
    }

    fun hideApp(packageName: String) {
        dismissContextMenu()
        viewModelScope.launch {
            configStore.update { LauncherConfigMutations.hideApp(it, packageName) }
        }
    }

    fun unhideApp(packageName: String) {
        viewModelScope.launch {
            configStore.update { LauncherConfigMutations.unhideApp(it, packageName) }
        }
    }

    fun createRow(title: String) {
        viewModelScope.launch {
            val newId = idGenerator()
            configStore.update { LauncherConfigMutations.createCustomRow(it, title, newId) }
        }
    }

    fun renameRow(rowId: String, newTitle: String) {
        viewModelScope.launch {
            configStore.update { LauncherConfigMutations.renameRow(it, rowId, newTitle) }
        }
    }

    fun moveRowUp(rowId: String) {
        viewModelScope.launch {
            configStore.update { LauncherConfigMutations.moveRow(it, rowId, delta = -1) }
        }
    }

    fun moveRowDown(rowId: String) {
        viewModelScope.launch {
            configStore.update { LauncherConfigMutations.moveRow(it, rowId, delta = 1) }
        }
    }

    fun deleteRow(rowId: String) {
        viewModelScope.launch {
            configStore.update { LauncherConfigMutations.deleteRow(it, rowId) }
        }
    }

    fun setTileSize(tileSize: TileSize) {
        viewModelScope.launch {
            configStore.update { LauncherConfigMutations.setTileSize(it, tileSize) }
        }
    }

    fun stepWallpaperDim(delta: Float) {
        viewModelScope.launch {
            configStore.update { current ->
                LauncherConfigMutations.setWallpaperDim(current, current.wallpaperDim + delta)
            }
        }
    }

    fun importWallpaper(uriString: String) {
        viewModelScope.launch {
            val success = wallpaperSource.importFromUri(uriString)
            showStatus(if (success) StatusMessage.WALLPAPER_SET else StatusMessage.WALLPAPER_ERROR)
        }
    }

    fun clearWallpaper() {
        viewModelScope.launch {
            wallpaperSource.clear()
            showStatus(StatusMessage.WALLPAPER_CLEARED)
        }
    }

    fun exportConfigJson(): String = configStore.exportJson()

    fun onExportResult(success: Boolean) {
        showStatus(if (success) StatusMessage.EXPORT_SUCCESS else StatusMessage.EXPORT_ERROR)
    }

    fun importConfigJson(raw: String) {
        viewModelScope.launch {
            val result = configStore.importJson(raw)
            showStatus(
                if (result.isSuccess) StatusMessage.IMPORT_SUCCESS else StatusMessage.IMPORT_ERROR,
            )
        }
    }

    fun showStatus(message: StatusMessage) {
        localUiState.value = localUiState.value.copy(statusMessage = message)
    }

    fun clearStatus() {
        localUiState.value = localUiState.value.copy(statusMessage = null)
    }

    companion object {
        fun factory(
            appCatalog: AppCatalogSource,
            configStore: ConfigStore,
            systemStatusSource: SystemStatusSource,
            wallpaperSource: WallpaperSource,
        ): ViewModelProvider.Factory = object : ViewModelProvider.Factory {
            @Suppress("UNCHECKED_CAST")
            override fun <T : ViewModel> create(modelClass: Class<T>): T {
                return LauncherViewModel(
                    appCatalog = appCatalog,
                    configStore = configStore,
                    systemStatusSource = systemStatusSource,
                    wallpaperSource = wallpaperSource,
                ) as T
            }
        }
    }
}
