package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.LocalIndication
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.indication
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.History
import androidx.compose.material.icons.outlined.Mic
import androidx.compose.material.icons.outlined.NorthWest
import androidx.compose.material.icons.outlined.OpenInNew
import androidx.compose.material.icons.outlined.Public
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.Tab
import androidx.compose.material.icons.outlined.VisibilityOff
import androidx.compose.material.icons.rounded.ArrowDownward
import androidx.compose.material.icons.rounded.ArrowForward
import androidx.compose.material.icons.rounded.ArrowUpward
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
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
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.util.lerp
import androidx.compose.ui.window.DialogProperties
import androidx.compose.ui.zIndex
import com.example.data.BrowserTab
import com.example.data.HistoryEntity
import com.example.data.ShortcutEntity
import com.example.data.UrlUtils
import com.example.data.UserSettings
import com.example.ui.components.LocalReduceAnimations
import com.example.ui.components.LocalVelaDockLift
import com.example.ui.components.ThemeToggleButton
import com.example.ui.components.VelaBadge
import com.example.ui.components.VelaMotion
import com.example.ui.components.VelaUnifiedBottomDock
import com.example.ui.components.pressScale
import com.example.ui.components.velaBlockShadow
import com.example.ui.components.velaInteractiveShadow
import com.example.ui.i18n.isEnglishUi
import com.example.ui.i18n.tr
import com.example.ui.theme.RedHatMono
import com.example.ui.theme.VelaBrandMint
import com.example.ui.theme.VelaIncognitoCard
import com.example.ui.theme.VelaIncognitoSurface
import com.example.ui.viewmodel.ShortcutDialogState
import java.util.concurrent.TimeUnit

@Composable
fun HomeScreen(
    settings: UserSettings,
    isIncognito: Boolean,
    normalTabCount: Int,
    shortcuts: List<ShortcutEntity>,
    recentHistory: List<HistoryEntity>,
    isEditingShortcuts: Boolean,
    shortcutDialogState: ShortcutDialogState?,
    onToggleTheme: () -> Unit,
    onOpenTabs: () -> Unit,
    onOpenOmnibox: () -> Unit,
    onOpenUrl: (String) -> Unit,
    onToggleEditingShortcuts: () -> Unit,
    onOpenAddShortcut: () -> Unit,
    onOpenEditShortcut: (ShortcutEntity) -> Unit,
    onShortcutTitleChange: (String) -> Unit,
    onShortcutUrlChange: (String) -> Unit,
    onDismissShortcutDialog: () -> Unit,
    onSaveShortcutDialog: () -> Unit,
    onMoveShortcut: (Long, Int) -> Unit,
    onDeleteShortcut: (Long) -> Unit,
    onOpenHistory: () -> Unit,
    onOpenBookmarks: () -> Unit,
    onOpenDownloads: () -> Unit,
    onNewIncognitoTab: () -> Unit,
    onOpenMenu: () -> Unit,
    onVoiceSearch: () -> Unit,
    canGoBack: Boolean = false,
    canGoForward: Boolean = false,
    isMenuOpen: Boolean = false,
    onBack: () -> Unit = {},
    onForward: () -> Unit = {},
    onHome: () -> Unit = {},
    allHistory: List<HistoryEntity> = emptyList(),
    openTabs: List<BrowserTab> = emptyList(),
    searchSuggestions: List<String> = emptyList(),
    onSearchQueryChange: (String) -> Unit = {},
    onSubmitSearch: (String) -> Unit = onOpenUrl,
    onSwitchToTab: (String) -> Unit = {},
    onClearSearchSuggestions: () -> Unit = {},
    onExitIncognito: () -> Unit = {}
) {
    val screenTones = com.example.ui.theme.rememberVelaScreenTones()
    val isDark = screenTones.isDark
    val searchOverlayColors = com.example.ui.components.rememberVelaSearchOverlayColors(isDark = isDark)
    val bgColor = screenTones.screenBackground
    val cardColor = screenTones.cardBackground
    val searchPillColor = if (isDark) screenTones.cardHighlight else screenTones.cardBackground
    val textColor = MaterialTheme.colorScheme.onSurface
    val subTextColor = MaterialTheme.colorScheme.onSurfaceVariant
    val accentColor = MaterialTheme.colorScheme.secondary
    val cardBorder = BorderStroke(
        1.dp,
        MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f)
    )

    // Inline search state: exact same search pill smoothly moves to the TOP of the screen on tap,
    // while the square bottom dock stays firmly anchored at the bottom (never lifts with IME).
    var isInlineSearchActive by remember { mutableStateOf(false) }
    var searchFieldValue by remember { mutableStateOf(TextFieldValue("")) }
    var sawImeOpen by remember { mutableStateOf(false) }
    var homeRootTopY by remember { mutableFloatStateOf(0f) }
    var restingSearchOffsetY by remember { mutableFloatStateOf(0f) }
    val searchFocusRequester = remember { FocusRequester() }
    val focusManager = LocalFocusManager.current
    val keyboardController = LocalSoftwareKeyboardController.current
    val density = LocalDensity.current
    val imeOpen = WindowInsets.ime.getBottom(density) > 0
    val statusBarTopPx = WindowInsets.statusBars.getTop(density).toFloat()
    val topTargetOffsetY = statusBarTopPx + with(density) { 10.dp.toPx() }

    fun dismissInlineSearch() {
        isInlineSearchActive = false
        sawImeOpen = false
        searchFieldValue = TextFieldValue("")
        onClearSearchSuggestions()
        focusManager.clearFocus()
        keyboardController?.hide()
    }

    val reduceAnimations = LocalReduceAnimations.current
    LaunchedEffect(isInlineSearchActive, reduceAnimations) {
        if (isInlineSearchActive) {
            sawImeOpen = false
            // Let ONLY the search bar glide cleanly to the top before triggering IME relayout
            if (!reduceAnimations) {
                kotlinx.coroutines.delay(190L)
            }
            runCatching { searchFocusRequester.requestFocus() }
            keyboardController?.show()
        }
    }

    LaunchedEffect(imeOpen, isInlineSearchActive) {
        if (isInlineSearchActive) {
            if (imeOpen) {
                sawImeOpen = true
            } else if (sawImeOpen) {
                dismissInlineSearch()
            }
        }
    }

    LaunchedEffect(isMenuOpen) {
        if (isMenuOpen && isInlineSearchActive) {
            dismissInlineSearch()
        }
    }

    BackHandler(enabled = isInlineSearchActive) {
        dismissInlineSearch()
    }

    val searchLiftProgress by animateFloatAsState(
        targetValue = if (isInlineSearchActive) 1f else 0f,
        animationSpec = if (reduceAnimations) {
            androidx.compose.animation.core.snap()
        } else {
            tween(
                durationMillis = if (isInlineSearchActive) 210 else 160,
                easing = FastOutSlowInEasing
            )
        },
        label = "home_search_top_progress"
    )
    val clampedLift = searchLiftProgress.coerceIn(0f, 1f)
    val recommendationsReady = isInlineSearchActive && (reduceAnimations || clampedLift >= 0.96f)

    val isEnglish = isEnglishUi()
    val trimmedQuery = searchFieldValue.text.trim()
    val suggestionItems = remember(trimmedQuery, isIncognito, allHistory, recentHistory, searchSuggestions, openTabs, isEnglish) {
        val sourceHistory = if (allHistory.isNotEmpty()) allHistory else recentHistory
        com.example.ui.components.buildVelaSuggestionItems(
            trimmedQuery = trimmedQuery,
            isIncognito = isIncognito,
            history = sourceHistory,
            searchSuggestions = searchSuggestions,
            openTabs = openTabs
        )
    }
    val visibleRecentHistory = remember(recentHistory) {
        recentHistory.filterNot { UrlUtils.isSearchEnginePage(it.url, it.domain, it.title) }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(bgColor)
            .onGloballyPositioned { coords ->
                if (coords.isAttached) {
                    homeRootTopY = coords.positionInRoot().y
                }
            }
    ) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding(),
            contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 12.dp, bottom = 148.dp)
        ) {
            // Clean top spacing (theme toggle moved to Settings)
            item {
                Spacer(modifier = Modifier.height(42.dp))
            }

            // Centered Hero Brand Block + Inline Search Bar placeholder (tracks exact resting Y coordinate)
            item {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    if (isIncognito) {
                        Box(
                            modifier = Modifier
                                .size(82.dp)
                                .clip(CircleShape)
                                .background(MaterialTheme.colorScheme.primaryContainer),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.VisibilityOff,
                                contentDescription = tr("Aba anônima", "Incognito tab"),
                                tint = MaterialTheme.colorScheme.onPrimaryContainer,
                                modifier = Modifier.size(36.dp)
                            )
                        }
                    } else {
                        Box(
                            modifier = if (isDark) {
                                Modifier
                            } else {
                                Modifier.velaBlockShadow(shape = CircleShape, elevation = 10.dp)
                            }
                        ) {
                            VelaBadge(
                                size = 84.dp,
                                showWave = true,
                                backgroundColor = if (isDark) {
                                    MaterialTheme.colorScheme.primaryContainer
                                } else {
                                    MaterialTheme.colorScheme.surfaceContainerLowest
                                },
                                borderColor = if (isDark) {
                                    MaterialTheme.colorScheme.secondary.copy(alpha = 0.60f)
                                } else {
                                    MaterialTheme.colorScheme.secondary.copy(alpha = 0.55f)
                                },
                                onLightBackground = !isDark
                            )
                        }
                    }
                    Spacer(modifier = Modifier.height(14.dp))
                    Text(
                        text = if (isIncognito) tr("Guia anônima", "Incognito tab") else "Vela",
                        style = MaterialTheme.typography.headlineMedium.copy(
                            fontWeight = FontWeight.Medium,
                            fontSize = 30.sp
                        ),
                        color = textColor,
                        textAlign = TextAlign.Center
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    val trackerText = when {
                        isIncognito -> tr("Histórico e cookies não serão salvos", "History and cookies won't be saved")
                        settings.totalBlockedTrackers == 1L -> tr("1 rastreador bloqueado", "1 tracker blocked")
                        else -> tr("${settings.totalBlockedTrackers} rastreadores bloqueados", "${settings.totalBlockedTrackers} trackers blocked")
                    }
                    Text(
                        text = trackerText,
                        style = MaterialTheme.typography.labelLarge,
                        color = accentColor,
                        textAlign = TextAlign.Center
                    )

                    Spacer(modifier = Modifier.height(26.dp))

                    // Exact resting slot for the search pill — hidden while the live pill glides to the top
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .onGloballyPositioned { coords ->
                                if (!isInlineSearchActive && coords.isAttached) {
                                    restingSearchOffsetY = (coords.positionInRoot().y - homeRootTopY).coerceAtLeast(0f)
                                }
                            }
                            .graphicsLayer { alpha = if (clampedLift > 0.005f) 0f else 1f }
                    ) {
                        HomeSearchPill(
                            value = searchFieldValue,
                            placeholder = tr("Pesquisar ou digitar endereço", "Search or enter address"),
                            isEditing = false,
                            isIncognito = isIncognito,
                            isDark = isDark,
                            containerColor = searchPillColor,
                            textColor = textColor,
                            subTextColor = subTextColor,
                            accentColor = accentColor,
                            onValueChange = { },
                            onSubmit = { },
                            onActivate = {
                                isInlineSearchActive = true
                                onSearchQueryChange(searchFieldValue.text)
                            },
                            onVoiceSearch = onVoiceSearch
                        )
                    }
                }
                Spacer(modifier = Modifier.height(30.dp))
            }

            // Páginas recentes section (completely hidden when disabled in Settings)
            if (!isIncognito) {
                if (settings.showRecentHistoryOnHome) {
                    item {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = tr("Páginas recentes", "Recent pages"),
                                style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Medium),
                                color = textColor,
                                modifier = Modifier.weight(1f)
                            )
                            TextButton(
                                onClick = onOpenHistory,
                                modifier = Modifier.testTag("view_history_button")
                            ) {
                                Text(
                                    text = tr("Ver histórico", "View history"),
                                    style = MaterialTheme.typography.labelLarge,
                                    color = accentColor
                                )
                            }
                        }
                        Spacer(modifier = Modifier.height(10.dp))
                    }

                    if (visibleRecentHistory.isEmpty()) {
                        item {
                            Surface(
                                shape = RoundedCornerShape(24.dp),
                                color = cardColor,
                                border = cardBorder,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .then(
                                        if (isDark) Modifier
                                        else Modifier.velaBlockShadow(shape = RoundedCornerShape(24.dp), elevation = 6.dp)
                                    )
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 18.dp, vertical = 18.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(44.dp)
                                            .clip(CircleShape)
                                            .background(screenTones.iconWell),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(
                                            imageVector = Icons.Outlined.History,
                                            contentDescription = null,
                                            tint = subTextColor,
                                            modifier = Modifier.size(21.dp)
                                        )
                                    }
                                    Spacer(modifier = Modifier.width(14.dp))
                                    Column {
                                        Text(
                                            text = tr("Seu histórico está vazio", "Your history is empty"),
                                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                                            color = textColor
                                        )
                                        Spacer(modifier = Modifier.height(2.dp))
                                        Text(
                                            text = tr("As páginas reais que você visitar aparecerão aqui.", "Pages you visit will appear here."),
                                            style = MaterialTheme.typography.bodySmall,
                                            color = subTextColor
                                        )
                                    }
                                }
                            }
                        }
                    } else {
                        items(visibleRecentHistory, key = { it.id }) { entry ->
                            val itemInteraction = remember { MutableInteractionSource() }
                            Surface(
                                onClick = { onOpenUrl(entry.url) },
                                shape = RoundedCornerShape(20.dp),
                                color = cardColor,
                                border = cardBorder,
                                interactionSource = itemInteraction,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 5.dp)
                                    .then(
                                        if (isDark) Modifier
                                        else Modifier.velaInteractiveShadow(
                                            interactionSource = itemInteraction,
                                            shape = RoundedCornerShape(20.dp),
                                            restElevation = 6.dp,
                                            pressedElevation = 2.dp
                                        )
                                    )
                                    .pressScale(itemInteraction, 0.98f)
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 14.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(42.dp)
                                            .clip(CircleShape)
                                            .background(screenTones.iconWell),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(
                                            imageVector = Icons.Outlined.Public,
                                            contentDescription = null,
                                            tint = accentColor,
                                            modifier = Modifier.size(20.dp)
                                        )
                                    }
                                    Spacer(modifier = Modifier.width(12.dp))
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = entry.title,
                                            style = MaterialTheme.typography.titleSmall,
                                            color = textColor,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Text(
                                            text = entry.domain,
                                            style = MaterialTheme.typography.labelSmall.copy(fontFamily = RedHatMono),
                                            color = subTextColor,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text(
                                        text = formatRelativeTime(entry.visitedAt, isEnglish),
                                        style = MaterialTheme.typography.bodySmall,
                                        color = subTextColor
                                    )
                                }
                            }
                        }
                    }
                }
            } else {
                // Clean Incognito explanation card with direct exit action
                item {
                    Surface(
                        shape = RoundedCornerShape(24.dp),
                        color = cardColor,
                        border = cardBorder,
                        modifier = Modifier
                            .fillMaxWidth()
                            .then(
                                if (isDark) Modifier
                                else Modifier.velaBlockShadow(shape = RoundedCornerShape(24.dp), elevation = 6.dp)
                            )
                    ) {
                        Column(modifier = Modifier.padding(22.dp)) {
                            Text(
                                text = tr("Você está navegando de forma anônima", "You are browsing incognito"),
                                style = MaterialTheme.typography.titleLarge,
                                color = textColor
                            )
                            Spacer(modifier = Modifier.height(10.dp))
                            Text(
                                text = tr("O Vela não salvará seu histórico de navegação nem cookies desta sessão quando você fechar as guias anônimas.", "Vela won't save your browsing history or cookies from this session when you close your incognito tabs."),
                                style = MaterialTheme.typography.bodyMedium,
                                color = subTextColor
                            )
                            Spacer(modifier = Modifier.height(18.dp))
                            val exitInteraction = remember { MutableInteractionSource() }
                            Surface(
                                onClick = onExitIncognito,
                                shape = CircleShape,
                                color = MaterialTheme.colorScheme.primary,
                                contentColor = MaterialTheme.colorScheme.onPrimary,
                                interactionSource = exitInteraction,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(48.dp)
                                    .pressScale(exitInteraction, 0.96f)
                                    .testTag("exit_incognito_button")
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .padding(horizontal = 18.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.Center
                                ) {
                                    Icon(
                                        imageVector = Icons.Outlined.Close,
                                        contentDescription = null,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text(
                                        text = tr("Sair do modo anônimo", "Exit incognito mode"),
                                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold)
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        val dockLift = LocalVelaDockLift.current
        val showDockScrim by remember(isInlineSearchActive) {
            derivedStateOf { !isInlineSearchActive && dockLift.progress > 0.005f }
        }

        // Dimmed backdrop behind the rising dock & menu (never recomposes HomeScreen per frame)
        if (showDockScrim) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .zIndex(9f)
                    .graphicsLayer { alpha = dockLift.scrimAlpha }
                    .background(Color.Black)
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                        onClick = { dockLift.onDismissMenu() }
                    )
            )
        }

        // Square 5-button dock FIXED at the very bottom — rises smoothly with the 2-row menu when opened
        Box(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .zIndex(10f)
                .graphicsLayer {
                    translationY = if (isInlineSearchActive) 0f else dockLift.dockTranslationY
                }
        ) {
            VelaUnifiedBottomDock(
                isHomeMode = true,
                isIncognito = isIncognito,
                isTop = false,
                addressText = tr("Pesquisar ou digitar endereço", "Search or enter address"),
                canGoBack = canGoBack,
                canGoForward = canGoForward,
                tabCount = normalTabCount,
                isMenuOpen = isMenuOpen,
                isInlineEditing = isInlineSearchActive,
                onOpenOmnibox = {
                    isInlineSearchActive = true
                    onSearchQueryChange(searchFieldValue.text)
                },
                onBack = {
                    if (isInlineSearchActive) dismissInlineSearch()
                    onBack()
                },
                onForward = {
                    if (isInlineSearchActive) dismissInlineSearch()
                    onForward()
                },
                onHome = {
                    if (isInlineSearchActive) dismissInlineSearch()
                    onHome()
                },
                onOpenTabs = {
                    if (isInlineSearchActive) dismissInlineSearch()
                    onOpenTabs()
                },
                onOpenMenu = {
                    if (isInlineSearchActive) dismissInlineSearch()
                    onOpenMenu()
                },
                applyNavBarPadding = true,
                showDragHandle = !isInlineSearchActive
            )
        }

        // Solid dark theme-colored background while active search is open
        if (clampedLift > 0.004f) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .zIndex(18f)
                    .background(searchOverlayColors.overlayBackground.copy(alpha = clampedLift))
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                        onClick = { dismissInlineSearch() }
                    )
            )
        }

        // Exact same search pill smoothly gliding UP from its hero position to the TOP of the screen,
        // with zero overshoot and zero horizontal jump. Recommendations appear upward AFTER arrival.
        if (clampedLift > 0.004f || isInlineSearchActive) {
            val startDeltaY = (restingSearchOffsetY - topTargetOffsetY).coerceAtLeast(0f)
            val currentTranslateY = lerp(startDeltaY, 0f, clampedLift)
            val pillHorizontalPadding = androidx.compose.ui.unit.lerp(20.dp, 16.dp, clampedLift)

            Column(
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .fillMaxWidth()
                    .zIndex(22f)
                    .statusBarsPadding()
                    .padding(top = 10.dp)
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = pillHorizontalPadding)
                        .graphicsLayer {
                            translationY = currentTranslateY
                        }
                ) {
                    HomeSearchPill(
                        value = searchFieldValue,
                        placeholder = tr("Pesquisar ou digitar endereço", "Search or enter address"),
                        isEditing = isInlineSearchActive,
                        isIncognito = isIncognito,
                        isDark = isDark,
                        containerColor = androidx.compose.ui.graphics.lerp(
                            searchPillColor,
                            searchOverlayColors.pillColor,
                            clampedLift
                        ),
                        textColor = androidx.compose.ui.graphics.lerp(
                            textColor,
                            searchOverlayColors.textColor,
                            clampedLift
                        ),
                        subTextColor = androidx.compose.ui.graphics.lerp(
                            subTextColor,
                            searchOverlayColors.subTextColor,
                            clampedLift
                        ),
                        accentColor = androidx.compose.ui.graphics.lerp(
                            accentColor,
                            searchOverlayColors.accentColor,
                            clampedLift
                        ),
                        focusRequester = searchFocusRequester,
                        onValueChange = { next ->
                            searchFieldValue = next
                            onSearchQueryChange(next.text)
                        },
                        onSubmit = { q ->
                            dismissInlineSearch()
                            onSubmitSearch(q)
                        },
                        onActivate = { },
                        onVoiceSearch = {
                            dismissInlineSearch()
                            onVoiceSearch()
                        }
                    )
                }

                // Stacked recommendations appear AFTER the search bar reaches the top,
                // with imePadding kept solely on the list so the rising pill never relayouts.
                if (recommendationsReady && suggestionItems.isNotEmpty()) {
                    com.example.ui.components.VelaStackedSuggestionsList(
                        items = suggestionItems,
                        typedQuery = trimmedQuery,
                        isIncognito = isIncognito,
                        isDark = isDark,
                        textColor = searchOverlayColors.textColor,
                        subTextColor = searchOverlayColors.subTextColor,
                        accentColor = searchOverlayColors.accentColor,
                        overlayColors = searchOverlayColors,
                        revealReady = recommendationsReady,
                        maxHeight = 440.dp,
                        onSubmitQuery = { q ->
                            dismissInlineSearch()
                            onSubmitSearch(q)
                        },
                        onFillQuery = { filled ->
                            searchFieldValue = TextFieldValue(filled, TextRange(filled.length))
                            onSearchQueryChange(filled)
                        },
                        onSwitchToTab = { tabId ->
                            dismissInlineSearch()
                            onSwitchToTab(tabId)
                        },
                        modifier = Modifier.imePadding()
                    )
                }
            }
        }
    }

    if (shortcutDialogState != null) {
        ShortcutEditorDialog(
            state = shortcutDialogState,
            onTitleChange = onShortcutTitleChange,
            onUrlChange = onShortcutUrlChange,
            onDismiss = onDismissShortcutDialog,
            onConfirm = onSaveShortcutDialog
        )
    }
}

@Composable
private fun HomeSearchPill(
    value: TextFieldValue,
    placeholder: String,
    isEditing: Boolean,
    isIncognito: Boolean,
    isDark: Boolean,
    containerColor: Color,
    textColor: Color,
    subTextColor: Color,
    accentColor: Color,
    focusRequester: FocusRequester? = null,
    onValueChange: (TextFieldValue) -> Unit,
    onSubmit: (String) -> Unit,
    onActivate: () -> Unit,
    onVoiceSearch: () -> Unit
) {
    val searchInteraction = remember { MutableInteractionSource() }
    val voiceInteraction = remember { MutableInteractionSource() }
    val pillGlass = com.example.ui.components.rememberVelaGlassStyle(
        fallbackColor = containerColor,
        isHighlighted = isEditing,
        strong = true
    )
    Surface(
        shape = CircleShape,
        color = pillGlass.containerColor,
        border = if (pillGlass.isActive) {
            pillGlass.borderStroke
        } else if (isIncognito || isEditing) {
            null
        } else {
            BorderStroke(
                width = 1.dp,
                color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = if (isDark) 0.55f else 0.65f)
            )
        },
        modifier = Modifier
            .fillMaxWidth()
            .height(54.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxSize()
                .then(
                    if (pillGlass.fillBrush != null) Modifier.background(pillGlass.fillBrush, CircleShape)
                    else Modifier
                )
                .padding(horizontal = 4.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            if (isEditing) {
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
                            .testTag("home_search_input")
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
                            tint = subTextColor,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
            } else {
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .clip(CircleShape)
                        .clickable(
                            interactionSource = searchInteraction,
                            indication = LocalIndication.current,
                            onClick = onActivate
                        )
                        .pressScale(searchInteraction, 0.985f)
                        .padding(start = 16.dp, end = 8.dp)
                        .testTag("home_search_bar"),
                    contentAlignment = Alignment.CenterStart
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Outlined.Search,
                            contentDescription = null,
                            tint = accentColor,
                            modifier = Modifier.size(21.dp)
                        )
                        Spacer(modifier = Modifier.width(12.dp))
                        Text(
                            text = placeholder,
                            style = MaterialTheme.typography.bodyLarge,
                            color = subTextColor,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }

            IconButton(
                onClick = onVoiceSearch,
                interactionSource = voiceInteraction,
                modifier = Modifier
                    .size(48.dp)
                    .clip(CircleShape)
                    .pressScale(voiceInteraction, 0.90f)
                    .testTag("home_voice_button")
            ) {
                Icon(
                    imageVector = Icons.Outlined.Mic,
                    contentDescription = tr("Pesquisa por voz", "Voice search"),
                    tint = subTextColor,
                    modifier = Modifier.size(20.dp)
                )
            }
        }
    }
}

@Composable
private fun ShortcutManagerRow(
    shortcut: ShortcutEntity,
    canMoveUp: Boolean,
    canMoveDown: Boolean,
    textColor: Color,
    subTextColor: Color,
    onMoveUp: () -> Unit,
    onMoveDown: () -> Unit,
    onEdit: () -> Unit,
    onDelete: () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLowest,
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(38.dp)
                        .clip(CircleShape)
                        .background(MaterialTheme.colorScheme.secondaryContainer),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = UrlUtils.initialsFor(shortcut.title, shortcut.domain),
                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.onSecondaryContainer
                    )
                }
                Spacer(modifier = Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = shortcut.title,
                        style = MaterialTheme.typography.titleSmall,
                        color = textColor,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = shortcut.domain,
                        style = MaterialTheme.typography.labelSmall.copy(fontFamily = RedHatMono),
                        color = subTextColor,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
            Spacer(modifier = Modifier.height(4.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceEvenly,
                verticalAlignment = Alignment.CenterVertically
            ) {
                val upInteraction = remember { MutableInteractionSource() }
                IconButton(
                    onClick = onMoveUp,
                    enabled = canMoveUp,
                    interactionSource = upInteraction,
                    modifier = Modifier
                        .pressScale(upInteraction, 0.90f)
                        .testTag("shortcut_move_up_${shortcut.id}")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.ArrowUpward,
                        contentDescription = tr("Mover para cima", "Move up"),
                        tint = if (canMoveUp) textColor else subTextColor.copy(alpha = 0.35f),
                        modifier = Modifier.size(20.dp)
                    )
                }
                val downInteraction = remember { MutableInteractionSource() }
                IconButton(
                    onClick = onMoveDown,
                    enabled = canMoveDown,
                    interactionSource = downInteraction,
                    modifier = Modifier
                        .pressScale(downInteraction, 0.90f)
                        .testTag("shortcut_move_down_${shortcut.id}")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.ArrowDownward,
                        contentDescription = tr("Mover para baixo", "Move down"),
                        tint = if (canMoveDown) textColor else subTextColor.copy(alpha = 0.35f),
                        modifier = Modifier.size(20.dp)
                    )
                }
                val editInteraction = remember { MutableInteractionSource() }
                IconButton(
                    onClick = onEdit,
                    interactionSource = editInteraction,
                    modifier = Modifier
                        .pressScale(editInteraction, 0.90f)
                        .testTag("shortcut_edit_${shortcut.id}")
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Edit,
                        contentDescription = tr("Editar atalho", "Edit shortcut"),
                        tint = MaterialTheme.colorScheme.secondary,
                        modifier = Modifier.size(20.dp)
                    )
                }
                val deleteInteraction = remember { MutableInteractionSource() }
                IconButton(
                    onClick = onDelete,
                    interactionSource = deleteInteraction,
                    modifier = Modifier
                        .pressScale(deleteInteraction, 0.90f)
                        .testTag("shortcut_delete_${shortcut.id}")
                ) {
                    Icon(
                        imageVector = Icons.Outlined.DeleteOutline,
                        contentDescription = tr("Excluir atalho", "Delete shortcut"),
                        tint = MaterialTheme.colorScheme.error,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun ShortcutTile(
    shortcut: ShortcutEntity,
    editing: Boolean,
    onClick: () -> Unit,
    onDelete: () -> Unit,
    textColor: Color,
    modifier: Modifier = Modifier
) {
    val palette = listOf(
        MaterialTheme.colorScheme.primaryContainer to MaterialTheme.colorScheme.onPrimaryContainer,
        MaterialTheme.colorScheme.secondaryContainer to MaterialTheme.colorScheme.onSecondaryContainer,
        MaterialTheme.colorScheme.tertiaryContainer to MaterialTheme.colorScheme.onTertiaryContainer,
        MaterialTheme.colorScheme.surfaceContainerHigh to MaterialTheme.colorScheme.onSurface
    )
    val (bg, fg) = palette[(shortcut.title.hashCode().let { if (it < 0) -it else it }) % palette.size]
    val interaction = remember { MutableInteractionSource() }

    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = modifier
            .clip(RoundedCornerShape(16.dp))
            .pressScale(interaction, 0.93f)
            .clickable(
                interactionSource = interaction,
                indication = null,
                onClick = { if (editing) onDelete() else onClick() }
            )
    ) {
        Box(contentAlignment = Alignment.TopEnd) {
            val tileGlass = com.example.ui.components.rememberVelaGlassStyle(
                fallbackColor = bg,
                isHighlighted = false,
                strong = true
            )
            Box(
                modifier = Modifier
                    .size(56.dp)
                    .clip(CircleShape)
                    .background(tileGlass.containerColor)
                    .then(
                        if (tileGlass.fillBrush != null) Modifier.background(tileGlass.fillBrush, CircleShape)
                        else Modifier
                    )
                    .then(
                        if (tileGlass.borderStroke != null) Modifier.border(tileGlass.borderStroke, CircleShape)
                        else Modifier
                    )
                    .indication(interaction, LocalIndication.current),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = UrlUtils.initialsFor(shortcut.title, shortcut.domain),
                    style = MaterialTheme.typography.titleMedium.copy(
                        fontWeight = FontWeight.Bold,
                        fontSize = 15.sp
                    ),
                    color = fg
                )
            }
            if (editing) {
                Box(
                    modifier = Modifier
                        .size(20.dp)
                        .clip(CircleShape)
                        .background(MaterialTheme.colorScheme.error),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Close,
                        contentDescription = tr("Remover atalho", "Remove shortcut"),
                        tint = Color.White,
                        modifier = Modifier.size(13.dp)
                    )
                }
            }
        }
        Spacer(modifier = Modifier.height(6.dp))
        Text(
            text = shortcut.title,
            style = MaterialTheme.typography.labelMedium,
            color = textColor,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            textAlign = TextAlign.Center
        )
    }
}

@Composable
private fun AddShortcutTile(
    onClick: () -> Unit,
    textColor: Color,
    circleColor: Color,
    modifier: Modifier = Modifier
) {
    val interaction = remember { MutableInteractionSource() }
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = modifier
            .clip(RoundedCornerShape(16.dp))
            .pressScale(interaction, 0.93f)
            .clickable(
                interactionSource = interaction,
                indication = null,
                onClick = onClick
            )
            .testTag("add_shortcut_tile")
    ) {
        Box(
            modifier = Modifier
                .size(58.dp)
                .clip(CircleShape)
                .background(circleColor)
                .indication(interaction, LocalIndication.current),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = Icons.Outlined.Add,
                contentDescription = tr("Adicionar atalho", "Add shortcut"),
                tint = textColor,
                modifier = Modifier.size(24.dp)
            )
        }
        Spacer(modifier = Modifier.height(6.dp))
        Text(
            text = tr("Adicionar", "Add"),
            style = MaterialTheme.typography.labelMedium,
            color = textColor,
            maxLines = 1,
            textAlign = TextAlign.Center
        )
    }
}

@Composable
private fun ShortcutEditorDialog(
    state: ShortcutDialogState,
    onTitleChange: (String) -> Unit,
    onUrlChange: (String) -> Unit,
    onDismiss: () -> Unit,
    onConfirm: () -> Unit
) {
    val isEditing = state.editingShortcut != null
    AlertDialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(
            dismissOnClickOutside = false,
            dismissOnBackPress = true
        ),
        title = {
            Text(
                text = if (isEditing) tr("Editar atalho", "Edit shortcut") else tr("Novo atalho", "New shortcut"),
                style = MaterialTheme.typography.titleLarge
            )
        },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedTextField(
                    value = state.title,
                    onValueChange = onTitleChange,
                    label = { Text(tr("Nome", "Name")) },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("shortcut_title_input")
                )
                OutlinedTextField(
                    value = state.url,
                    onValueChange = onUrlChange,
                    label = { Text(tr("Endereço (ex: wikipedia.org)", "Address (e.g., wikipedia.org)")) },
                    singleLine = true,
                    isError = state.errorMessage != null,
                    supportingText = state.errorMessage?.let { msg ->
                        { Text(text = msg) }
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("shortcut_url_input")
                )
            }
        },
        confirmButton = {
            TextButton(
                onClick = onConfirm,
                enabled = state.url.isNotBlank(),
                modifier = Modifier.testTag("shortcut_save_button")
            ) {
                Text(tr("Salvar", "Save"))
            }
        },
        dismissButton = {
            TextButton(
                onClick = onDismiss,
                modifier = Modifier.testTag("shortcut_cancel_button")
            ) {
                Text(tr("Cancelar", "Cancel"))
            }
        }
    )
}

@Composable
private fun InlineSuggestionRow(
    icon: ImageVector,
    title: String,
    subtitle: String?,
    containerColor: Color,
    textColor: Color,
    subTextColor: Color,
    accentColor: Color,
    highlightSubtitle: Boolean = false,
    trailingIcon: ImageVector,
    onClick: () -> Unit,
    onTrailingClick: () -> Unit
) {
    val rowInteraction = remember { MutableInteractionSource() }
    val trailingInteraction = remember { MutableInteractionSource() }
    Surface(
        onClick = onClick,
        shape = CircleShape,
        color = containerColor,
        interactionSource = rowInteraction,
        modifier = Modifier
            .fillMaxWidth()
            .pressScale(rowInteraction, 0.98f)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 10.dp, end = 4.dp, top = 4.dp, bottom = 4.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(36.dp)
                    .clip(CircleShape)
                    .background(accentColor.copy(alpha = 0.14f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = accentColor,
                    modifier = Modifier.size(18.dp)
                )
            }
            Spacer(modifier = Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.bodyMedium,
                    color = textColor,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                if (!subtitle.isNullOrBlank()) {
                    Text(
                        text = subtitle,
                        style = MaterialTheme.typography.labelSmall,
                        color = if (highlightSubtitle) accentColor else subTextColor,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
            IconButton(
                onClick = onTrailingClick,
                interactionSource = trailingInteraction,
                modifier = Modifier.pressScale(trailingInteraction, 0.90f)
            ) {
                Icon(
                    imageVector = trailingIcon,
                    contentDescription = tr("Preencher na barra", "Fill in address bar"),
                    tint = subTextColor,
                    modifier = Modifier.size(18.dp)
                )
            }
        }
    }
}

private fun formatRelativeTime(timestampMs: Long, isEnglish: Boolean): String {
    val diff = (System.currentTimeMillis() - timestampMs).coerceAtLeast(0L)
    val mins = TimeUnit.MILLISECONDS.toMinutes(diff)
    val hours = TimeUnit.MILLISECONDS.toHours(diff)
    val days = TimeUnit.MILLISECONDS.toDays(diff)
    return if (isEnglish) {
        when {
            mins < 1 -> "Now"
            mins < 60 -> "${mins}m ago"
            hours < 24 -> if (hours == 1L) "1 hour ago" else "$hours hours ago"
            days == 1L -> "Yesterday"
            else -> "$days days ago"
        }
    } else {
        when {
            mins < 1 -> "Agora"
            mins < 60 -> "Há $mins min"
            hours < 24 -> if (hours == 1L) "Há 1 hora" else "Há $hours horas"
            days == 1L -> "Ontem"
            else -> "Há $days dias"
        }
    }
}
