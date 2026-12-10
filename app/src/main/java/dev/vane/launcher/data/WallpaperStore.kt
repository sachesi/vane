package dev.vane.launcher.data

import android.content.ContentResolver
import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.core.net.toUri
import dev.vane.launcher.domain.WallpaperBounds
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import java.io.IOException

interface WallpaperSource {
    val wallpaper: StateFlow<ImageBitmap?>
    val hasWallpaper: StateFlow<Boolean>
    suspend fun loadSaved()
    suspend fun importFromUri(uriString: String): Boolean
    suspend fun clear(): Boolean
}

class InternalWallpaperStore(
    private val context: Context,
    private val ioDispatcher: CoroutineDispatcher = Dispatchers.IO,
) : WallpaperSource {

    private val wallpaperFile = File(context.filesDir, WALLPAPER_FILENAME)
    private val mutex = Mutex()

    private val _wallpaper = MutableStateFlow<ImageBitmap?>(null)
    override val wallpaper: StateFlow<ImageBitmap?> = _wallpaper.asStateFlow()

    private val _hasWallpaper = MutableStateFlow(false)
    override val hasWallpaper: StateFlow<Boolean> = _hasWallpaper.asStateFlow()

    override suspend fun loadSaved() = mutex.withLock {
        val loaded = withContext(ioDispatcher) {
            if (!wallpaperFile.isFile) {
                null
            } else {
                BitmapFactory.decodeFile(wallpaperFile.absolutePath)?.asImageBitmap()
            }
        }
        _wallpaper.value = loaded
        _hasWallpaper.value = loaded != null
    }

    override suspend fun importFromUri(uriString: String): Boolean = mutex.withLock {
        val parsedUri = uriString.toUri()
        if (parsedUri.scheme != ContentResolver.SCHEME_CONTENT) return false
        val bitmap = withContext(ioDispatcher) { decodeDownsampled(parsedUri) } ?: return false
        val saved = withContext(ioDispatcher) { persistBitmap(bitmap) }
        if (!saved) return false
        _wallpaper.value = bitmap.asImageBitmap()
        _hasWallpaper.value = true
        return true
    }

    override suspend fun clear(): Boolean = mutex.withLock {
        withContext(ioDispatcher) {
            if (wallpaperFile.exists()) {
                wallpaperFile.delete()
            }
        }
        _wallpaper.value = null
        _hasWallpaper.value = false
        return true
    }

    private fun decodeDownsampled(uri: Uri): Bitmap? {
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        val probed = runCatching {
            context.contentResolver.openInputStream(uri)?.use { stream ->
                BitmapFactory.decodeStream(stream, null, bounds)
            }
        }.isSuccess
        if (!probed || !WallpaperBounds.isValidSourceDimensions(bounds.outWidth, bounds.outHeight)) {
            return null
        }

        val decodeOptions = BitmapFactory.Options().apply {
            inSampleSize = WallpaperBounds.calculateSampleSize(bounds.outWidth, bounds.outHeight)
            inPreferredConfig = Bitmap.Config.ARGB_8888
        }
        val decoded = runCatching {
            context.contentResolver.openInputStream(uri)?.use { stream ->
                BitmapFactory.decodeStream(stream, null, decodeOptions)
            }
        }.getOrNull() ?: return null

        if (decoded.width <= 0 || decoded.height <= 0 ||
            decoded.width > WallpaperBounds.MAX_OUTPUT_WIDTH_PX ||
            decoded.height > WallpaperBounds.MAX_OUTPUT_HEIGHT_PX
        ) {
            decoded.recycle()
            return null
        }
        return decoded
    }

    private fun persistBitmap(bitmap: Bitmap): Boolean {
        val tempFile = File(context.filesDir, "$WALLPAPER_FILENAME.tmp")
        return try {
            FileOutputStream(tempFile).use { stream ->
                if (!bitmap.compress(Bitmap.CompressFormat.JPEG, JPEG_QUALITY, stream)) {
                    tempFile.delete()
                    return false
                }
                stream.flush()
                stream.fd.sync()
            }
            if (!tempFile.renameTo(wallpaperFile)) {
                tempFile.delete()
                false
            } else {
                true
            }
        } catch (_: IOException) {
            tempFile.delete()
            false
        }
    }

    companion object {
        private const val WALLPAPER_FILENAME = "vane_wallpaper.jpg"
        private const val JPEG_QUALITY = 90
    }
}
