package dev.vane.launcher.data

import android.content.ComponentName
import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.drawable.BitmapDrawable
import android.graphics.drawable.Drawable
import android.util.LruCache
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.Stable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.core.graphics.createBitmap
import androidx.core.graphics.get
import dev.vane.launcher.domain.DominantColorExtractor
import dev.vane.launcher.model.AppEntry
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Deferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.async
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import java.io.IOException
import java.security.MessageDigest
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.atomic.AtomicInteger

enum class ArtKind {
    BANNER,
    ICON,
}

@Immutable
data class AppArtwork(
    val bitmap: ImageBitmap,
    val kind: ArtKind,
    val ambientColor: Color,
)

@Stable
class AppArtCache(
    private val context: Context,
    private val ioDispatcher: CoroutineDispatcher = Dispatchers.IO,
) {
    private data class CachedEntry(
        val bitmap: Bitmap,
        val artwork: AppArtwork,
    )

    private val memoryCache: LruCache<String, CachedEntry>
    private val diskDir = File(context.cacheDir, CACHE_DIR_NAME)
    private val cacheScope = CoroutineScope(SupervisorJob() + ioDispatcher)
    private val inFlight = ConcurrentHashMap<String, Deferred<AppArtwork?>>()
    private val trimMutex = Mutex()
    private val writesSinceTrim = AtomicInteger(0)
    private val tempFileSeq = AtomicInteger(0)

    init {
        val maxHeapKb = (Runtime.getRuntime().maxMemory() / 1024L).toInt()
        val cacheSizeKb = (maxHeapKb / 8).coerceIn(MIN_MEM_CACHE_KB, MAX_MEM_CACHE_KB)
        memoryCache = object : LruCache<String, CachedEntry>(cacheSizeKb) {
            override fun sizeOf(key: String, value: CachedEntry): Int {
                return (value.bitmap.allocationByteCount / 1024).coerceAtLeast(1)
            }
        }
    }

    fun peek(entry: AppEntry): AppArtwork? {
        return memoryCache.get(entry.artCacheKey)?.artwork
    }

    suspend fun load(entry: AppEntry): AppArtwork? {
        peek(entry)?.let { return it }
        val key = entry.artCacheKey

        val deferred = inFlight.computeIfAbsent(key) {
            cacheScope.async {
                try {
                    loadInternal(entry, key)
                } finally {
                    inFlight.remove(key)
                }
            }
        }
        return deferred.await()
    }

    fun prefetch(entries: List<AppEntry>, maxCount: Int = PREFETCH_LIMIT) {
        if (entries.isEmpty()) return
        val slice = if (entries.size > maxCount) entries.subList(0, maxCount) else entries
        cacheScope.launch {
            for (entry in slice) {
                if (memoryCache.get(entry.artCacheKey) == null) {
                    load(entry)
                }
            }
        }
    }

    fun clearMemory() {
        memoryCache.evictAll()
    }

    private suspend fun loadInternal(entry: AppEntry, key: String): AppArtwork? =
        withContext(ioDispatcher) {
            memoryCache.get(key)?.let { return@withContext it.artwork }

            val hash = sha256Hex(key)
            val fromDisk = readFromDisk(hash)
            if (fromDisk != null) {
                memoryCache.put(key, fromDisk)
                return@withContext fromDisk.artwork
            }

            val loaded = loadFromPackageManager(entry) ?: return@withContext null
            memoryCache.put(key, loaded)
            cacheScope.launch {
                writeToDisk(hash, loaded.bitmap, loaded.artwork.kind)
            }
            loaded.artwork
        }

    private fun readFromDisk(hash: String): CachedEntry? {
        if (!diskDir.exists()) return null
        val bannerFile = File(diskDir, "$BANNER_PREFIX$hash.png")
        val iconFile = File(diskDir, "$ICON_PREFIX$hash.png")

        val (targetFile, kind) = when {
            bannerFile.isFile -> bannerFile to ArtKind.BANNER
            iconFile.isFile -> iconFile to ArtKind.ICON
            else -> return null
        }

        val decoded = BitmapFactory.decodeFile(targetFile.absolutePath) ?: run {
            targetFile.delete()
            return null
        }
        targetFile.setLastModified(System.currentTimeMillis())
        return buildCachedEntry(decoded, kind)
    }

    private suspend fun writeToDisk(hash: String, bitmap: Bitmap, kind: ArtKind) {
        if (!diskDir.exists() && !diskDir.mkdirs()) return
        val prefix = if (kind == ArtKind.BANNER) BANNER_PREFIX else ICON_PREFIX
        val targetFile = File(diskDir, "$prefix$hash.png")
        val tempFile = File(diskDir, "$prefix$hash.${tempFileSeq.incrementAndGet()}.tmp")

        val written = try {
            FileOutputStream(tempFile).use { stream ->
                bitmap.compress(Bitmap.CompressFormat.PNG, 100, stream)
            }
            if (!tempFile.renameTo(targetFile)) {
                tempFile.delete()
                false
            } else {
                true
            }
        } catch (_: IOException) {
            tempFile.delete()
            false
        }

        if (written && writesSinceTrim.incrementAndGet() >= WRITES_PER_TRIM_CHECK) {
            writesSinceTrim.set(0)
            trimDiskCache()
        }
    }

    private suspend fun trimDiskCache() = trimMutex.withLock {
        val files = diskDir.listFiles()?.filter { it.isFile && it.name.endsWith(".png") } ?: return
        var totalBytes = files.sumOf { it.length() }
        if (totalBytes <= MAX_DISK_BYTES) return

        val oldestFirst = files.sortedBy { it.lastModified() }
        for (file in oldestFirst) {
            if (totalBytes <= DISK_TRIM_TARGET_BYTES) break
            val size = file.length()
            if (file.delete()) {
                totalBytes -= size
            }
        }
    }

    private fun loadFromPackageManager(entry: AppEntry): CachedEntry? {
        val pm = context.packageManager
        val component = ComponentName(entry.packageName, entry.activityName)

        val bannerDrawable = runCatching { pm.getActivityBanner(component) }.getOrNull()
            ?: runCatching { pm.getApplicationBanner(entry.packageName) }.getOrNull()
        if (bannerDrawable != null) {
            val bitmap = runCatching {
                renderDrawable(bannerDrawable, BANNER_WIDTH_PX, BANNER_HEIGHT_PX)
            }.getOrNull()
            if (bitmap != null) {
                return buildCachedEntry(bitmap, ArtKind.BANNER)
            }
        }

        val iconDrawable = runCatching { pm.getActivityIcon(component) }.getOrNull()
            ?: runCatching { pm.getApplicationIcon(entry.packageName) }.getOrNull()
            ?: return null
        val bitmap = runCatching {
            renderDrawable(iconDrawable, ICON_SIZE_PX, ICON_SIZE_PX)
        }.getOrNull() ?: return null
        return buildCachedEntry(bitmap, ArtKind.ICON)
    }

    private fun buildCachedEntry(bitmap: Bitmap, kind: ArtKind): CachedEntry {
        val ambientArgb = sampleAmbientColor(bitmap)
        return CachedEntry(
            bitmap = bitmap,
            artwork = AppArtwork(
                bitmap = bitmap.asImageBitmap(),
                kind = kind,
                ambientColor = Color(ambientArgb),
            ),
        )
    }

    private fun sampleAmbientColor(bitmap: Bitmap): Int {
        val width = bitmap.width
        val height = bitmap.height
        if (width <= 0 || height <= 0) return DominantColorExtractor.DEFAULT_AMBIENT_ARGB

        val cols = SAMPLE_COLS.coerceAtMost(width)
        val rows = SAMPLE_ROWS.coerceAtMost(height)
        val stepX = (width / cols).coerceAtLeast(1)
        val stepY = (height / rows).coerceAtLeast(1)
        val sampled = IntArray(cols * rows)
        var outIdx = 0
        for (row in 0 until rows) {
            val y = (row * stepY + stepY / 2).coerceAtMost(height - 1)
            for (col in 0 until cols) {
                val x = (col * stepX + stepX / 2).coerceAtMost(width - 1)
                sampled[outIdx++] = bitmap[x, y]
            }
        }
        return DominantColorExtractor.extractAmbientArgb(sampled)
    }

    private fun renderDrawable(drawable: Drawable, targetWidth: Int, targetHeight: Int): Bitmap {
        if (drawable is BitmapDrawable) {
            val source = drawable.bitmap
            if (source != null && !source.isRecycled &&
                source.width <= targetWidth && source.height <= targetHeight
            ) {
                return if (!source.isMutable && source.config == Bitmap.Config.ARGB_8888) {
                    source
                } else {
                    source.copy(Bitmap.Config.ARGB_8888, false)
                }
            }
        }
        val bitmap = createBitmap(targetWidth, targetHeight)
        val canvas = Canvas(bitmap)
        drawable.setBounds(0, 0, targetWidth, targetHeight)
        drawable.draw(canvas)
        return bitmap
    }

    private fun sha256Hex(input: String): String {
        val digest = MessageDigest.getInstance("SHA-256").digest(input.toByteArray(Charsets.UTF_8))
        val chars = CharArray(digest.size * 2)
        for (i in digest.indices) {
            val v = digest[i].toInt() and 0xFF
            chars[i * 2] = HEX_DIGITS[v ushr 4]
            chars[i * 2 + 1] = HEX_DIGITS[v and 0x0F]
        }
        return String(chars)
    }

    companion object {
        private val HEX_DIGITS = "0123456789abcdef".toCharArray()
        private const val CACHE_DIR_NAME = "vane_art_cache"
        private const val BANNER_PREFIX = "b_"
        private const val ICON_PREFIX = "i_"
        private const val MIN_MEM_CACHE_KB = 4 * 1024
        private const val MAX_MEM_CACHE_KB = 24 * 1024
        private const val MAX_DISK_BYTES = 32L * 1024L * 1024L
        private const val DISK_TRIM_TARGET_BYTES = 24L * 1024L * 1024L
        private const val WRITES_PER_TRIM_CHECK = 16
        private const val PREFETCH_LIMIT = 12
        private const val SAMPLE_COLS = 16
        private const val SAMPLE_ROWS = 10
        private const val BANNER_WIDTH_PX = 320
        private const val BANNER_HEIGHT_PX = 180
        private const val ICON_SIZE_PX = 144
    }
}
