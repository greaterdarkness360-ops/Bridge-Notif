package com.bridgenotif.app.contract

import androidx.compose.runtime.Immutable

const val DEFAULT_NTFY_SERVER_URL = "https://ntfy.sh"

@Immutable
data class AppItem(
    val packageName: String,
    val label: String,
    val isSelected: Boolean
)

@Immutable
data class BridgeUiState(
    val isEnabled: Boolean = false,
    val serverUrl: String = DEFAULT_NTFY_SERVER_URL,
    val topic: String = "",
    val accessToken: String = "",
    val hasNotificationAccess: Boolean = false,
    val isBatteryUnrestricted: Boolean = false,
    val searchQuery: String = "",
    val apps: List<AppItem> = emptyList(),
    val isLoadingApps: Boolean = false,
    val isSendingTest: Boolean = false,
    val statusMessage: String? = null,
    val sentCount: Int = 0,
    val lastForwarded: String = ""
)

sealed interface BridgeUiEvent {
    data class SetEnabled(val enabled: Boolean) : BridgeUiEvent
    data class UpdateServerUrl(val serverUrl: String) : BridgeUiEvent
    data class UpdateTopic(val topic: String) : BridgeUiEvent
    data class UpdateAccessToken(val accessToken: String) : BridgeUiEvent
    data class UpdateSearchQuery(val query: String) : BridgeUiEvent
    data class ToggleApp(val packageName: String, val isSelected: Boolean) : BridgeUiEvent
    data object SaveConfig : BridgeUiEvent
    data object SendTestNotification : BridgeUiEvent
    data object RefreshStatus : BridgeUiEvent
    data object ClearStatusMessage : BridgeUiEvent
}
