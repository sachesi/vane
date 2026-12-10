package dev.vane.launcher.data

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.pm.PackageInfo
import android.content.pm.PackageManager
import android.content.pm.ResolveInfo
import android.os.Build
import androidx.core.content.ContextCompat
import androidx.core.content.pm.PackageInfoCompat
import dev.vane.launcher.domain.AppDeduplicator
import dev.vane.launcher.model.AppEntry
import dev.vane.launcher.model.RawAppCandidate
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.channels.BufferOverflow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

interface AppCatalogSource {
    val apps: StateFlow<List<AppEntry>>
    fun refresh()
}

class PackageManagerAppRepository(
    private val context: Context,
    private val scope: CoroutineScope,
    private val ioDispatcher: CoroutineDispatcher = Dispatchers.IO,
    private val onCatalogLoaded: (List<AppEntry>) -> Unit = {},
) : AppCatalogSource {

    private val _apps = MutableStateFlow<List<AppEntry>>(emptyList())
    override val apps: StateFlow<List<AppEntry>> = _apps.asStateFlow()

    private val refreshSignals = MutableSharedFlow<Unit>(
        extraBufferCapacity = 1,
        onBufferOverflow = BufferOverflow.DROP_OLDEST,
    )
    private var receiverRegistered = false

    private val packageReceiver = object : BroadcastReceiver() {
        override fun onReceive(receiverContext: Context, intent: Intent) {
            when (intent.action) {
                Intent.ACTION_PACKAGE_ADDED,
                Intent.ACTION_PACKAGE_REMOVED,
                Intent.ACTION_PACKAGE_REPLACED,
                -> refresh()
            }
        }
    }

    init {
        scope.launch(ioDispatcher) {
            refreshSignals.collect {
                scanInstalledApps()
            }
        }
    }

    fun startObserving() {
        if (!receiverRegistered) {
            val filter = IntentFilter().apply {
                addAction(Intent.ACTION_PACKAGE_ADDED)
                addAction(Intent.ACTION_PACKAGE_REMOVED)
                addAction(Intent.ACTION_PACKAGE_REPLACED)
                addDataScheme("package")
            }
            ContextCompat.registerReceiver(
                context,
                packageReceiver,
                filter,
                ContextCompat.RECEIVER_NOT_EXPORTED,
            )
            receiverRegistered = true
        }
        refresh()
    }

    fun stopObserving() {
        if (receiverRegistered) {
            runCatching { context.unregisterReceiver(packageReceiver) }
            receiverRegistered = false
        }
    }

    override fun refresh() {
        refreshSignals.tryEmit(Unit)
    }

    private fun scanInstalledApps() {
        val pm = context.packageManager
        val selfPackage = context.packageName
        val packageInfoCache = HashMap<String, PackageInfo?>()
        val seenPackages = HashSet<String>()

        val leanbackCandidates = queryCandidates(
            pm = pm,
            category = Intent.CATEGORY_LEANBACK_LAUNCHER,
            excludedPackage = selfPackage,
            alreadySeen = seenPackages,
            packageInfoCache = packageInfoCache,
        )
        val launcherCandidates = queryCandidates(
            pm = pm,
            category = Intent.CATEGORY_LAUNCHER,
            excludedPackage = selfPackage,
            alreadySeen = seenPackages,
            packageInfoCache = packageInfoCache,
        )

        val deduplicated = AppDeduplicator.deduplicate(
            leanbackCandidates = leanbackCandidates,
            launcherCandidates = launcherCandidates,
            excludedPackage = selfPackage,
        )
        _apps.value = deduplicated
        onCatalogLoaded(deduplicated)
    }

    private fun queryCandidates(
        pm: PackageManager,
        category: String,
        excludedPackage: String,
        alreadySeen: MutableSet<String>,
        packageInfoCache: MutableMap<String, PackageInfo?>,
    ): List<RawAppCandidate> {
        val intent = Intent(Intent.ACTION_MAIN).addCategory(category)
        val resolved = queryIntentActivitiesCompat(pm, intent)
        val results = ArrayList<RawAppCandidate>(resolved.size)

        for (info in resolved) {
            val activityInfo = info.activityInfo ?: continue
            val packageName = activityInfo.packageName ?: continue
            val activityName = activityInfo.name ?: continue
            if (packageName == excludedPackage || !alreadySeen.add(packageName)) continue

            val label = info.loadLabel(pm)?.toString().orEmpty()
            val pkgInfo = packageInfoCache.getOrPut(packageName) {
                getPackageInfoCompat(pm, packageName)
            }
            val versionCode = pkgInfo?.let { PackageInfoCompat.getLongVersionCode(it) } ?: 0L
            val lastUpdateTime = pkgInfo?.lastUpdateTime ?: 0L
            results += RawAppCandidate(
                packageName = packageName,
                activityName = activityName,
                label = label,
                versionCode = versionCode,
                lastUpdateTime = lastUpdateTime,
            )
        }
        return results
    }

    private fun queryIntentActivitiesCompat(pm: PackageManager, intent: Intent): List<ResolveInfo> {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            pm.queryIntentActivities(intent, PackageManager.ResolveInfoFlags.of(0L))
        } else {
            @Suppress("DEPRECATION")
            pm.queryIntentActivities(intent, 0)
        }
    }

    private fun getPackageInfoCompat(pm: PackageManager, packageName: String): PackageInfo? {
        return runCatching {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                pm.getPackageInfo(packageName, PackageManager.PackageInfoFlags.of(0L))
            } else {
                @Suppress("DEPRECATION")
                pm.getPackageInfo(packageName, 0)
            }
        }.getOrNull()
    }
}
