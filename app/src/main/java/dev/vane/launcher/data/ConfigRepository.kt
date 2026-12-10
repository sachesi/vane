package dev.vane.launcher.data

import dev.vane.launcher.domain.LauncherConfigCodec
import dev.vane.launcher.model.LauncherConfig
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.channels.BufferOverflow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import java.io.IOException

interface ConfigStore {
    val config: StateFlow<LauncherConfig>
    suspend fun load()
    suspend fun update(transform: (LauncherConfig) -> LauncherConfig)
    fun exportJson(): String
    suspend fun importJson(raw: String): Result<LauncherConfig>
}

class FileConfigRepository(
    private val configFile: File,
    private val ioDispatcher: CoroutineDispatcher = Dispatchers.IO,
    persistScope: CoroutineScope = CoroutineScope(SupervisorJob() + ioDispatcher),
) : ConfigStore {

    private val _config = MutableStateFlow(LauncherConfig())
    override val config: StateFlow<LauncherConfig> = _config.asStateFlow()

    private val mutex = Mutex()
    private val writeMutex = Mutex()
    private val saveRequests = MutableSharedFlow<LauncherConfig>(
        extraBufferCapacity = 1,
        onBufferOverflow = BufferOverflow.DROP_OLDEST,
    )
    private var initializedFromDisk = false

    init {
        persistScope.launch(ioDispatcher) {
            saveRequests.collect { snapshot ->
                writeMutex.withLock { writeAtomically(snapshot) }
            }
        }
    }

    override suspend fun load() {
        mutex.withLock {
            ensureLoadedLocked()
        }
    }

    override suspend fun update(transform: (LauncherConfig) -> LauncherConfig) {
        mutex.withLock {
            ensureLoadedLocked()
            val next = LauncherConfigCodec.normalize(transform(_config.value))
            if (next == _config.value) return
            _config.value = next
            saveRequests.tryEmit(next)
        }
    }

    override fun exportJson(): String {
        return LauncherConfigCodec.encode(_config.value)
    }

    override suspend fun importJson(raw: String): Result<LauncherConfig> {
        val parsed = LauncherConfigCodec.decode(raw)
        val newConfig = parsed.getOrElse { return Result.failure(it) }
        mutex.withLock {
            initializedFromDisk = true
            _config.value = newConfig
            withContext(ioDispatcher) {
                writeMutex.withLock { writeAtomically(newConfig) }
            }
        }
        return Result.success(newConfig)
    }

    private suspend fun ensureLoadedLocked() {
        if (initializedFromDisk) return
        val loaded = withContext(ioDispatcher) { readFromDisk() }
        if (loaded != null) {
            _config.value = loaded
        }
        initializedFromDisk = true
    }

    private fun readFromDisk(): LauncherConfig? {
        if (!configFile.isFile) return null
        val content = runCatching { configFile.readText(Charsets.UTF_8) }.getOrNull() ?: return null
        return LauncherConfigCodec.decode(content).getOrNull()
    }

    private fun writeAtomically(config: LauncherConfig) {
        val parent = configFile.parentFile
        if (parent != null && !parent.exists()) {
            parent.mkdirs()
        }
        val encodedBytes = LauncherConfigCodec.encode(config).toByteArray(Charsets.UTF_8)
        val tempFile = File(parent ?: configFile.absoluteFile.parentFile, "${configFile.name}.tmp")
        try {
            FileOutputStream(tempFile).use { stream ->
                stream.write(encodedBytes)
                stream.flush()
                stream.fd.sync()
            }
            if (!tempFile.renameTo(configFile)) {
                tempFile.delete()
            }
        } catch (_: IOException) {
            tempFile.delete()
        }
    }
}
