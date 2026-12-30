package com.example.ui.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.History
import androidx.compose.material.icons.outlined.Mic
import androidx.compose.material.icons.outlined.NorthWest
import androidx.compose.material.icons.outlined.OpenInNew
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.Tab
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.data.BrowserTab
import com.example.data.HistoryEntity
import com.example.data.UrlUtils
import com.example.ui.i18n.VelaLang
import com.example.ui.i18n.tr
import com.example.ui.theme.RedHatMono
import kotlinx.coroutines.delay

/**
 * Solid dark search overlay palette derived directly from the user's chosen color theme
 * (never switches color palette in incognito mode).
 */
data class VelaSearchOverlayColors(
    val overlayBackground: Color,
    val pillColor: Color,
    val pillBorderColor: Color,
    val rowBaseColor: Color,
    val rowHighlightedColor: Color,
    val badgeBaseColor: Color,
    val badgeHighlightedColor: Color,
    val directUrlColor: Color,
    val directUrlOnColor: Color,
    val textColor: Color,
    val subTextColor: Color,
    val accentColor: Color
)

@Composable
fun rememberVelaSearchOverlayColors(isDark: Boolean): VelaSearchOverlayColors {
    val scheme = MaterialTheme.colorScheme
    val tones = com.example.ui.theme.rememberVelaScreenTones()
    return remember(scheme, tones, isDark) {
        if (isDark) {
            VelaSearchOverlayColors(
                overlayBackground = tones.screenBackground,
                pillColor = tones.cardHighlight,
                pillBorderColor = scheme.outlineVariant.copy(alpha = 0.42f),
                rowBaseColor = tones.cardBackground,
                rowHighlightedColor = tones.cardHighlight,
                badgeBaseColor = scheme.primaryContainer.copy(alpha = 0.65f),
                badgeHighlightedColor = scheme.primary.copy(alpha = 0.22f),
                directUrlColor = scheme.primaryContainer,
                directUrlOnColor = scheme.onPrimaryContainer,
                textColor = scheme.onSurface,
                subTextColor = scheme.onSurfaceVariant,
                accentColor = scheme.secondary
            )
        } else {
            VelaSearchOverlayColors(
                overlayBackground = tones.screenBackground,
                pillColor = tones.cardBackground,
                pillBorderColor = scheme.outlineVariant.copy(alpha = 0.45f),
                rowBaseColor = tones.cardBackground,
                rowHighlightedColor = tones.cardHighlight,
                badgeBaseColor = scheme.secondaryContainer.copy(alpha = 0.55f),
                badgeHighlightedColor = scheme.secondaryContainer,
                directUrlColor = scheme.primary,
                directUrlOnColor = scheme.onPrimary,
                textColor = scheme.onSurface,
                subTextColor = scheme.onSurfaceVariant,
                accentColor = scheme.secondary
            )
        }
    }
}

sealed interface VelaSuggestionItem {
    val stableKey: String

    data class DirectUrl(val url: String) : VelaSuggestionItem {
        override val stableKey: String = "direct_url"
    }

    data class SearchQuery(
        val query: String,
        val subtitle: String? = null,
        val isHistory: Boolean = false,
        val isPrimary: Boolean = false
    ) : VelaSuggestionItem {
        override val stableKey: String = when {
            isPrimary -> "primary_search"
            isHistory -> "hsearch_${query.lowercase()}"
            else -> "wsug_${query.lowercase()}"
        }
    }

    data class OpenTab(val tabId: String, val title: String) : VelaSuggestionItem {
        override val stableKey: String = "tab_$tabId"
    }

    data class HistoryPage(val id: Long, val url: String, val title: String, val domain: String) : VelaSuggestionItem {
        override val stableKey: String = "hist_$id"
    }
}

/**
 * Extracts past user search queries from history, deduplicated, most-recent first.
 */
fun extractHistorySearchQueries(
    history: List<HistoryEntity>,
    trimmedQuery: String,
    limit: Int = 5
): List<String> {
    val seen = LinkedHashSet<String>()
    val result = ArrayList<String>(limit)
    val qLower = trimmedQuery.lowercase()
    for (entry in history) {
        val extracted = UrlUtils.extractSearchQuery(entry.url)
            ?.trim()
            ?.takeIf { it.isNotBlank() }
            ?: if (UrlUtils.isDefaultSearchEngineDomain(entry.domain)) {
                entry.title.trim().takeIf {
                    it.isNotBlank() &&
                        !it.equals(entry.domain, ignoreCase = true) &&
                        !it.contains("Google Search", ignoreCase = true) &&
                        !it.contains("Pesquisa Google", ignoreCase = true) &&
                        !it.equals("Google", ignoreCase = true) &&
                        !it.equals("DuckDuckGo", ignoreCase = true) &&
                        !it.equals("Startpage", ignoreCase = true) &&
                        !it.equals("Ecosia", ignoreCase = true)
                }
            } else {
                null
            }
        if (extracted.isNullOrBlank()) continue
        val key = extracted.lowercase()
        if (qLower.isNotEmpty() && key == qLower) continue
        val matches = qLower.isEmpty() || key.startsWith(qLower) || key.contains(qLower)
        if (!matches) continue
        if (seen.add(key)) {
            result.add(extracted)
            if (result.size >= limit) break
        }
    }
    return result
}

/**
 * Builds the ordered recommendation list matching the grouped stacked design:
 * 1. Direct URL (when typed input looks like a URL)
 * 2. Primary "Buscar na web" query (when input is non-empty)
 * 3. Past user searches from history FIRST
 * 4. Web autocomplete suggestions (deduplicated against history searches)
 * 5. Matching open tabs
 * 6. Matching visited non-search pages
 */
fun buildVelaSuggestionItems(
    trimmedQuery: String,
    isIncognito: Boolean,
    history: List<HistoryEntity>,
    searchSuggestions: List<String>,
    openTabs: List<BrowserTab>
): List<VelaSuggestionItem> {
    val items = mutableListOf<VelaSuggestionItem>()
    val seenSearchKeys = mutableSetOf<String>()

    val directUrlMatch = trimmedQuery.isNotBlank() && UrlUtils.looksLikeUrl(trimmedQuery)
    if (directUrlMatch) {
        items += VelaSuggestionItem.DirectUrl(trimmedQuery)
    }

    if (trimmedQuery.isNotBlank()) {
        seenSearchKeys.add(trimmedQuery.lowercase())
        items += VelaSuggestionItem.SearchQuery(
            query = trimmedQuery,
            subtitle = if (isIncognito) {
                VelaLang.tr("Sugestões desativadas no modo anônimo", "Suggestions turned off in incognito")
            } else {
                VelaLang.tr("Buscar na web", "Search the web")
            },
            isHistory = false,
            isPrimary = true
        )
    }

    // Past user searches from history ALWAYS come first right below the active query
    val historyQueries = extractHistorySearchQueries(
        history = history,
        trimmedQuery = trimmedQuery,
        limit = if (trimmedQuery.isBlank()) 5 else 4
    )
    for (hq in historyQueries) {
        if (seenSearchKeys.add(hq.lowercase())) {
            items += VelaSuggestionItem.SearchQuery(
                query = hq,
                subtitle = if (trimmedQuery.isBlank()) VelaLang.tr("Pesquisa anterior", "Previous search") else null,
                isHistory = true,
                isPrimary = false
            )
        }
    }

    // Web suggestions next (skipped in incognito)
    if (!isIncognito && searchSuggestions.isNotEmpty()) {
        var addedWeb = 0
        for (suggestion in searchSuggestions) {
            val clean = suggestion.trim()
            if (clean.isEmpty()) continue
            if (seenSearchKeys.add(clean.lowercase())) {
                items += VelaSuggestionItem.SearchQuery(
                    query = clean,
                    subtitle = null,
                    isHistory = false,
                    isPrimary = false
                )
                addedWeb++
                if (addedWeb >= 5) break
            }
        }
    }

    // Matching open tabs (never expose incognito tabs in recommendations)
    val matchingTabs = openTabs.filter {
        !it.isIncognito &&
            it.url.isNotBlank() && (trimmedQuery.isBlank() ||
            it.title.contains(trimmedQuery, ignoreCase = true) ||
            it.url.contains(trimmedQuery, ignoreCase = true))
    }.take(if (trimmedQuery.isBlank()) 2 else 3)
    for (tab in matchingTabs) {
        items += VelaSuggestionItem.OpenTab(tabId = tab.id, title = tab.title)
    }

    // Matching non-search history pages
    val matchingPages = history.filter { entry ->
        !UrlUtils.isSearchEnginePage(entry.url, entry.domain, entry.title) && (
            trimmedQuery.isBlank() ||
                entry.title.contains(trimmedQuery, ignoreCase = true) ||
                entry.url.contains(trimmedQuery, ignoreCase = true) ||
                entry.domain.contains(trimmedQuery, ignoreCase = true)
            )
    }.take(if (trimmedQuery.isBlank()) 4 else 5)
    for (page in matchingPages) {
        items += VelaSuggestionItem.HistoryPage(
            id = page.id,
            url = page.url,
            title = page.title,
            domain = page.domain
        )
    }

    return items
}

/**
 * Shared rounded top search pill used on HomeScreen inline search, BrowserScreen inline search, and OmniboxScreen.
 */
@Composable
fun VelaTopSearchPill(
    value: TextFieldValue,
    placeholder: String,
    isIncognito: Boolean,
    isDark: Boolean,
    containerColor: Color,
    textColor: Color,
    subTextColor: Color,
    accentColor: Color,
    focusRequester: FocusRequester?,
    onValueChange: (TextFieldValue) -> Unit,
    onSubmit: (String) -> Unit,
    onVoiceSearch: () -> Unit,
    inputTestTag: String = "vela_search_input",
    borderColor: Color? = null,
    modifier: Modifier = Modifier
) {
    val voiceInteraction = remember { MutableInteractionSource() }
    val resolvedBorder = borderColor ?: MaterialTheme.colorScheme.outlineVariant.copy(
        alpha = if (isDark) 0.36f else 0.55f
    )
    Surface(
        shape = CircleShape,
        color = containerColor,
        border = BorderStroke(1.dp, resolvedBorder),
        modifier = modifier
            .fillMaxWidth()
            .height(54.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 4.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(44.dp)
                    .padding(start = 10.dp),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Outlined.Search,
                    contentDescription = null,
                    tint = accentColor,
                    modifier = Modifier.size(21.dp)
                )
            }
            Box(
                modifier = Modifier
                    .weight(1f)
                    .height(48.dp)
                    .padding(start = 4.dp, end = 4.dp),
                contentAlignment = Alignment.CenterStart
            ) {
                if (value.text.isEmpty()) {
                    Text(
                        text = placeholder,
                        style = MaterialTheme.typography.bodyLarge,
                        color = subTextColor,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                BasicTextField(
                    value = value,
                    onValueChange = onValueChange,
                    singleLine = true,
                    textStyle = MaterialTheme.typography.bodyLarge.copy(color = textColor),
                    cursorBrush = SolidColor(accentColor),
                    keyboardOptions = KeyboardOptions(
                        imeAction = ImeAction.Go,
                        keyboardType = KeyboardType.Uri
                    ),
                    keyboardActions = KeyboardActions(
                        onGo = {
                            if (value.text.isNotBlank()) {
                                onSubmit(value.text)
                            }
                        }
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .then(
                            if (focusRequester != null) Modifier.focusRequester(focusRequester)
                            else Modifier
                        )
                        .testTag(inputTestTag)
                )
            }
            if (value.text.isNotEmpty()) {
                val clearInteraction = remember { MutableInteractionSource() }
                IconButton(
                    onClick = { onValueChange(TextFieldValue("")) },
                    interactionSource = clearInteraction,
                    modifier = Modifier
                        .size(48.dp)
                        .clip(CircleShape)
                        .pressScale(clearInteraction, 0.90f)
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Close,
                        contentDescription = tr("Limpar texto", "Clear text"),
                        tint = textColor.copy(alpha = 0.85f),
                        modifier = Modifier.size(20.dp)
                    )
                }
            }
            IconButton(
                onClick = onVoiceSearch,
                interactionSource = voiceInteraction,
                modifier = Modifier
                    .size(48.dp)
                    .clip(CircleShape)
                    .pressScale(voiceInteraction, 0.90f)
                    .testTag("vela_voice_search_button")
            ) {
                Icon(
                    imageVector = Icons.Outlined.Mic,
                    contentDescription = tr("Pesquisa por voz", "Voice search"),
                    tint = accentColor,
                    modifier = Modifier.size(21.dp)
                )
            }
        }
    }
}

/**
 * Grouped stacked recommendation cards matching the reference design:
 * 2.dp vertical spacing, 22.dp outer corners, 6.dp inner corners, highlighted first row,
 * circular icon badge, dimmed typed prefix + bold suggested completion, and ↖ fill button.
 * Each individual block animates upward with a smooth staggered fade-in once [revealReady] is true.
 */
@Composable
fun VelaStackedSuggestionsList(
    items: List<VelaSuggestionItem>,
    typedQuery: String,
    isIncognito: Boolean,
    isDark: Boolean,
    textColor: Color,
    subTextColor: Color,
    accentColor: Color,
    overlayColors: VelaSearchOverlayColors? = null,
    revealReady: Boolean = true,
    maxHeight: Dp? = 420.dp,
    onSubmitQuery: (String) -> Unit,
    onFillQuery: (String) -> Unit,
    onSwitchToTab: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val resolved = overlayColors ?: rememberVelaSearchOverlayColors(isDark = isDark)
    val listState = rememberLazyListState()
    val hasBottomOverflow by remember {
        derivedStateOf { listState.canScrollForward }
    }
    val reduceAnimations = LocalReduceAnimations.current
    val bottomFadeStrength by animateFloatAsState(
        targetValue = if (hasBottomOverflow) 1f else 0f,
        animationSpec = if (reduceAnimations) androidx.compose.animation.core.snap() else VelaMotion.DampedFloatSpec,
        label = "vela_suggestions_bottom_fade"
    )
    val slideOffsetPx = with(LocalDensity.current) { 26.dp.toPx() }

    LazyColumn(
        state = listState,
        modifier = modifier
            .fillMaxWidth()
            .then(if (maxHeight != null) Modifier.heightIn(max = maxHeight) else Modifier)
            .graphicsLayer {
                compositingStrategy = if (bottomFadeStrength > 0.01f) {
                    CompositingStrategy.Offscreen
                } else {
                    CompositingStrategy.Auto
                }
            }
            .drawWithContent {
                drawContent()
                if (bottomFadeStrength > 0.01f && size.height > 0f) {
                    val fadeStart = (1f - (36.dp.toPx() / size.height).coerceIn(0f, 0.30f))
                    drawRect(
                        brush = Brush.verticalGradient(
                            0f to Color.Black,
                            fadeStart to Color.Black,
                            1f to Color.Black.copy(alpha = 1f - bottomFadeStrength)
                        ),
                        blendMode = BlendMode.DstIn
                    )
                }
            }
            .padding(horizontal = 16.dp),
        contentPadding = PaddingValues(top = 12.dp, bottom = 16.dp),
        verticalArrangement = Arrangement.spacedBy(2.dp)
    ) {
        itemsIndexed(items, key = { _, item -> item.stableKey }) { index, item ->
            val shape = remember(index, items.size) {
                stackedCardShape(index = index, totalCount = items.size)
            }
            val isFirst = index == 0

            val itemProgress = remember(item.stableKey) {
                Animatable(if (reduceAnimations && revealReady) 1f else 0f)
            }
            LaunchedEffect(revealReady, item.stableKey, reduceAnimations) {
                if (revealReady) {
                    if (reduceAnimations) {
                        itemProgress.snapTo(1f)
                    } else if (itemProgress.value < 0.99f) {
                        delay((index * 22L).coerceAtMost(132L))
                        itemProgress.animateTo(
                            targetValue = 1f,
                            animationSpec = tween(durationMillis = 170, easing = FastOutSlowInEasing)
                        )
                    }
                } else {
                    itemProgress.snapTo(0f)
                }
            }

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .graphicsLayer {
                        val p = itemProgress.value.coerceIn(0f, 1f)
                        alpha = p
                        translationY = (1f - p) * slideOffsetPx
                    }
            ) {
                when (item) {
                    is VelaSuggestionItem.DirectUrl -> {
                        val directColor = resolved.directUrlColor
                        val directOnColor = resolved.directUrlOnColor
                        StackedSuggestionCard(
                            shape = shape,
                            containerColor = directColor,
                            badgeColor = directOnColor.copy(alpha = 0.14f),
                            icon = Icons.AutoMirrored.Rounded.ArrowForward,
                            iconTint = directOnColor,
                            annotatedTitle = buildAnnotatedString {
                                withStyle(SpanStyle(fontWeight = FontWeight.SemiBold, color = directOnColor)) {
                                    append(tr("Ir para endereço", "Go to address"))
                                }
                            },
                            subtitle = item.url,
                            subtitleColor = directOnColor.copy(alpha = 0.80f),
                            subtitleIsMono = true,
                            trailingIcon = Icons.AutoMirrored.Rounded.ArrowForward,
                            trailingTint = directOnColor,
                            trailingDescription = tr("Abrir endereço", "Open address"),
                            onClick = { onSubmitQuery(item.url) },
                            onTrailingClick = { onSubmitQuery(item.url) }
                        )
                    }

                    is VelaSuggestionItem.SearchQuery -> {
                        val bg = if (isFirst) resolved.rowHighlightedColor else resolved.rowBaseColor
                        val badgeBg = if (isFirst) resolved.badgeHighlightedColor else resolved.badgeBaseColor
                        val annotatedTitle = if (item.isPrimary) {
                            buildAnnotatedString {
                                withStyle(SpanStyle(fontWeight = FontWeight.SemiBold, color = resolved.textColor)) {
                                    append(item.query)
                                }
                            }
                        } else {
                            buildSuggestionHighlight(
                                suggestion = item.query,
                                typedQuery = typedQuery,
                                textColor = resolved.textColor,
                                dimmedColor = resolved.textColor.copy(alpha = 0.62f)
                            )
                        }
                        StackedSuggestionCard(
                            shape = shape,
                            containerColor = bg,
                            badgeColor = badgeBg,
                            icon = if (item.isHistory) Icons.Outlined.History else Icons.Outlined.Search,
                            iconTint = if (isFirst) resolved.accentColor else resolved.textColor.copy(alpha = 0.90f),
                            annotatedTitle = annotatedTitle,
                            subtitle = item.subtitle,
                            subtitleColor = if (item.isHistory && !item.isPrimary) resolved.accentColor else resolved.subTextColor,
                            subtitleIsMono = false,
                            trailingIcon = Icons.Outlined.NorthWest,
                            trailingTint = resolved.textColor.copy(alpha = 0.78f),
                            trailingDescription = tr("Preencher na barra", "Fill in address bar"),
                            onClick = { onSubmitQuery(item.query) },
                            onTrailingClick = { onFillQuery(item.query) }
                        )
                    }

                    is VelaSuggestionItem.OpenTab -> {
                        val bg = if (isFirst) resolved.rowHighlightedColor else resolved.rowBaseColor
                        val badgeBg = if (isFirst) resolved.badgeHighlightedColor else resolved.badgeBaseColor
                        StackedSuggestionCard(
                            shape = shape,
                            containerColor = bg,
                            badgeColor = badgeBg,
                            icon = Icons.Outlined.Tab,
                            iconTint = resolved.accentColor,
                            annotatedTitle = buildAnnotatedString {
                                withStyle(SpanStyle(fontWeight = FontWeight.Medium, color = resolved.textColor)) {
                                    append(item.title)
                                }
                            },
                            subtitle = tr("Alternar para guia aberta", "Switch to open tab"),
                            subtitleColor = resolved.accentColor,
                            subtitleIsMono = false,
                            trailingIcon = Icons.Outlined.OpenInNew,
                            trailingTint = resolved.textColor.copy(alpha = 0.78f),
                            trailingDescription = tr("Abrir guia", "Open tab"),
                            onClick = { onSwitchToTab(item.tabId) },
                            onTrailingClick = { onSwitchToTab(item.tabId) }
                        )
                    }

                    is VelaSuggestionItem.HistoryPage -> {
                        val bg = if (isFirst) resolved.rowHighlightedColor else resolved.rowBaseColor
                        val badgeBg = if (isFirst) resolved.badgeHighlightedColor else resolved.badgeBaseColor
                        StackedSuggestionCard(
                            shape = shape,
                            containerColor = bg,
                            badgeColor = badgeBg,
                            icon = Icons.Outlined.History,
                            iconTint = resolved.textColor.copy(alpha = 0.88f),
                            annotatedTitle = buildSuggestionHighlight(
                                suggestion = item.title,
                                typedQuery = typedQuery,
                                textColor = resolved.textColor,
                                dimmedColor = resolved.textColor.copy(alpha = 0.70f)
                            ),
                            subtitle = item.domain,
                            subtitleColor = resolved.subTextColor,
                            subtitleIsMono = true,
                            trailingIcon = Icons.Outlined.NorthWest,
                            trailingTint = resolved.textColor.copy(alpha = 0.78f),
                            trailingDescription = tr("Preencher na barra", "Fill in address bar"),
                            onClick = { onSubmitQuery(item.url) },
                            onTrailingClick = { onFillQuery(item.url) }
                        )
                    }
                }
            }
        }
    }
}

private fun stackedCardShape(index: Int, totalCount: Int): RoundedCornerShape {
    val outer = 22.dp
    val inner = 6.dp
    return when {
        totalCount <= 1 -> RoundedCornerShape(outer)
        index == 0 -> RoundedCornerShape(topStart = outer, topEnd = outer, bottomStart = inner, bottomEnd = inner)
        index == totalCount - 1 -> RoundedCornerShape(topStart = inner, topEnd = inner, bottomStart = outer, bottomEnd = outer)
        else -> RoundedCornerShape(inner)
    }
}

private fun buildSuggestionHighlight(
    suggestion: String,
    typedQuery: String,
    textColor: Color,
    dimmedColor: Color
): AnnotatedString = buildAnnotatedString {
    if (typedQuery.isBlank()) {
        withStyle(SpanStyle(fontWeight = FontWeight.Medium, color = textColor)) {
            append(suggestion)
        }
        return@buildAnnotatedString
    }
    val matchStart = suggestion.indexOf(typedQuery, ignoreCase = true)
    if (matchStart < 0) {
        withStyle(SpanStyle(fontWeight = FontWeight.Medium, color = textColor)) {
            append(suggestion)
        }
    } else {
        val matchEnd = (matchStart + typedQuery.length).coerceAtMost(suggestion.length)
        if (matchStart > 0) {
            withStyle(SpanStyle(fontWeight = FontWeight.SemiBold, color = textColor)) {
                append(suggestion.substring(0, matchStart))
            }
        }
        withStyle(SpanStyle(fontWeight = FontWeight.Normal, color = dimmedColor)) {
            append(suggestion.substring(matchStart, matchEnd))
        }
        if (matchEnd < suggestion.length) {
            withStyle(SpanStyle(fontWeight = FontWeight.SemiBold, color = textColor)) {
                append(suggestion.substring(matchEnd))
            }
        }
    }
}

@Composable
private fun StackedSuggestionCard(
    shape: RoundedCornerShape,
    containerColor: Color,
    badgeColor: Color,
    icon: ImageVector,
    iconTint: Color,
    annotatedTitle: AnnotatedString,
    subtitle: String?,
    subtitleColor: Color,
    subtitleIsMono: Boolean,
    trailingIcon: ImageVector,
    trailingTint: Color,
    trailingDescription: String,
    onClick: () -> Unit,
    onTrailingClick: () -> Unit
) {
    val rowInteraction = remember { MutableInteractionSource() }
    val trailingInteraction = remember { MutableInteractionSource() }
    Surface(
        onClick = onClick,
        shape = shape,
        color = containerColor,
        interactionSource = rowInteraction,
        modifier = Modifier
            .fillMaxWidth()
            .pressScale(rowInteraction, 0.985f)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 58.dp)
                .padding(start = 14.dp, end = 4.dp, top = 8.dp, bottom = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(36.dp)
                    .clip(CircleShape)
                    .background(badgeColor),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = iconTint,
                    modifier = Modifier.size(18.dp)
                )
            }
            Spacer(modifier = Modifier.width(14.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = annotatedTitle,
                    style = MaterialTheme.typography.bodyLarge,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                if (!subtitle.isNullOrBlank()) {
                    Text(
                        text = subtitle,
                        style = if (subtitleIsMono) {
                            MaterialTheme.typography.bodySmall.copy(fontFamily = RedHatMono)
                        } else {
                            MaterialTheme.typography.bodySmall
                        },
                        color = subtitleColor,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
            IconButton(
                onClick = onTrailingClick,
                interactionSource = trailingInteraction,
                modifier = Modifier
                    .size(48.dp)
                    .pressScale(trailingInteraction, 0.90f)
            ) {
                Icon(
                    imageVector = trailingIcon,
                    contentDescription = trailingDescription,
                    tint = trailingTint,
                    modifier = Modifier.size(19.dp)
                )
            }
        }
    }
}
