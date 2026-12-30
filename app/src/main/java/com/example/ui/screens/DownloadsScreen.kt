package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.Description
import androidx.compose.material.icons.outlined.Download
import androidx.compose.material.icons.outlined.FolderOpen
import androidx.compose.material.icons.outlined.Image
import androidx.compose.material.icons.outlined.Movie
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.DownloadItem
import com.example.data.DownloadStatus
import com.example.data.UrlUtils
import com.example.data.UserSettings
import com.example.ui.components.ThemeToggleButton
import com.example.ui.components.pressScale
import com.example.ui.i18n.tr

@Composable
fun DownloadsScreen(
    settings: UserSettings,
    downloads: List<DownloadItem>,
    availableStorageBytes: Long,
    onBack: () -> Unit,
    onToggleTheme: () -> Unit,
    onRefresh: () -> Unit,
    onOpenDownload: (DownloadItem) -> Unit,
    onRemoveDownload: (Long) -> Unit,
    onOpenDownloadsFolder: () -> Unit = {},
    isApkDownload: (DownloadItem) -> Boolean = { it.fileName.endsWith(".apk", ignoreCase = true) }
) {
    BackHandler { onBack() }

    LaunchedEffect(Unit) { onRefresh() }

    val active = remember(downloads) {
        downloads.filter {
            it.status == DownloadStatus.RUNNING ||
                it.status == DownloadStatus.PENDING ||
                it.status == DownloadStatus.PAUSED
        }
    }
    val completed = remember(downloads) {
        downloads.filter { it.status == DownloadStatus.SUCCESSFUL || it.status == DownloadStatus.FAILED }
    }

    val screenTones = com.example.ui.theme.rememberVelaScreenTones()
    val screenBg = screenTones.screenBackground
    val cardColor = screenTones.cardBackground

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(screenBg)
            .statusBarsPadding()
    ) {
        // Header
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            val backInteraction = remember { MutableInteractionSource() }
            IconButton(
                onClick = onBack,
                interactionSource = backInteraction,
                modifier = Modifier.pressScale(backInteraction, 0.90f)
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                    contentDescription = tr("Voltar", "Back"),
                    tint = MaterialTheme.colorScheme.onSurface
                )
            }
            Text(
                text = tr("Downloads", "Downloads"),
                style = MaterialTheme.typography.headlineMedium.copy(fontWeight = FontWeight.Bold),
                color = MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.weight(1f)
            )
            val folderInteraction = remember { MutableInteractionSource() }
            IconButton(
                onClick = onOpenDownloadsFolder,
                interactionSource = folderInteraction,
                modifier = Modifier
                    .clip(CircleShape)
                    .pressScale(folderInteraction, 0.90f)
            ) {
                Icon(
                    imageVector = Icons.Outlined.FolderOpen,
                    contentDescription = tr("Abrir pasta Downloads", "Open Downloads folder"),
                    tint = MaterialTheme.colorScheme.onSurface
                )
            }
            Spacer(modifier = Modifier.width(4.dp))
            ThemeToggleButton(themeMode = settings.themeMode, onToggle = onToggleTheme)
            Spacer(modifier = Modifier.width(6.dp))
        }

        LazyColumn(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth(),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            if (downloads.isEmpty()) {
                item {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 84.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Download,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.outline,
                            modifier = Modifier.size(48.dp)
                        )
                        Spacer(modifier = Modifier.height(14.dp))
                        Text(
                            text = tr("Nenhum download ainda", "No downloads yet"),
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = tr("Arquivos baixados pelo navegador aparecerão aqui em tempo real.", "Files downloaded in the browser will appear here in real time."),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.outline
                        )
                    }
                }
            } else {
                if (active.isNotEmpty()) {
                    item {
                        Text(
                            text = tr("Em andamento", "In progress"),
                            style = MaterialTheme.typography.titleSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(horizontal = 4.dp)
                        )
                        Spacer(modifier = Modifier.height(10.dp))
                        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                            active.forEach { item ->
                                ActiveDownloadCard(
                                    item = item,
                                    onCancel = { onRemoveDownload(item.id) }
                                )
                            }
                        }
                    }
                }

                if (completed.isNotEmpty()) {
                    item {
                        Text(
                            text = tr("Concluídos", "Completed"),
                            style = MaterialTheme.typography.titleSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(horizontal = 4.dp)
                        )
                        Spacer(modifier = Modifier.height(10.dp))
                        Surface(
                            shape = RoundedCornerShape(24.dp),
                            color = cardColor,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.padding(vertical = 6.dp)) {
                                completed.forEach { item ->
                                    CompletedDownloadRow(
                                        item = item,
                                        isApk = isApkDownload(item),
                                        onOpen = { onOpenDownload(item) },
                                        onRemove = { onRemoveDownload(item.id) }
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        // Bottom real free storage bar
        Surface(
            color = cardColor,
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                modifier = Modifier
                    .navigationBarsPadding()
                    .fillMaxWidth()
                    .padding(horizontal = 18.dp, vertical = 14.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = if (availableStorageBytes > 0) {
                        tr("Armazenamento livre: ${UrlUtils.formatBytes(availableStorageBytes)}", "Free storage: ${UrlUtils.formatBytes(availableStorageBytes)}")
                    } else {
                        tr("Armazenamento local", "Local storage")
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.weight(1f)
                )
                Text(
                    text = tr("Pasta: Downloads/Vela", "Folder: Downloads/Vela"),
                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                    color = MaterialTheme.colorScheme.secondary
                )
            }
        }
    }
}

@Composable
private fun ActiveDownloadCard(
    item: DownloadItem,
    onCancel: () -> Unit
) {
    val progress = if (item.totalBytes > 0) {
        (item.bytesDownloaded.toFloat() / item.totalBytes.toFloat()).coerceIn(0f, 1f)
    } else 0.12f

    val cardColor = com.example.ui.theme.rememberVelaScreenTones().cardBackground
    Surface(
        shape = RoundedCornerShape(24.dp),
        color = cardColor,
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    modifier = Modifier
                        .size(48.dp)
                        .clip(CircleShape)
                        .background(MaterialTheme.colorScheme.secondaryContainer),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = iconForMime(item.mimeType),
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSecondaryContainer,
                        modifier = Modifier.size(22.dp)
                    )
                }
                Spacer(modifier = Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = item.fileName,
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    val pausedLabel = tr("Aguardando rede • ", "Waiting for network • ")
                    val ofLabel = tr(" de ", " of ")
                    val subtitle = buildString {
                        if (item.status == DownloadStatus.PAUSED) append(pausedLabel)
                        append(UrlUtils.formatBytes(item.bytesDownloaded))
                        if (item.totalBytes > 0) {
                            append("$ofLabel${UrlUtils.formatBytes(item.totalBytes)}")
                        }
                    }
                    Text(
                        text = subtitle,
                        style = MaterialTheme.typography.bodySmall,
                        color = if (item.status == DownloadStatus.RUNNING) MaterialTheme.colorScheme.secondary
                        else MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                val cancelInteraction = remember { MutableInteractionSource() }
                IconButton(
                    onClick = onCancel,
                    interactionSource = cancelInteraction,
                    modifier = Modifier
                        .clip(CircleShape)
                        .pressScale(cancelInteraction, 0.90f)
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Close,
                        contentDescription = tr("Cancelar download", "Cancel download"),
                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
            Spacer(modifier = Modifier.height(12.dp))
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(6.dp)
                    .clip(RoundedCornerShape(3.dp))
                    .background(MaterialTheme.colorScheme.surfaceContainerHighest)
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth(progress)
                        .height(6.dp)
                        .clip(RoundedCornerShape(3.dp))
                        .background(
                            if (item.status == DownloadStatus.RUNNING) MaterialTheme.colorScheme.secondary
                            else MaterialTheme.colorScheme.outline
                        )
                )
            }
        }
    }
}

@Composable
private fun CompletedDownloadRow(
    item: DownloadItem,
    isApk: Boolean,
    onOpen: () -> Unit,
    onRemove: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            imageVector = iconForMime(item.mimeType),
            contentDescription = null,
            tint = if (item.status == DownloadStatus.FAILED) MaterialTheme.colorScheme.error
            else MaterialTheme.colorScheme.secondary,
            modifier = Modifier.size(24.dp)
        )
        Spacer(modifier = Modifier.width(14.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = item.fileName,
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = when {
                    item.status == DownloadStatus.FAILED -> tr("Falha no download", "Download failed")
                    isApk -> tr(
                        "Pacote APK • ${UrlUtils.formatBytes(item.totalBytes.takeIf { it > 0 } ?: item.bytesDownloaded)}",
                        "APK package • ${UrlUtils.formatBytes(item.totalBytes.takeIf { it > 0 } ?: item.bytesDownloaded)}"
                    )
                    else -> UrlUtils.formatBytes(item.totalBytes.takeIf { it > 0 } ?: item.bytesDownloaded)
                },
                style = MaterialTheme.typography.bodySmall,
                color = if (item.status == DownloadStatus.FAILED) MaterialTheme.colorScheme.error
                else MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        if (item.status == DownloadStatus.SUCCESSFUL) {
            val openInteraction = remember { MutableInteractionSource() }
            Surface(
                onClick = onOpen,
                shape = CircleShape,
                color = if (isApk) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.secondaryContainer,
                interactionSource = openInteraction,
                modifier = Modifier.pressScale(openInteraction, 0.94f)
            ) {
                Text(
                    text = if (isApk) tr("Instalar", "Install") else tr("Abrir", "Open"),
                    style = MaterialTheme.typography.labelLarge,
                    color = if (isApk) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSecondaryContainer,
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 9.dp)
                )
            }
        } else {
            val removeInteraction = remember { MutableInteractionSource() }
            IconButton(
                onClick = onRemove,
                interactionSource = removeInteraction,
                modifier = Modifier
                    .clip(CircleShape)
                    .pressScale(removeInteraction, 0.90f)
            ) {
                Icon(Icons.Outlined.Close, contentDescription = tr("Remover", "Remove"), tint = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
    }
}

private fun iconForMime(mimeType: String?) = when {
    mimeType == null -> Icons.Outlined.Description
    mimeType.startsWith("image/") -> Icons.Outlined.Image
    mimeType.startsWith("video/") -> Icons.Outlined.Movie
    else -> Icons.Outlined.Description
}
