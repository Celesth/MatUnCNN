package com.matuncnn.app.util

import android.util.LruCache

object UpscaleCache {
    private const val MAX_ENTRIES = 20

    private val cache = LruCache<String, String>(MAX_ENTRIES)

    fun buildKey(inputUri: String, command: String, scale: Int): String {
        return "${inputUri}|${command}|${scale}"
    }

    fun get(key: String): String? {
        val path = cache.get(key)
        if (path != null && java.io.File(path).exists()) {
            return path
        }
        if (path != null) {
            cache.remove(key)
        }
        return null
    }

    fun put(key: String, outputPath: String) {
        cache.put(key, outputPath)
    }

    fun clear() {
        cache.evictAll()
    }
}
