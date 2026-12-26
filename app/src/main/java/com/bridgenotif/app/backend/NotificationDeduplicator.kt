package com.bridgenotif.app.backend

import java.util.concurrent.ConcurrentHashMap

class NotificationDeduplicator(
    private val windowMs: Long = DEFAULT_WINDOW_MS
) {

    private val seenTimestamps = ConcurrentHashMap<String, Long>()

    /**
     * Returns true when the same packageName|title|message notification was already
     * accepted within [windowMs] milliseconds.
     */
    fun isDuplicate(
        packageName: String,
        title: String,
        message: String,
        nowMs: Long = System.currentTimeMillis()
    ): Boolean {
        val key = "$packageName|$title|$message"
        var duplicate = false

        seenTimestamps.compute(key) { _, previousTime ->
            if (previousTime != null && (nowMs - previousTime) in 0 until windowMs) {
                duplicate = true
                previousTime
            } else {
                nowMs
            }
        }

        if (seenTimestamps.size > PRUNE_THRESHOLD) {
            pruneExpired(nowMs)
        }

        return duplicate
    }

    private fun pruneExpired(nowMs: Long) {
        val iterator = seenTimestamps.entries.iterator()
        while (iterator.hasNext()) {
            val entry = iterator.next()
            if (nowMs - entry.value >= windowMs) {
                iterator.remove()
            }
        }
    }

    companion object {
        const val DEFAULT_WINDOW_MS = 2_500L
        private const val PRUNE_THRESHOLD = 100
    }
}
