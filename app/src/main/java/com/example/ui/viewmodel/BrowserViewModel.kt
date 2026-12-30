package com.example.ui.viewmodel

import android.app.DownloadManager
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.graphics.Canvas
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import android.os.Build
import android.webkit.CookieManager
import android.webkit.WebStorage
import android.webkit.WebView
import androidx.core.content.ContextCompat
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.data.BookmarkEntity
import com.example.data.BookmarkFolderEntity
import com.example.data.BrowserTab
import com.example.data.CookiePolicy
import com.example.data.DownloadItem
import com.example.data.DownloadOpenResult
import com.example.data.DownloadStatus
import com.example.data.HistoryEntity
import com.example.data.HomePageMode
import com.example.data.PageErrorState
import com.example.data.PermissionDecision
import com.example.data.ReaderArticle
import com.example.data.SearchEngine
import com.example.data.ShortcutEntity
import com.example.data.SitePermissions
import com.example.data.TabGroup
import com.example.data.ToolbarPosition
import com.example.data.UrlUtils
import com.example.data.UserSettings
import com.example.data.RouteNavState
import com.example.data.VelaRepository
import com.example.data.VelaRoute
import com.example.ui.theme.AccentColorVariant
import com.example.ui.theme.ThemeMode
import android.os.Handler
import android.os.Looper
import android.view.ViewGroup
import com.example.AppIconManager
import com.example.data.GoogleSuggestClient
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import org.json.JSONObject
import java.util.UUID
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.atomic.AtomicBoolean
import java.util.concurrent.atomic.AtomicLong

sealed class MainUiEvent {
    data class ShowMessage(val message: String) : MainUiEvent()
    data class RequestShare(val url: String, val title: String) : MainUiEvent()
    data class RequestPinShortcut(val url: String, val title: String) : MainUiEvent()
    data object RequestVoiceSearch : MainUiEvent()
    data object RequestAppLockForIncognito : MainUiEvent()
    data object RequestNotificationPermission : MainUiEvent()
    data object RequestLegacyStoragePermission : MainUiEvent()
    data object RequestInstallPackagesSettings : MainUiEvent()
    data object OpenDefaultBrowserSettings : MainUiEvent()
}

data class ShortcutDialogState(
    val editingShortcut: ShortcutEntity? = null,
    val title: String = "",
    val url: String = "",
    val errorMessage: String? = null
)

class BrowserViewModel(
    private val repository: VelaRepository,
    private val appContext: Context
) : ViewModel() {

    private val _routeStack = MutableStateFlow<List<VelaRoute>>(listOf(VelaRoute.Splash))
    val routeStack: StateFlow<List<VelaRoute>> = _routeStack.asStateFlow()
    private val _navState = MutableStateFlow(RouteNavState(route = VelaRoute.Splash, isPop = false))
    val navState: StateFlow<RouteNavState> = _navState.asStateFlow()
    val currentRoute: StateFlow<VelaRoute> = MutableStateFlow<VelaRoute>(VelaRoute.Splash).also { flow ->
        viewModelScope.launch {
            _navState.collect { state -> flow.value = state.route }
        }
    }

    private fun setRouteStack(newStack: List<VelaRoute>, isPop: Boolean, skipAnimation: Boolean = false) {
        val prevRoute = _routeStack.value.lastOrNull()
        _routeStack.value = newStack
        _navState.value = RouteNavState(
            route = newStack.lastOrNull() ?: VelaRoute.Main,
            isPop = isPop,
            fromSplash = prevRoute == VelaRoute.Splash,
            skipAnimation = skipAnimation,
            stackDepth = newStack.size
        )
    }

    private val _tabs = MutableStateFlow<List<BrowserTab>>(
        listOf(BrowserTab(id = newTabId(), isIncognito = false))
    )
    val tabs: StateFlow<List<BrowserTab>> = _tabs.asStateFlow()

    private val _activeTabId = MutableStateFlow(_tabs.value.first().id)
    val activeTabId: StateFlow<String> = _activeTabId.asStateFlow()

    private val _tabGroups = MutableStateFlow<List<TabGroup>>(emptyList())
    val tabGroups: StateFlow<List<TabGroup>> = _tabGroups.asStateFlow()

    private val _showTabsGrid = MutableStateFlow(false)
    val showTabsGrid: StateFlow<Boolean> = _showTabsGrid.asStateFlow()

    private val _tabsGridIncognitoMode = MutableStateFlow(false)
    val tabsGridIncognitoMode: StateFlow<Boolean> = _tabsGridIncognitoMode.asStateFlow()

    private val _showMenuSheet = MutableStateFlow(false)
    val showMenuSheet: StateFlow<Boolean> = _showMenuSheet.asStateFlow()

    private val _showSecuritySheet = MutableStateFlow(false)
    val showSecuritySheet: StateFlow<Boolean> = _showSecuritySheet.asStateFlow()

    private val _showFindInPage = MutableStateFlow(false)
    val showFindInPage: StateFlow<Boolean> = _showFindInPage.asStateFlow()

    private val _findQuery = MutableStateFlow("")
    val findQuery: StateFlow<String> = _findQuery.asStateFlow()

    private val _findMatches = MutableStateFlow(0 to 0)
    val findMatches: StateFlow<Pair<Int, Int>> = _findMatches.asStateFlow()

    private val _isToolbarVisible = MutableStateFlow(true)
    val isToolbarVisible: StateFlow<Boolean> = _isToolbarVisible.asStateFlow()

    private val _omniboxInitialText = MutableStateFlow("")
    val omniboxInitialText: StateFlow<String> = _omniboxInitialText.asStateFlow()

    private val _currentSiteBookmarked = MutableStateFlow(false)
    val currentSiteBookmarked: StateFlow<Boolean> = _currentSiteBookmarked.asStateFlow()

    private val _currentSitePermissions = MutableStateFlow(SitePermissions())
    val currentSitePermissions: StateFlow<SitePermissions> = _currentSitePermissions.asStateFlow()

    private val _downloads = MutableStateFlow<List<DownloadItem>>(emptyList())
    val downloads: StateFlow<List<DownloadItem>> = _downloads.asStateFlow()

    @Volatile
    private var lastSavedSearchKey: String = ""
    @Volatile
    private var lastSavedSearchAtMs: Long = 0L

    private val _availableStorageBytes = MutableStateFlow(0L)
    val availableStorageBytes: StateFlow<Long> = _availableStorageBytes.asStateFlow()

    private val _cacheSizeBytes = MutableStateFlow(0L)
    val cacheSizeBytes: StateFlow<Long> = _cacheSizeBytes.asStateFlow()

    private val _pendingExternalUrl = MutableStateFlow<String?>(null)

    private val _events = MutableSharedFlow<MainUiEvent>()
    val events: SharedFlow<MainUiEvent> = _events.asSharedFlow()

    private val _searchSuggestions = MutableStateFlow<List<String>>(emptyList())
    val searchSuggestions: StateFlow<List<String>> = _searchSuggestions.asStateFlow()

    private val _isEditingShortcuts = MutableStateFlow(false)
    val isEditingShortcuts: StateFlow<Boolean> = _isEditingShortcuts.asStateFlow()

    private val _shortcutDialogState = MutableStateFlow<ShortcutDialogState?>(null)
    val shortcutDialogState: StateFlow<ShortcutDialogState?> = _shortcutDialogState.asStateFlow()

    private var lastShortcutActionMs: Long = 0L

    private var suggestionJob: Job? = null
    private var undoTabJob: Job? = null
    private var trackerFlushJob: Job? = null
    private val pendingBlockedTrackers = AtomicLong(0L)

    data class RecentlyClosedTab(
        val tab: BrowserTab,
        val index: Int,
        val autoCreatedPlaceholderId: String? = null
    )

    private val _recentlyClosedTab = MutableStateFlow<RecentlyClosedTab?>(null)
    val recentlyClosedTab: StateFlow<RecentlyClosedTab?> = _recentlyClosedTab.asStateFlow()

    private val mainHandler = Handler(Looper.getMainLooper())

    // Thread-safe host cache so WebViewClient.shouldInterceptRequest never touches view.url on IO thread
    private val pageHosts = ConcurrentHashMap<String, String>()

    // Live WebView cache keyed by tab ID with bounded LRU retention so tabs preserve URLs without leaking RAM
    private val webViews = mutableMapOf<String, WebView>()
    private val webViewUsageOrder = ArrayDeque<String>()
    private val incognitoWebViewIds = mutableSetOf<String>()

    companion object {
        private const val MAX_LIVE_WEBVIEWS = 3
    }

    val settings: StateFlow<UserSettings> = repository.userSettings
        .stateIn(viewModelScope, SharingStarted.Eagerly, UserSettings())

    // Lock-free allowlist cache read directly on Chromium's IO thread inside shouldInterceptRequest
    @Volatile
    private var allowlistCache: Set<String> = emptySet()

    private val _sessionBlockedAds = MutableStateFlow(0L)
    val sessionBlockedAds: StateFlow<Long> = _sessionBlockedAds.asStateFlow()

    private val _adBlockUpdating = MutableStateFlow(false)
    val adBlockUpdating: StateFlow<Boolean> = _adBlockUpdating.asStateFlow()

    val history: StateFlow<List<HistoryEntity>> = repository.allHistory
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val recentHistory: StateFlow<List<HistoryEntity>> = repository.recentHistory
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val bookmarks: StateFlow<List<BookmarkEntity>> = repository.allBookmarks
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val bookmarkFolders: StateFlow<List<BookmarkFolderEntity>> = repository.allFolders
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val shortcuts: StateFlow<List<ShortcutEntity>> = repository.allShortcuts
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    private val hasLoadedSettings = AtomicBoolean(false)
    private val _settingsLoaded = MutableStateFlow(false)
    val settingsLoaded: StateFlow<Boolean> = _settingsLoaded.asStateFlow()
    private var iconSyncJob: Job? = null
    private var pendingDownload: PendingDownloadRequest? = null
    private var downloadReceiverRegistered = false

    private data class PendingDownloadRequest(
        val url: String,
        val userAgent: String?,
        val contentDisposition: String?,
        val mimeType: String?
    )

    private val downloadCompleteReceiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context?, intent: Intent?) {
            if (intent?.action != DownloadManager.ACTION_DOWNLOAD_COMPLETE) return
            val id = intent.getLongExtra(DownloadManager.EXTRA_DOWNLOAD_ID, -1L)
            if (id != -1L && repository.downloads.isTrackedId(id)) {
                val name = repository.downloads.getFileNameForId(id) ?: com.example.ui.i18n.VelaLang.tr("Arquivo", "File")
                val suffix = if (name.endsWith(".apk", ignoreCase = true)) {
                    com.example.ui.i18n.VelaLang.tr(" — toque em Instalar em Downloads", " — tap Install in Downloads")
                } else {
                    com.example.ui.i18n.VelaLang.tr(" salvo em Downloads/Vela", " saved in Downloads/Vela")
                }
                emitMessage(com.example.ui.i18n.VelaLang.tr("Concluído: $name$suffix", "Completed: $name$suffix"))
                refreshDownloads()
            }
        }
    }

    init {
        try {
            val filter = IntentFilter(DownloadManager.ACTION_DOWNLOAD_COMPLETE)
            ContextCompat.registerReceiver(
                appContext,
                downloadCompleteReceiver,
                filter,
                ContextCompat.RECEIVER_EXPORTED
            )
            downloadReceiverRegistered = true
        } catch (_: Throwable) {
        }
        viewModelScope.launch {
            try {
                val loadedSettings = repository.userSettings.first()
                allowlistCache = loadedSettings.adBlockAllowlist
                com.example.ui.i18n.VelaLang.currentTag = loadedSettings.languageTag
                hasLoadedSettings.set(true)
                _settingsLoaded.value = true
                // Load compiled EasyList/EasyPrivacy snapshot off main thread
                com.example.data.AdBlockEngine.init(appContext)
                if (loadedSettings.adBlockRulesCount == 0) {
                    repository.settings.setAdBlockMetadata(
                        updatedAtMs = loadedSettings.adBlockLastUpdatedMs,
                        rulesCount = com.example.data.AdBlockEngine.currentRuleCount
                    )
                }
                val stale = (System.currentTimeMillis() - loadedSettings.adBlockLastUpdatedMs) >
                    com.example.data.AdBlockEngine.AUTO_UPDATE_INTERVAL_MS
                if (loadedSettings.autoUpdateAdBlockLists && stale) {
                    refreshAdBlockListsNow(silent = true)
                }
            } catch (_: Throwable) {
            }
        }
        viewModelScope.launch {
            settings.collect { latest ->
                allowlistCache = latest.adBlockAllowlist
                com.example.ui.i18n.VelaLang.currentTag = latest.languageTag
            }
        }
        viewModelScope.launch {
            // Only poll DownloadManager when there are active downloads or Downloads screen is visible
            while (true) {
                val hasActive = _downloads.value.any {
                    it.status == DownloadStatus.RUNNING || it.status == DownloadStatus.PENDING
                }
                val viewingDownloads = _routeStack.value.lastOrNull() == VelaRoute.Downloads
                if (hasActive || viewingDownloads) {
                    refreshDownloads()
                    delay(2000)
                } else {
                    delay(8000)
                }
            }
        }
        viewModelScope.launch {
            _activeTabId.collect { tabId ->
                val tab = _tabs.value.firstOrNull { it.id == tabId }
                syncActiveTabMetadata(tab)
            }
        }
        viewModelScope.launch {
            bookmarks.collect {
                val tab = activeTab()
                _currentSiteBookmarked.value = tab != null && tab.url.isNotBlank() &&
                    it.any { bm -> bm.url == tab.url }
            }
        }
    }

    fun activeTab(): BrowserTab? = _tabs.value.firstOrNull { it.id == _activeTabId.value }

    fun getWebView(tabId: String): WebView? = webViews[tabId]

    fun getPageHostForTab(tabId: String): String? = pageHosts[tabId]?.takeIf { it.isNotBlank() }

    fun setPageHostForTab(tabId: String, host: String) {
        if (host.isNotBlank()) pageHosts[tabId] = host
    }

    fun isHostAllowlisted(host: String?): Boolean {
        val normalized = host?.trim()?.lowercase()?.removePrefix("www.") ?: return false
        if (normalized.isBlank()) return false
        val list = allowlistCache
        if (list.isEmpty()) return false
        var candidate = normalized
        while (true) {
            if (list.contains(candidate)) return true
            val dot = candidate.indexOf('.')
            if (dot < 0 || dot == candidate.lastIndex) return false
            candidate = candidate.substring(dot + 1)
        }
    }

    fun registerWebView(tabId: String, webView: WebView) {
        webViews[tabId] = webView
        if (_tabs.value.firstOrNull { it.id == tabId }?.isIncognito == true) {
            incognitoWebViewIds.add(tabId)
        } else {
            incognitoWebViewIds.remove(tabId)
        }
        touchWebView(tabId)
        enforceWebViewBudget(keepTabId = tabId)
    }

    private fun destroyWebViewSafely(tabId: String, wv: WebView, pauseFirst: Boolean = false) {
        val wasIncognito = incognitoWebViewIds.remove(tabId) ||
            _tabs.value.firstOrNull { it.id == tabId }?.isIncognito == true
        runOnMain {
            runCatching {
                (wv.parent as? ViewGroup)?.removeView(wv)
                wv.stopLoading()
                if (wasIncognito) {
                    wv.clearHistory()
                    wv.clearFormData()
                    wv.clearCache(false)
                }
                if (pauseFirst) wv.onPause()
                wv.destroy()
            }
        }
    }

    private fun touchWebView(tabId: String) {
        webViewUsageOrder.remove(tabId)
        webViewUsageOrder.addLast(tabId)
    }

    private fun pauseInactiveWebViews(activeId: String?) {
        runOnMain {
            webViews.forEach { (id, wv) ->
                runCatching {
                    if (id == activeId) wv.onResume() else wv.onPause()
                }
            }
        }
    }

    private fun enforceWebViewBudget(keepTabId: String) {
        while (webViews.size > MAX_LIVE_WEBVIEWS && webViewUsageOrder.isNotEmpty()) {
            val oldestId = webViewUsageOrder.firstOrNull { it != keepTabId && it != _activeTabId.value } ?: break
            webViewUsageOrder.remove(oldestId)
            val victim = webViews.remove(oldestId) ?: continue
            // Keep tab.url / tab.title / tab.thumbnail intact so returning reloads cleanly
            destroyWebViewSafely(oldestId, victim, pauseFirst = true)
        }
    }

    fun trimInactiveWebViews() {
        val activeId = _activeTabId.value
        val toEvict = webViews.keys.filter { it != activeId }
        if (toEvict.isEmpty()) return
        toEvict.forEach { id ->
            webViewUsageOrder.remove(id)
            val wv = webViews.remove(id) ?: return@forEach
            destroyWebViewSafely(id, wv, pauseFirst = true)
        }
    }

    fun launchWithViewModelScope(block: suspend () -> Unit) {
        viewModelScope.launch { block() }
    }

    fun unregisterWebView(tabId: String) {
        pageHosts.remove(tabId)
        webViewUsageOrder.remove(tabId)
        val wv = webViews.remove(tabId) ?: run {
            incognitoWebViewIds.remove(tabId)
            return
        }
        destroyWebViewSafely(tabId, wv, pauseFirst = false)
    }

    fun recoverFromRendererCrash(tabId: String, didCrash: Boolean) {
        val deadView = webViews.remove(tabId)
        runOnMain {
            if (deadView != null) {
                try {
                    (deadView.parent as? ViewGroup)?.removeView(deadView)
                    deadView.destroy()
                } catch (_: Throwable) {
                }
            }
        }
        val tab = _tabs.value.firstOrNull { it.id == tabId } ?: return
        updateTab(tabId) {
            it.copy(
                rendererGeneration = it.rendererGeneration + 1,
                isLoading = false,
                progress = 0f,
                errorState = if (tab.url.isNotBlank()) {
                    PageErrorState.HttpOrLoadError(
                        code = -1,
                        description = if (didCrash) {
                            com.example.ui.i18n.VelaLang.tr(
                                "O motor da página parou inesperadamente. Toque em tentar novamente.",
                                "The page engine stopped unexpectedly. Tap try again."
                            )
                        } else {
                            com.example.ui.i18n.VelaLang.tr(
                                "A página foi liberada pelo sistema para economizar memória. Toque em tentar novamente.",
                                "The page was freed by the system to save memory. Tap try again."
                            )
                        }
                    )
                } else null
            )
        }
    }

    private fun runOnMain(action: () -> Unit) {
        if (Looper.myLooper() == Looper.getMainLooper()) {
            action()
        } else {
            mainHandler.post(action)
        }
    }

    fun finishSplash() {
        viewModelScope.launch {
            val currentSettings = try {
                withTimeoutOrNull(1200L) {
                    repository.userSettings.first()
                } ?: settings.value
            } catch (_: Throwable) {
                settings.value
            }
            hasLoadedSettings.set(true)
            val pendingUrl = _pendingExternalUrl.value
            val next = if (pendingUrl != null) {
                _pendingExternalUrl.value = null
                loadUrlInActiveTab(pendingUrl)
                VelaRoute.Main
            } else if (!currentSettings.onboardingCompleted) {
                VelaRoute.Onboarding
            } else {
                if (currentSettings.homePageMode == HomePageMode.CUSTOM_URL &&
                    currentSettings.customHomeUrl.isNotBlank()
                ) {
                    loadUrlInActiveTab(currentSettings.customHomeUrl)
                }
                VelaRoute.Main
            }
            setRouteStack(listOf(next), isPop = false)
        }
    }

    fun completeOnboarding() {
        viewModelScope.launch {
            repository.settings.setOnboardingCompleted(true)
            setRouteStack(listOf(VelaRoute.Main), isPop = false)
        }
    }

    fun handleIncomingUrl(url: String) {
        if (url.isBlank()) return
        if (_routeStack.value.lastOrNull() == VelaRoute.Splash) {
            _pendingExternalUrl.value = url
        } else {
            createNewTab(url = url, isIncognito = false)
            _showTabsGrid.value = false
            setRouteStack(listOf(VelaRoute.Main), isPop = true)
        }
    }

    fun resetMenuSheetSilently() {
        _showMenuSheet.value = false
    }

    fun navigateTo(route: VelaRoute) {
        val stack = _routeStack.value
        val current = stack.lastOrNull()
        val leavingMainWithMenuOpen = current == VelaRoute.Main && route != VelaRoute.Main && _showMenuSheet.value
        val stayingInSettingsWithMenuOpen = route != VelaRoute.Main && _showMenuSheet.value
        if (!leavingMainWithMenuOpen && !stayingInSettingsWithMenuOpen) {
            _showMenuSheet.value = false
        }
        _showSecuritySheet.value = false
        if (current == route) return
        if (route == VelaRoute.Main && stack.contains(VelaRoute.Main)) {
            setRouteStack(listOf(VelaRoute.Main), isPop = true)
        } else {
            setRouteStack(stack + route, isPop = false)
        }
    }

    private var lastPopTimestampMs = 0L

    fun popBackImmediate(): Boolean {
        val stack = _routeStack.value
        if (stack.size > 1) {
            lastPopTimestampMs = android.os.SystemClock.uptimeMillis()
            setRouteStack(stack.dropLast(1), isPop = true, skipAnimation = true)
            return true
        }
        return false
    }

    fun popFrom(expectedRoute: VelaRoute, skipAnimation: Boolean = false): Boolean {
        if (_showSecuritySheet.value) {
            _showSecuritySheet.value = false
            return true
        }
        val stack = _routeStack.value
        if (stack.size > 1 && stack.lastOrNull() == expectedRoute) {
            // expectedRoute already prevents duplicate taps on the exiting screen while allowing
            // immediate chained pops on the revealed previous screen during the animation.
            lastPopTimestampMs = android.os.SystemClock.uptimeMillis()
            setRouteStack(stack.dropLast(1), isPop = true, skipAnimation = skipAnimation)
            return true
        }
        return false
    }

    fun popBack(): Boolean {
        if (_showSecuritySheet.value) {
            _showSecuritySheet.value = false
            return true
        }
        val stack = _routeStack.value
        if (stack.size > 1) {
            val now = android.os.SystemClock.uptimeMillis()
            if (now - lastPopTimestampMs < 70L) {
                return false
            }
            lastPopTimestampMs = now
            setRouteStack(stack.dropLast(1), isPop = true)
            return true
        }
        if (_showTabsGrid.value) {
            _showTabsGrid.value = false
            dismissUndoClosedTab()
            return true
        }
        if (_showMenuSheet.value) {
            _showMenuSheet.value = false
            return true
        }
        if (_showFindInPage.value) {
            closeFindInPage()
            return true
        }
        if (_shortcutDialogState.value != null) {
            _shortcutDialogState.value = null
            return true
        }
        if (_isEditingShortcuts.value) {
            _isEditingShortcuts.value = false
            return true
        }
        val tab = activeTab()
        if (tab != null && tab.isReaderMode) {
            toggleReaderMode()
            return true
        }
        val wv = tab?.let { webViews[it.id] }
        if (tab != null && tab.url.isNotBlank() && wv != null && wv.canGoBack()) {
            wv.goBack()
            return true
        }
        if (tab != null && tab.url.isNotBlank()) {
            // Return to Home screen on active tab, keeping Forward available to return to this page
            updateTab(tab.id) {
                it.copy(
                    homeBackUrl = "",
                    homeBackTitle = "",
                    homeForwardUrl = it.url,
                    homeForwardTitle = it.title,
                    url = "",
                    title = com.example.ui.i18n.VelaLang.tr("Nova guia", "New tab"),
                    isLoading = false,
                    progress = 0f,
                    errorState = null,
                    isReaderMode = false,
                    canGoBack = false,
                    canGoForward = true
                )
            }
            _isToolbarVisible.value = true
            return true
        }
        if (tab != null && tab.url.isBlank() && tab.homeBackUrl.isNotBlank()) {
            restoreUrlFromHome(tab, tab.homeBackUrl, tab.homeBackTitle)
            return true
        }
        return false
    }

    fun openOmnibox(initialText: String = "") {
        _omniboxInitialText.value = initialText
        _searchSuggestions.value = emptyList()
        navigateTo(VelaRoute.Omnibox)
        if (initialText.isNotBlank()) {
            updateOmniboxSuggestions(initialText)
        }
    }

    fun updateOmniboxSuggestions(rawQuery: String) {
        suggestionJob?.cancel()
        val isIncognito = activeTab()?.isIncognito == true
        val trimmed = rawQuery.trim()
        if (isIncognito || trimmed.length < 2 || UrlUtils.looksLikeUrl(trimmed)) {
            _searchSuggestions.value = emptyList()
            return
        }
        suggestionJob = viewModelScope.launch {
            delay(150)
            if (activeTab()?.isIncognito == true) {
                _searchSuggestions.value = emptyList()
                return@launch
            }
            val results = GoogleSuggestClient.fetchSuggestions(trimmed)
            if (activeTab()?.isIncognito != true) {
                _searchSuggestions.value = results
            } else {
                _searchSuggestions.value = emptyList()
            }
        }
    }

    fun clearOmniboxSuggestions() {
        suggestionJob?.cancel()
        _searchSuggestions.value = emptyList()
    }

    fun submitOmnibox(rawInput: String) {
        clearOmniboxSuggestions()
        val trimmed = rawInput.trim()
        if (trimmed.isEmpty()) return
        val current = settings.value
        val resolved = UrlUtils.resolveInputToUrl(trimmed, current.searchEngine, current.httpsOnly)
        if (resolved.isBlank()) return
        // Record past user search queries so they appear in History and first in recommendations
        val isIncognito = activeTab()?.isIncognito == true
        if (!isIncognito && !UrlUtils.looksLikeUrl(trimmed)) {
            lastSavedSearchKey = trimmed.lowercase()
            lastSavedSearchAtMs = System.currentTimeMillis()
            viewModelScope.launch {
                repository.recordVisit(resolved, trimmed)
            }
        }
        // Return cleanly to Main route before loading so WebView mounts cleanly
        setRouteStack(listOf(VelaRoute.Main), isPop = true)
        _showTabsGrid.value = false
        loadUrlInActiveTab(resolved)
    }

    fun loadUrlInActiveTab(url: String) {
        val cleanUrl = url.trim()
        if (cleanUrl.isEmpty()) return
        val tab = activeTab() ?: run {
            createNewTab(url = cleanUrl, isIncognito = false)
            return
        }
        val offline = !isNetworkConnected()
        _isToolbarVisible.value = true
        setPageHostForTab(tab.id, UrlUtils.extractDomain(cleanUrl))
        updateTab(tab.id) {
            it.copy(
                url = cleanUrl,
                title = UrlUtils.extractDomain(cleanUrl),
                isLoading = !offline,
                progress = if (offline) 0f else 0.12f,
                errorState = if (offline) PageErrorState.Offline else null,
                blockedTrackersOnPage = 0,
                isReaderMode = false,
                readerContent = null,
                homeBackUrl = "",
                homeBackTitle = "",
                homeForwardUrl = "",
                homeForwardTitle = ""
            )
        }
        if (!offline) {
            runOnMain {
                try {
                    webViews[tab.id]?.loadUrl(cleanUrl)
                } catch (_: Throwable) {
                }
            }
        }
        syncActiveTabMetadata(activeTab())
    }

    private fun restoreUrlFromHome(tab: BrowserTab, targetUrl: String, targetTitle: String) {
        if (targetUrl.isBlank()) return
        val wv = webViews[tab.id]
        val alreadyLoaded = wv?.url?.equals(targetUrl, ignoreCase = false) == true
        val offline = !isNetworkConnected()
        _isToolbarVisible.value = true
        setPageHostForTab(tab.id, UrlUtils.extractDomain(targetUrl))
        updateTab(tab.id) {
            it.copy(
                url = targetUrl,
                title = targetTitle.ifBlank { UrlUtils.extractDomain(targetUrl) },
                isLoading = !alreadyLoaded && !offline,
                progress = if (alreadyLoaded) 1f else if (offline) 0f else 0.12f,
                errorState = if (!alreadyLoaded && offline) PageErrorState.Offline else null,
                isSecure = targetUrl.startsWith("https://", ignoreCase = true),
                canGoBack = wv?.canGoBack() ?: false,
                canGoForward = wv?.canGoForward() ?: false,
                isReaderMode = false,
                homeBackUrl = "",
                homeBackTitle = "",
                homeForwardUrl = "",
                homeForwardTitle = ""
            )
        }
        if (!alreadyLoaded && !offline) {
            runOnMain {
                try {
                    webViews[tab.id]?.loadUrl(targetUrl)
                } catch (_: Throwable) {
                }
            }
        }
        syncActiveTabMetadata(activeTab())
    }

    fun goHomeInActiveTab() {
        _showMenuSheet.value = false
        val tab = activeTab() ?: return
        if (tab.url.isBlank()) return
        captureTabSnapshot(tab.id)
        val savedUrl = tab.url
        val savedTitle = tab.title
        _isToolbarVisible.value = true
        _showFindInPage.value = false
        updateTab(tab.id) {
            it.copy(
                homeBackUrl = savedUrl,
                homeBackTitle = savedTitle,
                homeForwardUrl = "",
                homeForwardTitle = "",
                url = "",
                title = com.example.ui.i18n.VelaLang.tr("Nova guia", "New tab"),
                isLoading = false,
                progress = 0f,
                errorState = null,
                isReaderMode = false,
                readerContent = null,
                canGoBack = true,
                canGoForward = false
            )
        }
        syncActiveTabMetadata(activeTab())
    }

    fun goBack() {
        val tab = activeTab() ?: return
        if (tab.url.isBlank()) {
            if (tab.homeBackUrl.isNotBlank()) {
                restoreUrlFromHome(tab, tab.homeBackUrl, tab.homeBackTitle)
            } else {
                val wv = webViews[tab.id]
                val wvUrl = wv?.url
                if (wv != null && !wvUrl.isNullOrBlank() && wvUrl != "about:blank") {
                    restoreUrlFromHome(tab, wvUrl, wv.title.orEmpty())
                }
            }
            return
        }
        val wv = webViews[tab.id]
        if (wv != null && wv.canGoBack()) {
            wv.goBack()
        } else {
            val savedUrl = tab.url
            val savedTitle = tab.title
            captureTabSnapshot(tab.id)
            _isToolbarVisible.value = true
            _showFindInPage.value = false
            updateTab(tab.id) {
                it.copy(
                    homeBackUrl = "",
                    homeBackTitle = "",
                    homeForwardUrl = savedUrl,
                    homeForwardTitle = savedTitle,
                    url = "",
                    title = com.example.ui.i18n.VelaLang.tr("Nova guia", "New tab"),
                    isLoading = false,
                    progress = 0f,
                    errorState = null,
                    isReaderMode = false,
                    readerContent = null,
                    canGoBack = false,
                    canGoForward = true
                )
            }
            syncActiveTabMetadata(activeTab())
        }
    }

    fun goForward() {
        val tab = activeTab() ?: return
        if (tab.url.isBlank()) {
            if (tab.homeForwardUrl.isNotBlank()) {
                restoreUrlFromHome(tab, tab.homeForwardUrl, tab.homeForwardTitle)
            } else {
                val wv = webViews[tab.id]
                if (wv != null && wv.canGoForward()) {
                    wv.goForward()
                    val target = wv.url.orEmpty()
                    if (target.isNotBlank() && target != "about:blank") {
                        restoreUrlFromHome(tab, target, wv.title.orEmpty())
                    }
                }
            }
            return
        }
        webViews[tab.id]?.takeIf { it.canGoForward() }?.goForward()
    }

    fun reloadOrStop() {
        val tab = activeTab() ?: return
        if (tab.isLoading) {
            webViews[tab.id]?.stopLoading()
            updateTab(tab.id) { it.copy(isLoading = false, progress = 0f) }
        } else if (tab.url.isNotBlank()) {
            if (!isNetworkConnected()) {
                updateTab(tab.id) { it.copy(errorState = PageErrorState.Offline, isLoading = false) }
            } else {
                updateTab(tab.id) { it.copy(errorState = null, isLoading = true, progress = 0.12f) }
                webViews[tab.id]?.loadUrl(tab.url) ?: webViews[tab.id]?.reload()
            }
        }
    }

    fun openTabsGrid(incognito: Boolean? = null) {
        val targetIncognito = incognito ?: (activeTab()?.isIncognito ?: false)
        activeTab()?.let { captureTabSnapshot(it.id) }
        _tabsGridIncognitoMode.value = targetIncognito
        _showTabsGrid.value = true
    }

    fun openTabsGridImmediate(incognito: Boolean? = null) {
        val targetIncognito = incognito ?: (activeTab()?.isIncognito ?: false)
        _tabsGridIncognitoMode.value = targetIncognito
        _showTabsGrid.value = true
    }

    fun setTabThumbnail(tabId: String, bitmap: Bitmap) {
        updateTab(tabId) { it.copy(thumbnail = bitmap) }
    }

    fun closeTabsGrid() {
        _showTabsGrid.value = false
        dismissUndoClosedTab()
    }

    fun setTabsGridIncognito(incognito: Boolean) {
        if (incognito && settings.value.appLockForIncognito) {
            viewModelScope.launch {
                _events.emit(MainUiEvent.RequestAppLockForIncognito)
            }
            return
        }
        _tabsGridIncognitoMode.value = incognito
    }

    fun unlockIncognitoGrid() {
        _tabsGridIncognitoMode.value = true
    }

    fun selectTab(tabId: String) {
        clearOmniboxSuggestions()
        activeTab()?.let { captureTabSnapshot(it.id) }
        dismissUndoClosedTab()
        _activeTabId.value = tabId
        touchWebView(tabId)
        pauseInactiveWebViews(tabId)
        _showTabsGrid.value = false
        _showMenuSheet.value = false
        _isToolbarVisible.value = true
        if (_routeStack.value.lastOrNull() != VelaRoute.Main) {
            setRouteStack(listOf(VelaRoute.Main), isPop = true)
        }
    }

    fun createNewTab(url: String = "", isIncognito: Boolean = false, groupId: String? = null) {
        clearOmniboxSuggestions()
        activeTab()?.let { captureTabSnapshot(it.id) }
        dismissUndoClosedTab()
        val newTab = BrowserTab(
            id = newTabId(),
            url = url,
            title = if (url.isBlank()) com.example.ui.i18n.VelaLang.tr("Nova guia", "New tab") else UrlUtils.extractDomain(url),
            isIncognito = isIncognito,
            groupId = groupId,
            isLoading = url.isNotBlank() && isNetworkConnected(),
            errorState = if (url.isNotBlank() && !isNetworkConnected()) PageErrorState.Offline else null
        )
        _tabs.update { it + newTab }
        _activeTabId.value = newTab.id
        _showTabsGrid.value = false
        _showMenuSheet.value = false
        _isToolbarVisible.value = true
        if (_routeStack.value.lastOrNull() != VelaRoute.Main) {
            setRouteStack(listOf(VelaRoute.Main), isPop = true)
        }
    }

    fun exitIncognitoMode() {
        clearOmniboxSuggestions()
        val active = activeTab()
        val currentTabs = _tabs.value
        if (active != null && active.isIncognito) {
            unregisterWebView(active.id)
            val remaining = currentTabs.filterNot { it.id == active.id }
            val existingNormal = remaining.lastOrNull { !it.isIncognito }
            if (existingNormal != null) {
                _tabs.value = remaining
                _activeTabId.value = existingNormal.id
            } else {
                val fresh = BrowserTab(id = newTabId(), isIncognito = false)
                _tabs.value = remaining + fresh
                _activeTabId.value = fresh.id
            }
        } else {
            val existingNormal = currentTabs.lastOrNull { !it.isIncognito }
            if (existingNormal != null) {
                _activeTabId.value = existingNormal.id
            } else {
                val fresh = BrowserTab(id = newTabId(), isIncognito = false)
                _tabs.value = currentTabs + fresh
                _activeTabId.value = fresh.id
            }
        }
        _tabsGridIncognitoMode.value = false
        _showTabsGrid.value = false
        _showMenuSheet.value = false
        _isToolbarVisible.value = true
    }

    fun closeTab(tabId: String) {
        val current = _tabs.value
        val closedIndex = current.indexOfFirst { it.id == tabId }
        if (closedIndex < 0) return
        val closedTab = current[closedIndex]

        unregisterWebView(tabId)
        val remaining = current.filterNot { it.id == tabId }
        var placeholderId: String? = null
        if (remaining.isEmpty()) {
            dismissUndoClosedTab()
            val fresh = BrowserTab(id = newTabId(), isIncognito = false)
            _tabs.value = listOf(fresh)
            _activeTabId.value = fresh.id
            _tabsGridIncognitoMode.value = false
            _showTabsGrid.value = false
            _showMenuSheet.value = false
            _isToolbarVisible.value = true
            return
        } else {
            _tabs.value = remaining
            if (_activeTabId.value == tabId) {
                val sameMode = remaining.lastOrNull { it.isIncognito == _tabsGridIncognitoMode.value }
                _activeTabId.value = (sameMode ?: remaining.last()).id
            }
        }

        // Never keep closed incognito tabs in undo memory so they cannot reappear anywhere
        if (closedTab.isIncognito) {
            dismissUndoClosedTab()
            return
        }

        undoTabJob?.cancel()
        _recentlyClosedTab.value = RecentlyClosedTab(
            tab = closedTab,
            index = closedIndex,
            autoCreatedPlaceholderId = placeholderId
        )
        undoTabJob = viewModelScope.launch {
            delay(4000L)
            _recentlyClosedTab.value = null
        }
    }

    fun undoCloseTab() {
        val entry = _recentlyClosedTab.value ?: return
        undoTabJob?.cancel()
        undoTabJob = null
        _recentlyClosedTab.value = null

        val current = _tabs.value.toMutableList()
        if (entry.autoCreatedPlaceholderId != null) {
            current.removeAll { it.id == entry.autoCreatedPlaceholderId && it.url.isBlank() }
        }
        if (current.none { it.id == entry.tab.id }) {
            val insertAt = entry.index.coerceIn(0, current.size)
            current.add(insertAt, entry.tab)
        }
        _tabs.value = current
        _activeTabId.value = entry.tab.id
        _tabsGridIncognitoMode.value = entry.tab.isIncognito
    }

    fun dismissUndoClosedTab() {
        undoTabJob?.cancel()
        undoTabJob = null
        _recentlyClosedTab.value = null
    }

    fun closeAllTabs(incognito: Boolean) {
        dismissUndoClosedTab()
        val toClose = _tabs.value.filter { it.isIncognito == incognito }
        toClose.forEach { unregisterWebView(it.id) }
        val remaining = _tabs.value.filterNot { it.isIncognito == incognito }
        if (remaining.isEmpty()) {
            val fresh = BrowserTab(id = newTabId(), isIncognito = false)
            _tabs.value = listOf(fresh)
            _activeTabId.value = fresh.id
            _tabsGridIncognitoMode.value = false
            _showTabsGrid.value = false
            _showMenuSheet.value = false
            _isToolbarVisible.value = true
        } else {
            _tabs.value = remaining
            if (remaining.none { it.id == _activeTabId.value }) {
                _activeTabId.value = remaining.last().id
            }
            _tabsGridIncognitoMode.value = false
            _showTabsGrid.value = false
            _showMenuSheet.value = false
            _isToolbarVisible.value = true
        }
    }

    fun createTabGroup(name: String, tabIds: List<String>) {
        if (name.isBlank()) return
        val groupId = UUID.randomUUID().toString()
        val colors = listOf(0xFF006A61L, 0xFF0D253FL, 0xFF7A5731L, 0xFF4F5D75L)
        val color = colors[_tabGroups.value.size % colors.size]
        _tabGroups.update { it + TabGroup(id = groupId, name = name.trim(), colorHex = color) }
        if (tabIds.isNotEmpty()) {
            _tabs.update { list ->
                list.map { if (it.id in tabIds) it.copy(groupId = groupId) else it }
            }
        }
    }

    fun toggleGroupExpanded(groupId: String) {
        _tabGroups.update { list ->
            list.map { if (it.id == groupId) it.copy(isExpanded = !it.isExpanded) else it }
        }
    }

    fun assignTabToGroup(tabId: String, groupId: String?) {
        updateTab(tabId) { it.copy(groupId = groupId) }
    }

    fun updateTabProgress(tabId: String, progress: Int) {
        val fraction = (progress / 100f).coerceIn(0f, 1f)
        val loading = progress in 1..99
        val existing = _tabs.value.firstOrNull { it.id == tabId } ?: return
        if (existing.isLoading == loading && kotlin.math.abs(existing.progress - fraction) < 0.01f) {
            return
        }
        updateTab(tabId) {
            it.copy(
                progress = fraction,
                isLoading = loading
            )
        }
    }

    fun onPageStarted(tabId: String, url: String) {
        updateTab(tabId) {
            it.copy(
                url = url,
                isLoading = true,
                progress = 0.1f,
                isSecure = url.startsWith("https://", ignoreCase = true),
                errorState = null
            )
        }
        if (tabId == _activeTabId.value) {
            syncActiveTabMetadata(activeTab())
        }
    }

    fun onPageFinished(tabId: String, url: String, title: String?, certIssuer: String?) {
        val wv = webViews[tabId]
        val extractedQuery = UrlUtils.extractSearchQuery(url)
        val domain = UrlUtils.extractDomain(url)
        val cleanedRawTitle = title?.takeIf { it.isNotBlank() }?.let { raw ->
            raw
                .replace(Regex("\\s*-\\s*(Google Search|Pesquisa Google|Ecosia)$", RegexOption.IGNORE_CASE), "")
                .replace(Regex("\\s+at\\s+DuckDuckGo$", RegexOption.IGNORE_CASE), "")
                .trim()
        }
        val finalTitle = when {
            !extractedQuery.isNullOrBlank() -> extractedQuery
            !cleanedRawTitle.isNullOrBlank() && !UrlUtils.isSearchEnginePage(url, domain, cleanedRawTitle) -> cleanedRawTitle
            !cleanedRawTitle.isNullOrBlank() -> cleanedRawTitle
            else -> domain
        }
        val tab = _tabs.value.firstOrNull { it.id == tabId }
        updateTab(tabId) {
            it.copy(
                url = url,
                title = finalTitle,
                isLoading = false,
                progress = 1f,
                canGoBack = wv?.canGoBack() ?: false,
                canGoForward = wv?.canGoForward() ?: false,
                isSecure = url.startsWith("https://", ignoreCase = true),
                certIssuer = certIssuer,
                lastUpdated = System.currentTimeMillis()
            )
        }
        if (tab != null && !tab.isIncognito && url.startsWith("http")) {
            val isSearchPage = UrlUtils.isDefaultSearchEngineDomain(domain)
            if (!isSearchPage) {
                viewModelScope.launch { repository.recordVisit(url, finalTitle) }
            } else if (!extractedQuery.isNullOrBlank()) {
                val queryKey = extractedQuery.trim().lowercase()
                val now = System.currentTimeMillis()
                val isDuplicate = queryKey == lastSavedSearchKey && (now - lastSavedSearchAtMs) < 5000L
                if (!isDuplicate) {
                    lastSavedSearchKey = queryKey
                    lastSavedSearchAtMs = now
                    viewModelScope.launch { repository.recordVisit(url, extractedQuery.trim()) }
                }
            }
        }
        if (tabId == _activeTabId.value) {
            syncActiveTabMetadata(activeTab())
        }
        // Snapshot thumbnail slightly after paint settles, only if this tab is still active and visible
        if (tabId == _activeTabId.value && !_showTabsGrid.value) {
            viewModelScope.launch {
                delay(350)
                if (tabId == _activeTabId.value && !_showTabsGrid.value && _routeStack.value.lastOrNull() == VelaRoute.Main) {
                    captureTabSnapshot(tabId)
                }
            }
        }
    }

    fun onPageError(tabId: String, errorCode: Int, description: String) {
        val error = if (!isNetworkConnected()) {
            PageErrorState.Offline
        } else {
            PageErrorState.HttpOrLoadError(errorCode, description)
        }
        updateTab(tabId) {
            it.copy(isLoading = false, progress = 0f, errorState = error)
        }
    }

    fun onTrackerBlocked(tabId: String) {
        _sessionBlockedAds.value = _sessionBlockedAds.value + 1L
        updateTab(tabId) {
            it.copy(blockedTrackersOnPage = it.blockedTrackersOnPage + 1)
        }
        pendingBlockedTrackers.incrementAndGet()
        if (trackerFlushJob?.isActive != true) {
            trackerFlushJob = viewModelScope.launch(Dispatchers.IO) {
                delay(1200L)
                val delta = pendingBlockedTrackers.getAndSet(0L)
                if (delta > 0L) {
                    repository.incrementTrackers(delta)
                }
            }
        }
    }

    fun setAutoUpdateAdBlockLists(enabled: Boolean) {
        viewModelScope.launch {
            repository.settings.setAutoUpdateAdBlockLists(enabled)
            emitMessage(
                if (enabled) com.example.ui.i18n.VelaLang.tr("Atualização automática das listas ativada", "Automatic list updates enabled")
                else com.example.ui.i18n.VelaLang.tr("Atualização automática pausada", "Automatic list updates paused")
            )
        }
    }

    fun refreshAdBlockListsNow(silent: Boolean = false) {
        if (_adBlockUpdating.value) return
        _adBlockUpdating.value = true
        viewModelScope.launch {
            try {
                val result = com.example.data.AdBlockEngine.updateFilterLists(appContext)
                if (result.success) {
                    repository.settings.setAdBlockMetadata(
                        updatedAtMs = result.updatedAtMs,
                        rulesCount = result.totalRules
                    )
                    if (!silent) {
                        emitMessage(
                            com.example.ui.i18n.VelaLang.tr(
                                "Listas atualizadas (${result.totalRules} regras ativas)",
                                "Lists updated (${result.totalRules} active rules)"
                            )
                        )
                    }
                } else if (!silent) {
                    emitMessage(
                        result.errorMessage ?: com.example.ui.i18n.VelaLang.tr("Falha ao atualizar listas", "Failed to update lists")
                    )
                }
            } finally {
                _adBlockUpdating.value = false
            }
        }
    }

    fun toggleDomainAllowlist(rawDomain: String) {
        val domain = normalizeAllowlistDomain(rawDomain) ?: return
        val current = settings.value.adBlockAllowlist
        val next = if (current.contains(domain)) current - domain else current + domain
        allowlistCache = next
        viewModelScope.launch {
            repository.settings.setAdBlockAllowlist(next)
            emitMessage(
                if (next.contains(domain)) com.example.ui.i18n.VelaLang.tr("Anúncios permitidos em $domain", "Ads allowed on $domain")
                else com.example.ui.i18n.VelaLang.tr("Bloqueio reativado em $domain", "Blocking re-enabled on $domain")
            )
        }
    }

    fun addDomainToAllowlist(rawDomain: String) {
        val domain = normalizeAllowlistDomain(rawDomain) ?: run {
            emitMessage(com.example.ui.i18n.VelaLang.tr("Digite um domínio válido (ex: exemplo.com)", "Enter a valid domain (e.g., example.com)"))
            return
        }
        val next = settings.value.adBlockAllowlist + domain
        allowlistCache = next
        viewModelScope.launch {
            repository.settings.setAdBlockAllowlist(next)
            emitMessage(com.example.ui.i18n.VelaLang.tr("$domain adicionado à lista de permissões", "$domain added to allowlist"))
        }
    }

    fun removeDomainFromAllowlist(rawDomain: String) {
        val domain = normalizeAllowlistDomain(rawDomain) ?: return
        val next = settings.value.adBlockAllowlist - domain
        allowlistCache = next
        viewModelScope.launch {
            repository.settings.setAdBlockAllowlist(next)
            emitMessage(com.example.ui.i18n.VelaLang.tr("Bloqueio reativado em $domain", "Blocking re-enabled on $domain"))
        }
    }

    private fun normalizeAllowlistDomain(raw: String): String? {
        val trimmed = raw.trim().lowercase()
        if (trimmed.isBlank()) return null
        val host = if (trimmed.contains("://")) {
            UrlUtils.extractDomain(trimmed)
        } else {
            trimmed.substringBefore('/').substringBefore('?').substringBefore(':')
        }
        val clean = host.removePrefix("www.").trim('.')
        return clean.takeIf { it.contains('.') && it.length >= 4 && !it.contains(' ') }
    }

    private var scrollAccumulator = 0

    fun onScrollDirection(dy: Int) {
        if (dy == 0) return
        if ((dy > 0 && scrollAccumulator < 0) || (dy < 0 && scrollAccumulator > 0)) {
            scrollAccumulator = 0
        }
        scrollAccumulator += dy
        if (scrollAccumulator > 36 && _isToolbarVisible.value) {
            _isToolbarVisible.value = false
            scrollAccumulator = 0
        } else if (scrollAccumulator < -24 && !_isToolbarVisible.value) {
            _isToolbarVisible.value = true
            scrollAccumulator = 0
        }
    }

    fun setToolbarVisible(visible: Boolean) {
        scrollAccumulator = 0
        _isToolbarVisible.value = visible
    }

    fun toggleMenuSheet(show: Boolean) {
        _showMenuSheet.value = show
    }

    fun toggleSecuritySheet(show: Boolean) {
        _showSecuritySheet.value = show
        if (show) {
            activeTab()?.let { syncActiveTabMetadata(it) }
        }
    }

    fun toggleBookmarkCurrentPage() {
        val tab = activeTab() ?: return
        if (tab.url.isBlank()) {
            emitMessage(com.example.ui.i18n.VelaLang.tr("Abra um site para salvar nos favoritos", "Open a site to save to bookmarks"))
            return
        }
        viewModelScope.launch {
            val saved = repository.toggleBookmark(tab.url, tab.title)
            _currentSiteBookmarked.value = saved
            emitMessage(
                if (saved) com.example.ui.i18n.VelaLang.tr("Adicionado aos favoritos", "Added to bookmarks")
                else com.example.ui.i18n.VelaLang.tr("Removido dos favoritos", "Removed from bookmarks")
            )
        }
    }

    fun shareCurrentPage() {
        val tab = activeTab() ?: return
        if (tab.url.isBlank()) {
            emitMessage(com.example.ui.i18n.VelaLang.tr("Nenhum endereço aberto para compartilhar", "No open address to share"))
            return
        }
        _showMenuSheet.value = false
        viewModelScope.launch { _events.emit(MainUiEvent.RequestShare(tab.url, tab.title)) }
    }

    fun pinCurrentPageToHome() {
        val tab = activeTab() ?: return
        if (tab.url.isBlank()) {
            emitMessage(com.example.ui.i18n.VelaLang.tr("Abra um site para adicionar à tela inicial", "Open a site to add to home screen"))
            return
        }
        _showMenuSheet.value = false
        viewModelScope.launch { _events.emit(MainUiEvent.RequestPinShortcut(tab.url, tab.title)) }
    }

    fun requestVoiceSearch() {
        viewModelScope.launch { _events.emit(MainUiEvent.RequestVoiceSearch) }
    }

    fun openFindInPage() {
        _showMenuSheet.value = false
        _showFindInPage.value = true
        _findQuery.value = ""
        _findMatches.value = 0 to 0
    }

    fun closeFindInPage() {
        _showFindInPage.value = false
        _findQuery.value = ""
        activeTab()?.let { webViews[it.id]?.clearMatches() }
    }

    fun updateFindQuery(query: String) {
        _findQuery.value = query
        val wv = activeTab()?.let { webViews[it.id] } ?: return
        if (query.isBlank()) {
            wv.clearMatches()
            _findMatches.value = 0 to 0
        } else {
            wv.setFindListener { activeMatchOrdinal, numberOfMatches, _ ->
                _findMatches.value = (if (numberOfMatches > 0) activeMatchOrdinal + 1 else 0) to numberOfMatches
            }
            wv.findAllAsync(query)
        }
    }

    fun findNext(forward: Boolean) {
        activeTab()?.let { webViews[it.id]?.findNext(forward) }
    }

    fun translateCurrentPage() {
        val tab = activeTab() ?: return
        if (tab.url.isBlank()) {
            emitMessage(com.example.ui.i18n.VelaLang.tr("Abra uma página para traduzir", "Open a page to translate"))
            return
        }
        _showMenuSheet.value = false
        val encoded = java.net.URLEncoder.encode(tab.url, "UTF-8")
        val targetLang = settings.value.languageTag.substringBefore("-")
        loadUrlInActiveTab("https://translate.google.com/translate?sl=auto&tl=$targetLang&u=$encoded")
    }

    fun toggleDesktopMode() {
        val tab = activeTab() ?: return
        val newMode = !tab.isDesktopMode
        updateTab(tab.id) { it.copy(isDesktopMode = newMode) }
        webViews[tab.id]?.let { wv ->
            wv.settings.userAgentString = if (newMode) {
                "Mozilla/5.0 (X11; Linux x86_64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/126.0.0.0 Safari/537.36"
            } else {
                null
            }
            wv.settings.useWideViewPort = newMode
            wv.settings.loadWithOverviewMode = newMode
            if (tab.url.isNotBlank()) wv.reload()
        }
        emitMessage(
            if (newMode) com.example.ui.i18n.VelaLang.tr("Versão para computador ativada", "Desktop site enabled")
            else com.example.ui.i18n.VelaLang.tr("Versão móvel ativada", "Mobile site enabled")
        )
    }

    fun toggleReaderMode() {
        val tab = activeTab() ?: return
        if (tab.url.isBlank()) {
            emitMessage(com.example.ui.i18n.VelaLang.tr("Abra um artigo para usar o modo leitura", "Open an article to use reader mode"))
            return
        }
        if (tab.isReaderMode) {
            updateTab(tab.id) { it.copy(isReaderMode = false) }
            return
        }
        val wv = webViews[tab.id] ?: return
        val js = """
            (function() {
              const title = document.querySelector('h1')?.innerText || document.title || '';
              const root = document.querySelector('article') || document.querySelector('main') || document.body;
              const ps = Array.from(root.querySelectorAll('p'))
                .map(p => (p.innerText || '').trim())
                .filter(t => t.length > 35)
                .slice(0, 60);
              return JSON.stringify({ title: title, paragraphs: ps });
            })();
        """.trimIndent()
        wv.evaluateJavascript(js) { raw ->
            try {
                val decoded = raw?.let {
                    if (it.startsWith("\"") && it.endsWith("\"")) {
                        org.json.JSONTokener(it).nextValue().toString()
                    } else it
                } ?: "{}"
                val json = JSONObject(decoded)
                val title = json.optString("title", tab.title)
                val arr = json.optJSONArray("paragraphs")
                val list = mutableListOf<String>()
                if (arr != null) {
                    for (i in 0 until arr.length()) {
                        val text = arr.optString(i).trim()
                        if (text.isNotBlank()) list.add(text)
                    }
                }
                if (list.isEmpty()) {
                    emitMessage(com.example.ui.i18n.VelaLang.tr("Não foi possível extrair texto desta página", "Could not extract text from this page"))
                } else {
                    updateTab(tab.id) {
                        it.copy(
                            isReaderMode = true,
                            readerContent = ReaderArticle(
                                title = title,
                                siteName = UrlUtils.extractDomain(tab.url),
                                paragraphs = list
                            )
                        )
                    }
                    _showMenuSheet.value = false
                }
            } catch (_: Exception) {
                emitMessage(com.example.ui.i18n.VelaLang.tr("Modo leitura indisponível nesta página", "Reader mode unavailable on this page"))
            }
        }
    }

    fun startDownload(
        url: String,
        userAgent: String?,
        contentDisposition: String?,
        mimeType: String?
    ) {
        if (Build.VERSION.SDK_INT <= Build.VERSION_CODES.P) {
            val granted = ContextCompat.checkSelfPermission(
                appContext,
                android.Manifest.permission.WRITE_EXTERNAL_STORAGE
            ) == PackageManager.PERMISSION_GRANTED
            if (!granted) {
                pendingDownload = PendingDownloadRequest(url, userAgent, contentDisposition, mimeType)
                viewModelScope.launch { _events.emit(MainUiEvent.RequestLegacyStoragePermission) }
                return
            }
        }
        viewModelScope.launch(Dispatchers.IO) {
            val id = repository.downloads.enqueueDownload(url, userAgent, contentDisposition, mimeType)
            if (id != null) {
                emitMessage(com.example.ui.i18n.VelaLang.tr("Download iniciado em Downloads/Vela", "Download started in Downloads/Vela"))
                refreshDownloads()
            } else {
                emitMessage(com.example.ui.i18n.VelaLang.tr("Não foi possível iniciar o download", "Could not start download"))
            }
        }
    }

    fun retryPendingDownloadAfterPermission() {
        val req = pendingDownload ?: return
        pendingDownload = null
        viewModelScope.launch(Dispatchers.IO) {
            val id = repository.downloads.enqueueDownload(
                req.url,
                req.userAgent,
                req.contentDisposition,
                req.mimeType
            )
            if (id != null) {
                emitMessage(com.example.ui.i18n.VelaLang.tr("Download iniciado em Downloads/Vela", "Download started in Downloads/Vela"))
                refreshDownloads()
            } else {
                emitMessage(com.example.ui.i18n.VelaLang.tr("Não foi possível iniciar o download", "Could not start download"))
            }
        }
    }

    fun refreshDownloads() {
        viewModelScope.launch {
            val nextDownloads = repository.downloads.queryDownloads()
            val freeBytes = withContext(Dispatchers.IO) {
                repository.downloads.getAvailableStorageBytes()
            }
            if (_downloads.value != nextDownloads) {
                _downloads.value = nextDownloads
            }
            if (_availableStorageBytes.value != freeBytes) {
                _availableStorageBytes.value = freeBytes
            }
        }
    }

    fun removeDownload(id: Long) {
        viewModelScope.launch(Dispatchers.IO) {
            repository.downloads.removeDownload(id)
            refreshDownloads()
        }
    }

    fun openDownload(item: DownloadItem) {
        when (repository.downloads.openDownload(item)) {
            DownloadOpenResult.Opened -> Unit
            DownloadOpenResult.NeedsInstallPermission -> {
                emitMessage(
                    com.example.ui.i18n.VelaLang.tr(
                        "Permita instalar apps desconhecidos pelo Vela para continuar",
                        "Allow Vela to install unknown apps to continue"
                    )
                )
                viewModelScope.launch { _events.emit(MainUiEvent.RequestInstallPackagesSettings) }
            }
            DownloadOpenResult.Failed -> {
                emitMessage(com.example.ui.i18n.VelaLang.tr("Não foi possível abrir este arquivo", "Could not open this file"))
            }
        }
    }

    fun openDownloadsFolder() {
        if (!repository.downloads.openDownloadsFolder()) {
            emitMessage(com.example.ui.i18n.VelaLang.tr("Abra o app Arquivos na pasta Downloads/Vela", "Open the Files app at Downloads/Vela"))
        }
    }

    fun isApkDownload(item: DownloadItem): Boolean = repository.downloads.isApkDownload(item)

    // Shortcuts (state owned by ViewModel so recomposition/keyboard resize never closes dialogs)
    private fun allowShortcutAction(minIntervalMs: Long = 90L): Boolean {
        val now = android.os.SystemClock.elapsedRealtime()
        if (now - lastShortcutActionMs < minIntervalMs) return false
        lastShortcutActionMs = now
        return true
    }

    fun toggleEditingShortcuts() {
        if (!allowShortcutAction()) return
        _isEditingShortcuts.value = !_isEditingShortcuts.value
    }

    fun setEditingShortcuts(editing: Boolean) {
        _isEditingShortcuts.value = editing
    }

    fun openAddShortcutDialog() {
        if (_shortcutDialogState.value != null) return
        if (!allowShortcutAction(200L)) return
        _shortcutDialogState.value = ShortcutDialogState()
    }

    fun openEditShortcutDialog(shortcut: ShortcutEntity) {
        if (!allowShortcutAction(200L)) return
        _shortcutDialogState.value = ShortcutDialogState(
            editingShortcut = shortcut,
            title = shortcut.title,
            url = shortcut.url
        )
    }

    fun updateShortcutDialogTitle(value: String) {
        _shortcutDialogState.update { it?.copy(title = value, errorMessage = null) }
    }

    fun updateShortcutDialogUrl(value: String) {
        _shortcutDialogState.update { it?.copy(url = value, errorMessage = null) }
    }

    fun dismissShortcutDialog() {
        _shortcutDialogState.value = null
    }

    fun saveShortcutDialog() {
        val state = _shortcutDialogState.value ?: return
        val trimmedUrl = state.url.trim()
        if (trimmedUrl.isBlank()) {
            _shortcutDialogState.value = state.copy(
                errorMessage = com.example.ui.i18n.VelaLang.tr("Digite o endereço do site", "Enter the website address")
            )
            return
        }
        val candidateUrl = if (trimmedUrl.startsWith("http://", ignoreCase = true) ||
            trimmedUrl.startsWith("https://", ignoreCase = true)
        ) trimmedUrl else "https://$trimmedUrl"
        val domain = UrlUtils.extractDomain(candidateUrl)
        if (domain.isBlank() || !domain.contains(".")) {
            _shortcutDialogState.value = state.copy(
                errorMessage = com.example.ui.i18n.VelaLang.tr("Endereço inválido (ex: wikipedia.org)", "Invalid address (e.g., wikipedia.org)")
            )
            return
        }
        val existing = state.editingShortcut
        val cleanTitle = state.title.trim()
        _shortcutDialogState.value = null
        viewModelScope.launch {
            if (existing == null) {
                repository.addShortcut(cleanTitle, candidateUrl)
                emitMessage(com.example.ui.i18n.VelaLang.tr("Atalho adicionado", "Shortcut added"))
            } else {
                repository.updateShortcut(existing, cleanTitle, candidateUrl)
                emitMessage(com.example.ui.i18n.VelaLang.tr("Atalho atualizado", "Shortcut updated"))
            }
        }
    }

    fun moveShortcut(shortcutId: Long, delta: Int) {
        val current = shortcuts.value.toMutableList()
        val index = current.indexOfFirst { it.id == shortcutId }
        val targetIndex = index + delta
        if (index == -1 || targetIndex !in current.indices) return
        val item = current.removeAt(index)
        current.add(targetIndex, item)
        viewModelScope.launch {
            repository.reorderShortcuts(current)
        }
    }

    fun deleteShortcut(id: Long) {
        viewModelScope.launch {
            repository.deleteShortcut(id)
            emitMessage(com.example.ui.i18n.VelaLang.tr("Atalho excluído", "Shortcut deleted"))
        }
    }

    // History
    fun deleteHistoryItem(id: Long) {
        viewModelScope.launch { repository.deleteHistoryItem(id) }
    }

    fun clearHistory() {
        viewModelScope.launch {
            repository.clearHistory()
            emitMessage(com.example.ui.i18n.VelaLang.tr("Histórico limpo", "History cleared"))
        }
    }

    // Bookmarks & Folders
    fun addBookmark(title: String, url: String, folderId: Long?) {
        if (url.isBlank()) return
        viewModelScope.launch {
            repository.addBookmark(url, title, folderId)
            emitMessage(com.example.ui.i18n.VelaLang.tr("Favorito salvo", "Bookmark saved"))
        }
    }

    fun updateBookmark(bookmark: BookmarkEntity) {
        viewModelScope.launch { repository.updateBookmark(bookmark) }
    }

    fun deleteBookmark(id: Long) {
        viewModelScope.launch { repository.deleteBookmark(id) }
    }

    fun createBookmarkFolder(name: String, colorKey: String = "teal") {
        if (name.isBlank()) return
        viewModelScope.launch { repository.createFolder(name, colorKey) }
    }

    fun deleteBookmarkFolder(folderId: Long) {
        viewModelScope.launch { repository.deleteFolder(folderId) }
    }

    // Site Permissions
    suspend fun getSitePermissionsForUrl(url: String): SitePermissions =
        repository.getSitePermissions(UrlUtils.extractDomain(url))

    fun updateSitePermission(
        domain: String,
        update: (SitePermissions) -> SitePermissions
    ) {
        val isIncognito = activeTab()?.isIncognito == true
        viewModelScope.launch {
            val updated = update(_currentSitePermissions.value)
            _currentSitePermissions.value = updated
            if (!isIncognito) {
                repository.updateSitePermissions(domain, updated)
            }
        }
    }

    fun clearSiteData() {
        viewModelScope.launch {
            CookieManager.getInstance().removeAllCookies(null)
            CookieManager.getInstance().flush()
            WebStorage.getInstance().deleteAllData()
            emitMessage(com.example.ui.i18n.VelaLang.tr("Cookies e armazenamento limpos", "Cookies and storage cleared"))
        }
    }

    fun clearAllBrowsingData() {
        viewModelScope.launch {
            repository.clearHistory()
            repository.clearAllSitePermissions()
            repository.settings.resetBlockedTrackers()
            CookieManager.getInstance().removeAllCookies(null)
            CookieManager.getInstance().flush()
            WebStorage.getInstance().deleteAllData()
            webViews.values.forEach { it.clearCache(true); it.clearFormData() }
            refreshCacheSize()
            emitMessage(com.example.ui.i18n.VelaLang.tr("Dados de navegação limpos", "Browsing data cleared"))
        }
    }

    fun clearAppCache() {
        viewModelScope.launch {
            val beforeBytes = withContext(Dispatchers.IO) { computeCacheSizeBytes() }
            webViews.values.forEach { wv ->
                runCatching { wv.clearCache(true) }
            }
            withContext(Dispatchers.IO) {
                deleteDirectoryContents(appContext.cacheDir)
                appContext.externalCacheDir?.let { deleteDirectoryContents(it) }
                val dataRoot = appContext.applicationInfo.dataDir
                if (!dataRoot.isNullOrBlank()) {
                    runCatching {
                        val modernWebCache = java.io.File(dataRoot, "app_webview/Default/Cache")
                        if (modernWebCache.exists()) deleteDirectoryContents(modernWebCache)
                    }
                    runCatching {
                        val legacyWebCache = java.io.File(dataRoot, "app_webview/Cache")
                        if (legacyWebCache.exists()) deleteDirectoryContents(legacyWebCache)
                    }
                }
            }
            val afterBytes = withContext(Dispatchers.IO) { computeCacheSizeBytes() }
            _cacheSizeBytes.value = afterBytes
            val freed = (beforeBytes - afterBytes).coerceAtLeast(0L)
            if (freed > 0L) {
                emitMessage(
                    com.example.ui.i18n.VelaLang.tr(
                        "Cache limpo (${UrlUtils.formatBytes(freed)} liberados)",
                        "Cache cleared (${UrlUtils.formatBytes(freed)} freed)"
                    )
                )
            } else {
                emitMessage(com.example.ui.i18n.VelaLang.tr("Cache do app limpo", "App cache cleared"))
            }
        }
    }

    fun setShowRecentHistoryOnHome(enabled: Boolean) {
        viewModelScope.launch {
            repository.settings.setShowRecentHistoryOnHome(enabled)
            emitMessage(
                if (enabled) com.example.ui.i18n.VelaLang.tr("Histórico exibido na tela inicial", "History shown on home screen")
                else com.example.ui.i18n.VelaLang.tr("Histórico ocultado da tela inicial", "History hidden on home screen")
            )
        }
    }

    fun setReduceAnimations(enabled: Boolean) {
        viewModelScope.launch {
            repository.settings.setReduceAnimations(enabled)
            emitMessage(
                if (enabled) com.example.ui.i18n.VelaLang.tr("Animações desativadas", "Animations turned off")
                else com.example.ui.i18n.VelaLang.tr("Animações ativadas", "Animations turned on")
            )
        }
    }

    fun markChangelogSeen() {
        viewModelScope.launch {
            repository.settings.setLastSeenChangelogVersion(UserSettings.CURRENT_CHANGELOG_VERSION)
        }
    }

    fun refreshCacheSize() {
        viewModelScope.launch {
            val size = withContext(Dispatchers.IO) { computeCacheSizeBytes() }
            _cacheSizeBytes.value = size
        }
    }

    private fun computeCacheSizeBytes(): Long {
        var total = 0L
        fun dirSize(dir: java.io.File?) {
            if (dir == null || !dir.exists()) return
            runCatching {
                total += dir.walkTopDown().filter { it.isFile }.sumOf { it.length() }
            }
        }
        dirSize(appContext.cacheDir)
        dirSize(appContext.externalCacheDir)
        val dataRoot = appContext.applicationInfo.dataDir
        if (!dataRoot.isNullOrBlank()) {
            dirSize(java.io.File(dataRoot, "app_webview/Default/Cache"))
            dirSize(java.io.File(dataRoot, "app_webview/Cache"))
        }
        return total
    }

    private fun deleteDirectoryContents(dir: java.io.File) {
        if (!dir.exists()) return
        runCatching {
            dir.listFiles()?.forEach { child ->
                runCatching {
                    if (child.isDirectory) child.deleteRecursively() else child.delete()
                }
            }
        }
    }

    // Settings mutators
    fun toggleTheme() {
        viewModelScope.launch {
            val next = if (settings.value.themeMode == ThemeMode.DARK) ThemeMode.LIGHT else ThemeMode.DARK
            repository.setThemeMode(next)
        }
    }

    fun setThemeMode(mode: ThemeMode) {
        viewModelScope.launch { repository.setThemeMode(mode) }
    }

    @Volatile
    private var pendingAccentVariant: AccentColorVariant? = null

    fun currentAccentVariant(): AccentColorVariant = pendingAccentVariant ?: settings.value.accentVariant

    fun setAccentVariant(variant: AccentColorVariant) {
        pendingAccentVariant = variant
        viewModelScope.launch {
            repository.settings.setAccentVariant(variant)
            if (variant == AccentColorVariant.GRAPHITE && settings.value.themeMode != ThemeMode.DARK) {
                repository.setThemeMode(ThemeMode.DARK)
            }
        }
        // IMPORTANT: Do NOT toggle PackageManager activity-alias while the app is open in the
        // foreground — Android kills/closes the task when disabling an active launcher alias even
        // with DONT_KILL_APP. The alias change is applied cleanly in background (MainActivity.onStop),
        // while the live theme, icon preview, and Recents TaskDescription update immediately.
    }

    fun syncLauncherIconOnBackground() {
        if (!hasLoadedSettings.get() && pendingAccentVariant == null) return
        scheduleLauncherIconSync(currentAccentVariant())
    }

    private fun scheduleLauncherIconSync(variant: AccentColorVariant) {
        iconSyncJob?.cancel()
        iconSyncJob = viewModelScope.launch(Dispatchers.IO) {
            AppIconManager.syncLauncherIcon(appContext, variant)
        }
    }

    fun setSearchEngine(engine: SearchEngine) {
        viewModelScope.launch { repository.settings.setSearchEngine(engine) }
    }

    fun setToolbarPosition(position: ToolbarPosition) {
        viewModelScope.launch { repository.settings.setToolbarPosition(position) }
    }

    fun setTextZoom(percent: Int) {
        viewModelScope.launch {
            repository.settings.setTextZoom(percent)
            webViews.values.forEach { it.settings.textZoom = percent }
        }
    }

    fun setBlockTrackers(enabled: Boolean) {
        viewModelScope.launch { repository.settings.setBlockTrackers(enabled) }
    }

    fun setHttpsOnly(enabled: Boolean) {
        viewModelScope.launch { repository.settings.setHttpsOnly(enabled) }
    }

    fun setAppLockForIncognito(enabled: Boolean) {
        viewModelScope.launch { repository.settings.setAppLockForIncognito(enabled) }
    }

    fun setCookiePolicy(policy: CookiePolicy) {
        viewModelScope.launch {
            repository.settings.setCookiePolicy(policy)
            applyCookiePolicy(policy)
        }
    }

    fun setHomePage(mode: HomePageMode, customUrl: String) {
        viewModelScope.launch { repository.settings.setHomePage(mode, customUrl) }
    }

    fun setAskWhereToSaveDownloads(enabled: Boolean) {
        viewModelScope.launch { repository.settings.setAskWhereToSaveDownloads(enabled) }
    }

    fun setNotificationsEnabled(enabled: Boolean) {
        viewModelScope.launch {
            repository.settings.setNotificationsEnabled(enabled)
            if (enabled) _events.emit(MainUiEvent.RequestNotificationPermission)
        }
    }

    fun setForceZoom(enabled: Boolean) {
        viewModelScope.launch {
            repository.settings.setForceZoom(enabled)
            webViews.values.forEach {
                it.settings.setSupportZoom(true)
                it.settings.builtInZoomControls = true
                it.settings.displayZoomControls = false
            }
        }
    }

    fun setLanguageTag(tag: String) {
        com.example.ui.i18n.VelaLang.currentTag = tag
        viewModelScope.launch { repository.settings.setLanguageTag(tag) }
    }

    fun setHapticStrengthPercent(percent: Int) {
        val clamped = percent.coerceIn(0, 100)
        com.example.ui.components.VelaHaptics.strengthPercent = clamped
        viewModelScope.launch { repository.settings.setHapticStrengthPercent(clamped) }
    }

    fun openDefaultBrowserSettings() {
        viewModelScope.launch { _events.emit(MainUiEvent.OpenDefaultBrowserSettings) }
    }

    private fun applyCookiePolicy(policy: CookiePolicy) {
        val cm = CookieManager.getInstance()
        when (policy) {
            CookiePolicy.ALLOW_ALL -> {
                cm.setAcceptCookie(true)
                webViews.values.forEach { cm.setAcceptThirdPartyCookies(it, true) }
            }
            CookiePolicy.BLOCK_THIRD_PARTY -> {
                cm.setAcceptCookie(true)
                webViews.values.forEach { cm.setAcceptThirdPartyCookies(it, false) }
            }
            CookiePolicy.BLOCK_ALL -> {
                cm.setAcceptCookie(false)
                webViews.values.forEach { cm.setAcceptThirdPartyCookies(it, false) }
            }
        }
    }

    private fun captureTabSnapshot(tabId: String) {
        val wv = webViews[tabId] ?: return
        val tab = _tabs.value.firstOrNull { it.id == tabId } ?: return
        if (tab.url.isBlank() || wv.width <= 0 || wv.height <= 0) return
        try {
            val scale = 0.28f
            val w = (wv.width * scale).toInt().coerceAtLeast(120)
            val h = (wv.height * scale).toInt().coerceAtLeast(120)
            val bitmap = Bitmap.createBitmap(w, h, Bitmap.Config.RGB_565)
            val canvas = Canvas(bitmap)
            canvas.scale(scale, scale)
            wv.draw(canvas)
            updateTab(tabId) { it.copy(thumbnail = bitmap) }
        } catch (_: Exception) {
        }
    }

    private fun syncActiveTabMetadata(tab: BrowserTab?) {
        val url = tab?.url.orEmpty()
        viewModelScope.launch {
            _currentSiteBookmarked.value = if (url.isNotBlank()) repository.isBookmarked(url) else false
            _currentSitePermissions.value = if (url.isNotBlank()) {
                repository.getSitePermissions(UrlUtils.extractDomain(url))
            } else {
                SitePermissions()
            }
        }
    }

    private fun isNetworkConnected(): Boolean {
        return try {
            val cm = appContext.getSystemService(Context.CONNECTIVITY_SERVICE) as ConnectivityManager
            val network = cm.activeNetwork ?: return false
            val caps = cm.getNetworkCapabilities(network) ?: return false
            caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)
        } catch (_: Exception) {
            true
        }
    }

    private fun updateTab(tabId: String, transform: (BrowserTab) -> BrowserTab) {
        _tabs.update { list -> list.map { if (it.id == tabId) transform(it) else it } }
    }

    private fun emitMessage(message: String) {
        viewModelScope.launch { _events.emit(MainUiEvent.ShowMessage(message)) }
    }

    private fun newTabId(): String = UUID.randomUUID().toString()

    override fun onCleared() {
        super.onCleared()
        suggestionJob?.cancel()
        iconSyncJob?.cancel()
        trackerFlushJob?.cancel()
        val remainingTrackers = pendingBlockedTrackers.getAndSet(0L)
        if (remainingTrackers > 0L) {
            runCatching {
                kotlinx.coroutines.CoroutineScope(Dispatchers.IO).launch {
                    repository.incrementTrackers(remainingTrackers)
                }
            }
        }
        if (downloadReceiverRegistered) {
            runCatching { appContext.unregisterReceiver(downloadCompleteReceiver) }
            downloadReceiverRegistered = false
        }
        pageHosts.clear()
        val toDestroy = webViews.values.toList()
        webViews.clear()
        runOnMain {
            toDestroy.forEach { wv ->
                try {
                    (wv.parent as? ViewGroup)?.removeView(wv)
                    wv.destroy()
                } catch (_: Throwable) {
                }
            }
        }
    }

    class Factory(
        private val repository: VelaRepository,
        private val appContext: Context
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return BrowserViewModel(repository, appContext.applicationContext) as T
        }
    }
}
