package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.DeleteSweep
import androidx.compose.material.icons.outlined.History
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.HistoryEntity
import com.example.data.UrlUtils
import com.example.data.UserSettings
import com.example.ui.components.ThemeToggleButton
import com.example.ui.components.pressScale
import com.example.ui.i18n.isEnglishUi
import com.example.ui.i18n.tr
import com.example.ui.theme.RedHatMono
import com.example.ui.theme.VelaRoseIcon
import com.example.ui.theme.VelaRoseSoft
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

@Composable
fun HistoryScreen(
    settings: UserSettings,
    history: List<HistoryEntity>,
    onBack: () -> Unit,
    onToggleTheme: () -> Unit,
    onOpenUrl: (String) -> Unit,
    onDeleteItem: (Long) -> Unit,
    onClearAll: () -> Unit
) {
    BackHandler { onBack() }

    var searchQuery by remember { mutableStateOf("") }
    var showClearDialog by remember { mutableStateOf(false) }

    val filtered = remember(history, searchQuery) {
        if (searchQuery.isBlank()) history
        else history.filter {
            it.title.contains(searchQuery, ignoreCase = true) ||
                it.domain.contains(searchQuery, ignoreCase = true) ||
                it.url.contains(searchQuery, ignoreCase = true)
        }
    }

    val isEnglish = isEnglishUi()

    val grouped = remember(filtered, isEnglish) {
        filtered.groupBy { formatDateHeader(it.visitedAt, isEnglish) }
    }

    val timeFormatter = remember(isEnglish) {
        SimpleDateFormat("HH:mm", if (isEnglish) Locale.US else Locale("pt", "BR"))
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.surface)
            .statusBarsPadding()
            .imePadding()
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
                modifier = Modifier
                    .pressScale(backInteraction, 0.90f)
                    .testTag("history_back_button")
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                    contentDescription = tr("Voltar", "Back"),
                    tint = MaterialTheme.colorScheme.onSurface
                )
            }
            Text(
                text = tr("Histórico", "History"),
                style = MaterialTheme.typography.headlineMedium.copy(fontWeight = FontWeight.Bold),
                color = MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.weight(1f)
            )
            ThemeToggleButton(themeMode = settings.themeMode, onToggle = onToggleTheme)
            Spacer(modifier = Modifier.width(8.dp))
            if (history.isNotEmpty()) {
                Surface(
                    onClick = { showClearDialog = true },
                    shape = RoundedCornerShape(22.dp),
                    color = VelaRoseSoft,
                    modifier = Modifier.testTag("history_clear_button")
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.DeleteSweep,
                            contentDescription = null,
                            tint = VelaRoseIcon,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = tr("Limpar dados", "Clear data"),
                            style = MaterialTheme.typography.labelLarge,
                            color = VelaRoseIcon
                        )
                    }
                }
            }
        }

        // Content
        LazyColumn(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth(),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(0.dp)
        ) {
            if (grouped.isEmpty()) {
                item {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 84.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.History,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.outline,
                            modifier = Modifier.size(48.dp)
                        )
                        Spacer(modifier = Modifier.height(14.dp))
                        Text(
                            text = if (searchQuery.isBlank()) tr("Nenhuma página no histórico", "No pages in history") else tr("Nenhum resultado encontrado", "No results found"),
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        if (searchQuery.isBlank()) {
                            Spacer(modifier = Modifier.height(6.dp))
                            Text(
                                text = tr("Os sites que você visitar em guias normais serão registrados aqui.", "Sites you visit in regular tabs will appear here."),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.outline
                            )
                        }
                    }
                }
            } else {
                grouped.entries.forEachIndexed { groupIdx, (dateLabel, entries) ->
                    item(key = "hdr_$dateLabel") {
                        Text(
                            text = dateLabel,
                            style = MaterialTheme.typography.titleSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier
                                .padding(
                                    start = 4.dp,
                                    end = 4.dp,
                                    top = if (groupIdx == 0) 0.dp else 16.dp,
                                    bottom = 8.dp
                                )
                        )
                    }
                    itemsIndexed(
                        items = entries,
                        key = { _, entry -> "h_${entry.id}" }
                    ) { index, entry ->
                        val isFirst = index == 0
                        val isLast = index == entries.lastIndex
                        val cardShape = when {
                            isFirst && isLast -> RoundedCornerShape(24.dp)
                            isFirst -> RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp)
                            isLast -> RoundedCornerShape(bottomStart = 24.dp, bottomEnd = 24.dp)
                            else -> RoundedCornerShape(0.dp)
                        }
                        val isSearchEntry = remember(entry.url, entry.domain, entry.title) {
                            UrlUtils.isSearchEnginePage(entry.url, entry.domain, entry.title)
                        }
                        val displayTitle = remember(isSearchEntry, entry.url, entry.title) {
                            if (isSearchEntry) {
                                UrlUtils.extractSearchQuery(entry.url)?.takeIf { it.isNotBlank() } ?: entry.title
                            } else {
                                entry.title
                            }
                        }
                        val displaySubtitle = remember(isSearchEntry, entry.domain, isEnglish) {
                            if (isSearchEntry) {
                                if (isEnglish) "Search • ${entry.domain}" else "Pesquisa • ${entry.domain}"
                            } else entry.domain
                        }
                        val formattedTime = remember(entry.visitedAt, timeFormatter) {
                            timeFormatter.format(Date(entry.visitedAt))
                        }
                        Surface(
                            shape = cardShape,
                            color = MaterialTheme.colorScheme.surfaceContainerLow,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(
                                        top = if (isFirst) 6.dp else 0.dp,
                                        bottom = if (isLast) 6.dp else 0.dp
                                    )
                                    .clip(RoundedCornerShape(16.dp))
                                    .clickable { onOpenUrl(entry.url) }
                                    .padding(start = 16.dp, end = 6.dp, top = 8.dp, bottom = 8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = formattedTime,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.width(48.dp)
                                )
                                if (isSearchEntry) {
                                    Icon(
                                        imageVector = Icons.Outlined.Search,
                                        contentDescription = tr("Pesquisa", "Search"),
                                        tint = MaterialTheme.colorScheme.secondary,
                                        modifier = Modifier
                                            .padding(end = 8.dp)
                                            .size(18.dp)
                                    )
                                }
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = displayTitle,
                                        style = MaterialTheme.typography.titleSmall,
                                        color = MaterialTheme.colorScheme.onSurface,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = displaySubtitle,
                                        style = MaterialTheme.typography.labelSmall.copy(fontFamily = RedHatMono),
                                        color = if (isSearchEntry) {
                                            MaterialTheme.colorScheme.secondary
                                        } else {
                                            MaterialTheme.colorScheme.onSurfaceVariant
                                        },
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                                IconButton(onClick = { onDeleteItem(entry.id) }) {
                                    Icon(
                                        imageVector = Icons.Outlined.Close,
                                        contentDescription = tr("Remover do histórico", "Remove from history"),
                                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        // Bottom search pill
        Surface(
            color = MaterialTheme.colorScheme.surfaceContainer,
            modifier = Modifier.fillMaxWidth()
        ) {
            Box(
                modifier = Modifier
                    .navigationBarsPadding()
                    .padding(horizontal = 16.dp, vertical = 10.dp)
            ) {
                Surface(
                    shape = RoundedCornerShape(28.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerLowest,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(50.dp)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(horizontal = 16.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Search,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.secondary,
                            modifier = Modifier.size(20.dp)
                        )
                        Spacer(modifier = Modifier.width(10.dp))
                        Box(modifier = Modifier.weight(1f)) {
                            if (searchQuery.isEmpty()) {
                                Text(
                                    text = tr("Pesquisar no histórico", "Search history"),
                                    style = MaterialTheme.typography.bodyLarge,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            BasicTextField(
                                value = searchQuery,
                                onValueChange = { searchQuery = it },
                                singleLine = true,
                                textStyle = MaterialTheme.typography.bodyLarge.copy(
                                    color = MaterialTheme.colorScheme.onSurface
                                ),
                                cursorBrush = SolidColor(MaterialTheme.colorScheme.secondary),
                                modifier = Modifier.fillMaxWidth()
                            )
                        }
                        if (searchQuery.isNotEmpty()) {
                            IconButton(onClick = { searchQuery = "" }) {
                                Icon(Icons.Outlined.Close, contentDescription = tr("Limpar busca", "Clear search"), modifier = Modifier.size(18.dp))
                            }
                        }
                    }
                }
            }
        }
    }

    if (showClearDialog) {
        AlertDialog(
            onDismissRequest = { showClearDialog = false },
            title = { Text(tr("Limpar histórico?", "Clear history?")) },
            text = { Text(tr("Todas as páginas registradas no seu histórico local serão apagadas.", "All pages recorded in your local history will be deleted.")) },
            confirmButton = {
                TextButton(onClick = {
                    onClearAll()
                    showClearDialog = false
                }) { Text(tr("Limpar", "Clear"), color = MaterialTheme.colorScheme.error) }
            },
            dismissButton = {
                TextButton(onClick = { showClearDialog = false }) { Text(tr("Cancelar", "Cancel")) }
            }
        )
    }
}

private fun formatDateHeader(timestampMs: Long, isEnglish: Boolean): String {
    val locale = if (isEnglish) Locale.US else Locale("pt", "BR")
    val calNow = Calendar.getInstance()
    val calDate = Calendar.getInstance().apply { timeInMillis = timestampMs }
    val datePattern = if (isEnglish) "MMM d" else "d 'de' MMM."
    val datePart = SimpleDateFormat(datePattern, locale).format(Date(timestampMs))
    return when {
        calNow.get(Calendar.YEAR) == calDate.get(Calendar.YEAR) &&
            calNow.get(Calendar.DAY_OF_YEAR) == calDate.get(Calendar.DAY_OF_YEAR) ->
            if (isEnglish) "Today — $datePart" else "Hoje — $datePart"
        calNow.get(Calendar.YEAR) == calDate.get(Calendar.YEAR) &&
            calNow.get(Calendar.DAY_OF_YEAR) - 1 == calDate.get(Calendar.DAY_OF_YEAR) ->
            if (isEnglish) "Yesterday — $datePart" else "Ontem — $datePart"
        else -> SimpleDateFormat(if (isEnglish) "EEEE, MMM d" else "EEEE, d 'de' MMM.", locale)
            .format(Date(timestampMs))
            .replaceFirstChar { it.uppercase(locale) }
    }
}
