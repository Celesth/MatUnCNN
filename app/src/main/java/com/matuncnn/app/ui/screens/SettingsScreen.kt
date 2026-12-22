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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.BugReport
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.CloudDownload
import androidx.compose.material.icons.filled.Code
import androidx.compose.material.icons.filled.Compress
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Folder
import androidx.compose.material.icons.filled.Image
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Memory
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.PhotoLibrary
import androidx.compose.material.icons.filled.Terminal
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MenuAnchorType
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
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
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.matuncnn.app.BuildConfig
import com.matuncnn.app.data.AppSettings
import com.matuncnn.app.ui.components.GroupedCard
import com.matuncnn.app.ui.components.IosButton
import com.matuncnn.app.ui.components.IosButtonStyle
import com.matuncnn.app.ui.components.IosDivider
import com.matuncnn.app.ui.components.IosIconBadge
import com.matuncnn.app.ui.components.IosLargeTitle
import com.matuncnn.app.ui.components.IosPill
import com.matuncnn.app.ui.components.IosSectionHeader
import com.matuncnn.app.ui.components.IosSegmentedControl
import com.matuncnn.app.ui.components.IosTabPill
import com.matuncnn.app.ui.components.IosToggleRow
import com.matuncnn.app.ui.theme.IosPalette
import com.matuncnn.app.util.DebugLog
import com.matuncnn.app.util.DeviceInfo
import com.matuncnn.app.util.ModelPack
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

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        Column(modifier = Modifier.padding(start = 20.dp, end = 20.dp, top = 18.dp, bottom = 8.dp)) {
            IosLargeTitle(
                title = "Settings",
                subtitle = "Models, processing, output and compression"
            )
        }

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 4.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            tabs.forEachIndexed { index, tab ->
                IosTabPill(
                    title = tab.title,
                    icon = tab.icon,
                    selected = tabIndex == index,
                    onClick = { tabIndex = index }
                )
            }
        }
        Spacer(Modifier.height(6.dp))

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

// ─── Tab layout helpers ────────────────────────────────────────

@Composable
private fun SettingsSection(
    title: String,
    modifier: Modifier = Modifier,
    content: @Composable ColumnScope.() -> Unit
) {
    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        IosSectionHeader(title)
        content()
    }
}

@Composable
private fun CardHeader(
    icon: ImageVector,
    tint: androidx.compose.ui.graphics.Color,
    title: String,
    subtitle: String? = null
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        IosIconBadge(icon = icon, tint = tint, badgeSize = 36.dp, iconSize = 19.dp)
        Spacer(Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                title,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold
            )
            if (!subtitle.isNullOrBlank()) {
                Spacer(Modifier.height(1.dp))
                Text(
                    subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

@Composable
private fun RoundedField(
    value: String,
    onValueChange: (String) -> Unit,
    label: String,
    modifier: Modifier = Modifier,
    supportingText: String? = null,
    placeholder: String? = null,
    singleLine: Boolean = true,
    minLines: Int = 1,
    maxLines: Int = if (singleLine) 1 else 4,
    keyboardType: KeyboardType = KeyboardType.Text
) {
    val supporting: (@Composable () -> Unit)? = if (supportingText != null) {
        { Text(supportingText) }
    } else {
        null
    }
    val hint: (@Composable () -> Unit)? = if (placeholder != null) {
        { Text(placeholder) }
    } else {
        null
    }
    OutlinedTextField(
        value = value,
        onValueChange = onValueChange,
        label = { Text(label) },
        supportingText = supporting,
        placeholder = hint,
        keyboardOptions = KeyboardOptions(keyboardType = keyboardType),
        modifier = modifier.fillMaxWidth(),
        singleLine = singleLine,
        minLines = minLines,
        maxLines = maxLines,
        shape = RoundedCornerShape(14.dp)
    )
}

// ─── Models Tab ─────────────────────────────────────────────────

@Composable
private fun ModelsTab(state: MainUiState, viewModel: MainViewModel) {
    val installedIds = state.installedModelPacks
    var pendingRemove by remember { mutableStateOf<ModelPack?>(null) }

    Box(modifier = Modifier.fillMaxSize()) {
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 32.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            item(key = "models_storage") {
                SettingsSection("Storage") {
                    GroupedCard {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(16.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            IosIconBadge(
                                icon = Icons.Filled.Folder,
                                tint = IosPalette.orange,
                                badgeSize = 42.dp,
                                iconSize = 21.dp
                            )
                            Spacer(Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    "Models & runtime",
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.SemiBold
                                )
                                Text(
                                    "${installedIds.size} of ${ModelPacks.ALL.size} packs installed",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Spacer(Modifier.width(8.dp))
                            Column(horizontalAlignment = Alignment.End) {
                                Text(
                                    if (state.modelStorageBytes > 0L) {
                                        ModelPacks.formatSize(state.modelStorageBytes)
                                    } else {
                                        "Not installed"
                                    },
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.primary
                                )
                                Text(
                                    "on disk",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                        IosDivider(startIndent = 16.dp)
                        Column(modifier = Modifier.padding(14.dp)) {
                            IosButton(
                                text = "Manage models",
                                icon = Icons.Filled.Download,
                                onClick = { viewModel.openModelManager() },
                                enabled = !state.isProcessing && !state.isDownloadingModels,
                                style = IosButtonStyle.Tonal,
                                modifier = Modifier.fillMaxWidth(),
                                height = 46.dp
                            )
                            if (state.isProcessing) {
                                Spacer(Modifier.height(8.dp))
                                Text(
                                    "Finish processing before downloading or removing models.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }
            }

            item(key = "models_list") {
                SettingsSection("Model packs") {
                    GroupedCard {
                        ModelPacks.ALL.forEachIndexed { index, pack ->
                            ModelPackSettingsRow(
                                pack = pack,
                                installed = pack.id in installedIds,
                                installedSizeBytes = state.installedModelSizes[pack.id] ?: 0L,
                                canRemove = !state.isProcessing && !state.isDownloadingModels,
                                onRemove = { pendingRemove = pack }
                            )
                            if (index < ModelPacks.ALL.lastIndex) {
                                IosDivider(startIndent = 62.dp)
                            }
                        }
                    }
                }
            }

            item(key = "models_note") {
                Text(
                    "Removing a pack deletes its model files and frees the listed storage. The shared runtime (about ${ModelPacks.CORE_SIZE_MB} MB) stays installed so other models keep working, and packs can be downloaded again at any time.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(horizontal = 6.dp)
                )
            }
        }

        val removeTarget = pendingRemove
        if (removeTarget != null) {
            val sizeText = state.installedModelSizes[removeTarget.id]
                ?.takeIf { it > 0L }
                ?.let { ModelPacks.formatSize(it) }
                ?: "~${removeTarget.sizeMb} MB"
            AlertDialog(
                onDismissRequest = { pendingRemove = null },
                shape = RoundedCornerShape(24.dp),
                icon = {
                    IosIconBadge(
                        icon = Icons.Filled.Delete,
                        tint = IosPalette.red,
                        badgeSize = 40.dp,
                        iconSize = 20.dp
                    )
                },
                title = {
                    Text(
                        "Remove ${removeTarget.name}?",
                        style = MaterialTheme.typography.titleLarge,
                        textAlign = TextAlign.Center
                    )
                },
                text = {
                    Text(
                        "This frees about $sizeText on your device. Presets that need it stay hidden until you download the pack again.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center
                    )
                },
                confirmButton = {
                    TextButton(onClick = {
                        viewModel.uninstallModelPack(removeTarget.id)
                        pendingRemove = null
                    }) {
                        Text(
                            "Remove",
                            color = MaterialTheme.colorScheme.error,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                },
                dismissButton = {
                    TextButton(onClick = { pendingRemove = null }) {
                        Text("Cancel")
                    }
                }
            )
        }
    }
}

@Composable
private fun ModelPackSettingsRow(
    pack: ModelPack,
    installed: Boolean,
    installedSizeBytes: Long,
    canRemove: Boolean,
    onRemove: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(start = 16.dp, end = 6.dp, top = 12.dp, bottom = 12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        IosIconBadge(
            icon = if (installed) Icons.Filled.Check else Icons.Filled.CloudDownload,
            tint = if (installed) IosPalette.green else IosPalette.blue,
            badgeSize = 34.dp,
            iconSize = 18.dp
        )
        Spacer(Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    pack.name,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f, fill = false)
                )
                if (installed) {
                    Spacer(Modifier.width(6.dp))
                    IosPill(
                        text = "Installed",
                        container = IosPalette.green.copy(alpha = 0.16f),
                        content = IosPalette.green
                    )
                }
            }
            Spacer(Modifier.height(2.dp))
            Text(
                pack.description,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(Modifier.height(3.dp))
            Text(
                if (installed) {
                    "${pack.category} · ${ModelPacks.formatSize(installedSizeBytes)} on disk"
                } else {
                    "${pack.category} · ~${pack.sizeMb} MB download"
                },
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.Medium,
                color = if (installed) IosPalette.green else MaterialTheme.colorScheme.primary
            )
        }
        if (installed) {
            Spacer(Modifier.width(4.dp))
            TextButton(
                onClick = onRemove,
                enabled = canRemove,
                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp)
            ) {
                Icon(
                    Icons.Filled.Delete,
                    contentDescription = "Remove ${pack.name}",
                    modifier = Modifier.size(15.dp),
                    tint = MaterialTheme.colorScheme.error.copy(alpha = if (canRemove) 1f else 0.4f)
                )
                Spacer(Modifier.width(4.dp))
                Text(
                    "Remove",
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.error.copy(alpha = if (canRemove) 1f else 0.4f),
                    maxLines = 1
                )
            }
        }
    }
}

// ─── General Tab ────────────────────────────────────────────────

@Composable
private fun GeneralTab(settings: AppSettings, viewModel: MainViewModel) {
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 32.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item(key = "general") {
            SettingsSection("Interface") {
                GroupedCard {
                    IosToggleRow(
                        title = "Keep screen on",
                        subtitle = "Keep the display awake while processing",
                        checked = settings.keepScreen,
                        onCheckedChange = { viewModel.updateSettings(settings.copy(keepScreen = it)) },
                        icon = Icons.Filled.Tune,
                        iconTint = IosPalette.orange
                    )
                    IosDivider(startIndent = 58.dp)
                    IosToggleRow(
                        title = "Preprocess to PNG",
                        subtitle = "Convert input images to PNG before upscaling",
                        checked = settings.prePng,
                        onCheckedChange = { viewModel.updateSettings(settings.copy(prePng = it)) },
                        icon = Icons.Filled.Image,
                        iconTint = IosPalette.blue
                    )
                    IosDivider(startIndent = 58.dp)
                    IosToggleRow(
                        title = "Show command input",
                        subtitle = "Edit the command template on the home screen",
                        checked = settings.showSearchView,
                        onCheckedChange = { viewModel.updateSettings(settings.copy(showSearchView = it)) },
                        icon = Icons.Filled.Terminal,
                        iconTint = IosPalette.gray
                    )
                    IosDivider(startIndent = 58.dp)
                    IosToggleRow(
                        title = "Show final command",
                        subtitle = "Write the resolved command to the log",
                        checked = settings.showFinalCommand,
                        onCheckedChange = { viewModel.updateSettings(settings.copy(showFinalCommand = it)) },
                        icon = Icons.Filled.Code,
                        iconTint = IosPalette.indigo
                    )
                    IosDivider(startIndent = 58.dp)
                    IosToggleRow(
                        title = "Use custom labels",
                        subtitle = "Display custom model names when available",
                        checked = settings.useCustomLabel,
                        onCheckedChange = { viewModel.updateSettings(settings.copy(useCustomLabel = it)) },
                        icon = Icons.Filled.Person,
                        iconTint = IosPalette.purple
                    )
                }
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
                        "Models, processing, output and advanced options each have their own pill above.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSecondaryContainer
                    )
                }
            }
        }
    }
}

// ─── Processing Tab ─────────────────────────────────────────────

@Composable
private fun ProcessingTab(settings: AppSettings, viewModel: MainViewModel) {
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 32.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item(key = "processing") {
            SettingsSection("Performance") {
                GroupedCard {
                    IosToggleRow(
                        title = "CPU mode",
                        subtitle = "Run NCNN on CPU instead of GPU (more compatible, slower)",
                        checked = settings.useCPU,
                        onCheckedChange = { viewModel.updateSettings(settings.copy(useCPU = it)) },
                        icon = Icons.Filled.Memory,
                        iconTint = IosPalette.purple
                    )
                    IosDivider(startIndent = 16.dp)
                    Column(modifier = Modifier.padding(16.dp)) {
                        TileSizeField(settings, viewModel)
                    }
                    IosDivider(startIndent = 16.dp)
                    Column(modifier = Modifier.padding(16.dp)) {
                        RoundedField(
                            value = settings.threadCount,
                            onValueChange = { viewModel.updateSettings(settings.copy(threadCount = it)) },
                            label = "Thread count",
                            supportingText = "Load:Process:Save — for example 1:2:2"
                        )
                    }
                }
            }
        }

        item(key = "extra_args") {
            SettingsSection("Custom arguments") {
                GroupedCard {
                    CardHeader(
                        icon = Icons.Filled.Terminal,
                        tint = IosPalette.gray,
                        title = "Appended arguments",
                        subtitle = "Extra flags added to NCNN commands"
                    )
                    IosDivider(startIndent = 16.dp)
                    Column(modifier = Modifier.padding(16.dp)) {
                        RoundedField(
                            value = settings.extraCommand,
                            onValueChange = { viewModel.updateSettings(settings.copy(extraCommand = it)) },
                            label = "Extra command args",
                            supportingText = "One argument per line",
                            singleLine = false,
                            minLines = 2,
                            maxLines = 4
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun TileSizeField(settings: AppSettings, viewModel: MainViewModel) {
    var text by remember(settings.tileSize) {
        mutableStateOf(if (settings.tileSize <= 0) "" else settings.tileSize.toString())
    }
    RoundedField(
        value = text,
        onValueChange = { raw ->
            val filtered = raw.filter { it.isDigit() }.take(5)
            text = filtered
            val value = filtered.toIntOrNull() ?: 0
            viewModel.updateSettings(settings.copy(tileSize = value))
        },
        label = "Tile size",
        supportingText = "0 or empty = automatic. Smaller tiles use less memory.",
        placeholder = "Auto",
        keyboardType = KeyboardType.Number
    )
}

// ─── Output Tab ─────────────────────────────────────────────────

@Composable
private fun OutputTab(settings: AppSettings, viewModel: MainViewModel) {
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 32.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item(key = "output") {
            SettingsSection("Saving") {
                GroupedCard {
                    IosToggleRow(
                        title = "Auto-save to gallery",
                        subtitle = "Save the result automatically after processing",
                        checked = settings.autoSave,
                        onCheckedChange = { viewModel.updateSettings(settings.copy(autoSave = it)) },
                        icon = Icons.Filled.PhotoLibrary,
                        iconTint = IosPalette.blue
                    )
                    IosDivider(startIndent = 16.dp)
                    Column(modifier = Modifier.padding(16.dp)) {
                        SettingLabel("Save format")
                        Spacer(Modifier.height(6.dp))
                        SettingDropdown(
                            listOf("PNG", "JPG", "WEBP", "BMP"),
                            settings.format.coerceIn(0, 3)
                        ) { viewModel.updateSettings(settings.copy(format = it)) }
                        Spacer(Modifier.height(14.dp))
                        SettingLabel("Naming scheme")
                        Spacer(Modifier.height(6.dp))
                        SettingDropdown(
                            listOf("Original name", "Timestamp", "Sequential"),
                            settings.name.coerceIn(0, 2)
                        ) { viewModel.updateSettings(settings.copy(name = it)) }
                        Spacer(Modifier.height(14.dp))
                        SettingLabel("Notification mode")
                        Spacer(Modifier.height(6.dp))
                        SettingDropdown(
                            listOf("Silent", "Result only", "Detailed", "Auto dismiss"),
                            settings.notify.coerceIn(0, 3)
                        ) { viewModel.updateSettings(settings.copy(notify = it)) }
                        Spacer(Modifier.height(14.dp))
                        RoundedField(
                            value = settings.savePath,
                            onValueChange = { viewModel.updateSettings(settings.copy(savePath = it)) },
                            label = "Save location",
                            supportingText = "Leave empty to use DCIM/MatUnCNN"
                        )
                    }
                }
            }
        }

        item(key = "compression") {
            SettingsSection("Image compression") {
                GroupedCard {
                    IosToggleRow(
                        title = "Auto-compress output",
                        subtitle = "Re-encode the upscaled image after processing",
                        checked = settings.compressOutput,
                        onCheckedChange = { viewModel.updateSettings(settings.copy(compressOutput = it)) },
                        icon = Icons.Filled.Compress,
                        iconTint = IosPalette.orange
                    )
                    IosDivider(startIndent = 16.dp)
                    Column(modifier = Modifier.padding(16.dp)) {
                        SettingLabel("Compression format")
                        Spacer(Modifier.height(8.dp))
                        IosSegmentedControl(
                            options = listOf("JPEG", "WebP"),
                            selectedIndex = settings.compressionFormat.coerceIn(0, 1),
                            onSelected = { viewModel.updateSettings(settings.copy(compressionFormat = it)) }
                        )
                        Spacer(Modifier.height(8.dp))
                        Text(
                            if (settings.compressionFormat == 1) {
                                "WebP keeps transparency and usually produces smaller files."
                            } else {
                                "JPEG produces small files but discards transparency."
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Spacer(Modifier.height(16.dp))
                        QualitySlider(settings, viewModel)
                        Spacer(Modifier.height(14.dp))
                        SettingLabel("Maximum dimension")
                        Spacer(Modifier.height(6.dp))
                        SettingDropdown(
                            listOf("Original size", "4096 px", "2048 px", "1024 px"),
                            maxDimensionIndex(settings.compressionMaxDimension)
                        ) { index ->
                            viewModel.updateSettings(
                                settings.copy(compressionMaxDimension = MAX_DIMENSIONS[index])
                            )
                        }
                        Spacer(Modifier.height(10.dp))
                        Text(
                            "The Compress button on the result preview uses these settings too. Source metadata and transparency are re-applied when the chosen format supports them.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }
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
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 32.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item(key = "paths") {
            SettingsSection("Paths") {
                GroupedCard {
                    CardHeader(
                        icon = Icons.Filled.Folder,
                        tint = IosPalette.orange,
                        title = "Model locations",
                        subtitle = "Custom model directories"
                    )
                    IosDivider(startIndent = 16.dp)
                    Column(modifier = Modifier.padding(16.dp)) {
                        RoundedField(
                            value = settings.extraPath,
                            onValueChange = { viewModel.updateSettings(settings.copy(extraPath = it)) },
                            label = "Custom model path",
                            supportingText = "Folder containing extra model directories"
                        )
                    }
                }
            }
        }

        item(key = "commands") {
            SettingsSection("Commands") {
                GroupedCard {
                    CardHeader(
                        icon = Icons.Filled.Terminal,
                        tint = IosPalette.indigo,
                        title = "Command presets",
                        subtitle = "Default commands and filter lists"
                    )
                    IosDivider(startIndent = 16.dp)
                    Column(modifier = Modifier.padding(16.dp)) {
                        RoundedField(
                            value = settings.defaultCommand,
                            onValueChange = { viewModel.updateSettings(settings.copy(defaultCommand = it)) },
                            label = "Default command"
                        )
                        Spacer(Modifier.height(12.dp))
                        RoundedField(
                            value = settings.classicalFilters,
                            onValueChange = { viewModel.updateSettings(settings.copy(classicalFilters = it)) },
                            label = "Classical interpolation filters",
                            supportingText = "Comma-separated, e.g. nearest,bilinear"
                        )
                        Spacer(Modifier.height(12.dp))
                        RoundedField(
                            value = settings.magickFilters,
                            onValueChange = { viewModel.updateSettings(settings.copy(magickFilters = it)) },
                            label = "Magick filters",
                            supportingText = "Comma-separated, e.g. Lanczos,Mitchell"
                        )
                    }
                }
            }
        }

        item(key = "about") {
            SettingsSection("About") {
                AboutCard()
            }
        }
    }
}

@Composable
private fun AboutCard() {
    val ctx = LocalContext.current
    GroupedCard {
        CardHeader(
            icon = Icons.Filled.Info,
            tint = IosPalette.blue,
            title = "MatUnCNN v${BuildConfig.VERSION_NAME}",
            subtitle = "AI image upscaling with ncnn and Vulkan"
        )
        IosDivider(startIndent = 16.dp)
        Column(modifier = Modifier.padding(16.dp)) {
            Text(
                "On-device upscaling with ncnn and Vulkan GPU acceleration, plus automatic model pack management.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(Modifier.height(4.dp))
            Text(
                "by Celesth · v${BuildConfig.VERSION_NAME}",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(Modifier.height(14.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                IosButton(
                    text = "Profile",
                    icon = Icons.Filled.Person,
                    onClick = { openUrl(ctx, "https://gitlab.com/celesth") },
                    style = IosButtonStyle.Tonal,
                    modifier = Modifier.weight(1f),
                    height = 46.dp
                )
                IosButton(
                    text = "Repo",
                    icon = Icons.Filled.Code,
                    onClick = { openUrl(ctx, "https://gitlab.com/celesth/matuncnn") },
                    style = IosButtonStyle.Outline,
                    modifier = Modifier.weight(1f),
                    height = 46.dp
                )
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
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 32.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item(key = "debug_log") {
            SettingsSection("Diagnostics") {
                GroupedCard {
                    CardHeader(
                        icon = Icons.Filled.BugReport,
                        tint = IosPalette.orange,
                        title = "Debug Log",
                        subtitle = "${logs.size} entries"
                    )
                    IosDivider(startIndent = 16.dp)
                    Column(modifier = Modifier.padding(14.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            IosButton(
                                text = "Copy",
                                icon = Icons.Filled.ContentCopy,
                                onClick = { clipboard.setText(AnnotatedString(DebugLog.dump())) },
                                style = IosButtonStyle.Tonal,
                                modifier = Modifier.weight(1f),
                                height = 44.dp
                            )
                            IosButton(
                                text = "Save",
                                icon = Icons.Filled.Download,
                                onClick = { context.getExternalFilesDir(null)?.let { DebugLog.saveTo(it) } },
                                style = IosButtonStyle.Outline,
                                modifier = Modifier.weight(1f),
                                height = 44.dp
                            )
                        }
                        Spacer(Modifier.height(12.dp))
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(340.dp)
                                .clip(RoundedCornerShape(14.dp))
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
                                            style = MaterialTheme.typography.bodySmall.copy(
                                                fontFamily = FontFamily.Monospace
                                            ),
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            modifier = Modifier.padding(vertical = 1.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        item(key = "device") {
            val info = remember { DeviceInfo.getInfo(context) }
            SettingsSection("Device") {
                GroupedCard {
                    CardHeader(
                        icon = Icons.Filled.Info,
                        tint = IosPalette.gray,
                        title = "System information",
                        subtitle = "Build and device details"
                    )
                    IosDivider(startIndent = 16.dp)
                    Text(
                        info,
                        style = MaterialTheme.typography.bodySmall.copy(fontFamily = FontFamily.Monospace),
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(16.dp)
                    )
                }
            }
        }
    }
}

// ─── Shared field helpers ──────────────────────────────────────

@Composable
private fun SettingLabel(text: String, modifier: Modifier = Modifier) {
    Text(
        text,
        style = MaterialTheme.typography.labelLarge,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = modifier
    )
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
            modifier = Modifier
                .fillMaxWidth()
                .menuAnchor(MenuAnchorType.PrimaryNotEditable),
            singleLine = true,
            shape = RoundedCornerShape(14.dp)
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
