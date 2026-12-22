package com.matuncnn.app.util

import java.io.File
import java.util.Locale
import kotlin.math.roundToInt

/**
 * A selectable model pack stored in the remote asset archive.
 *
 * [directories] are archive folders downloaded as a whole, while [files] are
 * individual archive entries (for example the Anime4K executable).
 */
data class ModelPack(
    val id: String,
    val name: String,
    val description: String,
    val category: String,
    val sizeMb: Int,
    val directories: List<String> = emptyList(),
    val files: List<String> = emptyList(),
    val recommended: Boolean = false
)

object ModelPacks {

    /** Runtime files required by every model. */
    val CORE_FILES: List<String> = listOf(
        "libc++_shared.so",
        "libMNN.so",
        "libmnncore.so",
        "libMNNOpenCV.so",
        "libMNN_CL.so",
        "libMNN_Express.so",
        "libMNN_Vulkan.so",
        "libncnn.so",
        "libomp.so",
        "realsr-ncnn",
        "realcugan-ncnn",
        "waifu2x-ncnn",
        "srmd-ncnn",
        "resize-ncnn",
        "mnnsr-ncnn",
        "magick",
        "colors.xml",
        "delegates.xml",
        "img/PM5544.jpeg",
        "img/realsr.png"
    )

    /** Core executables that must remain executable after extraction. */
    val CORE_EXECUTABLES: Set<String> = setOf(
        "realsr-ncnn",
        "realcugan-ncnn",
        "waifu2x-ncnn",
        "srmd-ncnn",
        "resize-ncnn",
        "mnnsr-ncnn",
        "magick"
    )

    const val CORE_SIZE_MB = 26

    val ALL: List<ModelPack> = listOf(
        ModelPack(
            id = "realsr_general",
            name = "Real-ESRGAN General",
            description = "Balanced 4x upscaling for photos and realistic images.",
            category = "General",
            sizeMb = 30,
            directories = listOf("models-Real-ESRGAN"),
            recommended = true
        ),
        ModelPack(
            id = "realsr_anime",
            name = "Real-ESRGAN Anime",
            description = "Classic anime-focused 4x model with strong line cleanup.",
            category = "Anime",
            sizeMb = 8,
            directories = listOf("models-Real-ESRGAN-anime"),
            recommended = true
        ),
        ModelPack(
            id = "realsr_anime_v3",
            name = "Real-ESRGAN Anime v3",
            description = "Compact anime models with 2x, 3x and 4x variants.",
            category = "Anime",
            sizeMb = 4,
            directories = listOf("models-Real-ESRGANv3-anime")
        ),
        ModelPack(
            id = "realsr_anime_v2",
            name = "Real-ESRGAN Anime v2",
            description = "Smaller 2x and 4x anime model set.",
            category = "Anime",
            sizeMb = 3,
            directories = listOf("models-Real-ESRGANv2-anime")
        ),
        ModelPack(
            id = "realsr_general_v3",
            name = "Real-ESRGAN General v3",
            description = "Lightweight 4x general-purpose model.",
            category = "General",
            sizeMb = 3,
            directories = listOf("models-RealeSR-general-v3")
        ),
        ModelPack(
            id = "realsr_nomos8k",
            name = "ESRGAN Nomos8kSC",
            description = "Large 4x model with strong detail for photos.",
            category = "General",
            sizeMb = 30,
            directories = listOf("models-ESRGAN-Nomos8kSC")
        ),
        ModelPack(
            id = "realsr_sourcebook",
            name = "Real-ESRGAN SourceBook",
            description = "Large 2x model focused on fidelity and texture.",
            category = "General",
            sizeMb = 30,
            directories = listOf("models-Real-ESRGAN-SourceBook")
        ),
        ModelPack(
            id = "realcugan_se",
            name = "Real-CUGAN SE",
            description = "2x, 3x and 4x models with multiple denoise strengths.",
            category = "Real-CUGAN",
            sizeMb = 26,
            directories = listOf("models-se")
        ),
        ModelPack(
            id = "realcugan_pro",
            name = "Real-CUGAN Pro",
            description = "Higher quality 2x and 3x models with denoise presets.",
            category = "Real-CUGAN",
            sizeMb = 14,
            directories = listOf("models-pro")
        ),
        ModelPack(
            id = "realcugan_nose",
            name = "Real-CUGAN Nose",
            description = "Compact 2x model without denoising.",
            category = "Real-CUGAN",
            sizeMb = 3,
            directories = listOf("models-nose")
        ),
        ModelPack(
            id = "anime4k",
            name = "Anime4K",
            description = "Fast real-time anime upscaler binary.",
            category = "Anime",
            sizeMb = 9,
            files = listOf("Anime4k")
        )
    )

    val DEFAULT_SELECTION: Set<String> =
        ALL.filter { it.recommended }.map { it.id }.toSet()

    fun byId(id: String): ModelPack? = ALL.firstOrNull { it.id == id }

    fun isCoreInstalled(workDir: String): Boolean {
        val root = File(workDir)
        if (!root.isDirectory) return false
        val filesOk = CORE_FILES.all { name ->
            val file = File(root, name)
            file.exists() && file.length() > 0L
        }
        if (!filesOk) return false
        return CORE_EXECUTABLES.all { name ->
            val file = File(root, name)
            file.exists() && file.canExecute()
        }
    }

    fun isPackInstalled(workDir: String, pack: ModelPack): Boolean {
        val root = File(workDir)
        if (!root.isDirectory) return false
        for (fileName in pack.files) {
            val file = File(root, fileName)
            if (!file.exists() || file.length() <= 0L) return false
        }
        for (dirName in pack.directories) {
            val dir = File(root, dirName)
            if (!dir.isDirectory) return false
            val hasWeights = dir.listFiles()?.any { file ->
                file.isFile && file.length() > 0L && hasModelWeights(file.name)
            } == true
            if (!hasWeights) return false
        }
        return pack.files.isNotEmpty() || pack.directories.isNotEmpty()
    }

    fun installedIds(workDir: String): Set<String> {
        return ALL.filter { isPackInstalled(workDir, it) }.map { it.id }.toSet()
    }

    /** Disk space occupied by an installed pack, including downloaded sidecar files. */
    fun packSizeBytes(workDir: String, pack: ModelPack): Long {
        val root = File(workDir)
        if (!root.isDirectory) return 0L
        var total = 0L
        for (fileName in pack.files) {
            val file = File(root, fileName)
            if (file.exists() && file.isFile) total += file.length()
        }
        for (dirName in pack.directories) {
            val dir = File(root, dirName)
            if (dir.exists() && dir.isDirectory) {
                total += dir.walkTopDown().filter { it.isFile }.sumOf { it.length() }
            }
        }
        return total
    }

    /** Disk space occupied by the shared runtime files. */
    fun coreSizeBytes(workDir: String): Long {
        val root = File(workDir)
        if (!root.isDirectory) return 0L
        return CORE_FILES.sumOf { name ->
            val file = File(root, name)
            if (file.exists() && file.isFile) file.length() else 0L
        }
    }

    /**
     * Deletes the files belonging to [pack]. Core runtime files are left in
     * place so remaining packs keep working. Returns true when every existing
     * pack file could be removed.
     */
    fun uninstall(workDir: String, pack: ModelPack): Boolean {
        val root = try {
            File(workDir).canonicalFile
        } catch (_: Exception) {
            return false
        }
        if (!root.isDirectory) return false

        var success = true
        for (fileName in pack.files) {
            val target = File(root, fileName)
            if (!isInside(root, target)) {
                success = false
                continue
            }
            if (target.exists() && !target.delete()) success = false
        }
        for (dirName in pack.directories) {
            val target = File(root, dirName)
            if (!isInside(root, target)) {
                success = false
                continue
            }
            if (target.exists() && !target.deleteRecursively()) success = false
        }
        return success
    }

    fun formatSize(bytes: Long): String {
        if (bytes <= 0L) return "0 MB"
        val mb = bytes / (1024.0 * 1024.0)
        return if (mb >= 100.0) {
            "${mb.roundToInt()} MB"
        } else {
            String.format(Locale.US, "%.1f MB", mb)
        }
    }

    private fun isInside(root: File, target: File): Boolean {
        return try {
            val canonical = target.canonicalFile
            val rootPath = root.path.trimEnd(File.separatorChar) + File.separator
            canonical.path.startsWith(rootPath)
        } catch (_: Exception) {
            false
        }
    }

    fun hasModelWeights(fileName: String): Boolean {
        val lower = fileName.lowercase()
        return lower.endsWith(".bin") || lower.endsWith(".mnn")
    }
}
