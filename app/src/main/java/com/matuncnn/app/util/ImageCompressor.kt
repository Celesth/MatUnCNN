package com.matuncnn.app.util

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.os.Build
import java.io.File
import java.io.FileOutputStream
import kotlin.math.max
import kotlin.math.roundToInt

data class CompressionResult(
    val file: File,
    val originalBytes: Long,
    val compressedBytes: Long,
    val width: Int,
    val height: Int
) {
    val savedPercent: Int
        get() = if (originalBytes <= 0L) 0
        else (((originalBytes - compressedBytes) * 100.0) / originalBytes).roundToInt()

    fun summary(): String {
        val saved = savedPercent
        return if (saved > 0) {
            "${saved}% smaller (${ImageCompressor.formatBytes(originalBytes)} → ${ImageCompressor.formatBytes(compressedBytes)})"
        } else {
            "${ImageCompressor.formatBytes(originalBytes)} → ${ImageCompressor.formatBytes(compressedBytes)}"
        }
    }
}

/**
 * Re-encodes an image to JPEG or lossy WebP, optionally downscaling its
 * longest edge to [maxDimension] pixels. Returns null if compression fails
 * or the input cannot be decoded; callers should keep the original file.
 */
object ImageCompressor {

    const val FORMAT_JPEG = 0
    const val FORMAT_WEBP = 1

    fun compress(
        input: File,
        format: Int,
        quality: Int,
        maxDimension: Int = 0
    ): CompressionResult? {
        if (!input.exists() || !input.isFile || input.length() == 0L) return null
        val originalBytes = input.length()
        val qualityValue = quality.coerceIn(1, 100)
        val dimensionLimit = maxDimension.coerceAtLeast(0)
        val ext = if (format == FORMAT_JPEG) "jpg" else "webp"

        return try {
            val bitmap = decodeSafely(input, dimensionLimit) ?: return null
            val scaled = scaleDown(bitmap, dimensionLimit)
            val width = scaled.width
            val height = scaled.height

            val parentDir = input.parentFile ?: File(".")
            val target = uniqueTarget(input, ext)
            val temp = File(parentDir, ".${input.nameWithoutExtension}.compressing.${System.nanoTime()}.$ext")
            val compressFormat = when (format) {
                FORMAT_JPEG -> Bitmap.CompressFormat.JPEG
                else -> if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                    Bitmap.CompressFormat.WEBP_LOSSY
                } else {
                    Bitmap.CompressFormat.WEBP
                }
            }

            val ok = try {
                FileOutputStream(temp).use { out ->
                    scaled.compress(compressFormat, qualityValue, out)
                }
            } finally {
                scaled.recycle()
                if (scaled !== bitmap) bitmap.recycle()
            }

            if (!ok || !temp.exists() || temp.length() == 0L) {
                temp.delete()
                DebugLog.log("Compress", "Encoder returned empty output for ${input.name}")
                return null
            }

            val sameFile = runCatching { input.canonicalPath == target.canonicalPath }.getOrDefault(false)
            if (sameFile) {
                // Replace the input in place using the temp file.
                if (target.exists()) target.delete()
                if (!temp.renameTo(target)) {
                    temp.copyTo(target, overwrite = true)
                    temp.delete()
                }
            } else {
                if (target.exists()) target.delete()
                if (!temp.renameTo(target)) {
                    temp.copyTo(target, overwrite = true)
                    temp.delete()
                }
                // Remove the original uncompressed output once the compressed copy exists.
                if (target.exists() && target.length() > 0L) input.delete()
            }

            if (!target.exists() || target.length() == 0L) return null

            CompressionResult(
                file = target,
                originalBytes = originalBytes,
                compressedBytes = target.length(),
                width = width,
                height = height
            )
        } catch (e: OutOfMemoryError) {
            DebugLog.log("Compress", "Out of memory while compressing ${input.name}")
            null
        } catch (e: Exception) {
            DebugLog.log("Compress", "Failed to compress ${input.name}: ${e.message}")
            null
        }
    }

    private fun decodeSafely(input: File, maxDimension: Int): Bitmap? {
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeFile(input.absolutePath, bounds)
        if (bounds.outWidth <= 0 || bounds.outHeight <= 0) return null

        var sample = 1
        if (maxDimension > 0) {
            while (max(bounds.outWidth, bounds.outHeight) / (sample * 2) >= maxDimension) {
                sample *= 2
            }
        }

        while (true) {
            try {
                val opts = BitmapFactory.Options().apply {
                    inSampleSize = sample
                    inPreferredConfig = Bitmap.Config.ARGB_8888
                }
                return BitmapFactory.decodeFile(input.absolutePath, opts)
            } catch (e: OutOfMemoryError) {
                if (sample >= 8) return null
                sample *= 2
            }
        }
    }

    private fun scaleDown(bitmap: Bitmap, maxDimension: Int): Bitmap {
        if (maxDimension <= 0) return bitmap
        val longest = max(bitmap.width, bitmap.height)
        if (longest <= maxDimension) return bitmap
        val ratio = maxDimension.toFloat() / longest
        val w = max(1, (bitmap.width * ratio).roundToInt())
        val h = max(1, (bitmap.height * ratio).roundToInt())
        return Bitmap.createScaledBitmap(bitmap, w, h, true)
    }

    private fun uniqueTarget(input: File, ext: String): File {
        val dir = input.parentFile ?: File(".")
        val base = input.nameWithoutExtension
        val sameName = File(dir, "$base.$ext")
        // If the target is the input itself we want to overwrite it in place.
        val inputPath = input.absolutePath
        if (sameName.absolutePath == inputPath) return sameName
        if (!sameName.exists()) return sameName

        var index = 1
        while (true) {
            val candidate = File(dir, "${base}_$index.$ext")
            if (!candidate.exists() && candidate.absolutePath != inputPath) return candidate
            index++
        }
    }

    fun formatBytes(bytes: Long): String {
        return when {
            bytes < 1024 -> "$bytes B"
            bytes < 1024 * 1024 -> "${(bytes / 1024.0).roundToInt()} KB"
            else -> "%.2f MB".format(bytes.toDouble() / (1024 * 1024))
        }
    }
}
