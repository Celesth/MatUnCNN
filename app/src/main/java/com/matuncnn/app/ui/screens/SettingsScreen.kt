package com.matuncnn.app.ui.screens

import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.BugReport
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Code
import androidx.compose.material.icons.filled.Compress
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Folder
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Memory
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.PhotoLibrary
import androidx.compose.material.icons.filled.Terminal
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material3.Button
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ElevatedCard
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.ScrollableTabRow
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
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
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.matuncnn.app.BuildConfig
import com.matuncnn.app.data.AppSettings
import com.matuncnn.app.util.DebugLog
import com.matuncnn.app.util.DeviceInfo
import com.matuncnn.app.util.ModelPacks
import com.matuncnn.app.viewmodel.MainUiState
import com.matuncnn.app.viewmodel.MainViewModel
import kotlin.math.roundToInt

private data class SettingsTab(val title: String, val icon: ImageVector)

private val MAX_DIMENSIONS = listOf(0, 4096, 2048, 1024)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsScreen(viewModel: MainViewModel) {
    val state by viewModel.uiState.collectAsState()
    val settings = state.settings
    var tabIndex by remember { mutableIntStateOf(0) }
    val tabs = remember {
        listOf(
            SettingsTab("General", Icons.Filled.Tune),
            SettingsTab("Models", Icons.Filled.Download),
            SettingsTab("Processing", Icons.Filled.Memory),
            SettingsTab("Output", Icons.Filled.PhotoLibrary),
            SettingsTab("Advanced", Icons.Filled.Folder),
            SettingsTab("Debug", Icons.Filled.BugReport)
        )
    }

    Column(modifier = Modifier.fillMaxSize()) {
        Column(modifier = Modifier.padding(start = 20.dp, end = 20.dp, top = 16.dp, bottom = 4.dp)) {
            Text("Settings", style = MaterialTheme.typography.headlineLarge, fontWeight = FontWeight.Bold)
            Spacer(Modifier.height(2.dp))
            Text(
                "Configure models, processing, output and compression",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }

        ScrollableTabRow(
            selectedTabIndex = tabIndex,
            edgePadding = 12.dp,
            containerColor = MaterialTheme.colorScheme.background
        ) {
            tabs.forEachIndexed { index, tab ->
                Tab(
                    selected = tabIndex == index,
                    onClick = { tabIndex = index },
                    text = {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(tab.icon, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            Text(
                                tab.title,
                                fontWeight = if (tabIndex == index) FontWeight.Bold else FontWeight.Normal
                            )
                        }
                    }
                )
            }
        }

        when (tabIndex) {
            0 -> GeneralTab(settings, viewModel)
            1 -> ModelsTab(state, viewModel)
            2 -> ProcessingTab(settings, viewModel)
            3 -> OutputTab(settings, viewModel)
            4 -> AdvancedTab(settings, viewModel)
            else -> DebugTab()
        }
    }
}

// ─── Models Tab ─────────────────────────────────────────────────

@Composable
private fun ModelsTab(state: MainUiState, viewModel: MainViewModel) {
    val installedIds = state.installedModelPacks
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item(key = "models_manager") {
            SettingsCard(
                title = "Model library",
                subtitle = "${installedIds.size} of ${ModelPacks.ALL.size} packs installed",
                icon = Icons.Filled.Download
            ) {
                Text(
                    "Choose model packs to download. Only selected packs are fetched, installed packs stay on your device, and you can add more packs at any time.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(Modifier.height(12.dp))
                Button(
                    onClick = { viewModel.openModelManager() },
                    modifier = Modifier.fillMaxWidth(),
                    enabled = !state.isProcessing && !state.isDownloadingModels,
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Icon(Icons.Filled.Download, null, Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text("Manage models")
                }
                if (state.isProcessing) {
                    Spacer(Modifier.height(8.dp))
                    Text(
                        "Finish processing before downloading or managing models.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }

        item(key = "models_list_title") {
            Text(
                "Available packs",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold,
                modifier = Modifier.padding(horizontal = 4.dp)
            )
        }

        items(ModelPacks.ALL, key = { it.id }) { pack ->
            val installed = pack.id in installedIds
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(16.dp),
                color = MaterialTheme.colorScheme.surface,
                border = androidx.compose.foundation.BorderStroke(
                    1.dp,
                    MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f)
                )
            ) {
                Row(
                    modifier = Modifier.padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = if (installed) MaterialTheme.colorScheme.secondaryContainer
                        else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f),
                        modifier = Modifier.size(36.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = if (installed) Icons.Filled.Check else Icons.Filled.Download,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp),
                                tint = if (installed) MaterialTheme.colorScheme.onSecondaryContainer
                                else MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                    Spacer(Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(
                                pack.name,
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.SemiBold,
                                modifier = Modifier.weight(1f)
                            )
                            Spacer(Modifier.width(8.dp))
                            Text(
                                if (installed) "Installed" else "~${pack.sizeMb} MB",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.SemiBold,
                                color = if (installed) MaterialTheme.colorScheme.primary
                                else MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Spacer(Modifier.height(2.dp))
                        Text(
                            pack.description,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Spacer(Modifier.height(3.dp))
                        Text(
                            pack.category,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                }
            }
        }

        item(key = "models_spacer") { Spacer(Modifier.height(8.dp)) }
    }
}

// ─── General Tab ────────────────────────────────────────────────

@Composable
private fun GeneralTab(settings: AppSettings, viewModel: MainViewModel) {
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item(key = "general") {
            SettingsCard(
                title = "General",
                subtitle = "App behavior and interface",
                icon = Icons.Filled.Tune
            ) {
                SettingToggle(
                    label = "Keep screen on",
                    description = "Keep the display awake while processing",
                    checked = settings.keepScreen
                ) { viewModel.updateSettings(settings.copy(keepScreen = it)) }
                SectionDivider()
                SettingToggle(
                    label = "Preprocess to PNG",
                    description = "Convert input images to PNG before upscaling",
                    checked = settings.prePng
                ) { viewModel.updateSettings(settings.copy(prePng = it)) }
                SectionDivider()
                SettingToggle(
                    label = "Show command input",
                    description = "Edit the command template on the home screen",
                    checked = settings.showSearchView
                ) { viewModel.updateSettings(settings.copy(showSearchView = it)) }
                SectionDivider()
                SettingToggle(
                    label = "Show final command",
                    description = "Write the resolved command to the log",
                    checked = settings.showFinalCommand
                ) { viewModel.updateSettings(settings.copy(showFinalCommand = it)) }
                SectionDivider()
                SettingToggle(
                    label = "Use custom labels",
                    description = "Display custom model names when available",
                    checked = settings.useCustomLabel
                ) { viewModel.updateSettings(settings.copy(useCustomLabel = it)) }
            }
        }

        item(key = "tip") {
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.65f),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        Icons.Filled.Info,
                        contentDescription = null,
                        modifier = Modifier.size(20.dp),
                        tint = MaterialTheme.colorScheme.onSecondaryContainer
                    )
                    Spacer(Modifier.width(10.dp))
                    Text(
                        "Processing and output options each have their own tab above.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSecondaryContainer
                    )
                }
            }
        }

        item(key = "spacer") { Spacer(Modifier.height(8.dp)) }
    }
}

// ─── Processing Tab ─────────────────────────────────────────────

@Composable
private fun ProcessingTab(settings: AppSettings, viewModel: MainViewModel) {
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item(key = "processing") {
            SettingsCard(
                title = "Processing",
                subtitle = "Performance and memory controls",
                icon = Icons.Filled.Memory
            ) {
                SettingToggle(
                    label = "CPU mode",
                    description = "Run NCNN on CPU instead of GPU (more compatible, slower)",
                    checked = settings.useCPU
                ) { viewModel.updateSettings(settings.copy(useCPU = it)) }
                SectionDivider()
                TileSizeField(settings, viewModel)
                SectionDivider()
                OutlinedTextField(
                    value = settings.threadCount,
                    onValueChange = { viewModel.updateSettings(settings.copy(threadCount = it)) },
                    label = { Text("Thread count") },
                    supportingText = { Text("Load:Process:Save — for example 1:2:2") },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp)
                )
            }
        }

        item(key = "extra_args") {
            SettingsCard(
                title = "Custom Arguments",
                subtitle = "Appended to NCNN commands",
                icon = Icons.Filled.Terminal
            ) {
                OutlinedTextField(
                    value = settings.extraCommand,
                    onValueChange = { viewModel.updateSettings(settings.copy(extraCommand = it)) },
                    label = { Text("Extra command args") },
                    supportingText = { Text("One argument per line") },
                    modifier = Modifier.fillMaxWidth(),
                    minLines = 2,
                    maxLines = 4,
                    shape = RoundedCornerShape(12.dp)
                )
            }
        }

        item(key = "spacer") { Spacer(Modifier.height(8.dp)) }
    }
}

@Composable
private fun TileSizeField(settings: AppSettings, viewModel: MainViewModel) {
    var text by remember(settings.tileSize) {
        mutableStateOf(if (settings.tileSize <= 0) "" else settings.tileSize.toString())
    }
    OutlinedTextField(
        value = text,
        onValueChange = { raw ->
            val filtered = raw.filter { it.isDigit() }.take(5)
            text = filtered
            val value = filtered.toIntOrNull() ?: 0
            viewModel.updateSettings(settings.copy(tileSize = value))
        },
        label = { Text("Tile size") },
        supportingText = { Text("0 or empty = automatic. Smaller tiles use less memory.") },
        placeholder = { Text("Auto") },
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
        modifier = Modifier.fillMaxWidth(),
        singleLine = true,
        shape = RoundedCornerShape(12.dp)
    )
}

// ─── Output Tab ─────────────────────────────────────────────────

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun OutputTab(settings: AppSettings, viewModel: MainViewModel) {
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item(key = "output") {
            SettingsCard(
                title = "Output",
                subtitle = "Saving, naming and notifications",
                icon = Icons.Filled.PhotoLibrary
            ) {
                SettingToggle(
                    label = "Auto-save to gallery",
                    description = "Save the result automatically after processing",
                    checked = settings.autoSave
                ) { viewModel.updateSettings(settings.copy(autoSave = it)) }
                SectionDivider()
                SettingLabel("Save format")
                SettingDropdown(
                    listOf("PNG", "JPG", "WEBP", "BMP"),
                    settings.format.coerceIn(0, 3)
                ) { viewModel.updateSettings(settings.copy(format = it)) }
                Spacer(Modifier.height(12.dp))
                SettingLabel("Naming scheme")
                SettingDropdown(
                    listOf("Original name", "Timestamp", "Sequential"),
                    settings.name.coerceIn(0, 2)
                ) { viewModel.updateSettings(settings.copy(name = it)) }
                Spacer(Modifier.height(12.dp))
                SettingLabel("Notification mode")
                SettingDropdown(
                    listOf("Silent", "Result only", "Detailed", "Auto dismiss"),
                    settings.notify.coerceIn(0, 3)
                ) { viewModel.updateSettings(settings.copy(notify = it)) }
                SectionDivider()
                OutlinedTextField(
                    value = settings.savePath,
                    onValueChange = { viewModel.updateSettings(settings.copy(savePath = it)) },
                    label = { Text("Save location") },
                    supportingText = { Text("Leave empty to use DCIM/MatUnCNN") },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp)
                )
            }
        }

        item(key = "compression") {
            SettingsCard(
                title = "Image Compression",
                subtitle = "Reduce the size of saved results",
                icon = Icons.Filled.Compress
            ) {
                SettingToggle(
                    label = "Auto-compress output",
                    description = "Re-encode the upscaled image after processing",
                    checked = settings.compressOutput
                ) { viewModel.updateSettings(settings.copy(compressOutput = it)) }
                SectionDivider()
                SettingLabel("Compression format")
                Spacer(Modifier.height(6.dp))
                val formats = listOf("JPEG", "WebP")
                SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                    formats.forEachIndexed { index, label ->
                        SegmentedButton(
                            selected = settings.compressionFormat.coerceIn(0, 1) == index,
                            onClick = { viewModel.updateSettings(settings.copy(compressionFormat = index)) },
                            shape = SegmentedButtonDefaults.itemShape(index = index, count = formats.size),
                            label = { Text(label) }
                        )
                    }
                }
                Spacer(Modifier.height(6.dp))
                Text(
                    if (settings.compressionFormat == 1) {
                        "WebP keeps transparency and usually produces smaller files."
                    } else {
                        "JPEG produces small files but discards transparency."
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(Modifier.height(14.dp))
                QualitySlider(settings, viewModel)
                Spacer(Modifier.height(12.dp))
                SettingLabel("Maximum dimension")
                Spacer(Modifier.height(4.dp))
                SettingDropdown(
                    listOf("Original size", "4096 px", "2048 px", "1024 px"),
                    maxDimensionIndex(settings.compressionMaxDimension)
                ) { index ->
                    viewModel.updateSettings(settings.copy(compressionMaxDimension = MAX_DIMENSIONS[index]))
                }
                Spacer(Modifier.height(8.dp))
                Text(
                    "The Compress button on the result preview uses these settings too.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        item(key = "spacer") { Spacer(Modifier.height(8.dp)) }
    }
}

@Composable
private fun QualitySlider(settings: AppSettings, viewModel: MainViewModel) {
    var sliderValue by remember(settings.compressionQuality) {
        mutableFloatStateOf(settings.compressionQuality.coerceIn(40, 100) / 100f)
    }
    Row(verticalAlignment = Alignment.CenterVertically) {
        SettingLabel("Quality", modifier = Modifier.weight(1f))
        Text(
            "${(sliderValue * 100).roundToInt()}%",
            style = MaterialTheme.typography.labelLarge,
            fontWeight = FontWeight.SemiBold,
            color = MaterialTheme.colorScheme.primary
        )
    }
    Slider(
        value = sliderValue,
        onValueChange = { sliderValue = it },
        onValueChangeFinished = {
            val quality = (sliderValue * 100).roundToInt().coerceIn(40, 100)
            viewModel.updateSettings(settings.copy(compressionQuality = quality))
        },
        valueRange = 0.4f..1f,
        steps = 11,
        modifier = Modifier.fillMaxWidth()
    )
}

// ─── Advanced Tab ───────────────────────────────────────────────

@Composable
private fun AdvancedTab(settings: AppSettings, viewModel: MainViewModel) {
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item(key = "paths") {
            SettingsCard(
                title = "Paths",
                subtitle = "Custom model locations",
                icon = Icons.Filled.Folder
            ) {
                OutlinedTextField(
                    value = settings.extraPath,
                    onValueChange = { viewModel.updateSettings(settings.copy(extraPath = it)) },
                    label = { Text("Custom model path") },
                    supportingText = { Text("Folder containing extra model directories") },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp)
                )
            }
        }

        item(key = "commands") {
            SettingsCard(
                title = "Commands",
                subtitle = "Model preset definitions",
                icon = Icons.Filled.Terminal
            ) {
                OutlinedTextField(
                    value = settings.defaultCommand,
                    onValueChange = { viewModel.updateSettings(settings.copy(defaultCommand = it)) },
                    label = { Text("Default command") },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp)
                )
                Spacer(Modifier.height(10.dp))
                OutlinedTextField(
                    value = settings.classicalFilters,
                    onValueChange = { viewModel.updateSettings(settings.copy(classicalFilters = it)) },
                    label = { Text("Classical interpolation filters") },
                    supportingText = { Text("Comma-separated, e.g. nearest,bilinear") },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp)
                )
                Spacer(Modifier.height(10.dp))
                OutlinedTextField(
                    value = settings.magickFilters,
                    onValueChange = { viewModel.updateSettings(settings.copy(magickFilters = it)) },
                    label = { Text("Magick filters") },
                    supportingText = { Text("Comma-separated, e.g. Lanczos,Mitchell") },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp)
                )
            }
        }

        item(key = "about") { AboutCard() }
        item(key = "spacer") { Spacer(Modifier.height(8.dp)) }
    }
}

@Composable
private fun AboutCard() {
    val ctx = LocalContext.current
    SettingsCard(
        title = "About",
        subtitle = "MatUnCNN v${BuildConfig.VERSION_NAME}",
        icon = Icons.Filled.Info
    ) {
        Text(
            "AI image upscaling with ncnn and Vulkan GPU acceleration.",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Spacer(Modifier.height(4.dp))
        Text(
            "by Celesth · v${BuildConfig.VERSION_NAME}",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Spacer(Modifier.height(12.dp))
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            Button(
                onClick = { openUrl(ctx, "https://gitlab.com/celesth") },
                modifier = Modifier.weight(1f),
                shape = RoundedCornerShape(12.dp)
            ) {
                Icon(Icons.Filled.Person, null, Modifier.size(16.dp))
                Spacer(Modifier.width(6.dp))
                Text("Profile")
            }
            OutlinedButton(
                onClick = { openUrl(ctx, "https://gitlab.com/celesth/matuncnn") },
                modifier = Modifier.weight(1f),
                shape = RoundedCornerShape(12.dp)
            ) {
                Icon(Icons.Filled.Code, null, Modifier.size(16.dp))
                Spacer(Modifier.width(6.dp))
                Text("Repo")
            }
        }
    }
}

private fun openUrl(context: Context, url: String) {
    try {
        context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url)))
    } catch (_: Exception) {
        // Ignore activities that cannot handle the link.
    }
}

// ─── Debug Tab ──────────────────────────────────────────────────

@Composable
private fun DebugTab() {
    val context = LocalContext.current
    val logs = DebugLog.logs
    val clipboard = LocalClipboardManager.current

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item(key = "debug_log") {
            SettingsCard(
                title = "Debug Log",
                subtitle = "${logs.size} entries",
                icon = Icons.Filled.BugReport
            ) {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    Button(
                        onClick = { clipboard.setText(AnnotatedString(DebugLog.dump())) },
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Icon(Icons.Filled.ContentCopy, null, Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Copy")
                    }
                    OutlinedButton(
                        onClick = { context.getExternalFilesDir(null)?.let { DebugLog.saveTo(it) } },
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Icon(Icons.Filled.Download, null, Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Save")
                    }
                }
                Spacer(Modifier.height(12.dp))
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(360.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f))
                        .padding(10.dp)
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .verticalScroll(rememberScrollState())
                            .horizontalScroll(rememberScrollState())
                    ) {
                        if (logs.isEmpty()) {
                            Text(
                                "No log entries yet.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        } else {
                            logs.forEach { entry ->
                                Text(
                                    entry,
                                    style = MaterialTheme.typography.bodySmall.copy(fontFamily = FontFamily.Monospace),
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.padding(vertical = 1.dp)
                                )
                            }
                        }
                    }
                }
            }
        }

        item(key = "device") {
            val info = remember { DeviceInfo.getInfo(context) }
            SettingsCard(
                title = "Device",
                subtitle = "System information",
                icon = Icons.Filled.Info
            ) {
                Text(
                    info,
                    style = MaterialTheme.typography.bodySmall.copy(fontFamily = FontFamily.Monospace),
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        item(key = "spacer") { Spacer(Modifier.height(8.dp)) }
    }
}

// ─── Shared Components ──────────────────────────────────────────

@Composable
private fun SettingsCard(
    title: String,
    subtitle: String? = null,
    icon: ImageVector,
    content: @Composable ColumnScope.() -> Unit
) {
    ElevatedCard(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.elevatedCardColors(containerColor = MaterialTheme.colorScheme.surface)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = MaterialTheme.colorScheme.primaryContainer,
                    modifier = Modifier.size(40.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            icon,
                            contentDescription = null,
                            modifier = Modifier.size(20.dp),
                            tint = MaterialTheme.colorScheme.onPrimaryContainer
                        )
                    }
                }
                Spacer(Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                    if (!subtitle.isNullOrBlank()) {
                        Text(
                            subtitle,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
            Spacer(Modifier.height(12.dp))
            content()
        }
    }
}

@Composable
private fun SectionDivider() {
    HorizontalDivider(
        modifier = Modifier.padding(vertical = 8.dp),
        color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)
    )
}

@Composable
private fun SettingLabel(text: String, modifier: Modifier = Modifier) {
    Text(
        text,
        style = MaterialTheme.typography.labelLarge,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = modifier
    )
}

@Composable
private fun SettingToggle(
    label: String,
    description: String,
    checked: Boolean,
    onChanged: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(label, style = MaterialTheme.typography.bodyLarge, fontWeight = FontWeight.Medium)
            Text(
                description,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        Spacer(Modifier.width(12.dp))
        Switch(checked = checked, onCheckedChange = onChanged)
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun SettingDropdown(options: List<String>, selectedIndex: Int, onSelected: (Int) -> Unit) {
    var expanded by remember { mutableStateOf(false) }
    ExposedDropdownMenuBox(expanded = expanded, onExpandedChange = { expanded = !expanded }) {
        OutlinedTextField(
            value = options.getOrElse(selectedIndex) { "" },
            onValueChange = {},
            readOnly = true,
            trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = expanded) },
            modifier = Modifier.fillMaxWidth().menuAnchor(),
            singleLine = true,
            shape = RoundedCornerShape(12.dp)
        )
        ExposedDropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
            options.forEachIndexed { index, option ->
                DropdownMenuItem(
                    text = { Text(option) },
                    onClick = {
                        onSelected(index)
                        expanded = false
                    },
                    leadingIcon = {
                        if (index == selectedIndex) {
                            Icon(Icons.Filled.Check, null, Modifier.size(18.dp))
                        } else {
                            Spacer(Modifier.size(18.dp))
                        }
                    }
                )
            }
        }
    }
}

private fun maxDimensionIndex(value: Int): Int {
    val index = MAX_DIMENSIONS.indexOf(value)
    return if (index >= 0) index else 0
}
