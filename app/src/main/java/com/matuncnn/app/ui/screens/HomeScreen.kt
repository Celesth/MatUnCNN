package com.matuncnn.app.ui.screens

import android.graphics.BitmapFactory
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.compose.foundation.Image as FoundationImage
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.BugReport
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.Compare
import androidx.compose.material.icons.filled.Compress
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.Image
import androidx.compose.material.icons.filled.ImageSearch
import androidx.compose.material.icons.filled.Memory
import androidx.compose.material.icons.filled.PhotoLibrary
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Save
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material.icons.filled.SwapHoriz
import androidx.compose.material.icons.filled.TouchApp
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import coil.compose.AsyncImagePainter
import coil.compose.rememberAsyncImagePainter
import coil.request.ImageRequest
import com.matuncnn.app.ui.components.GroupedCard
import com.matuncnn.app.ui.components.IosButton
import com.matuncnn.app.ui.components.IosButtonStyle
import com.matuncnn.app.ui.components.IosDivider
import com.matuncnn.app.ui.components.IosLargeTitle
import com.matuncnn.app.ui.components.IosPill
import com.matuncnn.app.ui.components.IosSectionHeader
import com.matuncnn.app.ui.components.IosSwitch
import com.matuncnn.app.ui.components.SquirclePillShape
import com.matuncnn.app.ui.components.TextInset
import com.matuncnn.app.ui.components.bitChordTextFieldColors
import com.matuncnn.app.ui.components.floatingBottomBarClearance
import com.matuncnn.app.viewmodel.MainUiState
import com.matuncnn.app.viewmodel.MainViewModel
import java.io.File

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HomeScreen(
    viewModel: MainViewModel,
    onLaunchImagePicker: () -> Unit,
    onLaunchBatchPicker: () -> Unit
) {
    val state by viewModel.uiState.collectAsState()
    val snackbarHostState = remember { SnackbarHostState() }

    val logSaver = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument("text/plain")
    ) { uri -> uri?.let { viewModel.saveLogTo(it) } }

    val outputSaver = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument("image/*")
    ) { uri -> uri?.let { viewModel.saveOutputTo(it) } }

    LaunchedEffect(state.statusMessage, state.isProcessing) {
        if (!state.isProcessing && state.statusMessage.isNotBlank()) {
            snackbarHostState.showSnackbar(state.statusMessage)
        }
    }

    if (!state.isInitialized) {
        HomeLoadingState()
        return
    }

    Box(modifier = Modifier.fillMaxSize()) {
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(
                start = 16.dp,
                end = 16.dp,
                top = 18.dp,
                bottom = floatingBottomBarClearance()
            ),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            item(key = "header") {
                IosLargeTitle(
                    title = "Upscale",
                    subtitle = "AI image upscaling, on-device",
                    trailing = {
                        IosPill(
                            text = if (state.useCpuFallback) "CPU" else "GPU",
                            icon = Icons.Filled.Memory,
                            container = MaterialTheme.colorScheme.surfaceVariant,
                            content = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                )
            }

            item(key = "image_select") {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    IosSectionHeader("Input")
                    ImageSelectionCard(state, onLaunchImagePicker, onLaunchBatchPicker)
                }
            }

            item(key = "model_select") {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    IosSectionHeader("Model")
                    CommandSelectorCard(state, viewModel)
                }
            }

            item(key = "run_button") {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    if (state.isProcessing) {
                        Button(
                            onClick = {},
                            enabled = false,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(52.dp),
                            shape = remember { SquirclePillShape() }
                        ) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(20.dp),
                                strokeWidth = 2.dp
                            )
                            Spacer(Modifier.width(10.dp))
                            Text("Processing...", style = MaterialTheme.typography.labelLarge)
                        }
                    } else {
                        IosButton(
                            text = "Start Upscaling",
                            icon = Icons.Filled.PlayArrow,
                            onClick = { viewModel.startProcessing() },
                            enabled = state.inputImageExists && state.commandText.isNotBlank(),
                            modifier = Modifier.fillMaxWidth(),
                            height = 54.dp
                        )
                    }

                    if (state.isProcessing) {
                        ProcessingProgressCard(state)
                        IosButton(
                            text = "Stop Processing",
                            icon = Icons.Filled.Stop,
                            onClick = { viewModel.cancelProcessing() },
                            style = IosButtonStyle.Destructive,
                            modifier = Modifier.fillMaxWidth(),
                            height = 48.dp
                        )
                    }
                }
            }

            if (!state.hasVulkan || state.useCpuFallback) {
                item(key = "system_notice") { SystemNotice(state) }
            }

            item(key = "output_header") {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IosSectionHeader("Result", modifier = Modifier.weight(1f))
                    if (state.outputImageExists) {
                        IosPill(
                            text = "Ready",
                            icon = Icons.Filled.Check,
                            container = MaterialTheme.colorScheme.surfaceVariant,
                            content = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            if (state.outputImageExists && state.outputFilePath != null) {
                item(key = "output_preview") { OutputPreviewCard(state) }
                item(key = "output_actions") { OutputActionsRow(state, viewModel, outputSaver) }
            } else {
                item(key = "output_empty") { EmptyOutputPlaceholder() }
            }

            if (state.logText.isNotBlank()) {
                item(key = "log_card") { LogCard(state, logSaver) }
            }
        }

        SnackbarHost(
            hostState = snackbarHostState,
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(start = 16.dp, end = 16.dp, bottom = floatingBottomBarClearance())
        )
    }
}

@Composable
private fun HomeLoadingState() {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .padding(bottom = floatingBottomBarClearance()),
        contentAlignment = Alignment.Center
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Box(
                modifier = Modifier
                    .size(72.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .background(MaterialTheme.colorScheme.surfaceVariant),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Filled.Image,
                    contentDescription = null,
                    modifier = Modifier.size(34.dp),
                    tint = MaterialTheme.colorScheme.onBackground
                )
            }
            Spacer(Modifier.height(18.dp))
            Text(
                "MatUnCNN",
                style = MaterialTheme.typography.headlineMedium,
                color = MaterialTheme.colorScheme.onBackground
            )
            Spacer(Modifier.height(4.dp))
            Text(
                "Preparing models...",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(Modifier.height(20.dp))
            CircularProgressIndicator(
                modifier = Modifier.size(26.dp),
                strokeWidth = 2.5.dp,
                color = MaterialTheme.colorScheme.primary
            )
        }
    }
}

// ─── Image Selection ─────────────────────────────────────────────

@Composable
fun ImageSelectionCard(state: MainUiState, onSelectImage: () -> Unit, onSelectBatch: () -> Unit) {
    val ctx = LocalContext.current

    if (!state.inputImageExists) {
        GroupedCard {
            Column(modifier = Modifier.fillMaxWidth().padding(14.dp)) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(148.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(MaterialTheme.colorScheme.surface)
                        .clickable { onSelectImage() },
                    contentAlignment = Alignment.Center
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Icon(
                            imageVector = Icons.Filled.ImageSearch,
                            contentDescription = null,
                            modifier = Modifier.size(30.dp),
                            tint = MaterialTheme.colorScheme.onBackground
                        )
                        Spacer(Modifier.height(10.dp))
                        Text(
                            "Choose an Image",
                            style = MaterialTheme.typography.bodyLarge,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Spacer(Modifier.height(3.dp))
                        Text(
                            "PNG, JPG, WEBP, BMP and more",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                Spacer(Modifier.height(12.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    IosButton(
                        text = "Choose Image",
                        icon = Icons.Filled.ImageSearch,
                        onClick = onSelectImage,
                        modifier = Modifier.weight(1f),
                        height = 44.dp
                    )
                    IosButton(
                        text = "Batch",
                        icon = Icons.Filled.PhotoLibrary,
                        onClick = onSelectBatch,
                        style = IosButtonStyle.Tonal,
                        modifier = Modifier.weight(1f),
                        height = 44.dp
                    )
                }
            }
        }
    } else {
        val batchCount = if (state.isMultipleFiles) state.selectedUris.size else 0
        val thumbModel = remember(state.inputUri, state.inputFilePath) {
            ImageRequest.Builder(ctx)
                .data(state.inputUri ?: state.inputFilePath)
                .crossfade(true)
                .build()
        }
        GroupedCard(
            modifier = Modifier.clickable {
                if (state.isMultipleFiles) onSelectBatch() else onSelectImage()
            }
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                AsyncImage(
                    model = thumbModel,
                    contentDescription = "Selected image",
                    modifier = Modifier
                        .size(60.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(MaterialTheme.colorScheme.surface),
                    contentScale = ContentScale.Crop
                )
                Spacer(Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        state.inputFileName,
                        style = MaterialTheme.typography.bodyLarge,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Spacer(Modifier.height(4.dp))
                    if (batchCount > 0) {
                        Text(
                            "$batchCount images · batch mode",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    } else {
                        IosPill(
                            text = "Ready",
                            icon = Icons.Filled.Check,
                            container = MaterialTheme.colorScheme.surface,
                            content = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                Spacer(Modifier.width(8.dp))
                IosButton(
                    text = "Change",
                    onClick = { if (state.isMultipleFiles) onSelectBatch() else onSelectImage() },
                    style = IosButtonStyle.Tonal,
                    height = 36.dp
                )
            }
        }
    }
}

// ─── Model Selector ──────────────────────────────────────────────

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CommandSelectorCard(state: MainUiState, viewModel: MainViewModel) {
    var showSheet by remember { mutableStateOf(false) }
    val commands = remember(state.commandManager, state.settings.useCustomLabel) {
        state.commandManager?.getCommandItems(state.settings.useCustomLabel) ?: emptyList()
    }
    val selectedItem = commands.getOrNull(state.selectedCommandIndex)
    val availableCount = remember(commands) { commands.count { it.available } }
    val selectedLabel = selectedItem?.displayLabel?.ifBlank { "Select model" } ?: "No model installed"
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    GroupedCard {
        // Active model row
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clickable { showSheet = true }
                .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = Icons.Filled.Tune,
                contentDescription = null,
                modifier = Modifier.size(22.dp),
                tint = MaterialTheme.colorScheme.onBackground
            )
            Spacer(Modifier.width(14.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    "ACTIVE MODEL",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(Modifier.height(2.dp))
                Text(
                    selectedLabel,
                    style = MaterialTheme.typography.bodyLarge,
                    color = MaterialTheme.colorScheme.onBackground,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                if (selectedItem != null) {
                    Spacer(Modifier.height(2.dp))
                    Text(
                        selectedItem.command,
                        style = MaterialTheme.typography.bodySmall.copy(fontFamily = FontFamily.Monospace),
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
            Spacer(Modifier.width(8.dp))
            Icon(
                Icons.Filled.ChevronRight,
                contentDescription = "Choose model",
                modifier = Modifier.size(20.dp),
                tint = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }

        if (state.showCommandInput) {
            IosDivider(startIndent = TextInset)
            OutlinedTextField(
                value = state.commandText,
                onValueChange = { viewModel.updateCommandText(it) },
                modifier = Modifier.fillMaxWidth().padding(14.dp),
                minLines = 2,
                maxLines = 4,
                label = { Text("Custom command") },
                textStyle = MaterialTheme.typography.bodySmall.copy(fontFamily = FontFamily.Monospace),
                shape = RoundedCornerShape(12.dp),
                colors = bitChordTextFieldColors()
            )
        }

        IosDivider()

        // Manage models row
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clickable { viewModel.openModelManager() }
                .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = Icons.Filled.Download,
                contentDescription = null,
                modifier = Modifier.size(22.dp),
                tint = MaterialTheme.colorScheme.onBackground
            )
            Spacer(Modifier.width(14.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    "Manage Models",
                    style = MaterialTheme.typography.bodyLarge,
                    color = MaterialTheme.colorScheme.onBackground
                )
                Text(
                    "${state.installedModelPacks.size} installed · $availableCount available",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Icon(
                Icons.Filled.ChevronRight,
                contentDescription = null,
                modifier = Modifier.size(20.dp),
                tint = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }

    if (showSheet) {
        ModalBottomSheet(
            onDismissRequest = { showSheet = false },
            sheetState = sheetState,
            containerColor = MaterialTheme.colorScheme.surface,
            shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp)
        ) {
            var query by remember { mutableStateOf("") }
            val visibleCommands = remember(commands) {
                commands.mapIndexed { index, item -> index to item }
                    .filter { (_, item) -> item.available }
            }
            val filtered = remember(visibleCommands, query) {
                if (query.isBlank()) {
                    visibleCommands
                } else {
                    visibleCommands.filter { (_, item) ->
                        item.displayLabel.contains(query, ignoreCase = true) ||
                            item.command.contains(query, ignoreCase = true)
                    }
                }
            }

            Column(modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp)) {
                Text(
                    "Choose a Model",
                    style = MaterialTheme.typography.headlineMedium,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Spacer(Modifier.height(2.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        "${filtered.size} of ${visibleCommands.size} models available",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.weight(1f)
                    )
                    TextButton(
                        onClick = {
                            showSheet = false
                            viewModel.openModelManager()
                        }
                    ) {
                        Text("Manage Models")
                    }
                }
                Spacer(Modifier.height(4.dp))
                OutlinedTextField(
                    value = query,
                    onValueChange = { query = it },
                    modifier = Modifier.fillMaxWidth(),
                    placeholder = { Text("Search models") },
                    leadingIcon = { Icon(Icons.Filled.Search, null) },
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp),
                    colors = bitChordTextFieldColors()
                )
                Spacer(Modifier.height(12.dp))

                if (visibleCommands.isEmpty()) {
                    Column(
                        modifier = Modifier.fillMaxWidth().padding(vertical = 28.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Download,
                            contentDescription = null,
                            modifier = Modifier.size(30.dp),
                            tint = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Spacer(Modifier.height(10.dp))
                        Text(
                            "No models installed",
                            style = MaterialTheme.typography.bodyLarge,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Spacer(Modifier.height(4.dp))
                        Text(
                            "Download a model pack to start upscaling.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Spacer(Modifier.height(14.dp))
                        TextButton(
                            onClick = {
                                showSheet = false
                                viewModel.openModelManager()
                            }
                        ) {
                            Text("Open Model Library")
                        }
                    }
                } else {
                    LazyColumn(
                        modifier = Modifier.fillMaxWidth().heightIn(max = 430.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                        contentPadding = PaddingValues(bottom = 24.dp)
                    ) {
                        items(filtered.size) { index ->
                            val (originalIndex, item) = filtered[index]
                            val selected = originalIndex == state.selectedCommandIndex
                            Surface(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(12.dp))
                                    .clickable {
                                        viewModel.selectCommand(originalIndex)
                                        showSheet = false
                                    },
                                shape = RoundedCornerShape(12.dp),
                                color = if (selected) {
                                    MaterialTheme.colorScheme.primary.copy(alpha = 0.10f)
                                } else {
                                    MaterialTheme.colorScheme.surfaceVariant
                                }
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 11.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            item.displayLabel,
                                            style = MaterialTheme.typography.bodyLarge,
                                            color = MaterialTheme.colorScheme.onSurface
                                        )
                                        Spacer(Modifier.height(2.dp))
                                        Text(
                                            item.command,
                                            style = MaterialTheme.typography.bodySmall.copy(fontFamily = FontFamily.Monospace),
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            maxLines = 2,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                    if (selected) {
                                        Spacer(Modifier.width(8.dp))
                                        Icon(
                                            Icons.Filled.Check,
                                            contentDescription = "Selected",
                                            modifier = Modifier.size(20.dp),
                                            tint = MaterialTheme.colorScheme.primary
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

// ─── Progress / Notices ──────────────────────────────────────────

@Composable
private fun ProcessingProgressCard(state: MainUiState) {
    val percent = parseProgressPercent(state.progressText)
    val animated by animateFloatAsState(targetValue = percent / 100f, label = "progress")

    GroupedCard {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        "Processing",
                        style = MaterialTheme.typography.bodyLarge,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    if (state.batchTotal > 1) {
                        Text(
                            "Image ${state.batchIndex.coerceIn(1, state.batchTotal)} of ${state.batchTotal}",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                Text(
                    if (percent > 0f) "${percent.toInt()}%" else "Working...",
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.primary
                )
            }
            Spacer(Modifier.height(12.dp))
            LinearProgressIndicator(
                progress = { animated },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(6.dp)
                    .clip(RoundedCornerShape(50)),
                color = MaterialTheme.colorScheme.primary,
                trackColor = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.12f)
            )
            if (state.elapsedSeconds > 0) {
                Spacer(Modifier.height(10.dp))
                Text(
                    buildString {
                        append("Elapsed ${formatDuration(state.elapsedSeconds)}")
                        val eta = formatEta(state.etaSeconds)
                        if (eta.isNotBlank()) append("  ·  $eta")
                    },
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

@Composable
private fun SystemNotice(state: MainUiState) {
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.surfaceVariant,
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                Icons.Filled.Warning,
                null,
                Modifier.size(20.dp),
                tint = MaterialTheme.colorScheme.error
            )
            Spacer(Modifier.width(12.dp))
            Text(
                when {
                    !state.hasVulkan && state.useCpuFallback -> "Vulkan not available — using CPU mode"
                    !state.hasVulkan -> "Vulkan is not available. ncnn may not work."
                    else -> "CPU mode enabled — processing on CPU"
                },
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurface
            )
        }
    }
}

// ─── Output Preview ──────────────────────────────────────────────

private enum class PreviewMode { Result, Split, Original }

@Composable
fun OutputPreviewCard(state: MainUiState) {
    val path = state.outputFilePath
    val file = remember(path) { path?.let { File(it) } }
    val metadata = remember(path, file?.lastModified(), file?.length()) {
        path?.let { loadImageMetadata(it) }
    }
    val ctx = LocalContext.current
    var compare by remember { mutableStateOf(false) }
    val hasOriginal = state.inputImageExists &&
        (state.inputUri != null || !state.inputFilePath.isNullOrBlank())
    val holdInteraction = remember { MutableInteractionSource() }
    val held by holdInteraction.collectIsPressedAsState()
    val showingOriginal = held && hasOriginal

    val outputModel = remember(path, file?.lastModified(), file?.length()) {
        file?.let { ImageRequest.Builder(ctx).data(it).crossfade(true).build() }
    }
    val originalModel = remember(state.inputUri, state.inputFilePath) {
        val data: Any? = state.inputUri ?: state.inputFilePath
        if (data == null) null else ImageRequest.Builder(ctx).data(data).crossfade(true).build()
    }
    val mode = when {
        showingOriginal -> PreviewMode.Original
        compare && hasOriginal -> PreviewMode.Split
        else -> PreviewMode.Result
    }
    val previewSubtitle = when (mode) {
        PreviewMode.Original -> "Showing the original image"
        PreviewMode.Split -> "Drag the divider to compare original and result"
        PreviewMode.Result -> "Pinch to zoom · drag to pan · double tap to reset"
    }

    GroupedCard {
        Column(modifier = Modifier.padding(14.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        "Preview",
                        style = MaterialTheme.typography.bodyLarge,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        previewSubtitle,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                if (hasOriginal) {
                    Spacer(Modifier.width(8.dp))
                    Text(
                        "Split",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(Modifier.width(8.dp))
                    IosSwitch(checked = compare, onCheckedChange = { compare = it })
                }
            }
            Spacer(Modifier.height(12.dp))

            Crossfade(targetState = mode, label = "preview_mode") { previewMode ->
                when (previewMode) {
                    PreviewMode.Original -> ZoomablePreview(
                        model = originalModel,
                        contentDescription = "Original image",
                        cacheKey = "original|${state.inputUri}|${state.inputFilePath}"
                    )
                    PreviewMode.Split -> ComparePreview(state)
                    PreviewMode.Result -> ZoomablePreview(
                        model = outputModel,
                        contentDescription = "Upscaled output",
                        cacheKey = "result|$path|${file?.lastModified()}|${file?.length()}"
                    )
                }
            }

            if (hasOriginal) {
                Spacer(Modifier.height(10.dp))
                val holdAlpha by animateFloatAsState(
                    targetValue = if (showingOriginal) 0.86f else 1f,
                    label = "hold_alpha"
                )
                val holdShape = remember { SquirclePillShape() }
                val holdContainer = if (showingOriginal) MaterialTheme.colorScheme.primary
                else MaterialTheme.colorScheme.onBackground.copy(alpha = 0.08f)
                val holdContent = if (showingOriginal) MaterialTheme.colorScheme.onPrimary
                else MaterialTheme.colorScheme.onBackground
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(46.dp)
                        .graphicsLayer { alpha = holdAlpha }
                        .clip(holdShape)
                        .background(holdContainer)
                        .clickable(
                            interactionSource = holdInteraction,
                            indication = null,
                            onClickLabel = "Hold to compare with original",
                            onClick = {}
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            Icons.Filled.TouchApp,
                            contentDescription = null,
                            modifier = Modifier.size(19.dp),
                            tint = holdContent
                        )
                        Spacer(Modifier.width(8.dp))
                        Text(
                            if (showingOriginal) "Showing Original" else "Hold to Compare",
                            style = MaterialTheme.typography.labelLarge,
                            color = holdContent
                        )
                    }
                }
            }

            if (metadata != null) {
                Spacer(Modifier.height(12.dp))
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 2.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    MetadataRow("Name", metadata.fileName)
                    MetadataRow("Resolution", "${metadata.width} × ${metadata.height}")
                    MetadataRow("Size", metadata.fileSize)
                    MetadataRow("Format", metadata.format)
                    MetadataRow("Scale", state.scaleText.ifBlank { "-" })
                    if (state.compressionSummary.isNotBlank()) {
                        MetadataRow("Compression", state.compressionSummary)
                    }
                    state.preservationReport?.let { report ->
                        MetadataRow("Metadata", report.metadataLabel())
                        MetadataRow("Alpha", report.alphaLabel())
                    }
                }
            }
        }
    }
}

@Composable
private fun ZoomablePreview(model: Any?, contentDescription: String, cacheKey: String) {
    if (model == null) return
    var scale by remember(cacheKey) { mutableFloatStateOf(1f) }
    var offsetX by remember(cacheKey) { mutableFloatStateOf(0f) }
    var offsetY by remember(cacheKey) { mutableFloatStateOf(0f) }
    var boxSize by remember { mutableStateOf(IntSize.Zero) }
    var imageState by remember(cacheKey) { mutableStateOf<AsyncImagePainter.State?>(null) }
    val painter = rememberAsyncImagePainter(
        model = model,
        onState = { imageState = it }
    )

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(300.dp)
            .clip(RoundedCornerShape(12.dp))
            .background(MaterialTheme.colorScheme.surface)
            .onSizeChanged { boxSize = it }
            .pointerInput(cacheKey) {
                detectTransformGestures { _, pan, zoom, _ ->
                    val newScale = (scale * zoom).coerceIn(1f, 6f)
                    val maxX = (boxSize.width * (newScale - 1f)) / 2f
                    val maxY = (boxSize.height * (newScale - 1f)) / 2f
                    scale = newScale
                    offsetX = (offsetX + pan.x).coerceIn(-maxX, maxX)
                    offsetY = (offsetY + pan.y).coerceIn(-maxY, maxY)
                }
            }
            .pointerInput(cacheKey) {
                detectTapGestures(onDoubleTap = {
                    scale = 1f
                    offsetX = 0f
                    offsetY = 0f
                })
            }
    ) {
        FoundationImage(
            painter = painter,
            contentDescription = contentDescription,
            modifier = Modifier
                .fillMaxSize()
                .graphicsLayer(
                    scaleX = scale,
                    scaleY = scale,
                    translationX = offsetX,
                    translationY = offsetY
                ),
            contentScale = ContentScale.Fit
        )

        when (imageState) {
            is AsyncImagePainter.State.Error -> {
                Column(
                    modifier = Modifier.align(Alignment.Center),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Icon(
                        Icons.Filled.Warning,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(Modifier.height(6.dp))
                    Text(
                        "Could not load preview",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
            is AsyncImagePainter.State.Success -> Unit
            else -> {
                CircularProgressIndicator(
                    modifier = Modifier.align(Alignment.Center).size(26.dp),
                    strokeWidth = 2.5.dp,
                    color = MaterialTheme.colorScheme.primary
                )
            }
        }

        if (scale > 1.01f) {
            Surface(
                shape = CircleShape,
                color = MaterialTheme.colorScheme.surface.copy(alpha = 0.9f),
                shadowElevation = 2.dp,
                modifier = Modifier.align(Alignment.BottomEnd).padding(10.dp)
            ) {
                IconButton(
                    onClick = {
                        scale = 1f
                        offsetX = 0f
                        offsetY = 0f
                    },
                    modifier = Modifier.size(36.dp)
                ) {
                    Icon(
                        Icons.Filled.Refresh,
                        contentDescription = "Reset zoom",
                        modifier = Modifier.size(20.dp),
                        tint = MaterialTheme.colorScheme.onSurface
                    )
                }
            }
        }
    }
}

@Composable
private fun ComparePreview(state: MainUiState) {
    val ctx = LocalContext.current
    var split by remember(state.outputFilePath) { mutableFloatStateOf(0.5f) }
    var containerWidth by remember { mutableIntStateOf(0) }

    val inputModel = remember(state.inputUri, state.inputFilePath) {
        val data: Any? = state.inputUri ?: state.inputFilePath
        if (data == null) null else ImageRequest.Builder(ctx).data(data).crossfade(true).build()
    }
    val outputModel = remember(state.outputFilePath) {
        state.outputFilePath?.let { ImageRequest.Builder(ctx).data(File(it)).crossfade(true).build() }
    }

    if (inputModel == null || outputModel == null) return

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(300.dp)
            .clip(RoundedCornerShape(12.dp))
            .background(MaterialTheme.colorScheme.surface)
            .onSizeChanged { containerWidth = it.width }
            .pointerInput(state.outputFilePath) {
                detectDragGestures(
                    onDragStart = { position ->
                        if (containerWidth > 0) {
                            split = (position.x / containerWidth).coerceIn(0f, 1f)
                        }
                    },
                    onDrag = { change, _ ->
                        change.consume()
                        if (containerWidth > 0) {
                            split = (change.position.x / containerWidth).coerceIn(0f, 1f)
                        }
                    }
                )
            }
    ) {
        AsyncImage(
            model = outputModel,
            contentDescription = "Upscaled",
            modifier = Modifier.fillMaxSize(),
            contentScale = ContentScale.Fit
        )
        AsyncImage(
            model = inputModel,
            contentDescription = "Original",
            modifier = Modifier
                .fillMaxSize()
                .drawWithContent {
                    clipRect(right = size.width * split) {
                        this@drawWithContent.drawContent()
                    }
                },
            contentScale = ContentScale.Fit
        )

        Surface(
            modifier = Modifier.align(Alignment.TopStart).padding(10.dp),
            shape = RoundedCornerShape(50),
            color = MaterialTheme.colorScheme.surface.copy(alpha = 0.88f)
        ) {
            Text(
                "Original",
                modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurface
            )
        }
        Surface(
            modifier = Modifier.align(Alignment.TopEnd).padding(10.dp),
            shape = RoundedCornerShape(50),
            color = MaterialTheme.colorScheme.surface.copy(alpha = 0.88f)
        ) {
            Text(
                "Upscaled",
                modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurface
            )
        }

        Box(
            modifier = Modifier
                .fillMaxHeight()
                .width(2.dp)
                .offset { IntOffset((containerWidth * split).toInt() - 1, 0) }
                .background(MaterialTheme.colorScheme.primary)
        )
        Surface(
            modifier = Modifier
                .align(Alignment.CenterStart)
                .offset { IntOffset((containerWidth * split).toInt() - 18, 0) }
                .size(36.dp),
            shape = CircleShape,
            color = MaterialTheme.colorScheme.primary,
            shadowElevation = 4.dp
        ) {
            Box(contentAlignment = Alignment.Center) {
                Icon(
                    Icons.Filled.SwapHoriz,
                    contentDescription = "Drag to compare",
                    modifier = Modifier.size(20.dp),
                    tint = MaterialTheme.colorScheme.onPrimary
                )
            }
        }
    }
}

@Composable
private fun MetadataRow(label: String, value: String) {
    Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.Top) {
        Text(
            label,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.width(104.dp)
        )
        Text(
            value,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurface,
            modifier = Modifier.weight(1f)
        )
    }
}

// ─── Output Actions ──────────────────────────────────────────────

@Composable
fun OutputActionsRow(
    state: MainUiState,
    viewModel: MainViewModel,
    saver: androidx.activity.result.ActivityResultLauncher<String>
) {
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            IosButton(
                text = "Save to Gallery",
                icon = Icons.Filled.Download,
                onClick = { viewModel.saveOutputToGallery() },
                modifier = Modifier.weight(1f),
                height = 48.dp
            )
            IosButton(
                text = "Share",
                icon = Icons.Filled.Share,
                onClick = { viewModel.shareOutput() },
                style = IosButtonStyle.Tonal,
                modifier = Modifier.weight(1f),
                height = 48.dp
            )
        }
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            IosButton(
                text = "Save As",
                icon = Icons.Filled.Save,
                onClick = { saver.launch(File(state.outputFilePath ?: "upscaled.png").name) },
                style = IosButtonStyle.Outline,
                modifier = Modifier.weight(1f),
                height = 48.dp
            )
            IosButton(
                text = "Compress",
                icon = Icons.Filled.Compress,
                onClick = { viewModel.compressCurrentOutput() },
                enabled = !state.isProcessing,
                style = IosButtonStyle.Outline,
                modifier = Modifier.weight(1f),
                height = 48.dp
            )
        }
    }
}

// ─── Empty Output ────────────────────────────────────────────────

@Composable
fun EmptyOutputPlaceholder() {
    GroupedCard {
        Column(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 24.dp, vertical = 30.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Icon(
                imageVector = Icons.Filled.Image,
                contentDescription = null,
                modifier = Modifier.size(30.dp),
                tint = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(Modifier.height(12.dp))
            Text(
                "No Result Yet",
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onSurface
            )
            Spacer(Modifier.height(4.dp))
            Text(
                "Choose an image and tap Start Upscaling to see the result here.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center
            )
        }
    }
}

// ─── Log Card ────────────────────────────────────────────────────

@Composable
fun LogCard(
    state: MainUiState,
    saver: androidx.activity.result.ActivityResultLauncher<String>
) {
    var expanded by remember { mutableStateOf(true) }
    val clipboard = LocalClipboardManager.current

    GroupedCard {
        Column(modifier = Modifier.padding(14.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = Icons.Filled.BugReport,
                    contentDescription = null,
                    modifier = Modifier.size(22.dp),
                    tint = MaterialTheme.colorScheme.onBackground
                )
                Spacer(Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        "Log",
                        style = MaterialTheme.typography.bodyLarge,
                        color = MaterialTheme.colorScheme.onBackground
                    )
                    Text(
                        "${state.logText.lines().size} lines",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                IconButton(onClick = { clipboard.setText(AnnotatedString(state.logText)) }) {
                    Icon(Icons.Filled.ContentCopy, "Copy log", Modifier.size(20.dp))
                }
                IconButton(onClick = { saver.launch("matuncnn_log.txt") }) {
                    Icon(Icons.Filled.Download, "Save log", Modifier.size(20.dp))
                }
                IconButton(onClick = { expanded = !expanded }) {
                    Icon(
                        if (expanded) Icons.Filled.ExpandLess else Icons.Filled.ExpandMore,
                        if (expanded) "Collapse log" else "Expand log",
                        Modifier.size(20.dp)
                    )
                }
            }
            AnimatedVisibility(visible = expanded) {
                Column {
                    Spacer(Modifier.height(10.dp))
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(170.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(MaterialTheme.colorScheme.surface)
                            .padding(10.dp)
                            .verticalScroll(rememberScrollState())
                    ) {
                        Text(
                            state.logText.ifBlank { "No output yet." },
                            style = MaterialTheme.typography.bodySmall.copy(fontFamily = FontFamily.Monospace),
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }
    }
}

// ─── Helpers ─────────────────────────────────────────────────────

data class ImageMetadata(
    val fileName: String,
    val width: Int,
    val height: Int,
    val fileSize: String,
    val format: String
)

private fun loadImageMetadata(path: String): ImageMetadata? {
    return try {
        val file = File(path)
        val opts = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeFile(path, opts)
        val w = opts.outWidth
        val h = opts.outHeight
        val fmt = opts.outMimeType?.substringAfterLast("/")?.uppercase() ?: file.extension.uppercase().ifBlank { "Unknown" }
        val length = file.length()
        val size = when {
            length < 1024 -> "$length B"
            length < 1024 * 1024 -> "${length / 1024} KB"
            else -> "%.1f MB".format(length.toDouble() / (1024 * 1024))
        }
        ImageMetadata(file.name, w, h, size, fmt)
    } catch (_: Exception) {
        null
    }
}

private fun parseProgressPercent(text: String): Float {
    val match = Regex("(\\d+(?:\\.\\d+)?)").find(text) ?: return 0f
    return match.groupValues[1].toFloatOrNull()?.coerceIn(0f, 100f) ?: 0f
}

private fun formatDuration(seconds: Float): String {
    val s = seconds.toInt()
    return if (s < 60) "${s}s" else "%d:%02d".format(s / 60, s % 60)
}

private fun formatEta(seconds: Long): String {
    if (seconds <= 0) return ""
    return if (seconds < 60) "ETA ${seconds}s"
    else "ETA %d:%02d".format(seconds / 60, seconds % 60)
}
