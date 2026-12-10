package dev.vane.launcher

import android.content.ActivityNotFoundException
import android.content.ComponentName
import android.content.Intent
import android.media.tv.TvContract
import android.net.Uri
import android.os.Bundle
import android.provider.Settings
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.lifecycle.lifecycleScope
import dev.vane.launcher.di.AppContainer
import dev.vane.launcher.model.AppEntry
import dev.vane.launcher.model.HdmiInput
import dev.vane.launcher.model.StatusMessage
import dev.vane.launcher.ui.LauncherViewModel
import dev.vane.launcher.ui.SystemActions
import dev.vane.launcher.ui.VaneApp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.ByteArrayOutputStream
import java.io.IOException
import java.io.InputStream

class MainActivity : ComponentActivity(), SystemActions {

    private val container: AppContainer
        get() = (application as VaneApplication).container

    private val viewModel: LauncherViewModel by viewModels {
        LauncherViewModel.factory(
            appCatalog = container.appRepository,
            configStore = container.configRepository,
            systemStatusSource = container.systemStatusRepository,
            wallpaperSource = container.wallpaperStore,
        )
    }

    private val wallpaperPickerLauncher = registerForActivityResult(
        ActivityResultContracts.OpenDocument(),
    ) { uri ->
        if (uri != null) {
            viewModel.importWallpaper(uri.toString())
        }
    }

    private val exportConfigLauncher = registerForActivityResult(
        ActivityResultContracts.CreateDocument(JSON_MIME_TYPE),
    ) { uri ->
        if (uri != null) {
            writeConfigToUri(uri)
        }
    }

    private val importConfigLauncher = registerForActivityResult(
        ActivityResultContracts.OpenDocument(),
    ) { uri ->
        if (uri != null) {
            readConfigFromUri(uri)
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            VaneApp(
                viewModel = viewModel,
                artCache = container.artCache,
                systemActions = this,
            )
        }
    }

    override fun onStart() {
        super.onStart()
        container.appRepository.startObserving()
        container.systemStatusRepository.start()
    }

    override fun onStop() {
        container.systemStatusRepository.stop()
        container.appRepository.stopObserving()
        super.onStop()
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        viewModel.closeOverlay()
    }

    override fun launchApp(app: AppEntry) {
        val explicitIntent = Intent(Intent.ACTION_MAIN).apply {
            component = ComponentName(app.packageName, app.activityName)
            addCategory(
                if (app.isLeanback) Intent.CATEGORY_LEANBACK_LAUNCHER else Intent.CATEGORY_LAUNCHER,
            )
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_RESET_TASK_IF_NEEDED
        }

        val launched = startSafely(explicitIntent) ||
            startSafely(packageManager.getLeanbackLaunchIntentForPackage(app.packageName)) ||
            startSafely(packageManager.getLaunchIntentForPackage(app.packageName))

        if (!launched) {
            viewModel.showStatus(StatusMessage.LAUNCH_APP_ERROR)
        }
    }

    override fun openAppInfo(packageName: String) {
        val intent = Intent(
            Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
            Uri.fromParts(PACKAGE_SCHEME, packageName, null),
        ).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        if (!startSafely(intent)) {
            viewModel.showStatus(StatusMessage.LAUNCH_APP_ERROR)
        }
    }

    override fun openSystemSettings() {
        val intent = Intent(Settings.ACTION_SETTINGS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        if (!startSafely(intent)) {
            viewModel.showStatus(StatusMessage.LAUNCH_APP_ERROR)
        }
    }

    override fun uninstallApp(packageName: String) {
        val intent = Intent(
            Intent.ACTION_DELETE,
            Uri.fromParts(PACKAGE_SCHEME, packageName, null),
        ).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        if (!startSafely(intent)) {
            viewModel.showStatus(StatusMessage.LAUNCH_APP_ERROR)
        }
    }

    override fun switchHdmiInput(input: HdmiInput) {
        val uri = TvContract.buildChannelUriForPassthroughInput(input.id)
        val intent = Intent(Intent.ACTION_VIEW, uri).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        if (!startSafely(intent)) {
            viewModel.showStatus(StatusMessage.HDMI_SWITCH_ERROR)
        }
    }

    override fun requestWallpaperPick() {
        runCatching { wallpaperPickerLauncher.launch(arrayOf("image/*")) }
            .onFailure { viewModel.showStatus(StatusMessage.WALLPAPER_ERROR) }
    }

    override fun requestConfigExport() {
        val fileName = getString(R.string.backup_export_filename)
        runCatching { exportConfigLauncher.launch(fileName) }
            .onFailure { viewModel.onExportResult(success = false) }
    }

    override fun requestConfigImport() {
        runCatching { importConfigLauncher.launch(arrayOf(JSON_MIME_TYPE, "text/plain", "*/*")) }
            .onFailure { viewModel.showStatus(StatusMessage.IMPORT_ERROR) }
    }

    private fun writeConfigToUri(uri: Uri) {
        val jsonPayload = viewModel.exportConfigJson()
        lifecycleScope.launch {
            val success = withContext(Dispatchers.IO) {
                try {
                    val stream = contentResolver.openOutputStream(uri, "wt") ?: return@withContext false
                    stream.bufferedWriter(Charsets.UTF_8).use { writer ->
                        writer.write(jsonPayload)
                    }
                    true
                } catch (_: IOException) {
                    false
                } catch (_: SecurityException) {
                    false
                }
            }
            viewModel.onExportResult(success)
        }
    }

    private fun readConfigFromUri(uri: Uri) {
        lifecycleScope.launch {
            val payload = withContext(Dispatchers.IO) {
                try {
                    val stream = contentResolver.openInputStream(uri) ?: return@withContext null
                    stream.use { input -> readUtf8Bounded(input) }
                } catch (_: IOException) {
                    null
                } catch (_: SecurityException) {
                    null
                }
            }
            if (payload == null) {
                viewModel.showStatus(StatusMessage.IMPORT_ERROR)
            } else {
                viewModel.importConfigJson(payload)
            }
        }
    }

    private fun readUtf8Bounded(input: InputStream): String? {
        val output = ByteArrayOutputStream()
        val buffer = ByteArray(8192)
        var total = 0
        while (true) {
            val read = input.read(buffer)
            if (read < 0) break
            total += read
            if (total > MAX_CONFIG_IMPORT_BYTES) return null
            output.write(buffer, 0, read)
        }
        return output.toString(Charsets.UTF_8.name())
    }

    private fun startSafely(intent: Intent?): Boolean {
        if (intent == null) return false
        return try {
            startActivity(intent)
            true
        } catch (_: ActivityNotFoundException) {
            false
        } catch (_: SecurityException) {
            false
        }
    }

    companion object {
        private const val JSON_MIME_TYPE = "application/json"
        private const val PACKAGE_SCHEME = "package"
        private const val MAX_CONFIG_IMPORT_BYTES = 512 * 1024
    }
}
