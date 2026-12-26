package com.bridgenotif.app.backend

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.BufferedReader
import java.io.InputStreamReader
import java.net.HttpURLConnection
import java.net.URL
import java.nio.charset.StandardCharsets

sealed interface NtfySendResult {
    data object Success : NtfySendResult
    data class Failure(val reason: String) : NtfySendResult
}

class NtfySender {

    suspend fun send(
        serverUrl: String,
        topic: String,
        title: String,
        message: String,
        accessToken: String = "",
        priority: Int = 3,
        tags: List<String> = listOf("bell")
    ): NtfySendResult = withContext(Dispatchers.IO) {
        val cleanUrl = AppPrefs.normalizeServerUrl(serverUrl)
        val cleanTopic = topic.trim()

        if (cleanTopic.isEmpty()) {
            return@withContext NtfySendResult.Failure("Nama topic belum diisi.")
        }

        if (!cleanUrl.startsWith("https://", ignoreCase = true)) {
            return@withContext NtfySendResult.Failure(
                "URL server harus diawali https:// untuk keamanan koneksi."
            )
        }

        var connection: HttpURLConnection? = null
        try {
            val endpoint = URL("$cleanUrl/")
            connection = (endpoint.openConnection() as HttpURLConnection).apply {
                requestMethod = "POST"
                connectTimeout = CONNECT_TIMEOUT_MS
                readTimeout = READ_TIMEOUT_MS
                doOutput = true
                useCaches = false
                setRequestProperty("Content-Type", "application/json; charset=utf-8")
                setRequestProperty("Accept", "application/json")
                val token = accessToken.trim()
                if (token.isNotEmpty()) {
                    setRequestProperty("Authorization", "Bearer $token")
                }
            }

            val payload = JSONObject().apply {
                put("topic", cleanTopic)
                put("title", title)
                put("message", message)
                put("priority", priority)
                put("tags", JSONArray(tags))
            }.toString().toByteArray(StandardCharsets.UTF_8)

            connection.setFixedLengthStreamingMode(payload.size)
            connection.outputStream.use { out ->
                out.write(payload)
                out.flush()
            }

            val statusCode = connection.responseCode
            if (statusCode in 200..299) {
                NtfySendResult.Success
            } else {
                val errorBody = readErrorSnippet(connection)
                val detail = if (errorBody.isNotEmpty()) ": $errorBody" else ""
                NtfySendResult.Failure("Gagal mengirim (HTTP $statusCode)$detail")
            }
        } catch (e: Exception) {
            val messageDetail = e.localizedMessage?.take(120).orEmpty()
            val suffix = if (messageDetail.isNotEmpty()) ": $messageDetail" else ""
            NtfySendResult.Failure("Gagal terhubung ke server ntfy$suffix")
        } finally {
            connection?.disconnect()
        }
    }

    private fun readErrorSnippet(connection: HttpURLConnection): String {
        val stream = connection.errorStream ?: return ""
        return runCatching {
            BufferedReader(InputStreamReader(stream, StandardCharsets.UTF_8)).use { reader ->
                val raw = reader.readText().trim()
                if (raw.length > 140) raw.take(140) + "…" else raw
            }
        }.getOrDefault("")
    }

    companion object {
        private const val CONNECT_TIMEOUT_MS = 10_000
        private const val READ_TIMEOUT_MS = 10_000
    }
}
