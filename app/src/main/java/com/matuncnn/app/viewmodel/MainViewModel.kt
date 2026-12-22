package com.matuncnn.app.viewmodel

import android.app.Application
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.ServiceConnection
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.os.Handler
import android.os.IBinder
import android.os.Looper
import androidx.core.content.FileProvider
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.matuncnn.app.MatUnCnnApp
import com.matuncnn.app.data.AppSettings
import com.matuncnn.app.data.SettingsRepository
import com.matuncnn.app.processor.CommandListManager
import com.matuncnn.app.processor.ImageProcessor
import com.matuncnn.app.service.ProcessingService
import com.matuncnn.app.service.RunTask
import com.matuncnn.app.service.TaskCallback
import com.matuncnn.app.util.AssetsCopyer
import com.matuncnn.app.util.AssetsDownloader
import com.matuncnn.app.util.CompressionResult
import com.matuncnn.app.util.DebugLog
import com.matuncnn.app.util.DownloadProgress
import com.matuncnn.app.util.ImageCompressor
import com.matuncnn.app.util.ImagePreserver
import com.matuncnn.app.util.ModelPacks
import com.matuncnn.app.util.PreservationReport
import com.matuncnn.app.util.PreprocessToPng
import com.matuncnn.app.util.ProgressLogHelper
import com.matuncnn.app.util.UpscaleCache
import com.matuncnn.app.util.UriUtils
import com.matuncnn.app.util.VulkanHelper
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.concurrent.atomic.AtomicBoolean

data class MainUiState(
    val isInitialized: Boolean = false,
    val settings: AppSettings = AppSettings(),
    val commandManager: CommandListManager? = null,
    val selectedCommandIndex: Int = 0,
    val inputFilePath: String? = null,
    val inputUri: Uri? = null,
    val outputFilePath: String? = null,
    val isProcessing: Boolean = false,
    val logText: String = "",
    val progressText: String = "",
    val statusMessage: String = "",
    val inputImageExists: Boolean = false,
    val outputImageExists: Boolean = false,
    val inputFileName: String = "",
    val showCommandInput: Boolean = false,
    val commandText: String = "",
    val isMultipleFiles: Boolean = false,
    val selectedUris: List<Uri> = emptyList(),
    val downloadProgress: DownloadProgress? = null,
    val hasVulkan: Boolean = true,
    val scaleText: String = "",
    val useCpuFallback: Boolean = false,
    val elapsedSeconds: Float = 0f,
    val etaSeconds: Long = 0L,
    val batchIndex: Int = 0,
    val batchTotal: Int = 0,
    val compressionSummary: String = "",
    val modelDownloaderInitial: Boolean = false,
    val isDownloadingModels: Boolean = false,
    val selectedModelPacks: Set<String> = emptySet(),
    val installedModelPacks: Set<String> = emptySet(),
    val installedModelSizes: Map<String, Long> = emptyMap(),
    val modelStorageBytes: Long = 0L,
    val preservationReport: PreservationReport? = null
)

class MainViewModel(application: Application) : AndroidViewModel(application) {

    private val settingsRepo = SettingsRepository(application)
    private val imageProcessor = ImageProcessor()
    private val progressLogHelper = ProgressLogHelper()
    private val mainHandler = Handler(Looper.getMainLooper())

    private val _uiState = MutableStateFlow(MainUiState())
    val uiState: StateFlow<MainUiState> = _uiState.asStateFlow()

    val settingsFlow = settingsRepo.settingsFlow

    private val assetsReady = AtomicBoolean(false)

    private var boundService: ProcessingService? = null
    private var pendingStart: PreparedRun? = null
    private var userCancelled = false

    private data class JobInput(val uri: Uri?, val path: String?, val baseName: String)

    private data class PreparedRun(val tasks: List<RunTask>)

    private data class InstalledSnapshot(
        val ids: Set<String>,
        val sizes: Map<String, Long>,
        val totalBytes: Long
    )

    private fun readInstalledSnapshot(workDir: String): InstalledSnapshot {
        val ids = ModelPacks.installedIds(workDir)
        val sizes = ids.mapNotNull { id ->
            ModelPacks.byId(id)?.let { pack -> id to ModelPacks.packSizeBytes(workDir, pack) }
        }.toMap()
        val coreBytes = ModelPacks.coreSizeBytes(workDir)
        return InstalledSnapshot(
            ids = ids,
            sizes = sizes,
            totalBytes = coreBytes + sizes.values.sum()
        )
    }

    private val serviceConnection: ServiceConnection = object : ServiceConnection {
        override fun onServiceConnected(name: ComponentName?, service: IBinder?) {
            val svc = (service as? ProcessingService.LocalBinder)?.getService() ?: return
            boundService = svc
            val pending = pendingStart
            if (pending != null) {
                pendingStart = null
                if (_uiState.value.isProcessing && !userCancelled) {
                    svc.runTasks(pending.tasks, _uiState.value.settings.notify, createTaskCallback())
                } else {
                    // Cancelled or no longer processing before the service connected.
                    pending.tasks.forEach { it.preservation?.deleteTemporaryFiles() }
                    svc.cancelTask()
                    val ctx = getApplication<Application>()
                    mainHandler.post {
                        try {
                            ctx.unbindService(serviceConnection)
                        } catch (_: Exception) {
                        }
                        ctx.stopService(Intent(ctx, ProcessingService::class.java))
                    }
                }
            }
        }

        override fun onServiceDisconnected(name: ComponentName?) {
            boundService = null
        }
    }

    init {
        viewModelScope.launch {
            initializeApp()
        }
    }

    private suspend fun initializeApp() {
        if (assetsReady.get()) return

        val app = getApplication<MatUnCnnApp>()
        withContext(Dispatchers.IO) { app.ensureWorkDir() }
        DebugLog.log("Init", "Work dir: ${app.workDir}")

        if (AssetsDownloader.needsDownload(app.workDir)) {
            val snapshot = withContext(Dispatchers.IO) { readInstalledSnapshot(app.workDir) }
            val defaults = ModelPacks.DEFAULT_SELECTION
                .filterNot { it in snapshot.ids }
                .toSet()
                .ifEmpty { ModelPacks.DEFAULT_SELECTION }
            DebugLog.log("Init", "Model setup required (${snapshot.ids.size} packs installed)")
            _uiState.update {
                it.copy(
                    downloadProgress = DownloadProgress(message = "Choose models to download"),
                    modelDownloaderInitial = true,
                    isDownloadingModels = false,
                    selectedModelPacks = defaults,
                    installedModelPacks = snapshot.ids,
                    installedModelSizes = snapshot.sizes,
                    modelStorageBytes = snapshot.totalBytes
                )
            }
            return
        }

        finishInitialization()
    }

    private suspend fun finishInitialization() {
        val context = getApplication<Application>()
        val app = getApplication<MatUnCnnApp>()

        val snapshot = withContext(Dispatchers.IO) {
            app.ensureWorkDir()
            DebugLog.log("Init", "Copying bundled assets...")
            AssetsCopyer.releaseAssets(context, "realsr", app.workDir, false)
            DebugLog.log("Init", "Assets ready")
            readInstalledSnapshot(app.workDir)
        }

        val hasVulkan = VulkanHelper.hasVulkan(context.packageManager)
        DebugLog.log("Init", "Vulkan check: ${if (hasVulkan) "available" else "NOT available"}")

        val isAdreno = VulkanHelper.isAdrenoGpu()
        DebugLog.log("Init", "GPU check: ${if (isAdreno) "Adreno detected, will default to CPU" else "non-Adreno"}")

        val initialSettings = settingsRepo.settingsFlow.first()
        var settings = initialSettings
        if (isAdreno && !initialSettings.useCPU) {
            DebugLog.log("Init", "Adreno detected — enabling CPU mode by default")
            settings = initialSettings.copy(useCPU = true)
            settingsRepo.update { settings }
        }

        val manager = withContext(Dispatchers.Default) {
            createCommandManager(settings, context, app.workDir)
        }

        val requestedIndex = settings.selectCommand
        val selectedIndex = resolveSelectedIndex(manager, requestedIndex)
        val defaultCommand = if (settings.defaultCommand.isNotBlank()) {
            settings.defaultCommand
        } else if (selectedIndex >= 0) {
            manager.getCommandAt(selectedIndex)
        } else {
            ""
        }

        assetsReady.set(true)

        _uiState.update {
            it.copy(
                isInitialized = true,
                settings = settings,
                commandManager = manager,
                selectedCommandIndex = selectedIndex,
                showCommandInput = settings.showSearchView,
                commandText = defaultCommand,
                useCpuFallback = settings.useCPU || !hasVulkan,
                downloadProgress = null,
                modelDownloaderInitial = false,
                isDownloadingModels = false,
                selectedModelPacks = emptySet(),
                installedModelPacks = snapshot.ids,
                installedModelSizes = snapshot.sizes,
                modelStorageBytes = snapshot.totalBytes
            )
        }
    }

    private fun createCommandManager(
        settings: AppSettings,
        context: Context,
        workDir: String
    ): CommandListManager {
        val classicalFilters = settings.classicalFilters.split(",")
            .map { it.trim() }.filter { it.isNotBlank() }.toTypedArray()
        val magickFilters = settings.magickFilters.split(",")
            .map { it.trim() }.filter { it.isNotBlank() }.toTypedArray()
        val labels = context.resources.getStringArray(
            com.matuncnn.app.R.array.style_array
        )
        return CommandListManager(
            presetLabels = labels,
            extraPath = settings.extraPath,
            extraCommand = settings.extraCommand,
            classicalFilters = classicalFilters,
            magickFilters = magickFilters,
            workingDir = workDir
        ).also { it.loadCustomLabels(settings.customLabelsJson) }
    }

    private fun resolveSelectedIndex(manager: CommandListManager, requested: Int): Int {
        val items = manager.getCommandItems(false)
        if (items.getOrNull(requested)?.available == true) return requested
        return items.indexOfFirst { it.available }
    }

    fun handleSendIntent(intent: Intent?) {
        if (intent == null) return

        when {
            intent.action == Intent.ACTION_SEND && intent.type?.startsWith("image/") == true -> {
                val imageUri = intent.getParcelableExtra<Uri>(Intent.EXTRA_STREAM)
                if (imageUri != null) {
                    setInputImage(imageUri)
                }
            }
            intent.action == Intent.ACTION_SEND_MULTIPLE && intent.type?.startsWith("image/") == true -> {
                val uris = intent.getParcelableArrayListExtra<Uri>(Intent.EXTRA_STREAM)
                if (!uris.isNullOrEmpty()) {
                    setInputImages(uris)
                }
            }
        }
    }

    fun setInputImage(uri: Uri) {
        viewModelScope.launch {
            val context = getApplication<Application>()
            val path = UriUtils.getPathFromUri(uri, context)
            val fileName = UriUtils.getFileName(uri, context) ?: "image"

            _uiState.update {
                it.copy(
                    inputUri = uri,
                    inputFilePath = path ?: uri.toString(),
                    inputFileName = fileName,
                    inputImageExists = true,
                    isMultipleFiles = false,
                    selectedUris = emptyList(),
                    outputFilePath = null,
                    outputImageExists = false,
                    logText = "",
                    statusMessage = "",
                    compressionSummary = "",
                    preservationReport = null
                )
            }
        }
    }

    fun setInputImages(uris: List<Uri>) {
        viewModelScope.launch {
            if (uris.isEmpty()) return@launch
            val context = getApplication<Application>()
            val first = uris.first()
            val path = UriUtils.getPathFromUri(first, context)
            val fileName = UriUtils.getFileName(first, context) ?: "image"

            _uiState.update {
                it.copy(
                    inputUri = first,
                    inputFilePath = path ?: first.toString(),
                    inputFileName = fileName,
                    inputImageExists = true,
                    isMultipleFiles = true,
                    selectedUris = uris,
                    outputFilePath = null,
                    outputImageExists = false,
                    logText = "",
                    statusMessage = "",
                    compressionSummary = "",
                    preservationReport = null
                )
            }
        }
    }

    fun selectCommand(index: Int) {
        val manager = _uiState.value.commandManager ?: return
        if (index < 0 || index >= manager.commandCount) return
        val cmd = manager.getCommandAt(index)
        _uiState.update {
            it.copy(
                selectedCommandIndex = index,
                commandText = cmd
            )
        }
        viewModelScope.launch {
            settingsRepo.update { it.copy(selectCommand = index) }
        }
    }

    fun updateCommandText(text: String) {
        _uiState.update { it.copy(commandText = text) }
    }

    fun toggleCommandInput() {
        _uiState.update { it.copy(showCommandInput = !it.showCommandInput) }
    }

    fun startProcessing() {
        val state = _uiState.value
        if (state.isProcessing) return
        if (state.commandText.isBlank()) return
        if (state.inputFilePath == null && state.inputUri == null && state.selectedUris.isEmpty()) return

        viewModelScope.launch {
            val app = getApplication<MatUnCnnApp>()
            val context = getApplication<Application>()
            app.ensureWorkDir()

            val jobs = buildJobs(_uiState.value, context)
            if (jobs.isEmpty()) {
                _uiState.update { it.copy(statusMessage = "No input image") }
                return@launch
            }

            progressLogHelper.reset()
            userCancelled = false
            withContext(Dispatchers.IO) { ImagePreserver.cleanupStaleAlphaFiles(app.workDir) }
            _uiState.update {
                it.copy(
                    isProcessing = true,
                    logText = "",
                    progressText = "",
                    statusMessage = "Processing...",
                    outputFilePath = null,
                    outputImageExists = false,
                    elapsedSeconds = 0f,
                    etaSeconds = 0L,
                    batchIndex = 0,
                    batchTotal = 0,
                    compressionSummary = "",
                    preservationReport = null
                )
            }

            val settings = _uiState.value.settings
            val template = state.commandText
            val tasks = mutableListOf<RunTask>()
            var outIndex = 0

            for ((i, job) in jobs.withIndex()) {
                val tempInput = File(app.workDir, "input_$i.png")
                val copied = copyInputTo(job, context, tempInput)
                if (!copied) {
                    DebugLog.log("Input", "Skipping unreadable input: ${job.baseName}")
                    _uiState.update { it.copy(statusMessage = "Skipped unreadable input: ${job.baseName}") }
                    continue
                }

                val scaleText = parseScale(template)

                val compressionKey = if (settings.compressOutput) {
                    "compress-${settings.compressionFormat}-${settings.compressionQuality}-${settings.compressionMaxDimension}"
                } else {
                    "original"
                }
                val cacheKey = UpscaleCache.buildKey(
                    job.uri?.toString() ?: job.path ?: job.baseName,
                    template,
                    4
                ) + "|$compressionKey"
                val cached = UpscaleCache.get(cacheKey)
                if (cached != null && File(cached).exists()) {
                    DebugLog.log("Cache", "HIT: $cacheKey -> $cached")
                    _uiState.update {
                        it.copy(
                            outputFilePath = cached,
                            outputImageExists = true,
                            scaleText = scaleText,
                            batchIndex = i + 1,
                            compressionSummary = "",
                            preservationReport = null
                        )
                    }
                    if (settings.autoSave) {
                        withContext(Dispatchers.IO) { saveFileToGallery(File(cached)) }
                    }
                    continue
                }

                val alphaFile = File(app.workDir, "alpha_${i}_${System.nanoTime()}.raw")
                val preservation = withContext(Dispatchers.IO) {
                    ImagePreserver.capture(tempInput, alphaFile)
                }
                if (!ensurePng(tempInput)) {
                    preservation.deleteTemporaryFiles()
                    DebugLog.log("Input", "Skipping unreadable input: ${job.baseName}")
                    _uiState.update { it.copy(statusMessage = "Skipped unreadable input: ${job.baseName}") }
                    continue
                }

                val outputPath = buildOutputPath(settings, job.baseName, outIndex++)
                val cpuForced = (settings.useCPU || !state.hasVulkan) && isNcnnCommand(template)
                val finalCmd = buildFinalCommand(template, tempInput.absolutePath, outputPath, settings, cpuForced)

                if (settings.showFinalCommand) {
                    DebugLog.log("Cmd", finalCmd)
                    progressLogHelper.appendLine("> $finalCmd")
                }

                tasks.add(
                    RunTask(
                        id = i,
                        command = finalCmd,
                        workingDir = app.workDir,
                        outputPath = outputPath,
                        cacheKey = cacheKey,
                        scaleText = scaleText,
                        preservation = preservation
                    )
                )
            }

            if (tasks.isEmpty()) {
                _uiState.update {
                    it.copy(isProcessing = false, statusMessage = "All inputs already cached or invalid")
                }
                return@launch
            }

            _uiState.update { it.copy(batchTotal = tasks.size) }
            pendingStart = PreparedRun(tasks)

            val intent = Intent(context, ProcessingService::class.java)
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                context.startForegroundService(intent)
            } else {
                context.startService(intent)
            }

            val bound = try {
                context.bindService(intent, serviceConnection, Context.BIND_AUTO_CREATE)
            } catch (e: Exception) {
                DebugLog.log("Service", "Bind failed: ${e.message}")
                false
            }

            if (!bound) {
                context.stopService(intent)
                pendingStart = null
                runInline(tasks)
            }
        }
    }

    fun cancelProcessing() {
        if (!_uiState.value.isProcessing) return
        userCancelled = true
        boundService?.cancelTask() ?: imageProcessor.cancelCurrentTask()
        _uiState.update { it.copy(isProcessing = false, statusMessage = "Cancelled") }
    }

    fun shareOutput() {
        val path = _uiState.value.outputFilePath ?: return
        val context = getApplication<Application>()
        val file = File(path)
        if (!file.exists()) return

        val uri = FileProvider.getUriForFile(
            context,
            "${context.packageName}.fileprovider",
            file
        )
        val shareIntent = Intent(Intent.ACTION_SEND).apply {
            type = "image/*"
            putExtra(Intent.EXTRA_STREAM, uri)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        context.startActivity(Intent.createChooser(shareIntent, "Share image"))
    }

    fun saveLogTo(uri: Uri) {
        viewModelScope.launch {
            val context = getApplication<Application>()
            try {
                context.contentResolver.openOutputStream(uri)?.use { out ->
                    out.write(_uiState.value.logText.toByteArray())
                }
            } catch (e: Exception) {
                DebugLog.log("Error", "saveLogTo: ${e.message}")
                _uiState.update { it.copy(statusMessage = "Failed to save log") }
            }
        }
    }

    fun saveOutputTo(uri: Uri) {
        viewModelScope.launch {
            val context = getApplication<Application>()
            val path = _uiState.value.outputFilePath ?: return@launch
            try {
                val input = File(path).inputStream()
                context.contentResolver.openOutputStream(uri)?.use { out ->
                    input.copyTo(out)
                }
                input.close()
                _uiState.update { it.copy(statusMessage = "Saved!") }
            } catch (e: Exception) {
                DebugLog.log("Error", "saveOutputTo: ${e.message}")
                _uiState.update { it.copy(statusMessage = "Failed to save") }
            }
        }
    }

    fun saveOutputToGallery() {
        viewModelScope.launch {
            val path = _uiState.value.outputFilePath ?: return@launch
            val file = File(path)
            if (!file.exists()) return@launch

            if (saveFileToGallery(file)) {
                _uiState.update { it.copy(statusMessage = "Saved to Gallery!") }
            } else {
                _uiState.update { it.copy(statusMessage = "Failed to save to gallery") }
            }
        }
    }

    fun updateSettings(newSettings: AppSettings) {
        val prev = _uiState.value.settings
        _uiState.update {
            it.copy(
                settings = newSettings,
                useCpuFallback = newSettings.useCPU || !it.hasVulkan,
                showCommandInput = if (newSettings.showSearchView != prev.showSearchView) {
                    newSettings.showSearchView
                } else {
                    it.showCommandInput
                }
            )
        }
        viewModelScope.launch {
            settingsRepo.update { newSettings }

            val needsRebuild = prev.extraPath != newSettings.extraPath ||
                prev.extraCommand != newSettings.extraCommand ||
                prev.classicalFilters != newSettings.classicalFilters ||
                prev.magickFilters != newSettings.magickFilters ||
                prev.customLabelsJson != newSettings.customLabelsJson
            if (!needsRebuild) return@launch

            // Rebuild command manager only when command-defining settings changed.
            val context = getApplication<Application>()
            val app = getApplication<MatUnCnnApp>()
            val manager = withContext(Dispatchers.Default) {
                createCommandManager(newSettings, context, app.workDir)
            }
            val state = _uiState.value
            val requestedIndex = state.selectedCommandIndex
            val resolvedIndex = resolveSelectedIndex(manager, requestedIndex)

            _uiState.update {
                it.copy(
                    commandManager = manager,
                    selectedCommandIndex = resolvedIndex,
                    commandText = if (resolvedIndex != requestedIndex) {
                        if (resolvedIndex >= 0) manager.getCommandAt(resolvedIndex) else ""
                    } else {
                        it.commandText
                    }
                )
            }
        }
    }

    fun compressCurrentOutput() {
        val state = _uiState.value
        val path = state.outputFilePath ?: return
        if (state.isProcessing) return
        val previousReport = state.preservationReport
        viewModelScope.launch {
            _uiState.update { it.copy(statusMessage = "Compressing...") }
            val settings = state.settings
            val compression: Pair<CompressionResult?, PreservationReport?> = withContext(Dispatchers.IO) {
                val app = getApplication<MatUnCnnApp>()
                val inputFile = File(path)
                app.ensureWorkDir()
                val alphaFile = File(app.workDir, "alpha_manual_${System.nanoTime()}.raw")
                val preserved = ImagePreserver.capture(inputFile, alphaFile)
                try {
                    val compressed = ImageCompressor.compress(
                        input = inputFile,
                        format = settings.compressionFormat,
                        quality = settings.compressionQuality,
                        maxDimension = settings.compressionMaxDimension
                    ) ?: return@withContext Pair<CompressionResult?, PreservationReport?>(null, previousReport)
                    val applied = ImagePreserver.apply(preserved, compressed.file)
                    val report = applied.copy(
                        sourceHadMetadata = applied.sourceHadMetadata ||
                            previousReport?.sourceHadMetadata == true,
                        sourceHadAlpha = applied.sourceHadAlpha ||
                            previousReport?.sourceHadAlpha == true
                    )
                    Pair<CompressionResult?, PreservationReport?>(compressed, report)
                } finally {
                    preserved.deleteTemporaryFiles()
                }
            }
            val result = compression.first
            if (result != null) {
                val summary = result.summary()
                DebugLog.log("Compress", "Manual compress: ${result.file.name} $summary")
                _uiState.update {
                    it.copy(
                        outputFilePath = result.file.absolutePath,
                        outputImageExists = true,
                        compressionSummary = summary,
                        statusMessage = "Compressed: $summary",
                        preservationReport = compression.second
                    )
                }
            } else {
                DebugLog.log("Compress", "Manual compression failed for $path")
                _uiState.update { it.copy(statusMessage = "Compression failed") }
            }
        }
    }

    fun retryDownload() {
        if (_uiState.value.isDownloadingModels) return
        startModelDownload()
    }

    fun toggleModelPack(id: String) {
        val state = _uiState.value
        if (state.isDownloadingModels) return
        if (id in state.installedModelPacks || ModelPacks.byId(id) == null) return
        val selected = state.selectedModelPacks.toMutableSet()
        if (!selected.add(id)) selected.remove(id)
        _uiState.update { it.copy(selectedModelPacks = selected) }
    }

    fun selectRecommendedModels() {
        val state = _uiState.value
        if (state.isDownloadingModels) return
        val selected = ModelPacks.DEFAULT_SELECTION
            .filterNot { it in state.installedModelPacks }
            .toSet()
        _uiState.update { it.copy(selectedModelPacks = selected) }
    }

    fun clearModelSelection() {
        if (_uiState.value.isDownloadingModels) return
        _uiState.update { it.copy(selectedModelPacks = emptySet()) }
    }

    fun startModelDownload() {
        val state = _uiState.value
        if (state.isDownloadingModels) return
        val selected = state.selectedModelPacks
            .filter { ModelPacks.byId(it) != null }
            .toSet()
        if (selected.isEmpty()) {
            _uiState.update {
                it.copy(downloadProgress = DownloadProgress(error = "Select at least one model pack to download"))
            }
            return
        }

        val app = getApplication<MatUnCnnApp>()
        val initial = state.modelDownloaderInitial
        _uiState.update {
            it.copy(
                isDownloadingModels = true,
                downloadProgress = DownloadProgress(message = "Preparing download...")
            )
        }

        viewModelScope.launch {
            val result = AssetsDownloader.downloadPacks(app.workDir, selected) { progress ->
                _uiState.update { it.copy(downloadProgress = progress) }
            }
            val snapshot = withContext(Dispatchers.IO) { readInstalledSnapshot(app.workDir) }

            if (result.isSuccess) {
                if (initial) {
                    finishInitialization()
                } else {
                    applyDownloadedModels(snapshot)
                }
            } else {
                val error = result.exceptionOrNull()?.message ?: "Download failed"
                DebugLog.log("Assets", "Download failed: $error")
                _uiState.update {
                    it.copy(
                        isDownloadingModels = false,
                        installedModelPacks = snapshot.ids,
                        installedModelSizes = snapshot.sizes,
                        modelStorageBytes = snapshot.totalBytes,
                        downloadProgress = DownloadProgress(
                            message = "Download failed",
                            error = error
                        )
                    )
                }
            }
        }
    }

    private suspend fun applyDownloadedModels(snapshot: InstalledSnapshot) {
        val state = _uiState.value
        val context = getApplication<Application>()
        val app = getApplication<MatUnCnnApp>()
        val manager = withContext(Dispatchers.Default) {
            createCommandManager(state.settings, context, app.workDir)
        }
        val requestedIndex = state.selectedCommandIndex
        val resolvedIndex = resolveSelectedIndex(manager, requestedIndex)

        _uiState.update {
            it.copy(
                commandManager = manager,
                selectedCommandIndex = resolvedIndex,
                commandText = if (resolvedIndex != requestedIndex) {
                    if (resolvedIndex >= 0) manager.getCommandAt(resolvedIndex) else ""
                } else {
                    it.commandText
                },
                installedModelPacks = snapshot.ids,
                installedModelSizes = snapshot.sizes,
                modelStorageBytes = snapshot.totalBytes,
                selectedModelPacks = emptySet(),
                isDownloadingModels = false,
                downloadProgress = null,
                modelDownloaderInitial = false
            )
        }
    }

    fun resetModelDownloadError() {
        if (_uiState.value.isDownloadingModels) return
        _uiState.update {
            it.copy(downloadProgress = DownloadProgress(message = "Choose models to download"))
        }
    }

    fun cancelModelDownload() {
        val state = _uiState.value
        if (state.isDownloadingModels || !state.isInitialized) return
        _uiState.update {
            it.copy(
                downloadProgress = null,
                modelDownloaderInitial = false,
                selectedModelPacks = emptySet()
            )
        }
    }

    fun openModelManager() {
        val state = _uiState.value
        if (!assetsReady.get() || state.downloadProgress != null || state.isDownloadingModels) return
        if (state.isProcessing) {
            _uiState.update { it.copy(statusMessage = "Finish processing before managing models") }
            return
        }
        val app = getApplication<MatUnCnnApp>()
        viewModelScope.launch {
            val snapshot = withContext(Dispatchers.IO) {
                app.ensureWorkDir()
                readInstalledSnapshot(app.workDir)
            }
            _uiState.update {
                it.copy(
                    downloadProgress = DownloadProgress(message = "Choose models to download"),
                    modelDownloaderInitial = false,
                    isDownloadingModels = false,
                    selectedModelPacks = emptySet(),
                    installedModelPacks = snapshot.ids,
                    installedModelSizes = snapshot.sizes,
                    modelStorageBytes = snapshot.totalBytes
                )
            }
        }
    }

    /**
     * Removes an installed model pack from app storage and rebuilds the model
     * list so unavailable presets disappear immediately. The shared runtime
     * and other installed packs are kept.
     */
    fun uninstallModelPack(id: String) {
        val state = _uiState.value
        val pack = ModelPacks.byId(id) ?: return
        if (state.isProcessing || state.isDownloadingModels) return
        if (id !in state.installedModelPacks) return

        viewModelScope.launch {
            val app = getApplication<MatUnCnnApp>()
            val context = getApplication<Application>()
            val outcome = withContext(Dispatchers.IO) {
                val before = ModelPacks.packSizeBytes(app.workDir, pack)
                val removed = ModelPacks.uninstall(app.workDir, pack)
                if (removed) {
                    DebugLog.log("Models", "Uninstalled ${pack.name} (${ModelPacks.formatSize(before)} freed)")
                } else {
                    DebugLog.log("Models", "Some files could not be removed for ${pack.name}")
                }
                removed to readInstalledSnapshot(app.workDir)
            }
            val removed = outcome.first
            val snapshot = outcome.second
            val baseState = _uiState.value
            val selected = baseState.selectedModelPacks - id

            if (!assetsReady.get()) {
                _uiState.update {
                    it.copy(
                        installedModelPacks = snapshot.ids,
                        installedModelSizes = snapshot.sizes,
                        modelStorageBytes = snapshot.totalBytes,
                        selectedModelPacks = selected
                    )
                }
                return@launch
            }

            val manager = withContext(Dispatchers.Default) {
                createCommandManager(baseState.settings, context, app.workDir)
            }
            val requested = baseState.selectedCommandIndex
                .takeIf { it >= 0 }
                ?: baseState.settings.selectCommand
            val resolvedIndex = resolveSelectedIndex(manager, requested)
            val message = if (removed) {
                "${pack.name} removed"
            } else {
                "Could not remove all files of ${pack.name}"
            }
            _uiState.update {
                it.copy(
                    commandManager = manager,
                    selectedCommandIndex = resolvedIndex,
                    commandText = if (resolvedIndex >= 0) manager.getCommandAt(resolvedIndex) else "",
                    installedModelPacks = snapshot.ids,
                    installedModelSizes = snapshot.sizes,
                    modelStorageBytes = snapshot.totalBytes,
                    selectedModelPacks = selected,
                    statusMessage = message
                )
            }
        }
    }

    // ─── Processing helpers ─────────────────────────────────────

    private fun buildJobs(state: MainUiState, context: Context): List<JobInput> {
        if (state.isMultipleFiles && state.selectedUris.isNotEmpty()) {
            return state.selectedUris.map { uri ->
                JobInput(
                    uri = uri,
                    path = UriUtils.getPathFromUri(uri, context),
                    baseName = UriUtils.getFileName(uri, context) ?: "image"
                )
            }
        }
        if (state.inputUri == null && state.inputFilePath == null) return emptyList()
        return listOf(
            JobInput(
                uri = state.inputUri,
                path = state.inputFilePath,
                baseName = state.inputFileName.ifBlank {
                    state.inputUri?.let { UriUtils.getFileName(it, context) } ?: "image"
                }
            )
        )
    }

    private suspend fun copyInputTo(job: JobInput, context: Context, dest: File): Boolean {
        return withContext(Dispatchers.IO) {
            try {
                when {
                    job.uri != null -> context.contentResolver.openInputStream(job.uri)?.use { input ->
                        dest.outputStream().use { out -> input.copyTo(out) }
                    } ?: return@withContext false
                    job.path != null && File(job.path).exists() -> File(job.path).inputStream().use { input ->
                        dest.outputStream().use { out -> input.copyTo(out) }
                    }
                    else -> return@withContext false
                }
                true
            } catch (e: Exception) {
                DebugLog.log("Input", "copy failed: ${e.message}")
                false
            }
        }
    }

    private suspend fun ensurePng(file: File): Boolean {
        if (!PreprocessToPng.needsConversion(file.absolutePath)) return true
        return withContext(Dispatchers.IO) {
            try {
                val bmp = BitmapFactory.decodeFile(file.absolutePath) ?: return@withContext false
                val ok = file.outputStream().use { out ->
                    bmp.compress(Bitmap.CompressFormat.PNG, 100, out)
                }
                bmp.recycle()
                ok
            } catch (e: Exception) {
                DebugLog.log("Preprocess", "PNG conversion failed: ${e.message}")
                false
            }
        }
    }

    private fun buildOutputPath(settings: AppSettings, inputBaseName: String, index: Int): String {
        val defaultSaveDir = Environment.getExternalStorageDirectory()
            .absolutePath + File.separator + Environment.DIRECTORY_DCIM + File.separator + "MatUnCNN"
        val saveDir = if (settings.savePath.isNotBlank()) settings.savePath else defaultSaveDir
        File(saveDir).mkdirs()

        val ext = when (settings.format) {
            1 -> "jpg"
            2 -> "webp"
            3 -> "bmp"
            else -> "png"
        }
        val base = when (settings.name) {
            0 -> inputBaseName.substringBeforeLast('.').take(60) + "_upscaled"
            1 -> "upscaled_" + SimpleDateFormat("yyyyMMdd_HHmmss", Locale.US).format(Date())
            else -> {
                val max = File(saveDir).listFiles()
                    ?.filter { it.isFile && it.name.startsWith("upscaled_") }
                    ?.mapNotNull { it.name.removePrefix("upscaled_").substringBefore('.').toIntOrNull() }
                    ?.maxOrNull() ?: 0
                "upscaled_%03d".format(max + 1 + index)
            }
        }

        var candidate = "$saveDir/$base.$ext"
        var n = 1
        while (File(candidate).exists()) {
            candidate = "$saveDir/${base}_$n.$ext"
            n++
        }
        return candidate
    }

    private fun buildFinalCommand(
        template: String,
        inputPath: String,
        outputPath: String,
        settings: AppSettings,
        cpuForced: Boolean
    ): String {
        var cmd = template
            .replace("input.png", inputPath)
            .replace("output.png", outputPath)
        if (isNcnnCommand(cmd)) {
            if (cpuForced) cmd = "$cmd -g -1"
            if (settings.tileSize > 0) cmd = "$cmd -t ${settings.tileSize}"
            if (settings.threadCount.isNotBlank()) cmd = "$cmd -j ${settings.threadCount}"
        }
        return cmd
    }

    private fun parseScale(cmd: String): String {
        val m = Regex("-s\\s+(\\d+)").find(cmd)
        return if (m != null) "x${m.groupValues[1]}" else ""
    }

    private fun createTaskCallback(): TaskCallback = object : TaskCallback {
        override fun onProgress(line: String) {
            progressLogHelper.appendLine(line)
            val elapsed = progressLogHelper.elapsedTimeSeconds
            val pct = parsePercent(progressLogHelper.progressText)
            val eta = if (pct > 0) ((elapsed * (100 - pct) / pct).toLong()) else 0L
            _uiState.update {
                it.copy(
                    logText = progressLogHelper.displayText,
                    progressText = progressLogHelper.progressText,
                    elapsedSeconds = elapsed,
                    etaSeconds = eta
                )
            }
        }

        override suspend fun onTaskCompleted(task: RunTask, success: Boolean) {
            val outputPath = task.outputPath
            try {
                if (success && outputPath != null) {
                    val outFile = File(outputPath)
                    if (outFile.exists() && outFile.length() > 0) {
                        val settings = _uiState.value.settings
                        val preserved = task.preservation
                        var finalPath = outputPath
                        var summary = ""
                        var report: PreservationReport? = null

                        if (preserved != null) {
                            report = withContext(Dispatchers.IO) {
                                ImagePreserver.apply(preserved, outFile)
                            }
                        }

                        if (settings.compressOutput) {
                            val result = withContext(Dispatchers.IO) {
                                ImageCompressor.compress(
                                    input = outFile,
                                    format = settings.compressionFormat,
                                    quality = settings.compressionQuality,
                                    maxDimension = settings.compressionMaxDimension
                                )
                            }
                            if (result != null) {
                                finalPath = result.file.absolutePath
                                summary = result.summary()
                                DebugLog.log("Compress", "Auto-compressed ${outFile.name} -> ${result.file.name}: $summary")
                                if (preserved != null) {
                                    val compressedFile = result.file
                                    report = withContext(Dispatchers.IO) {
                                        ImagePreserver.apply(preserved, compressedFile)
                                    }
                                }
                            } else {
                                DebugLog.log("Compress", "Auto-compression failed for ${outFile.name}; keeping original")
                            }
                        }

                        task.cacheKey?.let { UpscaleCache.put(it, finalPath) }
                        _uiState.update {
                            it.copy(
                                outputFilePath = finalPath,
                                outputImageExists = true,
                                scaleText = task.scaleText,
                                compressionSummary = summary,
                                batchIndex = task.id + 1,
                                preservationReport = report
                            )
                        }
                        if (_uiState.value.settings.autoSave) {
                            withContext(Dispatchers.IO) { saveFileToGallery(File(finalPath)) }
                        }
                    } else {
                        DebugLog.log("Output", "File missing or empty: $outputPath")
                    }
                } else {
                    _uiState.update { it.copy(batchIndex = task.id + 1) }
                }
            } finally {
                task.preservation?.deleteTemporaryFiles()
            }
        }

        override fun onAllCompleted(allSuccess: Boolean) {
            finishProcessing(allSuccess)
        }

        override fun onError(error: String) {
            DebugLog.log("Error", error)
            _uiState.update { it.copy(statusMessage = "Error: $error") }
        }
    }

    private suspend fun runInline(tasks: List<RunTask>) {
        val callback = createTaskCallback()
        var allOk = true
        for (task in tasks) {
            if (userCancelled) break
            var taskOk = false
            imageProcessor.executeCommand(
                command = task.command,
                workingDir = task.workingDir,
                extraSetup = task.extraSetup,
                outputFile = task.outputPath?.let { File(it) },
                callback = object : ImageProcessor.ProcessCallback {
                    override fun onProgress(line: String) { callback.onProgress(line) }
                    override fun onCompleted(result: String, success: Boolean) { taskOk = success }
                    override fun onError(error: String) { callback.onError(error) }
                }
            )
            try {
                callback.onTaskCompleted(task, taskOk)
            } finally {
                task.preservation?.deleteTemporaryFiles()
            }
            if (!taskOk) allOk = false
        }
        for (task in tasks) task.preservation?.deleteTemporaryFiles()
        callback.onAllCompleted(allOk)
    }

    private fun finishProcessing(allSuccess: Boolean) {
        val summary = progressLogHelper.getCompletionSummary(allSuccess, isNcnnCommand = true)
        _uiState.update {
            it.copy(
                isProcessing = false,
                logText = progressLogHelper.displayText + summary,
                statusMessage = when {
                    userCancelled -> "Cancelled"
                    !allSuccess -> "Failed!"
                    !it.outputImageExists -> "Failed: output file is empty"
                    else -> "Complete!"
                }
            )
        }
        boundService = null
        val context = getApplication<Application>()
        mainHandler.post {
            try {
                context.unbindService(serviceConnection)
            } catch (_: Exception) {
            }
            context.stopService(Intent(context, ProcessingService::class.java))
        }
    }

    private fun parsePercent(text: String): Float {
        val v = text.trim().removeSuffix("%").toFloatOrNull() ?: return 0f
        return v.coerceIn(0f, 100f)
    }

    private fun saveFileToGallery(file: File): Boolean {
        val context = getApplication<Application>()
        return try {
            val mime = when (file.extension.lowercase()) {
                "jpg", "jpeg" -> "image/jpeg"
                "webp" -> "image/webp"
                "bmp" -> "image/bmp"
                else -> "image/png"
            }
            val values = android.content.ContentValues().apply {
                put(android.provider.MediaStore.Images.Media.DISPLAY_NAME, file.name)
                put(android.provider.MediaStore.Images.Media.MIME_TYPE, mime)
            }
            val uri = context.contentResolver.insert(
                android.provider.MediaStore.Images.Media.EXTERNAL_CONTENT_URI, values
            ) ?: return false
            context.contentResolver.openOutputStream(uri)?.use { out ->
                file.inputStream().use { it.copyTo(out) }
            }
            true
        } catch (e: Exception) {
            DebugLog.log("Save", "gallery save failed: ${e.message}")
            false
        }
    }

    override fun onCleared() {
        super.onCleared()
        pendingStart?.tasks?.forEach { it.preservation?.deleteTemporaryFiles() }
        pendingStart = null
        imageProcessor.shutdown()
        try {
            getApplication<Application>().unbindService(serviceConnection)
        } catch (_: Exception) {
        }
        boundService = null
    }

    companion object {
        private val NCNN_BINARIES = setOf(
            "realsr-ncnn", "realesrgan-ncnn", "reaalsr-ncnn",
            "srmd-ncnn", "waifu2x-ncnn", "realcugan-ncnn",
            "mnnsr-ncnn", "resize-ncnn", "anime4k"
        )

        private fun isNcnnCommand(cmd: String): Boolean {
            val name = cmd.trim().substringAfter("./").substringBefore(" ")
            return name in NCNN_BINARIES
        }
    }
}
