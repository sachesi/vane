package dev.vane.launcher.data

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.media.tv.TvInputInfo
import android.media.tv.TvInputManager
import android.net.ConnectivityManager
import android.net.Network
import android.net.NetworkCapabilities
import android.os.Handler
import android.text.format.DateFormat
import androidx.core.content.ContextCompat
import dev.vane.launcher.R
import dev.vane.launcher.model.HdmiInput
import dev.vane.launcher.model.NetworkKind
import dev.vane.launcher.model.SystemStatus
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

interface SystemStatusSource {
    val status: StateFlow<SystemStatus>
}

class AndroidSystemStatusRepository(
    private val context: Context,
    private val scope: CoroutineScope,
    private val ioDispatcher: CoroutineDispatcher = Dispatchers.IO,
) : SystemStatusSource {

    private val _status = MutableStateFlow(SystemStatus())
    override val status: StateFlow<SystemStatus> = _status.asStateFlow()

    private val connectivityManager =
        context.getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager
    private val tvInputManager =
        context.getSystemService(Context.TV_INPUT_SERVICE) as? TvInputManager

    @Volatile
    private var cachedTimeFormat: java.text.DateFormat? = null

    @Volatile
    private var cachedDateFormat: java.text.DateFormat? = null
    private var networkRegistered = false
    private var timeReceiverRegistered = false
    private var tvCallbackRegistered = false

    private val networkCallback = object : ConnectivityManager.NetworkCallback() {
        override fun onAvailable(network: Network) = refreshNetworkAsync()
        override fun onLost(network: Network) = refreshNetworkAsync()
        override fun onCapabilitiesChanged(network: Network, capabilities: NetworkCapabilities) {
            updateNetworkFromCapabilities(capabilities)
        }
    }

    private val timeReceiver = object : BroadcastReceiver() {
        override fun onReceive(receiverContext: Context, intent: Intent) {
            if (intent.action != Intent.ACTION_TIME_TICK) {
                cachedTimeFormat = null
                cachedDateFormat = null
            }
            refreshTime()
        }
    }

    private val tvInputCallback = object : TvInputManager.TvInputCallback() {
        override fun onInputAdded(inputId: String) = refreshHdmiInputs()
        override fun onInputRemoved(inputId: String) = refreshHdmiInputs()
        override fun onInputUpdated(inputId: String) = refreshHdmiInputs()
        override fun onInputStateChanged(inputId: String, state: Int) = refreshHdmiInputs()
    }

    fun start() {
        cachedTimeFormat = null
        cachedDateFormat = null
        refreshTime()
        refreshNetworkAsync()
        refreshHdmiInputs()
        registerTimeReceiver()
        registerNetworkCallback()
        registerTvInputCallback()
    }

    fun stop() {
        if (timeReceiverRegistered) {
            runCatching { context.unregisterReceiver(timeReceiver) }
            timeReceiverRegistered = false
        }
        if (networkRegistered) {
            runCatching { connectivityManager?.unregisterNetworkCallback(networkCallback) }
            networkRegistered = false
        }
        if (tvCallbackRegistered) {
            runCatching { tvInputManager?.unregisterCallback(tvInputCallback) }
            tvCallbackRegistered = false
        }
    }

    private fun registerTimeReceiver() {
        if (timeReceiverRegistered) return
        val filter = IntentFilter().apply {
            addAction(Intent.ACTION_TIME_TICK)
            addAction(Intent.ACTION_TIME_CHANGED)
            addAction(Intent.ACTION_TIMEZONE_CHANGED)
            addAction(Intent.ACTION_LOCALE_CHANGED)
        }
        ContextCompat.registerReceiver(
            context,
            timeReceiver,
            filter,
            ContextCompat.RECEIVER_NOT_EXPORTED,
        )
        timeReceiverRegistered = true
    }

    private fun registerNetworkCallback() {
        if (networkRegistered) return
        val cm = connectivityManager ?: return
        runCatching {
            cm.registerDefaultNetworkCallback(networkCallback)
            networkRegistered = true
        }
    }

    private fun registerTvInputCallback() {
        if (tvCallbackRegistered) return
        val manager = tvInputManager ?: return
        runCatching {
            manager.registerCallback(tvInputCallback, Handler(context.mainLooper))
            tvCallbackRegistered = true
        }
    }

    private fun refreshTime() {
        val now = Date()
        val timeFormatter = cachedTimeFormat ?: DateFormat.getTimeFormat(context).also {
            cachedTimeFormat = it
        }
        val dateFormatter = cachedDateFormat ?: buildDateFormatter().also {
            cachedDateFormat = it
        }
        val formattedTime = timeFormatter.format(now)
        val formattedDate = dateFormatter.format(now)
        _status.update { current ->
            if (current.formattedTime == formattedTime && current.formattedDate == formattedDate) {
                current
            } else {
                current.copy(formattedTime = formattedTime, formattedDate = formattedDate)
            }
        }
    }

    private fun buildDateFormatter(): java.text.DateFormat {
        val locale = Locale.getDefault()
        val pattern = DateFormat.getBestDateTimePattern(locale, "EEEEdMMM")
        return SimpleDateFormat(pattern, locale)
    }

    private fun refreshNetworkAsync() {
        val cm = connectivityManager ?: return
        scope.launch(ioDispatcher) {
            val capabilities = runCatching {
                cm.activeNetwork?.let { cm.getNetworkCapabilities(it) }
            }.getOrNull()
            updateNetworkFromCapabilities(capabilities)
        }
    }

    private fun updateNetworkFromCapabilities(capabilities: NetworkCapabilities?) {
        val kind = when {
            capabilities == null -> NetworkKind.OFFLINE
            capabilities.hasTransport(NetworkCapabilities.TRANSPORT_ETHERNET) -> NetworkKind.ETHERNET
            capabilities.hasTransport(NetworkCapabilities.TRANSPORT_WIFI) -> NetworkKind.WIFI
            else -> NetworkKind.OFFLINE
        }
        _status.update { current ->
            if (current.network == kind) current else current.copy(network = kind)
        }
    }

    private fun refreshHdmiInputs() {
        val manager = tvInputManager ?: return
        scope.launch(ioDispatcher) {
            val inputs = runCatching {
                manager.tvInputList
                    .filter { info -> isExternalHardwareInput(info) }
                    .map { info ->
                        val customLabel = info.loadCustomLabel(context)?.toString()?.trim()
                        val defaultLabel = info.loadLabel(context)?.toString()?.trim()
                        val label = customLabel?.takeIf { it.isNotEmpty() }
                            ?: defaultLabel?.takeIf { it.isNotEmpty() }
                            ?: context.getString(R.string.hdmi_input_fallback_name, info.id)
                        HdmiInput(id = info.id, label = label)
                    }
                    .sortedBy { it.label.lowercase() }
            }.getOrDefault(emptyList())

            _status.update { current ->
                if (current.hdmiInputs == inputs) current else current.copy(hdmiInputs = inputs)
            }
        }
    }

    private fun isExternalHardwareInput(info: TvInputInfo): Boolean {
        if (info.isHidden(context)) return false
        return info.isPassthroughInput && info.type in EXTERNAL_INPUT_TYPES
    }

    companion object {
        private val EXTERNAL_INPUT_TYPES = setOf(
            TvInputInfo.TYPE_HDMI,
            TvInputInfo.TYPE_DISPLAY_PORT,
            TvInputInfo.TYPE_DVI,
            TvInputInfo.TYPE_VGA,
            TvInputInfo.TYPE_COMPONENT,
            TvInputInfo.TYPE_COMPOSITE,
            TvInputInfo.TYPE_SCART,
            TvInputInfo.TYPE_SVIDEO,
        )
    }
}
