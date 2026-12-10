package dev.vane.launcher

import android.app.Application
import dev.vane.launcher.di.AppContainer

class VaneApplication : Application() {

    val container: AppContainer by lazy { AppContainer(this) }

    override fun onTrimMemory(level: Int) {
        super.onTrimMemory(level)
        if (level >= TRIM_MEMORY_UI_HIDDEN) {
            container.artCache.clearMemory()
        }
    }
}
