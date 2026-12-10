package dev.vane.launcher.domain

import dev.vane.launcher.model.AppEntry
import dev.vane.launcher.model.LauncherConfig
import dev.vane.launcher.model.RowType
import dev.vane.launcher.model.TileSize
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class LauncherConfigMutationsTest {

    private val installed = listOf(
        app("com.app.a", "Alpha"),
        app("com.app.b", "Beta"),
        app("com.app.c", "Gamma"),
        app("com.app.d", "Delta"),
    )

    @Test
    fun defaultConfigHasOnlyFavoritesRow() {
        val initial = LauncherConfig()
        assertEquals(listOf(LauncherConfig.FAVORITES_ROW_ID), initial.rows.map { it.id })
        assertEquals(RowType.FAVORITES, initial.rows.single().type)
    }

    @Test
    fun togglePinAddsAndRemovesFromFavorites() {
        val initial = LauncherConfig()
        assertFalse(LauncherConfigMutations.isPinned(initial, "com.app.a"))

        val pinned = LauncherConfigMutations.togglePin(initial, "com.app.a")
        assertTrue(LauncherConfigMutations.isPinned(pinned, "com.app.a"))
        assertEquals(listOf("com.app.a"), pinned.rows.first { it.type == RowType.FAVORITES }.packageOrder)

        val unpinned = LauncherConfigMutations.togglePin(pinned, "com.app.a")
        assertFalse(LauncherConfigMutations.isPinned(unpinned, "com.app.a"))
        assertTrue(unpinned.rows.first { it.type == RowType.FAVORITES }.packageOrder.isEmpty())
    }

    @Test
    fun moveTileInRowReordersTilesAndRespectsBounds() {
        var config = LauncherConfig()
        config = LauncherConfigMutations.togglePin(config, "com.app.a")
        config = LauncherConfigMutations.togglePin(config, "com.app.b")
        config = LauncherConfigMutations.togglePin(config, "com.app.c")

        val movedRight = LauncherConfigMutations.moveTileInRow(
            config = config,
            rowId = LauncherConfig.FAVORITES_ROW_ID,
            packageName = "com.app.a",
            delta = 1,
            installedApps = installed,
        )
        assertEquals(
            listOf("com.app.b", "com.app.a", "com.app.c"),
            movedRight.rows.first { it.id == LauncherConfig.FAVORITES_ROW_ID }.packageOrder,
        )

        val clampedLeft = LauncherConfigMutations.moveTileInRow(
            config = movedRight,
            rowId = LauncherConfig.FAVORITES_ROW_ID,
            packageName = "com.app.b",
            delta = -1,
            installedApps = installed,
        )
        assertEquals(movedRight, clampedLeft)
    }

    @Test
    fun moveTileToRowAddsToTargetAndRemovesFromSourceCustomRow() {
        var config = LauncherConfig()
        config = LauncherConfigMutations.createCustomRow(config, "Games", "row_games")
        config = LauncherConfigMutations.createCustomRow(config, "Media", "row_media")

        val addedFromAllApps = LauncherConfigMutations.moveTileToRow(
            config = config,
            packageName = "com.app.a",
            sourceRowId = null,
            targetRowId = "row_games",
        )
        assertEquals(listOf("com.app.a"), addedFromAllApps.rows.first { it.id == "row_games" }.packageOrder)

        val movedBetweenCustom = LauncherConfigMutations.moveTileToRow(
            config = addedFromAllApps,
            packageName = "com.app.a",
            sourceRowId = "row_games",
            targetRowId = "row_media",
        )
        assertTrue(movedBetweenCustom.rows.first { it.id == "row_games" }.packageOrder.isEmpty())
        assertEquals(listOf("com.app.a"), movedBetweenCustom.rows.first { it.id == "row_media" }.packageOrder)
    }

    @Test
    fun moveTileToAdjacentRowTransfersTileUpAndDownAndClampsAtEdges() {
        var config = LauncherConfig()
        config = LauncherConfigMutations.createCustomRow(config, "Games", "row_games")
        config = LauncherConfigMutations.togglePin(config, "com.app.a")

        val (movedDown, downRowId) = LauncherConfigMutations.moveTileToAdjacentRow(
            config = config,
            sourceRowId = LauncherConfig.FAVORITES_ROW_ID,
            packageName = "com.app.a",
            rowDelta = 1,
        )
        assertEquals("row_games", downRowId)
        assertTrue(movedDown.rows.first { it.id == LauncherConfig.FAVORITES_ROW_ID }.packageOrder.isEmpty())
        assertEquals(listOf("com.app.a"), movedDown.rows.first { it.id == "row_games" }.packageOrder)

        val (clampedBottom, nullRowId) = LauncherConfigMutations.moveTileToAdjacentRow(
            config = movedDown,
            sourceRowId = "row_games",
            packageName = "com.app.a",
            rowDelta = 1,
        )
        assertNull(nullRowId)
        assertEquals(movedDown, clampedBottom)

        val (movedUp, upRowId) = LauncherConfigMutations.moveTileToAdjacentRow(
            config = movedDown,
            sourceRowId = "row_games",
            packageName = "com.app.a",
            rowDelta = -1,
        )
        assertEquals(LauncherConfig.FAVORITES_ROW_ID, upRowId)
        assertEquals(listOf("com.app.a"), movedUp.rows.first { it.id == LauncherConfig.FAVORITES_ROW_ID }.packageOrder)
        assertTrue(movedUp.rows.first { it.id == "row_games" }.packageOrder.isEmpty())
    }

    @Test
    fun hidingAndUnhidingFiltersRowsAndVisibleApps() {
        var config = LauncherConfigMutations.togglePin(LauncherConfig(), "com.app.b")
        config = LauncherConfigMutations.hideApp(config, "com.app.b")
        config = LauncherConfigMutations.hideApp(config, "com.removed.pkg")

        val visible = LauncherConfigMutations.resolveVisibleApps(config, installed)
        assertFalse(visible.any { it.packageName == "com.app.b" })

        val rows = LauncherConfigMutations.resolveRows(config, installed)
        assertTrue(rows.first { it.config.type == RowType.FAVORITES }.apps.isEmpty())

        val hidden = LauncherConfigMutations.resolveHiddenApps(config, installed)
        assertEquals(2, hidden.size)
        val betaHidden = hidden.first { it.packageName == "com.app.b" }
        assertEquals("Beta", betaHidden.label)
        val removedHidden = hidden.first { it.packageName == "com.removed.pkg" }
        assertNull(removedHidden.label)

        val restored = LauncherConfigMutations.unhideApp(config, "com.app.b")
        val restoredFavorites = LauncherConfigMutations.resolveRows(restored, installed)
            .first { it.config.type == RowType.FAVORITES }
            .apps
            .map { it.packageName }
        assertEquals(listOf("com.app.b"), restoredFavorites)
    }

    @Test
    fun customRowLifecycleCreateRenameReorderAndDeleteProtectsFavoritesRow() {
        val created = LauncherConfigMutations.createCustomRow(LauncherConfig(), "Streaming", "row_stream")
        assertEquals(
            listOf(LauncherConfig.FAVORITES_ROW_ID, "row_stream"),
            created.rows.map { it.id },
        )

        val renamed = LauncherConfigMutations.renameRow(created, "row_stream", "Video Apps")
        assertEquals("Video Apps", renamed.rows.first { it.id == "row_stream" }.customTitle)

        val blankRenameIgnored = LauncherConfigMutations.renameRow(renamed, "row_stream", "   ")
        assertEquals(renamed, blankRenameIgnored)

        val movedUp = LauncherConfigMutations.moveRow(renamed, "row_stream", delta = -1)
        assertEquals(
            listOf("row_stream", LauncherConfig.FAVORITES_ROW_ID),
            movedUp.rows.map { it.id },
        )

        val defaultDeleteIgnored = LauncherConfigMutations.deleteRow(movedUp, LauncherConfig.FAVORITES_ROW_ID)
        assertEquals(movedUp, defaultDeleteIgnored)

        val customDeleted = LauncherConfigMutations.deleteRow(movedUp, "row_stream")
        assertEquals(listOf(LauncherConfig.FAVORITES_ROW_ID), customDeleted.rows.map { it.id })
    }

    @Test
    fun appearanceUpdatesTileSizeAndClampsWallpaperDim() {
        val sized = LauncherConfigMutations.setTileSize(LauncherConfig(), TileSize.LARGE)
        assertEquals(TileSize.LARGE, sized.tileSize)

        val dimmedHigh = LauncherConfigMutations.setWallpaperDim(sized, 1.5f)
        assertEquals(LauncherConfig.MAX_WALLPAPER_DIM, dimmedHigh.wallpaperDim, 0.001f)

        val dimmedLow = LauncherConfigMutations.setWallpaperDim(sized, -0.4f)
        assertEquals(LauncherConfig.MIN_WALLPAPER_DIM, dimmedLow.wallpaperDim, 0.001f)
    }

    private fun app(pkg: String, label: String): AppEntry {
        return AppEntry(
            packageName = pkg,
            activityName = ".Main",
            label = label,
            isLeanback = true,
            versionCode = 1L,
            lastUpdateTime = 100L,
        )
    }
}
