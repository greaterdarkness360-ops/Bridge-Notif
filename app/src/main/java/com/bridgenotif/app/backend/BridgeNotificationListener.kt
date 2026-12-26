package com.bridgenotif.app.backend

import android.app.Notification
import android.content.pm.PackageManager
import android.service.notification.NotificationListenerService
import android.service.notification.StatusBarNotification
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class BridgeNotificationListener : NotificationListenerService() {

    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val deduplicator = NotificationDeduplicator()
    private val ntfySender = NtfySender()
    private lateinit var appPrefs: AppPrefs

    override fun onCreate() {
        super.onCreate()
        appPrefs = AppPrefs(applicationContext)
    }

    override fun onDestroy() {
        serviceScope.cancel()
        super.onDestroy()
    }

    override fun onNotificationPosted(sbn: StatusBarNotification?) {
        val posted = sbn ?: return
        val prefs = if (::appPrefs.isInitialized) appPrefs else AppPrefs(applicationContext)

        // a) Pastikan bridge aktif dan topic sudah diisi.
        if (!prefs.isEnabled) return
        val topic = prefs.topic
        if (topic.isEmpty()) return

        // b) Abaikan notifikasi milik sendiri dan aplikasi di luar whitelist.
        val sourcePackage = posted.packageName ?: return
        if (sourcePackage == packageName) return
        if (!prefs.allowedPackages.contains(sourcePackage)) return

        // c) Abaikan notifikasi permanen (ongoing).
        if (posted.isOngoing) return

        // d) Abaikan notifikasi ringkasan grup (misal WhatsApp summary).
        val notification = posted.notification ?: return
        if ((notification.flags and Notification.FLAG_GROUP_SUMMARY) != 0) return

        // e) Ambil judul dan isi notifikasi (utamakan EXTRA_BIG_TEXT, fallback EXTRA_TEXT).
        val extras = notification.extras ?: return
        val rawTitle = extras.getCharSequence(Notification.EXTRA_TITLE)?.toString()?.trim().orEmpty()
        val bigText = extras.getCharSequence(Notification.EXTRA_BIG_TEXT)?.toString()?.trim().orEmpty()
        val normalText = extras.getCharSequence(Notification.EXTRA_TEXT)?.toString()?.trim().orEmpty()
        val rawMessage = bigText.ifEmpty { normalText }

        if (rawTitle.isEmpty() && rawMessage.isEmpty()) return

        // f) Cegah pengiriman ganda dalam jendela 2.500 ms.
        if (deduplicator.isDuplicate(sourcePackage, rawTitle, rawMessage)) return

        val appLabel = resolveAppLabel(sourcePackage)
        val ntfyTitle = if (rawTitle.isNotEmpty()) "$appLabel · $rawTitle" else appLabel
        val ntfyMessage = rawMessage.ifEmpty { rawTitle }
        val serverUrl = prefs.serverUrl
        val accessToken = prefs.accessToken

        // g) Kirim ke ntfy lalu perbarui statistik dan ringkasan notifikasi terakhir.
        serviceScope.launch {
            val result = ntfySender.send(
                serverUrl = serverUrl,
                topic = topic,
                title = ntfyTitle,
                message = ntfyMessage,
                accessToken = accessToken,
                priority = 3,
                tags = listOf("bell")
            )

            if (result is NtfySendResult.Success) {
                val timeText = SimpleDateFormat("HH:mm", Locale.getDefault()).format(Date())
                val preview = ntfyMessage.replace('\n', ' ').let { text ->
                    if (text.length > MAX_SUMMARY_PREVIEW_LENGTH) {
                        text.take(MAX_SUMMARY_PREVIEW_LENGTH) + "…"
                    } else {
                        text
                    }
                }
                prefs.recordForwarded("$timeText · $appLabel: $preview")
            }
        }
    }

    private fun resolveAppLabel(targetPackage: String): String {
        return runCatching {
            val pm = applicationContext.packageManager
            val appInfo = pm.getApplicationInfo(targetPackage, PackageManager.GET_META_DATA)
            pm.getApplicationLabel(appInfo).toString().trim()
        }.getOrDefault(targetPackage).ifEmpty { targetPackage }
    }

    companion object {
        private const val MAX_SUMMARY_PREVIEW_LENGTH = 80
    }
}
