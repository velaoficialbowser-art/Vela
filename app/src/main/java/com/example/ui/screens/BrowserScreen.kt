package com.example.ui.screens

import android.annotation.SuppressLint
import android.graphics.Bitmap
import android.os.Build
import android.os.Handler
import android.os.Looper
import android.view.ViewGroup
import android.webkit.CookieManager
import android.webkit.GeolocationPermissions
import android.webkit.PermissionRequest
import android.webkit.RenderProcessGoneDetail
import android.webkit.WebChromeClient
import android.webkit.WebResourceError
import android.webkit.WebResourceRequest
import android.webkit.WebResourceResponse
import android.webkit.WebSettings
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.ErrorOutline
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.KeyboardArrowDown
import androidx.compose.material.icons.outlined.KeyboardArrowUp
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.LockOpen
import androidx.compose.material.icons.outlined.MoreVert
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.outlined.WifiOff
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.compose.ui.zIndex
import com.example.data.BrowserTab
import com.example.data.CookiePolicy
import com.example.data.HistoryEntity
import com.example.data.PageErrorState
import com.example.data.PermissionDecision
import com.example.data.SitePermissions
import com.example.data.ToolbarPosition
import com.example.data.TrackerBlocker
import com.example.data.UrlUtils
import com.example.data.UserSettings
import com.example.ui.components.LocalVelaDockLift
import com.example.ui.components.TabCounterButton
import com.example.ui.components.VelaMotion
import com.example.ui.components.VelaStackedSuggestionsList
import com.example.ui.components.VelaTopSearchPill
import com.example.ui.components.VelaUnifiedBottomDock
import com.example.ui.components.buildVelaSuggestionItems
import com.example.ui.components.pressScale
import com.example.ui.components.rememberVelaSearchOverlayColors
import com.example.ui.components.velaBlockShadow
import com.example.ui.i18n.VelaLang
import com.example.ui.i18n.isEnglishUi
import com.example.ui.i18n.tr
import com.example.ui.theme.RedHatMono
import com.example.ui.viewmodel.BrowserViewModel
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

@SuppressLint("SetJavaScriptEnabled")
@Composable
fun BrowserScreen(
    tab: BrowserTab,
    tabCount: Int,
    settings: UserSettings,
    isToolbarVisible: Boolean,
    showFindInPage: Boolean,
    findQuery: String,
    findMatches: Pair<Int, Int>,
    viewModel: BrowserViewModel,
    onBack: () -> Unit,
    onForward: () -> Unit,
    onHome: () -> Unit,
    onOpenTabs: () -> Unit,
    onOpenMenu: () -> Unit,
    onOpenOmnibox: (String) -> Unit,
    onOpenSecurity: () -> Unit,
    onReloadOrStop: () -> Unit,
    onFindQueryChange: (String) -> Unit,
    onFindNext: (Boolean) -> Unit,
    onCloseFind: () -> Unit,
    onCloseReaderMode: () -> Unit,
    isMenuOpen: Boolean = false,
    allHistory: List<HistoryEntity> = emptyList(),
    openTabs: List<BrowserTab> = emptyList(),
    searchSuggestions: List<String> = emptyList(),
    onSearchQueryChange: (String) -> Unit = {},
    onSubmitSearch: (String) -> Unit = {},
    onSwitchToTab: (String) -> Unit = {},
    onVoiceSearch: () -> Unit = {},
    onClearSearchSuggestions: () -> Unit = {}
) {
    val latestSettings by rememberUpdatedState(settings)

    val animatedProgress by animateFloatAsState(
        targetValue = if (tab.isLoading) tab.progress.coerceIn(0.06f, 0.96f) else 0f,
        animationSpec = tween(durationMillis = 220),
        label = "page_progress"
    )

    val dockLift = LocalVelaDockLift.current
    val webViewBgArgb = MaterialTheme.colorScheme.surface.toArgb()
    val isDark = MaterialTheme.colorScheme.surface.luminance() < 0.5f
    val searchOverlayColors = rememberVelaSearchOverlayColors(isDark = isDark)
    val addressPillColor = if (isDark) {
        MaterialTheme.colorScheme.surfaceContainerHigh
    } else {
        MaterialTheme.colorScheme.surfaceContainerLowest
    }
    val addressTextColor = MaterialTheme.colorScheme.onSurface
    val addressSubTextColor = MaterialTheme.colorScheme.onSurfaceVariant

    // Inline search overlay kept inside BrowserScreen (never switches to another screen)
    var isInlineSearchActive by remember { mutableStateOf(false) }
    var searchFieldValue by remember { mutableStateOf(TextFieldValue("")) }
    var sawImeOpen by remember { mutableStateOf(false) }
    val searchFocusRequester = remember { FocusRequester() }
    val focusManager = LocalFocusManager.current
    val keyboardController = LocalSoftwareKeyboardController.current
    val density = LocalDensity.current
    val imeOpen = WindowInsets.ime.getBottom(density) > 0

    fun openInlineSearch() {
        val currentUrl = tab.url
        searchFieldValue = TextFieldValue(
            text = currentUrl,
            selection = TextRange(0, currentUrl.length)
        )
        isInlineSearchActive = true
        sawImeOpen = false
        onSearchQueryChange(currentUrl)
    }

    fun dismissInlineSearch() {
        isInlineSearchActive = false
        sawImeOpen = false
        onClearSearchSuggestions()
        focusManager.clearFocus()
        keyboardController?.hide()
    }

    LaunchedEffect(isInlineSearchActive) {
        if (isInlineSearchActive) {
            sawImeOpen = false
            withFrameNanos { }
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

    val reduceAnimations = com.example.ui.components.LocalReduceAnimations.current
    val overlayAlpha by animateFloatAsState(
        targetValue = if (isInlineSearchActive) 1f else 0f,
        animationSpec = if (reduceAnimations) androidx.compose.animation.core.snap() else VelaMotion.DampedFloatSpec,
        label = "browser_search_overlay_alpha"
    )
    val clampedOverlay = overlayAlpha.coerceIn(0f, 1f)
    val isDockLifted by remember {
        derivedStateOf { dockLift.progress > 0.005f }
    }
    val shouldShowDock = isToolbarVisible || isMenuOpen || isInlineSearchActive || isDockLifted
    var measuredDockHeightPx by remember { mutableIntStateOf(0) }
    val fallbackDockHeightPx = with(density) { 104.dp.toPx() }
    val dockHideProgress by animateFloatAsState(
        targetValue = if (shouldShowDock) 0f else 1f,
        animationSpec = if (reduceAnimations) {
            androidx.compose.animation.core.snap()
        } else {
            tween(durationMillis = 180, easing = FastOutSlowInEasing)
        },
        label = "browser_dock_hide"
    )
    val isEnglish = isEnglishUi()
    val trimmedQuery = searchFieldValue.text.trim()
    val suggestionItems = remember(trimmedQuery, tab.isIncognito, allHistory, searchSuggestions, openTabs, isEnglish) {
        buildVelaSuggestionItems(
            trimmedQuery = trimmedQuery,
            isIncognito = tab.isIncognito,
            history = allHistory,
            searchSuggestions = searchSuggestions,
            openTabs = openTabs
        )
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.surface)
    ) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .statusBarsPadding()
    ) {
        // Fixed top search/address bar matching the exact HomeScreen pill during active browsing
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(MaterialTheme.colorScheme.surface)
                .padding(horizontal = 16.dp, vertical = 10.dp)
        ) {
            val addressInteraction = remember { MutableInteractionSource() }
            Surface(
                shape = CircleShape,
                color = addressPillColor,
                border = androidx.compose.foundation.BorderStroke(
                    width = 1.dp,
                    color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = if (isDark) 0.55f else 0.65f)
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(54.dp)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(horizontal = 4.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    val securityInteraction = remember { MutableInteractionSource() }
                    IconButton(
                        onClick = onOpenSecurity,
                        interactionSource = securityInteraction,
                        modifier = Modifier
                            .size(48.dp)
                            .clip(CircleShape)
                            .pressScale(securityInteraction, 0.90f)
                            .testTag("security_icon_button")
                    ) {
                        Icon(
                            imageVector = if (tab.isSecure) Icons.Outlined.Lock else Icons.Outlined.LockOpen,
                            contentDescription = if (tab.isSecure) tr("Conexão segura", "Secure connection") else tr("Conexão não segura", "Insecure connection"),
                            tint = if (!tab.isSecure) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.secondary,
                            modifier = Modifier.size(19.dp)
                        )
                    }
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .clip(CircleShape)
                            .clickable(
                                interactionSource = addressInteraction,
                                indication = androidx.compose.foundation.LocalIndication.current,
                                onClick = { openInlineSearch() }
                            )
                            .pressScale(addressInteraction, 0.985f)
                            .padding(horizontal = 4.dp)
                            .testTag("address_bar_button"),
                        contentAlignment = Alignment.CenterStart
                    ) {
                        Text(
                            text = UrlUtils.displayUrl(tab.url).ifBlank { tr("Pesquisar ou digitar endereço", "Search or enter address") },
                            style = MaterialTheme.typography.bodyLarge.copy(fontFamily = RedHatMono),
                            color = addressTextColor,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    val reloadInteraction = remember { MutableInteractionSource() }
                    IconButton(
                        onClick = onReloadOrStop,
                        interactionSource = reloadInteraction,
                        modifier = Modifier
                            .size(48.dp)
                            .clip(CircleShape)
                            .pressScale(reloadInteraction, 0.90f)
                            .testTag("reload_button")
                    ) {
                        Icon(
                            imageVector = if (tab.isLoading) Icons.Outlined.Close else Icons.Outlined.Refresh,
                            contentDescription = if (tab.isLoading) tr("Parar carregamento", "Stop loading") else tr("Recarregar", "Reload"),
                            tint = addressSubTextColor,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
            }
            if (animatedProgress > 0f) {
                Spacer(modifier = Modifier.height(6.dp))
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(2.5.dp)
                        .clip(CircleShape)
                        .background(MaterialTheme.colorScheme.surfaceContainerHighest)
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth(animatedProgress.coerceIn(0f, 1f))
                            .height(2.5.dp)
                            .clip(CircleShape)
                            .background(MaterialTheme.colorScheme.secondary)
                    )
                }
            }
        }

        // Find in page bar
        AnimatedVisibility(
            visible = showFindInPage,
            enter = expandVertically() + fadeIn(),
            exit = shrinkVertically() + fadeOut()
        ) {
            FindInPageBar(
                query = findQuery,
                matches = findMatches,
                onQueryChange = onFindQueryChange,
                onPrev = { onFindNext(false) },
                onNext = { onFindNext(true) },
                onClose = onCloseFind
            )
        }

        // Content area (WebView, Reader Mode, or Offline/Error State)
        Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
            // Live real WebView retained per tab ID, recreated cleanly if the renderer process crashes
            key(tab.id, tab.rendererGeneration) {
                AndroidView(
                    modifier = Modifier.fillMaxSize(),
                    factory = { context ->
                        val cached = viewModel.getWebView(tab.id)
                        val webView = if (cached != null) {
                            // Prevent IllegalStateException: The specified child already has a parent
                            (cached.parent as? ViewGroup)?.removeView(cached)
                            cached
                        } else {
                            WebView(context).apply {
                                layoutParams = ViewGroup.LayoutParams(
                                    ViewGroup.LayoutParams.MATCH_PARENT,
                                    ViewGroup.LayoutParams.MATCH_PARENT
                                )
                                configureWebView(
                                    webView = this,
                                    tabId = tab.id,
                                    isIncognito = tab.isIncognito,
                                    settings = latestSettings,
                                    getSettings = { latestSettings },
                                    viewModel = viewModel
                                )
                                viewModel.registerWebView(tab.id, this)
                            }
                        }
                        webView.onResume()
                        webView.setBackgroundColor(webViewBgArgb)
                        if (tab.url.isNotBlank() && tab.errorState == null) {
                            val currentUrl = webView.url
                            if (currentUrl.isNullOrBlank() || currentUrl == "about:blank") {
                                viewModel.setPageHostForTab(tab.id, UrlUtils.extractDomain(tab.url))
                                webView.loadUrl(tab.url)
                            }
                        }
                        webView
                    },
                    update = { webView ->
                        try {
                            val applied = webView.tag as? WebViewAppliedConfig
                            if (applied == null || applied.bgArgb != webViewBgArgb) {
                                webView.setBackgroundColor(webViewBgArgb)
                            }
                            if (applied == null || applied.textZoom != settings.textZoomPercent) {
                                webView.settings.textZoom = settings.textZoomPercent
                            }
                            if (applied == null || applied.cookiePolicy != settings.cookiePolicy) {
                                val cm = CookieManager.getInstance()
                                if (tab.isIncognito) {
                                    cm.setAcceptThirdPartyCookies(webView, false)
                                } else {
                                    when (settings.cookiePolicy) {
                                        CookiePolicy.ALLOW_ALL -> {
                                            cm.setAcceptCookie(true)
                                            cm.setAcceptThirdPartyCookies(webView, true)
                                        }
                                        CookiePolicy.BLOCK_THIRD_PARTY -> {
                                            cm.setAcceptCookie(true)
                                            cm.setAcceptThirdPartyCookies(webView, false)
                                        }
                                        CookiePolicy.BLOCK_ALL -> {
                                            cm.setAcceptCookie(false)
                                            cm.setAcceptThirdPartyCookies(webView, false)
                                        }
                                    }
                                }
                            }
                            if (applied == null ||
                                applied.bgArgb != webViewBgArgb ||
                                applied.textZoom != settings.textZoomPercent ||
                                applied.cookiePolicy != settings.cookiePolicy
                            ) {
                                webView.tag = WebViewAppliedConfig(
                                    bgArgb = webViewBgArgb,
                                    textZoom = settings.textZoomPercent,
                                    cookiePolicy = settings.cookiePolicy
                                )
                            }
                            if (tab.url.isNotBlank() && tab.errorState == null) {
                                val currentUrl = webView.url
                                if (currentUrl.isNullOrBlank() || currentUrl == "about:blank") {
                                    viewModel.setPageHostForTab(tab.id, UrlUtils.extractDomain(tab.url))
                                    webView.loadUrl(tab.url)
                                }
                            }
                        } catch (_: Throwable) {
                        }
                    },
                    onRelease = { webView ->
                        // Detach without destroying so tab state survives screen transitions
                        (webView.parent as? ViewGroup)?.removeView(webView)
                    }
                )
            }

            // Reader Mode Overlay
            if (tab.isReaderMode && tab.readerContent != null) {
                ReaderModeOverlay(
                    title = tab.readerContent.title,
                    siteName = tab.readerContent.siteName,
                    paragraphs = tab.readerContent.paragraphs,
                    textZoomPercent = settings.textZoomPercent,
                    onClose = onCloseReaderMode
                )
            }

            // Real Offline / Error state overlay
            val err = tab.errorState
            if (err != null) {
                PageErrorOverlay(
                    error = err,
                    onRetry = onReloadOrStop
                )
            }
        }
    }

        // Dimmed backdrop behind the rising dock & menu (never recomposes BrowserScreen per frame)
        if (isDockLifted) {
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

        // 5-button navigation dock (square when closed, rises smoothly with the 2-row menu when opened,
        // and slides down out of view when scrolling down on a web page)
        Box(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .zIndex(10f)
                .onSizeChanged { if (it.height > 0) measuredDockHeightPx = it.height }
                .graphicsLayer {
                    val hideOffset = dockHideProgress * (
                        if (measuredDockHeightPx > 0) measuredDockHeightPx.toFloat() else fallbackDockHeightPx
                    )
                    translationY = dockLift.dockTranslationY + hideOffset
                }
        ) {
            VelaUnifiedBottomDock(
                isHomeMode = false,
                isIncognito = tab.isIncognito,
                isTop = false,
                addressText = UrlUtils.displayUrl(tab.url),
                isSecure = tab.isSecure,
                isLoading = tab.isLoading,
                progress = 0f,
                canGoBack = tab.canGoBack || tab.url.isNotBlank(),
                canGoForward = tab.canGoForward,
                tabCount = tabCount,
                isMenuOpen = isMenuOpen,
                onOpenOmnibox = { openInlineSearch() },
                onOpenSecurity = onOpenSecurity,
                onReloadOrStop = onReloadOrStop,
                onBack = onBack,
                onForward = onForward,
                onHome = onHome,
                onOpenTabs = onOpenTabs,
                onOpenMenu = onOpenMenu
            )
        }

        // Solid dark theme-colored inline search overlay (no navigation to another screen)
        if (clampedOverlay > 0.004f || isInlineSearchActive) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .zIndex(18f)
                    .background(searchOverlayColors.overlayBackground.copy(alpha = clampedOverlay))
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                        onClick = { dismissInlineSearch() }
                    )
            )

            Column(
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .fillMaxWidth()
                    .zIndex(22f)
                    .statusBarsPadding()
                    .imePadding()
                    .padding(top = 10.dp)
                    .graphicsLayer { alpha = clampedOverlay }
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp)
                ) {
                    VelaTopSearchPill(
                        value = searchFieldValue,
                        placeholder = tr("Pesquisar ou digitar endereço", "Search or enter address"),
                        isIncognito = tab.isIncognito,
                        isDark = isDark,
                        containerColor = searchOverlayColors.pillColor,
                        textColor = searchOverlayColors.textColor,
                        subTextColor = searchOverlayColors.subTextColor,
                        accentColor = searchOverlayColors.accentColor,
                        borderColor = searchOverlayColors.pillBorderColor,
                        focusRequester = searchFocusRequester,
                        onValueChange = { next ->
                            searchFieldValue = next
                            onSearchQueryChange(next.text)
                        },
                        onSubmit = { q ->
                            dismissInlineSearch()
                            onSubmitSearch(q)
                        },
                        onVoiceSearch = {
                            dismissInlineSearch()
                            onVoiceSearch()
                        },
                        inputTestTag = "browser_inline_search_input"
                    )
                }

                if (isInlineSearchActive && suggestionItems.isNotEmpty()) {
                    VelaStackedSuggestionsList(
                        items = suggestionItems,
                        typedQuery = trimmedQuery,
                        isIncognito = tab.isIncognito,
                        isDark = isDark,
                        textColor = searchOverlayColors.textColor,
                        subTextColor = searchOverlayColors.subTextColor,
                        accentColor = searchOverlayColors.accentColor,
                        overlayColors = searchOverlayColors,
                        revealReady = isInlineSearchActive,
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
                        }
                    )
                }
            }
        }
    }
}

@SuppressLint("SetJavaScriptEnabled")
private fun configureWebView(
    webView: WebView,
    tabId: String,
    isIncognito: Boolean,
    settings: UserSettings,
    getSettings: () -> UserSettings,
    viewModel: BrowserViewModel
) {
    webView.setLayerType(android.view.View.LAYER_TYPE_HARDWARE, null)
    with(webView.settings) {
        javaScriptEnabled = true
        domStorageEnabled = !isIncognito
        databaseEnabled = !isIncognito
        @Suppress("DEPRECATION")
        saveFormData = !isIncognito
        loadWithOverviewMode = true
        useWideViewPort = true
        setSupportZoom(true)
        builtInZoomControls = true
        displayZoomControls = false
        textZoom = settings.textZoomPercent
        mixedContentMode = if (settings.httpsOnly) {
            WebSettings.MIXED_CONTENT_NEVER_ALLOW
        } else {
            WebSettings.MIXED_CONTENT_COMPATIBILITY_MODE
        }
        cacheMode = if (isIncognito) WebSettings.LOAD_NO_CACHE else WebSettings.LOAD_DEFAULT
        mediaPlaybackRequiresUserGesture = true
        javaScriptCanOpenWindowsAutomatically = false
        setSupportMultipleWindows(true)
    }

    if (isIncognito) {
        CookieManager.getInstance().setAcceptThirdPartyCookies(webView, false)
        webView.clearFormData()
        webView.clearHistory()
    }

    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
        runCatching {
            webView.setRendererPriorityPolicy(WebView.RENDERER_PRIORITY_IMPORTANT, true)
        }
    }

    webView.setOnScrollChangeListener { _, _, scrollY, _, oldScrollY ->
        if (scrollY <= 4) {
            viewModel.setToolbarVisible(true)
        } else {
            viewModel.onScrollDirection(scrollY - oldScrollY)
        }
    }

    webView.setDownloadListener { url, userAgent, contentDisposition, mimeType, _ ->
        viewModel.startDownload(url, userAgent, contentDisposition, mimeType)
    }

    val mainHandler = Handler(Looper.getMainLooper())

    webView.webViewClient = object : WebViewClient() {
        override fun shouldInterceptRequest(
            view: WebView?,
            request: WebResourceRequest?
        ): WebResourceResponse? {
            // IMPORTANT: Runs on Chromium IO thread — NEVER call view.url or any WebView method here!
            return try {
                if (getSettings().blockTrackers && request?.isForMainFrame != true) {
                    val pageHost = viewModel.getPageHostForTab(tabId)
                    if (!viewModel.isHostAllowlisted(pageHost) &&
                        com.example.data.AdBlockEngine.shouldBlock(
                            requestUri = request?.url,
                            pageHost = pageHost,
                            isMainFrame = false
                        )
                    ) {
                        mainHandler.post { viewModel.onTrackerBlocked(tabId) }
                        return com.example.data.AdBlockEngine.emptyBlockedResponse()
                    }
                }
                null
            } catch (_: Throwable) {
                null
            }
        }

        override fun shouldOverrideUrlLoading(
            view: WebView?,
            request: WebResourceRequest?
        ): Boolean {
            return try {
                val uri = request?.url ?: return false
                val scheme = uri.scheme?.lowercase() ?: return false
                if (scheme == "http" && getSettings().httpsOnly && request.isForMainFrame) {
                    val upgraded = uri.buildUpon().scheme("https").build().toString()
                    viewModel.setPageHostForTab(tabId, UrlUtils.extractDomain(upgraded))
                    view?.loadUrl(upgraded)
                    return true
                }
                !(scheme == "http" || scheme == "https")
            } catch (_: Throwable) {
                false
            }
        }

        override fun onPageStarted(view: WebView?, url: String?, favicon: Bitmap?) {
            if (!url.isNullOrBlank()) {
                viewModel.setPageHostForTab(tabId, UrlUtils.extractDomain(url))
                mainHandler.post { viewModel.onPageStarted(tabId, url) }
            }
        }

        override fun onPageFinished(view: WebView?, url: String?) {
            if (!url.isNullOrBlank()) {
                viewModel.setPageHostForTab(tabId, UrlUtils.extractDomain(url))
                val pageTitle = try { view?.title } catch (_: Throwable) { null }
                val issuer = try {
                    view?.certificate?.issuedBy?.cName ?: view?.certificate?.issuedBy?.oName
                } catch (_: Throwable) {
                    null
                }
                mainHandler.post { viewModel.onPageFinished(tabId, url, pageTitle, issuer) }
            }
        }

        override fun onReceivedError(
            view: WebView?,
            request: WebResourceRequest?,
            error: WebResourceError?
        ) {
            if (request?.isForMainFrame == true) {
                val code = try { error?.errorCode ?: -1 } catch (_: Throwable) { -1 }
                val fallbackErr = VelaLang.tr("Não foi possível carregar a página.", "Could not load page.")
                val desc = try { error?.description?.toString() ?: fallbackErr } catch (_: Throwable) {
                    fallbackErr
                }
                mainHandler.post { viewModel.onPageError(tabId, code, desc) }
            }
        }

        override fun onRenderProcessGone(
            view: WebView?,
            detail: RenderProcessGoneDetail?
        ): Boolean {
            val didCrash = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                runCatching { detail?.didCrash() ?: false }.getOrDefault(false)
            } else {
                false
            }
            viewModel.recoverFromRendererCrash(tabId, didCrash)
            return true
        }
    }

    webView.webChromeClient = object : WebChromeClient() {
        override fun onProgressChanged(view: WebView?, newProgress: Int) {
            mainHandler.post { viewModel.updateTabProgress(tabId, newProgress) }
        }

        override fun onCreateWindow(
            view: WebView?,
            isDialog: Boolean,
            isUserGesture: Boolean,
            resultMsg: android.os.Message?
        ): Boolean {
            return try {
                val parentView = view ?: return false
                val targetUrl = parentView.hitTestResult?.extra
                val pageHost = viewModel.getPageHostForTab(tabId)
                val blockingEnabled = getSettings().blockTrackers && !viewModel.isHostAllowlisted(pageHost)
                if (blockingEnabled && (!isUserGesture || com.example.data.AdBlockEngine.shouldBlockPopup(targetUrl, pageHost))) {
                    mainHandler.post { viewModel.onTrackerBlocked(tabId) }
                    return false
                }
                if (!targetUrl.isNullOrBlank() && (targetUrl.startsWith("http://") || targetUrl.startsWith("https://"))) {
                    mainHandler.post { viewModel.loadUrlInActiveTab(targetUrl) }
                    return false
                }
                false
            } catch (_: Throwable) {
                false
            }
        }

        override fun onGeolocationPermissionsShowPrompt(
            origin: String?,
            callback: GeolocationPermissions.Callback?
        ) {
            if (origin == null || callback == null) return
            viewModel.launchWithViewModelScope {
                try {
                    val perms = viewModel.getSitePermissionsForUrl(origin)
                    callback.invoke(origin, perms.location == PermissionDecision.ALLOW, false)
                } catch (_: Throwable) {
                    try { callback.invoke(origin, false, false) } catch (_: Throwable) {}
                }
            }
        }

        override fun onPermissionRequest(request: PermissionRequest?) {
            if (request == null) return
            val origin = request.origin?.toString() ?: run {
                try { request.deny() } catch (_: Throwable) {}
                return
            }
            viewModel.launchWithViewModelScope {
                try {
                    val perms: SitePermissions = viewModel.getSitePermissionsForUrl(origin)
                    val grantedResources = request.resources.filter { res ->
                        when (res) {
                            PermissionRequest.RESOURCE_VIDEO_CAPTURE -> perms.camera == PermissionDecision.ALLOW
                            PermissionRequest.RESOURCE_AUDIO_CAPTURE -> perms.microphone == PermissionDecision.ALLOW
                            else -> false
                        }
                    }.toTypedArray()
                    if (grantedResources.isNotEmpty()) request.grant(grantedResources) else request.deny()
                } catch (_: Throwable) {
                    try { request.deny() } catch (_: Throwable) {}
                }
            }
        }
    }
}

private data class WebViewAppliedConfig(
    val bgArgb: Int,
    val textZoom: Int,
    val cookiePolicy: CookiePolicy
)

@Composable
private fun BrowserToolbar(
    tab: BrowserTab,
    tabCount: Int,
    progress: Float,
    isTop: Boolean,
    onBack: () -> Unit,
    onForward: () -> Unit,
    onHome: () -> Unit,
    onOpenTabs: () -> Unit,
    onOpenMenu: () -> Unit,
    onOpenOmnibox: () -> Unit,
    onOpenSecurity: () -> Unit,
    onReloadOrStop: () -> Unit
) {
    val barShape = if (isTop) {
        RoundedCornerShape(bottomStart = 20.dp, bottomEnd = 20.dp)
    } else {
        RoundedCornerShape(topStart = 20.dp, topEnd = 20.dp)
    }
    Surface(
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        shape = barShape,
        modifier = Modifier
            .fillMaxWidth()
            .velaBlockShadow(shape = barShape, elevation = 14.dp, intensity = 1.1f)
    ) {
        Column(
            modifier = if (isTop) Modifier else Modifier.navigationBarsPadding()
        ) {
            // Smooth loading progress bar
            if (!isTop) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(3.dp)
                        .background(MaterialTheme.colorScheme.surfaceContainerHighest)
                ) {
                    if (progress > 0f) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth(progress)
                                .height(3.dp)
                                .background(MaterialTheme.colorScheme.secondary)
                        )
                    }
                }
            }

            // Address Pill
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    shape = RoundedCornerShape(28.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerLowest,
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .velaBlockShadow(shape = RoundedCornerShape(28.dp), elevation = 7.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxSize(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        val securityInteraction = remember { MutableInteractionSource() }
                        IconButton(
                            onClick = onOpenSecurity,
                            interactionSource = securityInteraction,
                            modifier = Modifier
                                .pressScale(securityInteraction, 0.90f)
                                .testTag("security_icon_button")
                        ) {
                            Icon(
                                imageVector = if (tab.isSecure) Icons.Outlined.Lock else Icons.Outlined.LockOpen,
                                contentDescription = if (tab.isSecure) tr("Conexão segura", "Secure connection") else tr("Conexão não segura", "Insecure connection"),
                                tint = if (tab.isSecure) MaterialTheme.colorScheme.secondary
                                else MaterialTheme.colorScheme.error,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .clip(CircleShape)
                                .clickable(onClick = onOpenOmnibox)
                                .testTag("address_bar_button"),
                            contentAlignment = Alignment.CenterStart
                        ) {
                            Text(
                                text = UrlUtils.displayUrl(tab.url).ifBlank { tr("Pesquisar ou digitar endereço", "Search or enter address") },
                                style = MaterialTheme.typography.bodyMedium.copy(fontFamily = RedHatMono),
                                color = MaterialTheme.colorScheme.onSurface,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        val reloadInteraction = remember { MutableInteractionSource() }
                        IconButton(
                            onClick = onReloadOrStop,
                            interactionSource = reloadInteraction,
                            modifier = Modifier
                                .pressScale(reloadInteraction, 0.90f)
                                .testTag("reload_button")
                        ) {
                            Icon(
                                imageVector = if (tab.isLoading) Icons.Outlined.Close else Icons.Outlined.Refresh,
                                contentDescription = if (tab.isLoading) tr("Parar carregamento", "Stop loading") else tr("Recarregar", "Reload"),
                                tint = MaterialTheme.colorScheme.onSurface,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }
                }
            }

            // Navigation Actions Row
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 8.dp, vertical = 2.dp),
                horizontalArrangement = Arrangement.SpaceAround,
                verticalAlignment = Alignment.CenterVertically
            ) {
                val backInteraction = remember { MutableInteractionSource() }
                IconButton(
                    onClick = onBack,
                    interactionSource = backInteraction,
                    modifier = Modifier
                        .pressScale(backInteraction, 0.90f)
                        .testTag("nav_back_button")
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                        contentDescription = tr("Voltar", "Back"),
                        tint = MaterialTheme.colorScheme.onSurface
                    )
                }
                val forwardInteraction = remember { MutableInteractionSource() }
                IconButton(
                    onClick = onForward,
                    enabled = tab.canGoForward,
                    interactionSource = forwardInteraction,
                    modifier = Modifier
                        .pressScale(forwardInteraction, 0.90f)
                        .testTag("nav_forward_button")
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.ArrowForward,
                        contentDescription = tr("Avançar", "Forward"),
                        tint = if (tab.canGoForward) MaterialTheme.colorScheme.onSurface
                        else MaterialTheme.colorScheme.onSurface.copy(alpha = 0.35f)
                    )
                }
                val homeInteraction = remember { MutableInteractionSource() }
                IconButton(
                    onClick = onHome,
                    interactionSource = homeInteraction,
                    modifier = Modifier
                        .pressScale(homeInteraction, 0.90f)
                        .testTag("nav_home_button")
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Home,
                        contentDescription = tr("Início", "Home"),
                        tint = MaterialTheme.colorScheme.onSurface
                    )
                }
                TabCounterButton(count = tabCount, onClick = onOpenTabs)
                val menuInteraction = remember { MutableInteractionSource() }
                IconButton(
                    onClick = onOpenMenu,
                    interactionSource = menuInteraction,
                    modifier = Modifier
                        .pressScale(menuInteraction, 0.90f)
                        .testTag("nav_menu_button")
                ) {
                    Icon(
                        imageVector = Icons.Outlined.MoreVert,
                        contentDescription = tr("Menu do Vela", "Vela menu"),
                        tint = MaterialTheme.colorScheme.onSurface
                    )
                }
            }

            if (isTop) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(3.dp)
                        .background(MaterialTheme.colorScheme.surfaceContainerHighest)
                ) {
                    if (progress > 0f) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth(progress)
                                .height(3.dp)
                                .background(MaterialTheme.colorScheme.secondary)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun FindInPageBar(
    query: String,
    matches: Pair<Int, Int>,
    onQueryChange: (String) -> Unit,
    onPrev: () -> Unit,
    onNext: () -> Unit,
    onClose: () -> Unit
) {
    Surface(
        color = MaterialTheme.colorScheme.surfaceContainer,
        tonalElevation = 2.dp,
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .weight(1f)
                    .height(42.dp)
                    .clip(RoundedCornerShape(21.dp))
                    .background(MaterialTheme.colorScheme.surfaceContainerLowest)
                    .padding(horizontal = 14.dp),
                contentAlignment = Alignment.CenterStart
            ) {
                if (query.isEmpty()) {
                    Text(
                        text = tr("Encontrar na página...", "Find in page..."),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                BasicTextField(
                    value = query,
                    onValueChange = onQueryChange,
                    singleLine = true,
                    textStyle = MaterialTheme.typography.bodyMedium.copy(
                        color = MaterialTheme.colorScheme.onSurface
                    ),
                    cursorBrush = SolidColor(MaterialTheme.colorScheme.secondary),
                    modifier = Modifier.fillMaxWidth()
                )
            }
            if (query.isNotEmpty()) {
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = "${matches.first}/${matches.second}",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            IconButton(onClick = onPrev) {
                Icon(Icons.Outlined.KeyboardArrowUp, contentDescription = tr("Anterior", "Previous"))
            }
            IconButton(onClick = onNext) {
                Icon(Icons.Outlined.KeyboardArrowDown, contentDescription = tr("Próximo", "Next"))
            }
            IconButton(onClick = onClose) {
                Icon(Icons.Outlined.Close, contentDescription = tr("Fechar busca", "Close find"))
            }
        }
    }
}

@Composable
private fun ReaderModeOverlay(
    title: String,
    siteName: String,
    paragraphs: List<String>,
    textZoomPercent: Int,
    onClose: () -> Unit
) {
    val scale = (textZoomPercent / 100f).coerceIn(0.8f, 1.5f)
    Surface(
        color = MaterialTheme.colorScheme.surface,
        modifier = Modifier.fillMaxSize()
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 24.dp, vertical = 20.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(10.dp)
                        .clip(CircleShape)
                        .background(MaterialTheme.colorScheme.secondary)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = siteName,
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.secondary,
                    modifier = Modifier.weight(1f)
                )
                Surface(
                    onClick = onClose,
                    shape = RoundedCornerShape(16.dp),
                    color = MaterialTheme.colorScheme.surfaceContainer
                ) {
                    Text(
                        text = tr("Sair da leitura", "Exit reader"),
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                    )
                }
            }
            Spacer(modifier = Modifier.height(20.dp))
            Text(
                text = title,
                style = MaterialTheme.typography.headlineLarge.copy(
                    fontSize = MaterialTheme.typography.headlineLarge.fontSize * scale
                ),
                color = MaterialTheme.colorScheme.onSurface
            )
            Spacer(modifier = Modifier.height(18.dp))
            paragraphs.forEach { p ->
                Text(
                    text = p,
                    style = MaterialTheme.typography.bodyLarge.copy(
                        fontSize = MaterialTheme.typography.bodyLarge.fontSize * scale,
                        lineHeight = MaterialTheme.typography.bodyLarge.lineHeight * scale
                    ),
                    color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.88f),
                    modifier = Modifier.padding(bottom = 14.dp)
                )
            }
            Spacer(modifier = Modifier.height(28.dp))
        }
    }
}

@Composable
private fun PageErrorOverlay(
    error: PageErrorState,
    onRetry: () -> Unit
) {
    val isOffline = error is PageErrorState.Offline
    val interaction = remember { MutableInteractionSource() }

    Surface(
        color = MaterialTheme.colorScheme.surface,
        modifier = Modifier.fillMaxSize()
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 32.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Box(
                modifier = Modifier
                    .size(84.dp)
                    .clip(RoundedCornerShape(26.dp))
                    .background(MaterialTheme.colorScheme.surfaceContainerLow),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = if (isOffline) Icons.Outlined.WifiOff else Icons.Outlined.ErrorOutline,
                    contentDescription = null,
                    tint = if (isOffline) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.error,
                    modifier = Modifier.size(40.dp)
                )
            }
            Spacer(modifier = Modifier.height(24.dp))
            Text(
                text = if (isOffline) tr("Sem conexão com a internet", "No internet connection") else tr("Não foi possível abrir a página", "Could not open page"),
                style = MaterialTheme.typography.headlineMedium.copy(fontWeight = FontWeight.Bold),
                color = MaterialTheme.colorScheme.onSurface,
                textAlign = TextAlign.Center
            )
            Spacer(modifier = Modifier.height(10.dp))
            Text(
                text = when (error) {
                    PageErrorState.Offline -> tr("Verifique se o Wi-Fi ou os dados móveis estão ativados e tente navegar novamente.", "Check if Wi-Fi or mobile data is turned on and try again.")
                    is PageErrorState.HttpOrLoadError -> error.description.ifBlank { tr("Ocorreu um erro ao carregar o site (código ${error.code}).", "An error occurred while loading the site (code ${error.code}).") }
                },
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center
            )
            Spacer(modifier = Modifier.height(28.dp))
            Button(
                onClick = onRetry,
                interactionSource = interaction,
                shape = CircleShape,
                colors = ButtonDefaults.buttonColors(
                    containerColor = MaterialTheme.colorScheme.primary,
                    contentColor = MaterialTheme.colorScheme.onPrimary
                ),
                modifier = Modifier
                    .height(52.dp)
                    .pressScale(interaction, 0.95f)
            ) {
                Icon(
                    imageVector = Icons.Outlined.Refresh,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = tr("Tentar novamente", "Try again"),
                    style = MaterialTheme.typography.labelLarge
                )
            }
        }
    }
}
