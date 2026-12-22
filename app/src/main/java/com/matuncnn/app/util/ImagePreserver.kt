package com.matuncnn.app.util

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.os.Build
import androidx.exifinterface.media.ExifInterface
import java.io.BufferedOutputStream
import java.io.DataOutputStream
import java.io.File
import java.io.FileOutputStream
import kotlin.math.floor
import kotlin.math.min

/** Raw 8-bit alpha mask captured from the source image before upscaling. */
data class AlphaMask(
    val path: String,
    val width: Int,
    val height: Int
)

/**
 * Everything needed to carry source metadata and transparency over to the
 * upscaled result. Temporary alpha files are deleted once a task is done.
 */
data class PreservedImage(
    val metadata: Map<String, String> = emptyMap(),
    val alphaMask: AlphaMask? = null
) {
    val hasMetadata: Boolean get() = metadata.isNotEmpty()
    val hasAlpha: Boolean get() = alphaMask != null

    fun deleteTemporaryFiles() {
        alphaMask?.let { runCatching { File(it.path).delete() } }
    }
}

/** Human-readable outcome shown in the result preview. */
data class PreservationReport(
    val sourceHadMetadata: Boolean = false,
    val metadataPreserved: Boolean = false,
    val metadataSupportedByFormat: Boolean = false,
    val sourceHadAlpha: Boolean = false,
    val alphaPreserved: Boolean = false,
    val alphaSupportedByFormat: Boolean = false
) {
    fun metadataLabel(): String = when {
        !sourceHadMetadata -> "None in source"
        metadataPreserved -> "Preserved"
        !metadataSupportedByFormat -> "Not supported by format"
        else -> "Could not preserve"
    }

    fun alphaLabel(): String = when {
        !sourceHadAlpha -> "No transparency"
        alphaPreserved -> "Preserved"
        !alphaSupportedByFormat -> "Not supported by format"
        else -> "Could not preserve"
    }
}

/**
 * Preserves EXIF metadata and transparency from the source image onto the
 * generated result:
 *
 * - Metadata (camera, dates, GPS, orientation, ...) is copied with AndroidX
 *   ExifInterface, which supports JPEG, PNG and WebP.
 * - Transparency is extracted from alpha-capable inputs, then bilinearly
 *   resampled to the output size and merged back into PNG/WebP results.
 *   JPEG and BMP cannot store alpha, so those formats simply report that
 *   transparency is unsupported.
 */
object ImagePreserver {

    private val METADATA_TAGS: List<String> = listOf(
        ExifInterface.TAG_ORIENTATION,
        ExifInterface.TAG_IMAGE_DESCRIPTION,
        ExifInterface.TAG_MAKE,
        ExifInterface.TAG_MODEL,
        ExifInterface.TAG_SOFTWARE,
        ExifInterface.TAG_ARTIST,
        ExifInterface.TAG_COPYRIGHT,
        ExifInterface.TAG_DATETIME,
        ExifInterface.TAG_DATETIME_ORIGINAL,
        ExifInterface.TAG_DATETIME_DIGITIZED,
        ExifInterface.TAG_OFFSET_TIME,
        ExifInterface.TAG_OFFSET_TIME_ORIGINAL,
        ExifInterface.TAG_OFFSET_TIME_DIGITIZED,
        ExifInterface.TAG_SUBSEC_TIME,
        ExifInterface.TAG_SUBSEC_TIME_ORIGINAL,
        ExifInterface.TAG_SUBSEC_TIME_DIGITIZED,
        ExifInterface.TAG_EXPOSURE_TIME,
        ExifInterface.TAG_F_NUMBER,
        ExifInterface.TAG_EXPOSURE_PROGRAM,
        ExifInterface.TAG_ISO_SPEED_RATINGS,
        ExifInterface.TAG_SHUTTER_SPEED_VALUE,
        ExifInterface.TAG_APERTURE_VALUE,
        ExifInterface.TAG_BRIGHTNESS_VALUE,
        ExifInterface.TAG_EXPOSURE_BIAS_VALUE,
        ExifInterface.TAG_MAX_APERTURE_VALUE,
        ExifInterface.TAG_SUBJECT_DISTANCE,
        ExifInterface.TAG_METERING_MODE,
        ExifInterface.TAG_LIGHT_SOURCE,
        ExifInterface.TAG_FLASH,
        ExifInterface.TAG_FOCAL_LENGTH,
        ExifInterface.TAG_USER_COMMENT,
        ExifInterface.TAG_COLOR_SPACE,
        ExifInterface.TAG_WHITE_BALANCE,
        ExifInterface.TAG_EXPOSURE_MODE,
        ExifInterface.TAG_DIGITAL_ZOOM_RATIO,
        ExifInterface.TAG_FOCAL_LENGTH_IN_35MM_FILM,
        ExifInterface.TAG_SCENE_CAPTURE_TYPE,
        ExifInterface.TAG_GAIN_CONTROL,
        ExifInterface.TAG_CONTRAST,
        ExifInterface.TAG_SATURATION,
        ExifInterface.TAG_SHARPNESS,
        ExifInterface.TAG_SUBJECT_DISTANCE_RANGE,
        ExifInterface.TAG_IMAGE_UNIQUE_ID,
        ExifInterface.TAG_CAMERA_OWNER_NAME,
        ExifInterface.TAG_BODY_SERIAL_NUMBER,
        ExifInterface.TAG_LENS_MAKE,
        ExifInterface.TAG_LENS_MODEL,
        ExifInterface.TAG_LENS_SERIAL_NUMBER,
        ExifInterface.TAG_LENS_SPECIFICATION,
        ExifInterface.TAG_GPS_LATITUDE,
        ExifInterface.TAG_GPS_LATITUDE_REF,
        ExifInterface.TAG_GPS_LONGITUDE,
        ExifInterface.TAG_GPS_LONGITUDE_REF,
        ExifInterface.TAG_GPS_ALTITUDE,
        ExifInterface.TAG_GPS_ALTITUDE_REF,
        ExifInterface.TAG_GPS_TIMESTAMP,
        ExifInterface.TAG_GPS_DATESTAMP,
        ExifInterface.TAG_GPS_PROCESSING_METHOD,
        ExifInterface.TAG_GPS_SPEED,
        ExifInterface.TAG_GPS_SPEED_REF,
        ExifInterface.TAG_GPS_IMG_DIRECTION,
        ExifInterface.TAG_GPS_IMG_DIRECTION_REF
    )

    private val ALPHA_EXTENSIONS = setOf("png", "webp", "gif", "heic", "heif", "avif")
    private val METADATA_EXTENSIONS = setOf("jpg", "jpeg", "png", "webp")
    private val ALPHA_OUTPUT_EXTENSIONS = setOf("png", "webp")

    /**
     * Reads metadata and (when present) extracts the alpha channel from the raw
     * source file. Must be called before any format conversion of the input.
     */
    fun capture(source: File, alphaMaskFile: File): PreservedImage {
        val metadata = readMetadata(source)
        val alphaMask = extractAlphaMask(source, alphaMaskFile)
        return PreservedImage(metadata = metadata, alphaMask = alphaMask)
    }

    /** Removes alpha mask files left behind by a cancelled or interrupted run. */
    fun cleanupStaleAlphaFiles(workDir: String) {
        runCatching {
            File(workDir).listFiles()?.forEach { file ->
                if (file.isFile && file.name.startsWith("alpha_") && file.name.endsWith(".raw")) {
                    file.delete()
                }
            }
        }
    }

    fun supportsAlpha(file: File): Boolean =
        file.extension.lowercase() in ALPHA_OUTPUT_EXTENSIONS

    fun supportsMetadata(file: File): Boolean =
        file.extension.lowercase() in METADATA_EXTENSIONS

    /** Reads every supported EXIF attribute currently stored in [file]. */
    fun readMetadata(file: File): Map<String, String> {
        if (!file.exists() || !file.isFile) return emptyMap()
        val exif = try {
            ExifInterface(file.absolutePath)
        } catch (_: Exception) {
            return emptyMap()
        }
        val result = LinkedHashMap<String, String>()
        for (tag in METADATA_TAGS) {
            val value = try {
                exif.getAttribute(tag)
            } catch (_: Exception) {
                null
            }
            if (!value.isNullOrEmpty()) result[tag] = value
        }
        return result
    }

    /**
     * Applies transparency (PNG/WebP only) and metadata (JPEG/PNG/WebP) from
     * [preserved] onto [output]. Safe to call after every re-encode of the
     * result, including compression.
     */
    fun apply(preserved: PreservedImage, output: File): PreservationReport {
        val alphaSupported = supportsAlpha(output)
        val metadataSupported = supportsMetadata(output)

        val alphaPreserved = if (preserved.hasAlpha && alphaSupported) {
            applyAlpha(preserved.alphaMask!!, output)
        } else {
            false
        }
        val metadataPreserved = if (preserved.hasMetadata && metadataSupported) {
            writeMetadata(output, preserved.metadata)
        } else {
            false
        }

        return PreservationReport(
            sourceHadMetadata = preserved.hasMetadata,
            metadataPreserved = metadataPreserved,
            metadataSupportedByFormat = metadataSupported,
            sourceHadAlpha = preserved.hasAlpha,
            alphaPreserved = alphaPreserved,
            alphaSupportedByFormat = alphaSupported
        )
    }

    /** Writes [metadata] to a metadata-capable output; returns whether it succeeded. */
    fun writeMetadata(output: File, metadata: Map<String, String>): Boolean {
        if (metadata.isEmpty() || !output.exists() || !supportsMetadata(output)) return false
        return try {
            val exif = ExifInterface(output.absolutePath)
            for ((tag, value) in metadata) {
                try {
                    exif.setAttribute(tag, value)
                } catch (_: Exception) {
                    // Skip tags that this format does not accept.
                }
            }
            exif.saveAttributes()
            true
        } catch (e: Exception) {
            DebugLog.log("Preserve", "Could not write metadata to ${output.name}: ${e.message}")
            false
        }
    }

    // ─── Alpha extraction / application ─────────────────────────

    private fun mayHaveAlpha(file: File, mime: String?): Boolean {
        val type = mime?.lowercase().orEmpty()
        if (type.isNotEmpty()) {
            return type.contains("png") || type.contains("webp") || type.contains("gif") ||
                type.contains("heif") || type.contains("heic") || type.contains("avif")
        }
        return file.extension.lowercase() in ALPHA_EXTENSIONS
    }

    private fun extractAlphaMask(source: File, outFile: File): AlphaMask? {
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeFile(source.absolutePath, bounds)
        val width = bounds.outWidth
        val height = bounds.outHeight
        if (width <= 0 || height <= 0) return null
        if (!mayHaveAlpha(source, bounds.outMimeType)) return null

        val pixels = width.toLong() * height.toLong()
        if (pixels <= 0L || pixels > Int.MAX_VALUE - 8L) return null

        val bitmap = try {
            val opts = BitmapFactory.Options().apply {
                inPreferredConfig = Bitmap.Config.ARGB_8888
            }
            BitmapFactory.decodeFile(source.absolutePath, opts)
        } catch (_: OutOfMemoryError) {
            DebugLog.log("Preserve", "Out of memory while reading alpha of ${source.name}")
            null
        } catch (_: Exception) {
            null
        } ?: return null

        try {
            if (!bitmap.hasAlpha()) return null
            val w = bitmap.width
            val h = bitmap.height
            val alpha = ByteArray(w * h)
            val row = IntArray(w)
            var hasTransparency = false

            for (y in 0 until h) {
                bitmap.getPixels(row, 0, w, 0, y, w, 1)
                val offset = y * w
                for (x in 0 until w) {
                    val a = (row[x] ushr 24) and 0xFF
                    alpha[offset + x] = a.toByte()
                    if (a != 255) hasTransparency = true
                }
            }
            if (!hasTransparency) return null

            outFile.parentFile?.mkdirs()
            DataOutputStream(BufferedOutputStream(FileOutputStream(outFile))).use { out ->
                out.writeInt(w)
                out.writeInt(h)
                out.write(alpha)
            }
            return AlphaMask(outFile.absolutePath, w, h)
        } catch (e: OutOfMemoryError) {
            DebugLog.log("Preserve", "Out of memory while saving alpha of ${source.name}")
            outFile.delete()
            return null
        } catch (e: Exception) {
            DebugLog.log("Preserve", "Could not extract alpha of ${source.name}: ${e.message}")
            outFile.delete()
            return null
        } finally {
            bitmap.recycle()
        }
    }

    private fun readAlphaMask(mask: AlphaMask): ByteArray? {
        val file = File(mask.path)
        if (!file.exists()) return null
        return try {
            val bytes = file.readBytes()
            val header = 8
            val expected = mask.width.toLong() * mask.height.toLong()
            if (bytes.size < header || bytes.size.toLong() - header != expected) {
                null
            } else {
                bytes.copyOfRange(header, bytes.size)
            }
        } catch (_: Exception) {
            null
        }
    }

    private fun applyAlpha(mask: AlphaMask, output: File): Boolean {
        if (mask.width <= 0 || mask.height <= 0) return false
        val alpha = readAlphaMask(mask) ?: return false
        val ext = output.extension.lowercase()
        if (ext != "png" && ext != "webp") return false

        val decoded = try {
            val opts = BitmapFactory.Options().apply {
                inPreferredConfig = Bitmap.Config.ARGB_8888
                inMutable = true
            }
            BitmapFactory.decodeFile(output.absolutePath, opts)
        } catch (_: OutOfMemoryError) {
            DebugLog.log("Preserve", "Out of memory while reading ${output.name} for alpha")
            null
        } catch (_: Exception) {
            null
        } ?: return false

        var bitmap = decoded
        var temp: File? = null
        try {
            if (!bitmap.isMutable || bitmap.config != Bitmap.Config.ARGB_8888) {
                val mutable = try {
                    bitmap.copy(Bitmap.Config.ARGB_8888, true)
                } catch (_: OutOfMemoryError) {
                    null
                }
                if (mutable == null) {
                    DebugLog.log("Preserve", "Could not allocate mutable bitmap for ${output.name}")
                    return false
                }
                bitmap.recycle()
                bitmap = mutable
            }

            val dstW = bitmap.width
            val dstH = bitmap.height
            if (dstW <= 0 || dstH <= 0) return false

            val srcW = mask.width
            val srcH = mask.height
            val scaleX = srcW.toFloat() / dstW.toFloat()
            val scaleY = srcH.toFloat() / dstH.toFloat()

            // Pre-compute the horizontal bilinear taps once per output width.
            val x0s = IntArray(dstW)
            val x1s = IntArray(dstW)
            val wx = FloatArray(dstW)
            for (x in 0 until dstW) {
                val sx = ((x + 0.5f) * scaleX - 0.5f).coerceIn(0f, (srcW - 1).toFloat())
                val x0 = floor(sx).toInt().coerceIn(0, srcW - 1)
                val x1 = min(x0 + 1, srcW - 1)
                x0s[x] = x0
                x1s[x] = x1
                wx[x] = sx - x0
            }

            val row = IntArray(dstW)
            for (y in 0 until dstH) {
                val sy = ((y + 0.5f) * scaleY - 0.5f).coerceIn(0f, (srcH - 1).toFloat())
                val y0 = floor(sy).toInt().coerceIn(0, srcH - 1)
                val y1 = min(y0 + 1, srcH - 1)
                val wy = sy - y0
                val row0 = y0 * srcW
                val row1 = y1 * srcW

                bitmap.getPixels(row, 0, dstW, 0, y, dstW, 1)
                for (x in 0 until dstW) {
                    val a00 = alpha[row0 + x0s[x]].toInt() and 0xFF
                    val a01 = alpha[row0 + x1s[x]].toInt() and 0xFF
                    val a10 = alpha[row1 + x0s[x]].toInt() and 0xFF
                    val a11 = alpha[row1 + x1s[x]].toInt() and 0xFF
                    val top = a00 + (a01 - a00) * wx[x]
                    val bottom = a10 + (a11 - a10) * wx[x]
                    val a = (top + (bottom - top) * wy + 0.5f).toInt().coerceIn(0, 255)
                    row[x] = (row[x] and 0x00FFFFFF) or (a shl 24)
                }
                bitmap.setPixels(row, 0, dstW, 0, y, dstW, 1)
            }

            val parent = output.parentFile ?: File(".")
            val tmp = File(parent, ".${output.name}.alpha.${System.nanoTime()}.$ext")
            temp = tmp
            val compressFormat = when {
                ext == "png" -> Bitmap.CompressFormat.PNG
                Build.VERSION.SDK_INT >= Build.VERSION_CODES.R -> Bitmap.CompressFormat.WEBP_LOSSLESS
                else -> Bitmap.CompressFormat.WEBP
            }
            val ok = try {
                FileOutputStream(tmp).use { out -> bitmap.compress(compressFormat, 100, out) }
            } catch (_: OutOfMemoryError) {
                false
            }

            if (!ok || !tmp.exists() || tmp.length() == 0L) {
                tmp.delete()
                return false
            }
            if (!replaceFile(tmp, output)) {
                tmp.delete()
                return false
            }
            temp = null
            return true
        } catch (e: OutOfMemoryError) {
            DebugLog.log("Preserve", "Out of memory while applying alpha to ${output.name}")
            return false
        } catch (e: Exception) {
            DebugLog.log("Preserve", "Could not apply alpha to ${output.name}: ${e.message}")
            return false
        } finally {
            if (temp != null) temp.delete()
            if (!bitmap.isRecycled) bitmap.recycle()
        }
    }

    private fun replaceFile(source: File, target: File): Boolean {
        return try {
            if (source.canonicalPath == target.canonicalPath) return true
            if (target.exists() && !target.delete()) return false
            if (source.renameTo(target)) return true
            source.copyTo(target, overwrite = true)
            source.delete()
            target.exists() && target.length() > 0L
        } catch (_: Exception) {
            false
        }
    }
}
