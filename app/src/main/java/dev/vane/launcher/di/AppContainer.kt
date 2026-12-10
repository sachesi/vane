package dev.vane.launcher.di

import android.content.Context
import dev.vane.launcher.data.AndroidSystemStatusRepository
import dev.vane.launcher.data.AppArtCache
import dev.vane.launcher.data.FileConfigRepository
import dev.vane.launcher.data.InternalWallpaperStore
import dev.vane.launcher.data.PackageManagerAppRepository
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import java.io.File

class AppContainer(context: Context) {
    private val appContext = context.applicationContext
    private val appScope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)

    val artCache: AppArtCache = AppArtCache(appContext)

    val appRepository: PackageManagerAppRepository = PackageManagerAppRepository(
        context = appContext,
        scope = appScope,
        onCatalogLoaded = { apps -> artCache.prefetch(apps) },
    )

    val configRepository: FileConfigRepository = FileConfigRepository(
        configFile = File(appContext.filesDir, CONFIG_FILENAME),
    )

    val systemStatusRepository: AndroidSystemStatusRepository = AndroidSystemStatusRepository(
        context = appContext,
        scope = appScope,
    )

    val wallpaperStore: InternalWallpaperStore = InternalWallpaperStore(
        context = appContext,
    )

    companion object {
        private const val CONFIG_FILENAME = "vane_config.json"
    }
}
