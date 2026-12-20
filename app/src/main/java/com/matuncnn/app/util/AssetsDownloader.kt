package com.matuncnn.app.util

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import java.io.IOException
import java.net.HttpURLConnection
import java.net.URL
import java.util.zip.CRC32
import java.util.zip.DataFormatException
import java.util.zip.Inflater
import java.util.zip.ZipInputStream

data class DownloadProgress(
    val bytesDownloaded: Long = 0,
    val totalBytes: Long = -1,
    val message: String = "",
    val isFinished: Boolean = false,
    val error: String = ""
)

/**
 * Downloads the MatUnCNN asset archive.
 *
 * Only the core runtime and selected model packs are extracted. When the host
 * supports byte ranges (GitLab's package storage does), individual files are
 * pulled straight out of the remote ZIP so choosing one small model does not
 * require downloading the full ~180 MB archive. If ranges are unavailable it
 * falls back to downloading the archive and extracting only selected entries.
 */
object AssetsDownloader {

    private const val RELEASE_URL =
        "https://gitlab.com/celesth/matuncnn/-/releases/permalink/latest/downloads/realsr-assets-v1.0.0-beta.zip"

    private const val EOCD_SIG = 0x06054b50L
    private const val CENTRAL_SIG = 0x02014b50L
    private const val LOCAL_SIG = 0x04034b50L
    private const val MAX_EOCD_SEARCH = 65557

    private data class ZipEntryInfo(
        val name: String,
        val method: Int,
        val crc: Long,
        val compSize: Long,
        val uncompSize: Long,
        val localOffset: Long
    )

    private data class RemoteZipIndex(
        val url: String,
        val totalSize: Long,
        val entries: List<ZipEntryInfo>
    )

    private class SelectiveUnavailableException(message: String) : Exception(message)

    suspend fun needsDownload(workDir: String): Boolean {
        return withContext(Dispatchers.IO) {
            if (!ModelPacks.isCoreInstalled(workDir)) return@withContext true
            ModelPacks.installedIds(workDir).isEmpty()
        }
    }

    suspend fun downloadPacks(
        workDir: String,
        selectedPackIds: Set<String>,
        onProgress: (DownloadProgress) -> Unit
    ): Result<Unit> = withContext(Dispatchers.IO) {
        try {
            val selected = ModelPacks.ALL.filter { it.id in selectedPackIds }
            if (selected.isEmpty()) {
                return@withContext Result.failure(IllegalArgumentException("Select at least one model"))
            }

            val dir = File(workDir)
            if (!dir.exists()) dir.mkdirs()

            onProgress(DownloadProgress(message = "Preparing download..."))

            try {
                downloadSelectedViaRange(workDir, selected, onProgress)
            } catch (e: SelectiveUnavailableException) {
                DebugLog.log("Assets", "Selective download unavailable: ${e.message}; using full archive")
                downloadFullArchive(workDir, selected, onProgress)
            }

            ensureExecutables(workDir, selected)
            onProgress(DownloadProgress(message = "Done!", isFinished = true))
            Result.success(Unit)
        } catch (e: Exception) {
            DebugLog.log("Assets", "Model download failed: ${e.message}")
            onProgress(
                DownloadProgress(
                    message = "Download failed",
                    error = e.message ?: "Download failed"
                )
            )
            Result.failure(e)
        }
    }

    // ─── Selective download via HTTP Range ──────────────────────

    private fun downloadSelectedViaRange(
        workDir: String,
        selected: List<ModelPack>,
        onProgress: (DownloadProgress) -> Unit
    ) {
        val url = resolveFinalUrl(RELEASE_URL)
        val index = readRemoteZipIndex(url)
        val archiveNames = index.entries.map { it.name }.toSet()

        val missingCore = ModelPacks.CORE_FILES.firstOrNull { it !in archiveNames }
        if (missingCore != null) {
            throw SelectiveUnavailableException("Archive is missing core file: $missingCore")
        }

        val root = File(workDir).canonicalFile
        if (!root.exists()) root.mkdirs()

        val wanted = index.entries.filter { entry ->
            !entry.name.endsWith("/") && isWantedEntry(entry.name, selected)
        }
        val pending = wanted.filter { entry ->
            val target = safeTarget(root, entry.name)
                ?: throw IOException("Unsafe archive path: ${entry.name}")
            !(target.exists() && target.length() == entry.uncompSize)
        }

        val totalBytes = pending.sumOf { it.compSize }
        var doneBytes = 0L
        var lastReport = 0L

        fun report(message: String, force: Boolean = false) {
            val now = System.currentTimeMillis()
            if (!force && now - lastReport < 100L) return
            lastReport = now
            onProgress(
                DownloadProgress(
                    bytesDownloaded = doneBytes,
                    totalBytes = totalBytes,
                    message = message
                )
            )
        }

        if (pending.isEmpty()) {
            onProgress(DownloadProgress(message = "Models already present"))
            return
        }

        for (entry in pending) {
            val target = safeTarget(root, entry.name)
                ?: throw IOException("Unsafe archive path: ${entry.name}")
            if (entry.method != 0 && entry.method != 8) {
                throw SelectiveUnavailableException("Unsupported ZIP method ${entry.method}")
            }

            val label = entry.name.substringAfterLast('/')
            report("Downloading $label", force = true)

            val localHeader = fetchRange(url, entry.localOffset, entry.localOffset + 29)
            if (localHeader.size < 30 || u32(localHeader, 0) != LOCAL_SIG) {
                throw IOException("Invalid local header for ${entry.name}")
            }
            val nameLen = u16(localHeader, 26)
            val extraLen = u16(localHeader, 28)
            val dataStart = entry.localOffset + 30L + nameLen + extraLen
            val dataEnd = dataStart + entry.compSize - 1L

            if (entry.compSize <= 0L) {
                target.parentFile?.mkdirs()
                target.writeBytes(ByteArray(0))
                continue
            }

            target.parentFile?.mkdirs()
            val temp = File(target.parentFile, ".${target.name}.part")
            val conn = openRange(url, dataStart, dataEnd)
            try {
                val code = conn.responseCode
                if (code == 200) throw SelectiveUnavailableException("Server ignored byte range")
                if (code != 206) throw IOException("HTTP $code while downloading ${entry.name}")

                val input = conn.inputStream
                val crc = CRC32()
                FileOutputStream(temp).use { out ->
                    if (entry.method == 8) {
                        val inflater = Inflater(true)
                        try {
                            val inBuf = ByteArray(64 * 1024)
                            val outBuf = ByteArray(64 * 1024)
                            var compressedRead = 0L

                            while (!inflater.finished()) {
                                val read = input.read(inBuf)
                                if (read == -1) {
                                    while (!inflater.finished()) {
                                        val n = try {
                                            inflater.inflate(outBuf)
                                        } catch (e: DataFormatException) {
                                            throw IOException("Corrupt compressed data", e)
                                        }
                                        if (n > 0) {
                                            out.write(outBuf, 0, n)
                                            crc.update(outBuf, 0, n)
                                        } else {
                                            break
                                        }
                                    }
                                    if (!inflater.finished()) {
                                        throw IOException("Truncated compressed data in ${entry.name}")
                                    }
                                    break
                                }

                                compressedRead += read
                                doneBytes += read
                                report("Downloading $label")

                                inflater.setInput(inBuf, 0, read)
                                while (!inflater.needsInput() && !inflater.finished()) {
                                    val n = try {
                                        inflater.inflate(outBuf)
                                    } catch (e: DataFormatException) {
                                        throw IOException("Corrupt compressed data", e)
                                    }
                                    if (n > 0) {
                                        out.write(outBuf, 0, n)
                                        crc.update(outBuf, 0, n)
                                    } else {
                                        break
                                    }
                                }
                            }
                            if (compressedRead != entry.compSize) {
                                throw IOException("Short download for ${entry.name}")
                            }
                        } finally {
                            inflater.end()
                        }
                    } else {
                        val inBuf = ByteArray(64 * 1024)
                        var storedRead = 0L
                        while (true) {
                            val read = input.read(inBuf)
                            if (read == -1) break
                            storedRead += read
                            doneBytes += read
                            report("Downloading $label")
                            out.write(inBuf, 0, read)
                            crc.update(inBuf, 0, read)
                        }
                        if (storedRead != entry.compSize) {
                            throw IOException("Short download for ${entry.name}")
                        }
                    }
                }
                input.close()

                if (temp.length() != entry.uncompSize) {
                    throw IOException("Size mismatch for ${entry.name}")
                }
                if (crc.value != entry.crc) {
                    throw IOException("Checksum mismatch for ${entry.name}")
                }

                if (target.exists()) target.delete()
                if (!temp.renameTo(target)) {
                    temp.copyTo(target, overwrite = true)
                    temp.delete()
                }
                if (!target.name.contains('.')) {
                    target.setExecutable(true, false)
                }
            } catch (e: Exception) {
                temp.delete()
                throw e
            } finally {
                conn.disconnect()
            }
        }

        report("Finishing...", force = true)
    }

    private fun resolveFinalUrl(startUrl: String): String {
        var current = startUrl
        repeat(6) {
            val conn = URL(current).openConnection() as HttpURLConnection
            conn.instanceFollowRedirects = false
            conn.connectTimeout = 15000
            conn.readTimeout = 30000
            conn.requestMethod = "GET"
            conn.setRequestProperty("Range", "bytes=0-0")
            conn.connect()
            val code = conn.responseCode
            val location = conn.getHeaderField("Location")
            conn.disconnect()
            if (code in 300..399 && !location.isNullOrBlank()) {
                current = URL(URL(current), location).toString()
            } else if (code == 200 || code == 206) {
                return current
            } else {
                throw IOException("HTTP $code while resolving asset URL")
            }
        }
        throw IOException("Too many redirects while resolving asset URL")
    }

    private fun probeTotalSize(url: String): Long {
        val conn = openRange(url, 0, 0)
        try {
            val code = conn.responseCode
            if (code == 206) {
                val contentRange = conn.getHeaderField("Content-Range")
                val total = contentRange?.substringAfterLast('/')?.trim()?.toLongOrNull()
                if (total != null && total > 0L) return total
                throw IOException("Missing Content-Range from server")
            }
            if (code == 200) {
                throw SelectiveUnavailableException("Server does not support range requests")
            }
            throw IOException("HTTP $code while probing archive")
        } finally {
            conn.disconnect()
        }
    }

    private fun readRemoteZipIndex(url: String): RemoteZipIndex {
        val total = probeTotalSize(url)
        if (total < 22L) throw IOException("Archive is too small")

        val tailStart = (total - MAX_EOCD_SEARCH).coerceAtLeast(0L)
        val tail = fetchRange(url, tailStart, total - 1L)
        var eocd = -1
        for (i in tail.size - 22 downTo 0) {
            if (u32(tail, i) == EOCD_SIG) {
                eocd = i
                break
            }
        }
        if (eocd < 0) throw IOException("ZIP end-of-central-directory not found")

        val entriesCount = u16(tail, eocd + 10)
        val cdSize = u32(tail, eocd + 12)
        val cdOffset = u32(tail, eocd + 16)
        if (entriesCount == 0xFFFF || cdSize == 0xFFFFFFFFL || cdOffset == 0xFFFFFFFFL) {
            throw SelectiveUnavailableException("ZIP64 archives are not supported")
        }
        if (cdSize <= 0L || cdSize > 32L * 1024 * 1024) {
            throw IOException("Invalid ZIP central directory size")
        }

        val cd = fetchRange(url, cdOffset, cdOffset + cdSize - 1L)
        val entries = ArrayList<ZipEntryInfo>(entriesCount)
        var offset = 0
        for (i in 0 until entriesCount) {
            if (offset + 46 > cd.size || u32(cd, offset) != CENTRAL_SIG) {
                throw SelectiveUnavailableException("Unsupported ZIP structure")
            }
            val method = u16(cd, offset + 10)
            val crc = u32(cd, offset + 16)
            val compSize = u32(cd, offset + 20)
            val uncompSize = u32(cd, offset + 24)
            val nameLen = u16(cd, offset + 28)
            val extraLen = u16(cd, offset + 30)
            val commentLen = u16(cd, offset + 32)
            val localOffset = u32(cd, offset + 42)
            if (offset + 46 + nameLen > cd.size) {
                throw SelectiveUnavailableException("Corrupt ZIP entry")
            }
            val name = String(cd, offset + 46, nameLen, Charsets.UTF_8)
            entries.add(
                ZipEntryInfo(
                    name = name,
                    method = method,
                    crc = crc,
                    compSize = compSize,
                    uncompSize = uncompSize,
                    localOffset = localOffset
                )
            )
            offset += 46 + nameLen + extraLen + commentLen
        }
        return RemoteZipIndex(url, total, entries)
    }

    private fun fetchRange(url: String, start: Long, end: Long): ByteArray {
        val expected = (end - start + 1L).toInt()
        val conn = openRange(url, start, end)
        try {
            val code = conn.responseCode
            if (code == 200) throw SelectiveUnavailableException("Server ignored byte range")
            if (code != 206) throw IOException("HTTP $code while reading archive")
            val bytes = conn.inputStream.use { it.readBytes() }
            if (bytes.size != expected) {
                throw IOException("Short range read: expected $expected, got ${bytes.size}")
            }
            return bytes
        } finally {
            conn.disconnect()
        }
    }

    private fun openRange(url: String, start: Long, end: Long): HttpURLConnection {
        val conn = URL(url).openConnection() as HttpURLConnection
        conn.connectTimeout = 15000
        conn.readTimeout = 60000
        conn.setRequestProperty("Range", "bytes=$start-$end")
        conn.setRequestProperty("Accept-Encoding", "identity")
        return conn
    }

    // ─── Full-archive fallback with selective extraction ────────

    private fun downloadFullArchive(
        workDir: String,
        selected: List<ModelPack>,
        onProgress: (DownloadProgress) -> Unit
    ) {
        val root = File(workDir).canonicalFile
        if (!root.exists()) root.mkdirs()
        val zipFile = File(root, ".assets-download.zip")

        try {
            onProgress(DownloadProgress(message = "Connecting..."))
            val url = resolveFinalUrl(RELEASE_URL)
            val conn = URL(url).openConnection() as HttpURLConnection
            conn.connectTimeout = 15000
            conn.readTimeout = 60000
            conn.setRequestProperty("Accept-Encoding", "identity")
            conn.connect()
            try {
                val totalBytes = conn.contentLengthLong
                conn.inputStream.use { input ->
                    FileOutputStream(zipFile).use { output ->
                        val buffer = ByteArray(64 * 1024)
                        var totalRead = 0L
                        var lastProgress = 0L
                        while (true) {
                            val read = input.read(buffer)
                            if (read == -1) break
                            output.write(buffer, 0, read)
                            totalRead += read
                            if (totalRead - lastProgress >= 65536 || totalRead == totalBytes) {
                                lastProgress = totalRead
                                val pct = if (totalBytes > 0) (totalRead * 100 / totalBytes).toInt() else 0
                                onProgress(
                                    DownloadProgress(
                                        bytesDownloaded = totalRead,
                                        totalBytes = totalBytes,
                                        message = "Downloading full archive ($pct%)..."
                                    )
                                )
                            }
                        }
                    }
                }
            } finally {
                conn.disconnect()
            }

            var wantedCount = 0
            ZipInputStream(zipFile.inputStream()).use { zis ->
                while (true) {
                    val entry = zis.nextEntry ?: break
                    if (!entry.isDirectory && isWantedEntry(entry.name, selected)) wantedCount++
                    zis.closeEntry()
                }
            }

            var extracted = 0
            ZipInputStream(zipFile.inputStream()).use { zis ->
                while (true) {
                    val entry = zis.nextEntry ?: break
                    if (!entry.isDirectory && isWantedEntry(entry.name, selected)) {
                        extracted++
                        onProgress(
                            DownloadProgress(message = "Extracting ($extracted/$wantedCount)...")
                        )
                        val target = safeTarget(root, entry.name)
                            ?: throw IOException("Unsafe archive path: ${entry.name}")
                        val complete = target.exists() && target.length() > 0L &&
                            (entry.size < 0L || target.length() == entry.size)
                        if (!complete) {
                            target.parentFile?.mkdirs()
                            val temp = File(target.parentFile, ".${target.name}.part")
                            try {
                                FileOutputStream(temp).use { out -> zis.copyTo(out) }
                                if (target.exists()) target.delete()
                                if (!temp.renameTo(target)) {
                                    temp.copyTo(target, overwrite = true)
                                    temp.delete()
                                }
                            } catch (e: Exception) {
                                temp.delete()
                                throw e
                            }
                        }
                    }
                    zis.closeEntry()
                }
            }
        } finally {
            if (zipFile.exists()) zipFile.delete()
        }
    }

    // ─── Helpers ────────────────────────────────────────────────

    private fun isWantedEntry(name: String, selected: List<ModelPack>): Boolean {
        if (name.endsWith("/")) return false
        if (name in ModelPacks.CORE_FILES) return true
        for (pack in selected) {
            if (name in pack.files) return true
            for (dir in pack.directories) {
                val prefix = dir.trimEnd('/') + "/"
                if (name.startsWith(prefix)) return true
            }
        }
        return false
    }

    private fun safeTarget(root: File, entryName: String): File? {
        val normalized = entryName.replace('\\', '/').trimStart('/')
        if (normalized.isBlank()) return null
        val target = File(root, normalized)
        val canonical = try {
            target.canonicalFile
        } catch (e: IOException) {
            return null
        }
        val rootPath = root.path.trimEnd('/') + File.separator
        return if (canonical.path == root.path || canonical.path.startsWith(rootPath)) {
            canonical
        } else {
            null
        }
    }

    private fun ensureExecutables(workDir: String, selected: List<ModelPack>) {
        val root = File(workDir)
        val executableNames = mutableSetOf<String>()
        executableNames += ModelPacks.CORE_EXECUTABLES
        selected.flatMap { it.files }
            .filter { !it.contains('.') }
            .forEach { executableNames += it }
        executableNames.forEach { name ->
            val file = File(root, name)
            if (file.exists() && file.isFile) file.setExecutable(true, false)
        }
        root.listFiles()?.forEach { file ->
            if (file.isFile && file.length() > 0L && !file.name.contains('.')) {
                file.setExecutable(true, false)
            }
        }
    }

    private fun u16(bytes: ByteArray, offset: Int): Int {
        return (bytes[offset].toInt() and 0xFF) or
            ((bytes[offset + 1].toInt() and 0xFF) shl 8)
    }

    private fun u32(bytes: ByteArray, offset: Int): Long {
        return (bytes[offset].toLong() and 0xFF) or
            ((bytes[offset + 1].toLong() and 0xFF) shl 8) or
            ((bytes[offset + 2].toLong() and 0xFF) shl 16) or
            ((bytes[offset + 3].toLong() and 0xFF) shl 24)
    }
}
