package com.bridgenotif.app.backend

import android.content.Context
import android.content.SharedPreferences
import com.bridgenotif.app.contract.DEFAULT_NTFY_SERVER_URL

class AppPrefs(context: Context) {

    private val prefs: SharedPreferences =
        context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    var isEnabled: Boolean
        get() = prefs.getBoolean(KEY_ENABLED, false)
        set(value) = prefs.edit().putBoolean(KEY_ENABLED, value).apply()

    var serverUrl: String
        get() = prefs.getString(KEY_SERVER_URL, DEFAULT_NTFY_SERVER_URL)
            ?.trim()
            ?.takeIf { it.isNotEmpty() }
            ?: DEFAULT_NTFY_SERVER_URL
        set(value) = prefs.edit().putString(KEY_SERVER_URL, normalizeServerUrl(value)).apply()

    var topic: String
        get() = prefs.getString(KEY_TOPIC, "")?.trim().orEmpty()
        set(value) = prefs.edit().putString(KEY_TOPIC, value.trim()).apply()

    var accessToken: String
        get() = prefs.getString(KEY_ACCESS_TOKEN, "")?.trim().orEmpty()
        set(value) = prefs.edit().putString(KEY_ACCESS_TOKEN, value.trim()).apply()

    var allowedPackages: Set<String>
        get() {
            val saved = prefs.getStringSet(KEY_ALLOWED_PACKAGES, null)
            return if (saved == null) DEFAULT_ALLOWED_PACKAGES.toSet() else saved.toSet()
        }
        set(value) {
            // Copy to a new HashSet before persisting to avoid SharedPreferences mutation issues.
            prefs.edit().putStringSet(KEY_ALLOWED_PACKAGES, HashSet(value)).apply()
        }

    var sentCount: Int
        get() = prefs.getInt(KEY_SENT_COUNT, 0)
        set(value) = prefs.edit().putInt(KEY_SENT_COUNT, value.coerceAtLeast(0)).apply()

    var lastForwarded: String
        get() = prefs.getString(KEY_LAST_FORWARDED, "").orEmpty()
        set(value) = prefs.edit().putString(KEY_LAST_FORWARDED, value).apply()

    fun saveConnectionConfig(serverUrl: String, topic: String, accessToken: String) {
        prefs.edit()
            .putString(KEY_SERVER_URL, normalizeServerUrl(serverUrl))
            .putString(KEY_TOPIC, topic.trim())
            .putString(KEY_ACCESS_TOKEN, accessToken.trim())
            .apply()
    }

    fun recordForwarded(summary: String): Int {
        synchronized(STATS_LOCK) {
            val updatedCount = prefs.getInt(KEY_SENT_COUNT, 0) + 1
            prefs.edit()
                .putInt(KEY_SENT_COUNT, updatedCount)
                .putString(KEY_LAST_FORWARDED, summary)
                .apply()
            return updatedCount
        }
    }

    fun registerListener(listener: SharedPreferences.OnSharedPreferenceChangeListener) {
        prefs.registerOnSharedPreferenceChangeListener(listener)
    }

    fun unregisterListener(listener: SharedPreferences.OnSharedPreferenceChangeListener) {
        prefs.unregisterOnSharedPreferenceChangeListener(listener)
    }

    companion object {
        const val PREFS_NAME = "bridge_notif_prefs"
        const val KEY_ENABLED = "is_enabled"
        const val KEY_SERVER_URL = "server_url"
        const val KEY_TOPIC = "topic"
        const val KEY_ACCESS_TOKEN = "access_token"
        const val KEY_ALLOWED_PACKAGES = "allowed_packages"
        const val KEY_SENT_COUNT = "sent_count"
        const val KEY_LAST_FORWARDED = "last_forwarded"

        private val STATS_LOCK = Any()

        /**
         * Safe default whitelist containing messaging and email apps only.
         * SMS and mobile banking apps are intentionally excluded.
         */
        val DEFAULT_ALLOWED_PACKAGES: Set<String> = setOf(
            "com.whatsapp",
            "com.whatsapp.w4b",
            "com.instagram.android",
            "org.telegram.messenger",
            "com.google.android.gm"
        )

        fun normalizeServerUrl(raw: String): String {
            val trimmed = raw.trim().trimEnd('/')
            return trimmed.ifEmpty { DEFAULT_NTFY_SERVER_URL }
        }
    }
}
