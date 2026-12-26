package com.bridgenotif.app.ui

import android.app.Application
import android.content.Context
import android.content.SharedPreferences
import android.os.PowerManager
import androidx.core.app.NotificationManagerCompat
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.bridgenotif.app.backend.AppPrefs
import com.bridgenotif.app.backend.InstalledAppsProvider
import com.bridgenotif.app.backend.NtfySendResult
import com.bridgenotif.app.backend.NtfySender
import com.bridgenotif.app.contract.BridgeUiEvent
import com.bridgenotif.app.contract.BridgeUiState
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

class BridgeViewModel(application: Application) : AndroidViewModel(application) {

    private val appContext = application.applicationContext
    private val appPrefs = AppPrefs(appContext)
    private val appsProvider = InstalledAppsProvider(appContext)
    private val ntfySender = NtfySender()

    private val _uiState = MutableStateFlow(
        BridgeUiState(
            isEnabled = appPrefs.isEnabled,
            serverUrl = appPrefs.serverUrl,
            topic = appPrefs.topic,
            accessToken = appPrefs.accessToken,
            hasNotificationAccess = hasNotificationListenerAccess(),
            isBatteryUnrestricted = isIgnoringBatteryOptimizations(),
            sentCount = appPrefs.sentCount,
            lastForwarded = appPrefs.lastForwarded
        )
    )
    val uiState: StateFlow<BridgeUiState> = _uiState.asStateFlow()

    private val prefsListener = SharedPreferences.OnSharedPreferenceChangeListener { _, key ->
        when (key) {
            AppPrefs.KEY_SENT_COUNT, AppPrefs.KEY_LAST_FORWARDED -> {
                _uiState.update { state ->
                    state.copy(
                        sentCount = appPrefs.sentCount,
                        lastForwarded = appPrefs.lastForwarded
                    )
                }
            }
            AppPrefs.KEY_ENABLED -> {
                _uiState.update { state ->
                    state.copy(isEnabled = appPrefs.isEnabled)
                }
            }
        }
    }

    init {
        appPrefs.registerListener(prefsListener)
        loadInstalledApps()
    }

    override fun onCleared() {
        appPrefs.unregisterListener(prefsListener)
        super.onCleared()
    }

    fun onEvent(event: BridgeUiEvent) {
        when (event) {
            is BridgeUiEvent.SetEnabled -> handleSetEnabled(event.enabled)
            is BridgeUiEvent.UpdateServerUrl -> {
                _uiState.update { it.copy(serverUrl = event.serverUrl) }
            }
            is BridgeUiEvent.UpdateTopic -> {
                _uiState.update { it.copy(topic = event.topic) }
            }
            is BridgeUiEvent.UpdateAccessToken -> {
                _uiState.update { it.copy(accessToken = event.accessToken) }
            }
            is BridgeUiEvent.UpdateSearchQuery -> {
                _uiState.update { it.copy(searchQuery = event.query) }
            }
            is BridgeUiEvent.ToggleApp -> handleToggleApp(event.packageName, event.isSelected)
            BridgeUiEvent.SaveConfig -> handleSaveConfig()
            BridgeUiEvent.SendTestNotification -> handleSendTestNotification()
            BridgeUiEvent.RefreshStatus -> handleRefreshStatus()
            BridgeUiEvent.ClearStatusMessage -> {
                _uiState.update { it.copy(statusMessage = null) }
            }
        }
    }

    private fun handleSetEnabled(enabled: Boolean) {
        val current = _uiState.value
        val hasAccess = hasNotificationListenerAccess()
        val normalizedUrl = AppPrefs.normalizeServerUrl(current.serverUrl)
        val cleanTopic = current.topic.trim()

        if (!enabled) {
            appPrefs.isEnabled = false
            _uiState.update {
                it.copy(
                    isEnabled = false,
                    hasNotificationAccess = hasAccess,
                    statusMessage = "Bridge Notif dinonaktifkan."
                )
            }
            return
        }

        if (!hasAccess) {
            _uiState.update {
                it.copy(
                    isEnabled = false,
                    hasNotificationAccess = false,
                    statusMessage = "Aktifkan izin Akses Notifikasi terlebih dahulu."
                )
            }
            return
        }

        if (!normalizedUrl.startsWith("https://", ignoreCase = true)) {
            _uiState.update {
                it.copy(
                    isEnabled = false,
                    hasNotificationAccess = true,
                    statusMessage = "URL server harus diawali https://."
                )
            }
            return
        }

        if (cleanTopic.isEmpty()) {
            _uiState.update {
                it.copy(
                    isEnabled = false,
                    hasNotificationAccess = true,
                    statusMessage = "Isi nama topic ntfy terlebih dahulu."
                )
            }
            return
        }

        appPrefs.saveConnectionConfig(
            serverUrl = normalizedUrl,
            topic = cleanTopic,
            accessToken = current.accessToken
        )
        appPrefs.isEnabled = true

        _uiState.update {
            it.copy(
                isEnabled = true,
                serverUrl = normalizedUrl,
                topic = cleanTopic,
                accessToken = current.accessToken.trim(),
                hasNotificationAccess = true,
                statusMessage = "Bridge Notif aktif dan siap meneruskan notifikasi."
            )
        }
    }

    private fun handleToggleApp(packageName: String, isSelected: Boolean) {
        val updatedWhitelist = appPrefs.allowedPackages.toMutableSet().apply {
            if (isSelected) add(packageName) else remove(packageName)
        }
        appPrefs.allowedPackages = updatedWhitelist

        _uiState.update { state ->
            state.copy(
                apps = state.apps.map { item ->
                    if (item.packageName == packageName) {
                        item.copy(isSelected = isSelected)
                    } else {
                        item
                    }
                }
            )
        }
    }

    private fun handleSaveConfig() {
        val current = _uiState.value
        val normalizedUrl = AppPrefs.normalizeServerUrl(current.serverUrl)
        val cleanTopic = current.topic.trim()
        val cleanToken = current.accessToken.trim()

        if (!normalizedUrl.startsWith("https://", ignoreCase = true)) {
            _uiState.update {
                it.copy(statusMessage = "URL server harus diawali https:// untuk keamanan koneksi.")
            }
            return
        }

        if (current.isEnabled && cleanTopic.isEmpty()) {
            _uiState.update {
                it.copy(statusMessage = "Nama topic tidak boleh kosong saat bridge aktif.")
            }
            return
        }

        appPrefs.saveConnectionConfig(
            serverUrl = normalizedUrl,
            topic = cleanTopic,
            accessToken = cleanToken
        )

        _uiState.update {
            it.copy(
                serverUrl = normalizedUrl,
                topic = cleanTopic,
                accessToken = cleanToken,
                statusMessage = "Konfigurasi ntfy berhasil disimpan."
            )
        }
    }

    private fun handleSendTestNotification() {
        val current = _uiState.value
        if (current.isSendingTest) return

        val normalizedUrl = AppPrefs.normalizeServerUrl(current.serverUrl)
        val cleanTopic = current.topic.trim()
        val cleanToken = current.accessToken.trim()

        if (!normalizedUrl.startsWith("https://", ignoreCase = true)) {
            _uiState.update {
                it.copy(statusMessage = "URL server harus diawali https://.")
            }
            return
        }

        if (cleanTopic.isEmpty()) {
            _uiState.update {
                it.copy(statusMessage = "Isi nama topic sebelum mengirim tes.")
            }
            return
        }

        viewModelScope.launch {
            _uiState.update { it.copy(isSendingTest = true) }

            val result = ntfySender.send(
                serverUrl = normalizedUrl,
                topic = cleanTopic,
                title = "Bridge Notif · Tes Koneksi",
                message = "Notifikasi tes berhasil terkirim. HP B siap menerima notifikasi.",
                accessToken = cleanToken,
                priority = 3,
                tags = listOf("white_check_mark")
            )

            _uiState.update { state ->
                state.copy(
                    isSendingTest = false,
                    statusMessage = when (result) {
                        NtfySendResult.Success -> "Notifikasi tes berhasil dikirim ke topic \"$cleanTopic\"."
                        is NtfySendResult.Failure -> result.reason
                    }
                )
            }
        }
    }

    private fun handleRefreshStatus() {
        val hasAccess = hasNotificationListenerAccess()
        val batteryUnrestricted = isIgnoringBatteryOptimizations()
        val latestCount = appPrefs.sentCount
        val latestForwarded = appPrefs.lastForwarded
        val currentWhitelist = appPrefs.allowedPackages

        _uiState.update { state ->
            state.copy(
                hasNotificationAccess = hasAccess,
                isBatteryUnrestricted = batteryUnrestricted,
                sentCount = latestCount,
                lastForwarded = latestForwarded,
                apps = state.apps.map { item ->
                    item.copy(isSelected = currentWhitelist.contains(item.packageName))
                }
            )
        }

        if (_uiState.value.apps.isEmpty() && !_uiState.value.isLoadingApps) {
            loadInstalledApps()
        }
    }

    private fun loadInstalledApps() {
        viewModelScope.launch {
            _uiState.update { it.copy(isLoadingApps = true) }
            val loadedApps = appsProvider.loadLaunchableApps(appPrefs.allowedPackages)
            _uiState.update { state ->
                state.copy(
                    apps = loadedApps,
                    isLoadingApps = false
                )
            }
        }
    }

    private fun hasNotificationListenerAccess(): Boolean {
        return NotificationManagerCompat
            .getEnabledListenerPackages(appContext)
            .contains(appContext.packageName)
    }

    private fun isIgnoringBatteryOptimizations(): Boolean {
        val powerManager = appContext.getSystemService(Context.POWER_SERVICE) as? PowerManager
        return powerManager?.isIgnoringBatteryOptimizations(appContext.packageName) == true
    }
}
