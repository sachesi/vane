package dev.vane.launcher.domain

import dev.vane.launcher.model.AppEntry
import dev.vane.launcher.model.HiddenAppItem
import dev.vane.launcher.model.LauncherConfig
import dev.vane.launcher.model.ResolvedRow
import dev.vane.launcher.model.RowConfig
import dev.vane.launcher.model.RowType
import dev.vane.launcher.model.TileSize

object LauncherConfigMutations {

    fun resolveVisibleApps(
        config: LauncherConfig,
        installedApps: List<AppEntry>,
    ): List<AppEntry> {
        if (config.hiddenPackages.isEmpty()) return installedApps
        return installedApps.filter { it.packageName !in config.hiddenPackages }
    }

    fun resolveHiddenApps(
        config: LauncherConfig,
        installedApps: List<AppEntry>,
    ): List<HiddenAppItem> {
        if (config.hiddenPackages.isEmpty()) return emptyList()
        val labelByPackage = installedApps.associate { it.packageName to it.label }
        return config.hiddenPackages
            .map { pkg -> HiddenAppItem(packageName = pkg, label = labelByPackage[pkg]) }
            .sortedWith(
                compareBy<HiddenAppItem> { (it.label ?: it.packageName).lowercase() }
                    .thenBy { it.packageName.lowercase() },
            )
    }

    fun resolveRows(
        config: LauncherConfig,
        installedApps: List<AppEntry>,
    ): List<ResolvedRow> {
        val visibleApps = resolveVisibleApps(config, installedApps)
        val visibleByPackage = visibleApps.associateBy { it.packageName }

        return config.rows
            .filter { it.type != RowType.ALL_APPS }
            .map { row ->
                val resolvedApps = row.packageOrder.mapNotNull { visibleByPackage[it] }
                ResolvedRow(config = row, apps = resolvedApps)
            }
    }

    fun isPinned(config: LauncherConfig, packageName: String): Boolean {
        val favoritesRow = config.rows.firstOrNull { it.type == RowType.FAVORITES } ?: return false
        return packageName in favoritesRow.packageOrder
    }

    fun togglePin(config: LauncherConfig, packageName: String): LauncherConfig {
        if (packageName.isBlank()) return config
        val updatedRows = config.rows.map { row ->
            if (row.type != RowType.FAVORITES) {
                row
            } else {
                val updatedOrder = if (packageName in row.packageOrder) {
                    row.packageOrder.filterNot { it == packageName }
                } else {
                    row.packageOrder + packageName
                }
                row.copy(packageOrder = updatedOrder)
            }
        }
        return config.copy(rows = updatedRows)
    }

    fun moveTileInRow(
        config: LauncherConfig,
        rowId: String,
        packageName: String,
        delta: Int,
        installedApps: List<AppEntry>,
    ): LauncherConfig {
        if (delta == 0) return config
        val visibleApps = resolveVisibleApps(config, installedApps)
        val visibleByPackage = visibleApps.associateBy { it.packageName }

        val updatedRows = config.rows.map { row ->
            if (row.id != rowId) {
                row
            } else {
                val effectivePackages = row.packageOrder
                    .mapNotNull { visibleByPackage[it]?.packageName }
                val reordered = shiftElement(effectivePackages, packageName, delta)
                if (reordered == effectivePackages) {
                    row
                } else {
                    val hiddenTail = row.packageOrder.filter { it !in reordered }
                    row.copy(packageOrder = reordered + hiddenTail)
                }
            }
        }
        return config.copy(rows = updatedRows)
    }

    fun moveTileToRow(
        config: LauncherConfig,
        packageName: String,
        sourceRowId: String?,
        targetRowId: String,
    ): LauncherConfig {
        if (packageName.isBlank() || sourceRowId == targetRowId) return config
        val targetRow = config.rows.firstOrNull { it.id == targetRowId } ?: return config
        if (targetRow.type == RowType.ALL_APPS) return config

        val updatedRows = config.rows.map { row ->
            when {
                row.id == targetRowId -> {
                    val updated = if (packageName in row.packageOrder) {
                        row.packageOrder
                    } else {
                        row.packageOrder + packageName
                    }
                    row.copy(packageOrder = updated)
                }
                row.id == sourceRowId -> {
                    row.copy(packageOrder = row.packageOrder.filterNot { it == packageName })
                }
                else -> row
            }
        }
        return config.copy(rows = updatedRows)
    }

    fun moveTileToAdjacentRow(
        config: LauncherConfig,
        sourceRowId: String,
        packageName: String,
        rowDelta: Int,
    ): Pair<LauncherConfig, String?> {
        if (rowDelta == 0 || packageName.isBlank()) return config to null
        val sourceIndex = config.rows.indexOfFirst { it.id == sourceRowId }
        if (sourceIndex < 0) return config to null
        val targetIndex = sourceIndex + rowDelta
        if (targetIndex !in config.rows.indices) return config to null
        val targetRow = config.rows[targetIndex]
        if (targetRow.type == RowType.ALL_APPS) return config to null
        val updated = moveTileToRow(
            config = config,
            packageName = packageName,
            sourceRowId = sourceRowId,
            targetRowId = targetRow.id,
        )
        return updated to targetRow.id
    }

    fun hideApp(config: LauncherConfig, packageName: String): LauncherConfig {
        if (packageName.isBlank()) return config
        return config.copy(hiddenPackages = config.hiddenPackages + packageName)
    }

    fun unhideApp(config: LauncherConfig, packageName: String): LauncherConfig {
        if (packageName !in config.hiddenPackages) return config
        return config.copy(hiddenPackages = config.hiddenPackages - packageName)
    }

    fun createCustomRow(
        config: LauncherConfig,
        title: String,
        rowId: String,
    ): LauncherConfig {
        val cleanTitle = title.trim()
        val cleanId = rowId.trim()
        if (cleanTitle.isEmpty() || cleanId.isEmpty()) return config
        if (config.rows.any { it.id == cleanId }) return config

        val newRow = RowConfig(
            id = cleanId,
            type = RowType.CUSTOM,
            customTitle = cleanTitle,
            packageOrder = emptyList(),
        )
        return config.copy(rows = config.rows + newRow)
    }

    fun renameRow(
        config: LauncherConfig,
        rowId: String,
        newTitle: String,
    ): LauncherConfig {
        val cleanTitle = newTitle.trim()
        if (cleanTitle.isEmpty()) return config
        val updatedRows = config.rows.map { row ->
            if (row.id == rowId) row.copy(customTitle = cleanTitle) else row
        }
        return config.copy(rows = updatedRows)
    }

    fun moveRow(
        config: LauncherConfig,
        rowId: String,
        delta: Int,
    ): LauncherConfig {
        if (delta == 0) return config
        val currentIndex = config.rows.indexOfFirst { it.id == rowId }
        if (currentIndex < 0) return config
        val targetIndex = (currentIndex + delta).coerceIn(0, config.rows.lastIndex)
        if (targetIndex == currentIndex) return config

        val mutable = config.rows.toMutableList()
        val moved = mutable.removeAt(currentIndex)
        mutable.add(targetIndex, moved)
        return config.copy(rows = mutable)
    }

    fun deleteRow(
        config: LauncherConfig,
        rowId: String,
    ): LauncherConfig {
        val target = config.rows.firstOrNull { it.id == rowId } ?: return config
        if (target.type != RowType.CUSTOM) return config
        return config.copy(rows = config.rows.filterNot { it.id == rowId })
    }

    fun setTileSize(config: LauncherConfig, tileSize: TileSize): LauncherConfig {
        return config.copy(tileSize = tileSize)
    }

    fun setWallpaperDim(config: LauncherConfig, dim: Float): LauncherConfig {
        return config.copy(wallpaperDim = LauncherConfigCodec.clampWallpaperDim(dim))
    }

    private fun shiftElement(items: List<String>, element: String, delta: Int): List<String> {
        val index = items.indexOf(element)
        if (index < 0) return items
        val targetIndex = (index + delta).coerceIn(0, items.lastIndex)
        if (targetIndex == index) return items

        val mutable = items.toMutableList()
        val moved = mutable.removeAt(index)
        mutable.add(targetIndex, moved)
        return mutable
    }
}
