package com.matuncnn.app.ui.screens

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.CloudDownload
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.matuncnn.app.ui.components.GroupedCard
import com.matuncnn.app.ui.components.IosButton
import com.matuncnn.app.ui.components.IosButtonStyle
import com.matuncnn.app.ui.components.IosDivider
import com.matuncnn.app.ui.components.IosIconBadge
import com.matuncnn.app.ui.components.IosLargeTitle
import com.matuncnn.app.ui.components.IosPill
import com.matuncnn.app.ui.components.IosSectionHeader
import com.matuncnn.app.ui.theme.IosPalette
import com.matuncnn.app.util.DownloadProgress
import com.matuncnn.app.util.ModelPack
import com.matuncnn.app.util.ModelPacks

@Composable
fun DownloadScreen(
    progress: DownloadProgress,
    isInitial: Boolean,
    isDownloading: Boolean,
    selectedPackIds: Set<String>,
    installedPackIds: Set<String>,
    installedPackSizes: Map<String, Long>,
    storageUsedBytes: Long,
    canCancel: Boolean,
    onTogglePack: (String) -> Unit,
    onSelectRecommended: () -> Unit,
    onClearSelection: () -> Unit,
    onStartDownload: () -> Unit,
    onRetry: () -> Unit,
    onResetError: () -> Unit,
    onCancel: () -> Unit,
    onRemovePack: (String) -> Unit
) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        when {
            isDownloading -> DownloadProgressContent(
                progress = progress,
                isInitial = isInitial
            )

            progress.error.isNotBlank() -> DownloadErrorContent(
                error = progress.error,
                canCancel = canCancel,
                onRetry = onRetry,
                onChangeSelection = onResetError,
                onCancel = onCancel
            )

            else -> ModelSelectionContent(
                isInitial = isInitial,
                selectedPackIds = selectedPackIds,
                installedPackIds = installedPackIds,
                installedPackSizes = installedPackSizes,
                storageUsedBytes = storageUsedBytes,
                canCancel = canCancel,
                onTogglePack = onTogglePack,
                onSelectRecommended = onSelectRecommended,
                onClearSelection = onClearSelection,
                onStartDownload = onStartDownload,
                onCancel = onCancel,
                onRemovePack = onRemovePack
            )
        }
    }
}

// ─── Model Selection ────────────────────────────────────────────

@Composable
private fun ModelSelectionContent(
    isInitial: Boolean,
    selectedPackIds: Set<String>,
    installedPackIds: Set<String>,
    installedPackSizes: Map<String, Long>,
    storageUsedBytes: Long,
    canCancel: Boolean,
    onTogglePack: (String) -> Unit,
    onSelectRecommended: () -> Unit,
    onClearSelection: () -> Unit,
    onStartDownload: () -> Unit,
    onCancel: () -> Unit,
    onRemovePack: (String) -> Unit
) {
    val selectedPacks = ModelPacks.ALL.filter {
        it.id in selectedPackIds && it.id !in installedPackIds
    }
    val estimatedMb = selectedPacks.sumOf { it.sizeMb } +
        (if (isInitial && installedPackIds.isEmpty()) ModelPacks.CORE_SIZE_MB else 0)
    val installedBytes = installedPackIds.sumOf { installedPackSizes[it] ?: 0L }
    val allInstalled = installedPackIds.size >= ModelPacks.ALL.size
    var pendingRemove by remember { mutableStateOf<ModelPack?>(null) }

    Column(modifier = Modifier.fillMaxSize()) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 20.dp, end = 20.dp, top = 18.dp, bottom = 10.dp)
        ) {
            IosLargeTitle(
                title = if (isInitial) "Choose Models" else "Model Library",
                subtitle = if (isInitial) {
                    "Pick the model packs to download on-device. Only your selection is fetched."
                } else {
                    "Download new packs or remove installed ones to free up storage."
                },
                trailing = {
                    if (installedPackIds.isNotEmpty()) {
                        IosPill(
                            text = "${installedPackIds.size} installed",
                            icon = Icons.Filled.Check,
                            container = MaterialTheme.colorScheme.secondaryContainer,
                            content = MaterialTheme.colorScheme.onSecondaryContainer
                        )
                    }
                }
            )
            Spacer(Modifier.height(12.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        "On-device storage",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text(
                        if (storageUsedBytes > 0L) ModelPacks.formatSize(storageUsedBytes)
                        else "Not installed yet",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold
                    )
                }
                TextButton(
                    onClick = onSelectRecommended,
                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp)
                ) {
                    Text("Recommended")
                }
                TextButton(
                    onClick = onClearSelection,
                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp)
                ) {
                    Text("Clear")
                }
            }
        }

        LazyColumn(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 4.dp, bottom = 12.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item(key = "packs_header") {
                IosSectionHeader("Model packs")
            }

            item(key = "packs_card") {
                GroupedCard {
                    ModelPacks.ALL.forEachIndexed { index, pack ->
                        val installed = pack.id in installedPackIds
                        val selected = !installed && pack.id in selectedPackIds
                        ModelPackRow(
                            pack = pack,
                            installed = installed,
                            selected = selected,
                            installedSizeBytes = installedPackSizes[pack.id] ?: 0L,
                            onToggle = { onTogglePack(pack.id) },
                            onRemove = { pendingRemove = pack }
                        )
                        if (index < ModelPacks.ALL.lastIndex) {
                            IosDivider(startIndent = 60.dp)
                        }
                    }
                }
            }

            item(key = "core_note") {
                Text(
                    "Runtime files (~${ModelPacks.CORE_SIZE_MB} MB) are shared by every model and are installed automatically with your first pack.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                )
            }

            if (installedBytes > 0L) {
                item(key = "installed_note") {
                    Text(
                        "Installed packs use ${ModelPacks.formatSize(installedBytes)}. Removing a pack keeps the shared runtime and your other models.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(horizontal = 6.dp)
                    )
                }
            }
        }

        Surface(
            color = MaterialTheme.colorScheme.surface,
            shadowElevation = 10.dp,
            shape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp),
            border = BorderStroke(0.5.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f))
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 20.dp, end = 20.dp, top = 14.dp, bottom = 14.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            when {
                                allInstalled -> "All packs installed"
                                selectedPacks.isEmpty() -> "No new packs selected"
                                else -> "${selectedPacks.size} pack${if (selectedPacks.size == 1) "" else "s"} selected"
                            },
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.SemiBold
                        )
                        Text(
                            when {
                                allInstalled -> "Everything is available offline"
                                selectedPacks.isEmpty() -> "Select packs above to expand your library"
                                else -> "Estimated download ~$estimatedMb MB"
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    if (canCancel) {
                        TextButton(onClick = onCancel) {
                            Text("Cancel")
                        }
                    }
                }
                Spacer(Modifier.height(10.dp))
                IosButton(
                    text = if (isInitial) "Download & Continue" else "Download Selected",
                    icon = Icons.Filled.Download,
                    onClick = onStartDownload,
                    enabled = selectedPacks.isNotEmpty(),
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }
    }

    val removeTarget = pendingRemove
    if (removeTarget != null) {
        val sizeText = installedPackSizes[removeTarget.id]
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
                    "This frees about $sizeText on your device. You can download the pack again later; presets that need it stay hidden until then.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    onRemovePack(removeTarget.id)
                    pendingRemove = null
                }) {
                    Text("Remove", color = MaterialTheme.colorScheme.error, fontWeight = FontWeight.SemiBold)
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

@Composable
private fun ModelPackRow(
    pack: ModelPack,
    installed: Boolean,
    selected: Boolean,
    installedSizeBytes: Long,
    onToggle: () -> Unit,
    onRemove: () -> Unit
) {
    val badgeTint = when {
        installed -> IosPalette.green
        selected -> IosPalette.blue
        else -> IosPalette.gray
    }
    val badgeIcon = when {
        installed -> Icons.Filled.Check
        selected -> Icons.Filled.CheckCircle
        else -> Icons.Filled.CloudDownload
    }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(enabled = !installed, onClick = onToggle)
            .padding(start = 14.dp, end = 8.dp, top = 12.dp, bottom = 12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        IosIconBadge(
            icon = badgeIcon,
            tint = badgeTint,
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
                } else if (pack.recommended) {
                    Spacer(Modifier.width(6.dp))
                    IosPill(
                        text = "Recommended",
                        container = MaterialTheme.colorScheme.tertiaryContainer,
                        content = MaterialTheme.colorScheme.onTertiaryContainer
                    )
                }
            }
            Spacer(Modifier.height(2.dp))
            Text(
                pack.description,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(Modifier.height(4.dp))
            Text(
                if (installed) {
                    "${pack.category} · ${ModelPacks.formatSize(installedSizeBytes)} on disk"
                } else {
                    "${pack.category} · ~${pack.sizeMb} MB"
                },
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.primary,
                fontWeight = FontWeight.Medium
            )
        }

        Spacer(Modifier.width(6.dp))
        if (installed) {
            TextButton(
                onClick = onRemove,
                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp)
            ) {
                Icon(
                    Icons.Filled.Delete,
                    contentDescription = null,
                    modifier = Modifier.size(16.dp),
                    tint = MaterialTheme.colorScheme.error
                )
                Spacer(Modifier.width(4.dp))
                Text(
                    "Remove",
                    color = MaterialTheme.colorScheme.error,
                    style = MaterialTheme.typography.labelLarge,
                    maxLines = 1
                )
            }
        } else {
            Checkbox(
                checked = selected,
                onCheckedChange = { onToggle() }
            )
        }
    }
}

// ─── Download Progress ──────────────────────────────────────────

@Composable
private fun DownloadProgressContent(
    progress: DownloadProgress,
    isInitial: Boolean
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Surface(
            shape = CircleShape,
            color = MaterialTheme.colorScheme.primaryContainer,
            modifier = Modifier.size(88.dp)
        ) {
            Box(contentAlignment = Alignment.Center) {
                Icon(
                    imageVector = Icons.Filled.CloudDownload,
                    contentDescription = null,
                    modifier = Modifier.size(42.dp),
                    tint = MaterialTheme.colorScheme.onPrimaryContainer
                )
            }
        }
        Spacer(Modifier.height(20.dp))

        Text(
            if (isInitial) "Setting Up MatUnCNN" else "Downloading Models",
            style = MaterialTheme.typography.headlineSmall,
            fontWeight = FontWeight.Bold,
            textAlign = TextAlign.Center
        )
        Spacer(Modifier.height(6.dp))
        Text(
            progress.message.ifBlank { "Downloading..." },
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center
        )
        Spacer(Modifier.height(24.dp))

        GroupedCard(modifier = Modifier.fillMaxWidth()) {
            Column(modifier = Modifier.padding(20.dp)) {
                val hasTotal = progress.totalBytes > 0
                if (hasTotal) {
                    val animatedProgress by animateFloatAsState(
                        targetValue = (progress.bytesDownloaded.toFloat() / progress.totalBytes).coerceIn(0f, 1f),
                        label = "download_progress"
                    )
                    LinearProgressIndicator(
                        progress = { animatedProgress },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(8.dp)
                            .clip(RoundedCornerShape(4.dp))
                    )
                } else {
                    LinearProgressIndicator(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(8.dp)
                            .clip(RoundedCornerShape(4.dp))
                    )
                }

                if (hasTotal) {
                    Spacer(Modifier.height(16.dp))
                    Text(
                        "${(progress.bytesDownloaded * 100 / progress.totalBytes).toInt()}%",
                        style = MaterialTheme.typography.headlineMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.fillMaxWidth(),
                        textAlign = TextAlign.Center
                    )
                    Spacer(Modifier.height(6.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            formatBytes(progress.bytesDownloaded),
                            style = MaterialTheme.typography.bodySmall,
                            fontWeight = FontWeight.Medium
                        )
                        Text(
                            formatBytes(progress.totalBytes),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                val isExtracting = progress.message.startsWith("Extracting")
                if (isExtracting) {
                    Spacer(Modifier.height(10.dp))
                    Text(
                        progress.message,
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.SemiBold,
                        modifier = Modifier.fillMaxWidth(),
                        textAlign = TextAlign.Center,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }
            }
        }

        Spacer(Modifier.height(16.dp))
        Text(
            "Only the selected model packs are downloaded from GitLab Releases. Installed packs stay on your device.",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center
        )
    }
}

// ─── Error ──────────────────────────────────────────────────────

@Composable
private fun DownloadErrorContent(
    error: String,
    canCancel: Boolean,
    onRetry: () -> Unit,
    onChangeSelection: () -> Unit,
    onCancel: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        IosIconBadge(
            icon = Icons.Filled.ErrorOutline,
            tint = MaterialTheme.colorScheme.error,
            badgeSize = 64.dp,
            iconSize = 32.dp
        )
        Spacer(Modifier.height(18.dp))
        Text(
            "Download Failed",
            style = MaterialTheme.typography.headlineSmall,
            fontWeight = FontWeight.Bold
        )
        Spacer(Modifier.height(8.dp))
        Text(
            error,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center
        )
        Spacer(Modifier.height(24.dp))
        IosButton(
            text = "Try Again",
            icon = Icons.Filled.Refresh,
            onClick = onRetry,
            modifier = Modifier.fillMaxWidth()
        )
        Spacer(Modifier.height(10.dp))
        IosButton(
            text = "Change Selection",
            onClick = onChangeSelection,
            style = IosButtonStyle.Outline,
            modifier = Modifier.fillMaxWidth()
        )
        if (canCancel) {
            Spacer(Modifier.height(4.dp))
            TextButton(onClick = onCancel) {
                Text("Cancel")
            }
        }
    }
}

private fun formatBytes(bytes: Long): String {
    return when {
        bytes < 1024 -> "$bytes B"
        bytes < 1024 * 1024 -> "${bytes / 1024} KB"
        else -> "%.1f MB".format(bytes.toDouble() / (1024 * 1024))
    }
}
