package dev.vane.launcher.ui

import androidx.compose.ui.graphics.ImageBitmap
import dev.vane.launcher.data.AppCatalogSource
import dev.vane.launcher.data.FileConfigRepository
import dev.vane.launcher.data.SystemStatusSource
import dev.vane.launcher.data.WallpaperSource
import dev.vane.launcher.domain.LauncherConfigCodec
import dev.vane.launcher.domain.LauncherConfigMutations
import dev.vane.launcher.model.AppEntry
import dev.vane.launcher.model.LauncherConfig
import dev.vane.launcher.model.NetworkKind
import dev.vane.launcher.model.ReorderTarget
import dev.vane.launcher.model.StatusMessage
import dev.vane.launcher.model.SystemStatus
import dev.vane.launcher.model.TileSize
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import java.io.File

@OptIn(ExperimentalCoroutinesApi::class)
class LauncherViewModelTest {

    @get:Rule
    val tempFolder = TemporaryFolder()

    private val testDispatcher = StandardTestDispatcher()

    @Before
    fun setUp() {
        Dispatchers.setMain(testDispatcher)
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun endToEndMutationsLiveReorderPersistAndExportImportRoundTrips() = runTest(testDispatcher) {
        val configFile = File(tempFolder.root, "vane_config.json")
        val appCatalog = FakeAppCatalog(
            listOf(
                app("com.app.alpha", "Alpha"),
                app("com.app.beta", "Beta"),
                app("com.app.gamma", "Gamma"),
            ),
        )
        val configStore = FileConfigRepository(configFile, testDispatcher, backgroundScope)
        val systemStatus = FakeSystemStatus()
        val wallpaperStore = FakeWallpaperSource()
        var counter = 0

        val viewModel = LauncherViewModel(
            appCatalog = appCatalog,
            configStore = configStore,
            systemStatusSource = systemStatus,
            wallpaperSource = wallpaperStore,
            idGenerator = { "row_${++counter}" },
        )

        val collectorJob = launch { viewModel.uiState.collect { } }
        advanceUntilIdle()

        assertEquals(1, viewModel.uiState.value.rows.size)
        assertEquals(LauncherConfig.FAVORITES_ROW_ID, viewModel.uiState.value.rows.single().config.id)

        viewModel.createRow("Cinema")
        viewModel.togglePin("com.app.alpha")
        viewModel.togglePin("com.app.beta")
        advanceUntilIdle()

        // Interactive live horizontal + vertical reordering
        viewModel.startReordering(LauncherConfig.FAVORITES_ROW_ID, "com.app.alpha")
        advanceUntilIdle()
        assertEquals(
            ReorderTarget(LauncherConfig.FAVORITES_ROW_ID, "com.app.alpha"),
            viewModel.uiState.value.reorderTarget,
        )

        viewModel.moveReorderingTileHorizontal(1)
        advanceUntilIdle()
        assertEquals(
            listOf("com.app.beta", "com.app.alpha"),
            viewModel.uiState.value.rows.first { it.config.id == LauncherConfig.FAVORITES_ROW_ID }
                .apps.map { it.packageName },
        )

        viewModel.moveReorderingTileVertical(1)
        advanceUntilIdle()
        assertEquals(ReorderTarget("row_1", "com.app.alpha"), viewModel.uiState.value.reorderTarget)
        assertEquals(
            listOf("com.app.alpha"),
            viewModel.uiState.value.rows.first { it.config.id == "row_1" }.apps.map { it.packageName },
        )

        viewModel.moveReorderingTileVertical(-1)
        viewModel.finishReordering()
        advanceUntilIdle()
        assertNull(viewModel.uiState.value.reorderTarget)

        viewModel.hideApp("com.app.gamma")
        viewModel.setTileSize(TileSize.LARGE)
        viewModel.stepWallpaperDim(0.10f)
        advanceUntilIdle()

        val state = viewModel.uiState.value
        assertEquals(2, state.rows.size)
        assertEquals(
            listOf("com.app.beta", "com.app.alpha"),
            state.rows.first { it.config.id == LauncherConfig.FAVORITES_ROW_ID }.apps.map { it.packageName },
        )
        assertEquals(listOf("com.app.gamma"), state.hiddenApps.map { it.packageName })
        assertEquals(TileSize.LARGE, state.config.tileSize)
        assertEquals(0.65f, state.config.wallpaperDim, 0.001f)
        assertTrue(configFile.isFile)

        val exportedJson = viewModel.exportConfigJson()

        viewModel.unhideApp("com.app.gamma")
        viewModel.deleteRow("row_1")
        viewModel.setTileSize(TileSize.COMPACT)
        advanceUntilIdle()
        assertEquals(1, viewModel.uiState.value.rows.size)

        viewModel.importConfigJson(exportedJson)
        advanceUntilIdle()
        assertEquals(StatusMessage.IMPORT_SUCCESS, viewModel.uiState.value.statusMessage)
        assertEquals(2, viewModel.uiState.value.rows.size)
        assertEquals(TileSize.LARGE, viewModel.uiState.value.config.tileSize)
        assertEquals(listOf("com.app.gamma"), viewModel.uiState.value.hiddenApps.map { it.packageName })

        collectorJob.cancel()
    }

    @Test
    fun openContextMenuComputesCanReorderAndPinState() = runTest(testDispatcher) {
        val configFile = File(tempFolder.root, "ctx_config.json")
        val alpha = app("com.app.alpha", "Alpha")
        val beta = app("com.app.beta", "Beta")
        val appCatalog = FakeAppCatalog(listOf(alpha, beta))
        val configStore = FileConfigRepository(configFile, testDispatcher, backgroundScope)
        val viewModel = LauncherViewModel(
            appCatalog = appCatalog,
            configStore = configStore,
            systemStatusSource = FakeSystemStatus(),
            wallpaperSource = FakeWallpaperSource(),
        )

        val collectorJob = launch { viewModel.uiState.collect { } }
        advanceUntilIdle()

        viewModel.togglePin(alpha.packageName)
        advanceUntilIdle()

        // Single pinned app and single row -> cannot reorder yet
        viewModel.openContextMenu(alpha, LauncherConfig.FAVORITES_ROW_ID)
        advanceUntilIdle()
        val singleTarget = viewModel.uiState.value.contextMenuTarget
        assertNotNull(singleTarget)
        assertFalse(singleTarget!!.canReorder)
        assertTrue(singleTarget.isPinned)

        // Two pinned apps -> reorder enabled
        viewModel.togglePin(beta.packageName)
        advanceUntilIdle()
        viewModel.openContextMenu(alpha, LauncherConfig.FAVORITES_ROW_ID)
        advanceUntilIdle()
        val multiTarget = viewModel.uiState.value.contextMenuTarget
        assertNotNull(multiTarget)
        assertTrue(multiTarget!!.canReorder)

        // From All Apps (sourceRowId == null) -> reorder disabled
        viewModel.openContextMenu(beta, sourceRowId = null)
        advanceUntilIdle()
        val allAppsTarget = viewModel.uiState.value.contextMenuTarget
        assertNotNull(allAppsTarget)
        assertFalse(allAppsTarget!!.canReorder)

        collectorJob.cancel()
    }

    @Test
    fun earlyUpdateBeforeExplicitLoadDoesNotClobberPersistedConfig() = runTest(testDispatcher) {
        val configFile = File(tempFolder.root, "preexisting.json")
        val persisted = LauncherConfigMutations.createCustomRow(
            LauncherConfigMutations.togglePin(LauncherConfig(), "com.app.persisted"),
            title = "Media",
            rowId = "row_media",
        )
        configFile.writeText(LauncherConfigCodec.encode(persisted), Charsets.UTF_8)

        val repository = FileConfigRepository(configFile, testDispatcher, backgroundScope)
        repository.update { LauncherConfigMutations.setTileSize(it, TileSize.LARGE) }
        repository.load()
        advanceUntilIdle()

        val finalConfig = repository.config.value
        assertEquals(TileSize.LARGE, finalConfig.tileSize)
        assertTrue(LauncherConfigMutations.isPinned(finalConfig, "com.app.persisted"))
        assertEquals(listOf(LauncherConfig.FAVORITES_ROW_ID, "row_media"), finalConfig.rows.map { it.id })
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

    private class FakeAppCatalog(initial: List<AppEntry>) : AppCatalogSource {
        override val apps = MutableStateFlow(initial)
        override fun refresh() = Unit
    }

    private class FakeSystemStatus : SystemStatusSource {
        override val status: StateFlow<SystemStatus> = MutableStateFlow(
            SystemStatus(formattedTime = "12:00", network = NetworkKind.ETHERNET),
        )
    }

    private class FakeWallpaperSource : WallpaperSource {
        override val wallpaper = MutableStateFlow<ImageBitmap?>(null)
        override val hasWallpaper = MutableStateFlow(false)
        override suspend fun loadSaved() = Unit
        override suspend fun importFromUri(uriString: String): Boolean {
            hasWallpaper.value = true
            return true
        }
        override suspend fun clear(): Boolean {
            hasWallpaper.value = false
            return true
        }
    }
}
