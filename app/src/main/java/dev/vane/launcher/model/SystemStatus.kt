package dev.vane.launcher.model

import androidx.compose.runtime.Immutable

enum class NetworkKind {
    ETHERNET,
    WIFI,
    OFFLINE,
}

@Immutable
data class HdmiInput(
    val id: String,
    val label: String,
)

@Immutable
data class SystemStatus(
    val formattedTime: String = "",
    val formattedDate: String = "",
    val network: NetworkKind = NetworkKind.OFFLINE,
    val hdmiInputs: List<HdmiInput> = emptyList(),
)
