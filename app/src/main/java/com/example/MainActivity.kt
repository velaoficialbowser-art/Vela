package com.example

import android.Manifest
import android.app.Activity
import android.app.KeyguardManager
import android.content.Intent
import android.graphics.Color as AndroidColor
import android.graphics.drawable.ColorDrawable
import android.os.Build
import android.os.Bundle
import android.provider.Settings
import android.speech.RecognizerIntent
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.ContentTransform
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.LocalIndication
import androidx.compose.foundation.LocalOverscrollFactory
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.positionChange
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.unit.dp
import androidx.compose.ui.zIndex
import androidx.core.content.pm.ShortcutInfoCompat
import androidx.core.content.pm.ShortcutManagerCompat
import androidx.core.graphics.drawable.IconCompat
import androidx.core.net.toUri
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.BrowserTab
import com.example.data.DownloadStatus
import com.example.data.UserSettings
import com.example.data.VelaRoute
import com.example.ui.components.LocalReduceAnimations
import com.example.ui.components.LocalVelaDockLift
import com.example.ui.components.LocalVelaTransitionAnchors
import com.example.ui.components.VelaBounceOverscrollFactory
import com.example.ui.components.VelaChangelogDialog
import com.example.ui.components.VelaDockLiftState
import com.example.ui.components.VelaHaptics
import com.example.ui.components.VelaMotionConfig
import com.example.ui.components.VelaRoundedPressIndication
import com.example.ui.components.VelaRouteLayer
import com.example.ui.components.VelaTransitionAnchors
import com.example.ui.components.velaHorizontalRouteTransition
import com.example.ui.i18n.LocalVelaLanguage
import com.example.ui.i18n.VelaLang
import com.example.ui.screens.AppearanceScreen
import com.example.ui.screens.BookmarksScreen
import com.example.ui.screens.BrowserScreen
import com.example.ui.screens.DonateScreen
import com.example.ui.screens.DownloadsScreen
import com.example.ui.screens.HistoryScreen
import com.example.ui.screens.HomeScreen
import com.example.ui.screens.OmniboxScreen
import com.example.ui.screens.OnboardingScreen
import com.example.ui.screens.PrivacyScreen
import com.example.ui.screens.SettingsScreen
import com.example.ui.screens.SplashScreen
import com.example.ui.screens.TabsScreen
import com.example.ui.sheets.SiteSecuritySheet
import com.example.ui.sheets.VelaMenuSheet
import com.example.ui.theme.VelaTheme
import com.example.ui.viewmodel.BrowserViewModel
import com.example.ui.viewmodel.MainUiEvent
import kotlin.math.abs
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {

    private val viewModel: BrowserViewModel by viewModels {
        BrowserViewModel.Factory(
            repository = (application as VelaApplication).repository,
            appContext = applicationContext
        )
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.auto(AndroidColor.TRANSPARENT, AndroidColor.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.auto(AndroidColor.TRANSPARENT, AndroidColor.TRANSPARENT)
        )
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            window.isNavigationBarContrastEnforced = false
            window.isStatusBarContrastEnforced = false
        }
        enableMaxRefreshRate()
        VelaHaptics.init(applicationContext)
        handleViewIntent(intent)

        setContent {
            val settings by viewModel.settings.collectAsStateWithLifecycle()
            val hostView = LocalView.current
            SideEffect {
                VelaLang.currentTag = settings.languageTag
                VelaHaptics.attachView(hostView)
                VelaHaptics.strengthPercent = settings.hapticStrengthPercent
                VelaMotionConfig.reduceAnimations = settings.reduceAnimations
            }
            CompositionLocalProvider(LocalVelaLanguage provides settings.languageTag) {
                VelaTheme(
                    themeMode = settings.themeMode,
                    accentVariant = settings.accentVariant
                ) {
                    val screenTones = com.example.ui.theme.rememberVelaScreenTones()
                    val windowBg = screenTones.screenBackground.toArgb()
                    LaunchedEffect(windowBg) {
                        window.setBackgroundDrawable(ColorDrawable(windowBg))
                    }
                    LaunchedEffect(settings.accentVariant) {
                        val variant = settings.accentVariant
                        val label = getString(R.string.app_name)
                        val (taskIcon, taskColor) = kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.Default) {
                            AppIconManager.buildTaskIconBitmap(variant) to AppIconManager.getLaunchWindowColor(variant)
                        }
                        runCatching {
                            @Suppress("DEPRECATION")
                            val taskDesc = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                                android.app.ActivityManager.TaskDescription(label, taskIcon, taskColor)
                            } else {
                                android.app.ActivityManager.TaskDescription(label, taskIcon, taskColor)
                            }
                            setTaskDescription(taskDesc)
                        }
                    }
                    VelaAppRoot(viewModel = viewModel)
                }
            }
        }
    }

    override fun onResume() {
        super.onResume()
        enableMaxRefreshRate()
    }

    override fun onStop() {
        super.onStop()
        // Safely update launcher alias off the main thread when leaving the app
        viewModel.syncLauncherIconOnBackground()
    }

    private fun enableMaxRefreshRate() {
        runCatching {
            val displayManager = getSystemService(android.hardware.display.DisplayManager::class.java)
            val currentDisplay = displayManager?.getDisplay(android.view.Display.DEFAULT_DISPLAY) ?: return
            val currentMode = currentDisplay.mode ?: return
            val modes = currentDisplay.supportedModes ?: return
            val bestMode = modes
                .filter {
                    it.physicalWidth == currentMode.physicalWidth &&
                        it.physicalHeight == currentMode.physicalHeight
                }
                .maxByOrNull { it.refreshRate }
                ?: modes.maxByOrNull { it.refreshRate }
                ?: return
            val params = window.attributes
            if (params.preferredDisplayModeId != bestMode.modeId ||
                params.preferredRefreshRate != bestMode.refreshRate
            ) {
                params.preferredDisplayModeId = bestMode.modeId
                params.preferredRefreshRate = bestMode.refreshRate
                window.attributes = params
            }
        }
    }

    override fun onTrimMemory(level: Int) {
        super.onTrimMemory(level)
        if (level >= android.content.ComponentCallbacks2.TRIM_MEMORY_UI_HIDDEN) {
            viewModel.trimInactiveWebViews()
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        handleViewIntent(intent)
    }

    private fun handleViewIntent(intent: Intent?) {
        if (intent?.action == Intent.ACTION_VIEW) {
            intent.dataString?.takeIf { it.startsWith("http://") || it.startsWith("https://") }?.let {
                viewModel.handleIncomingUrl(it)
            }
        }
    }
}

private fun isSwipeBackEnabledRoute(route: VelaRoute): Boolean = when (route) {
    VelaRoute.Settings,
    VelaRoute.Appearance,
    VelaRoute.Privacy,
    VelaRoute.Donate,
    VelaRoute.Downloads -> true
    else -> false
}

@Composable
private fun VelaAppRoot(viewModel: BrowserViewModel) {
    val context = LocalContext.current
    val navState by viewModel.navState.collectAsStateWithLifecycle()
    val routeStack by viewModel.routeStack.collectAsStateWithLifecycle()
    val route = navState.route
    val settings by viewModel.settings.collectAsStateWithLifecycle()
    val settingsLoaded by viewModel.settingsLoaded.collectAsStateWithLifecycle()
    val tabs by viewModel.tabs.collectAsStateWithLifecycle()
    val nonIncognitoTabs = remember(tabs) { tabs.filterNot { it.isIncognito } }
    val activeTabId by viewModel.activeTabId.collectAsStateWithLifecycle()
    val tabGroups by viewModel.tabGroups.collectAsStateWithLifecycle()
    val showTabsGrid by viewModel.showTabsGrid.collectAsStateWithLifecycle()
    val tabsGridIncognito by viewModel.tabsGridIncognitoMode.collectAsStateWithLifecycle()
    val recentlyClosedTab by viewModel.recentlyClosedTab.collectAsStateWithLifecycle()
    val showMenuSheet by viewModel.showMenuSheet.collectAsStateWithLifecycle()
    val showSecuritySheet by viewModel.showSecuritySheet.collectAsStateWithLifecycle()
    val showFindInPage by viewModel.showFindInPage.collectAsStateWithLifecycle()
    val findQuery by viewModel.findQuery.collectAsStateWithLifecycle()
    val findMatches by viewModel.findMatches.collectAsStateWithLifecycle()
    val isToolbarVisible by viewModel.isToolbarVisible.collectAsStateWithLifecycle()
    val omniboxInitialText by viewModel.omniboxInitialText.collectAsStateWithLifecycle()
    val currentBookmarked by viewModel.currentSiteBookmarked.collectAsStateWithLifecycle()
    val currentPermissions by viewModel.currentSitePermissions.collectAsStateWithLifecycle()
    val history by viewModel.history.collectAsStateWithLifecycle()
    val recentHistory by viewModel.recentHistory.collectAsStateWithLifecycle()
    val searchSuggestions by viewModel.searchSuggestions.collectAsStateWithLifecycle()
    val bookmarks by viewModel.bookmarks.collectAsStateWithLifecycle()
    val bookmarkFolders by viewModel.bookmarkFolders.collectAsStateWithLifecycle()
    val shortcuts by viewModel.shortcuts.collectAsStateWithLifecycle()
    val isEditingShortcuts by viewModel.isEditingShortcuts.collectAsStateWithLifecycle()
    val shortcutDialogState by viewModel.shortcutDialogState.collectAsStateWithLifecycle()
    val downloads by viewModel.downloads.collectAsStateWithLifecycle()
    val freeStorage by viewModel.availableStorageBytes.collectAsStateWithLifecycle()
    val cacheSize by viewModel.cacheSizeBytes.collectAsStateWithLifecycle()
    val sessionBlockedAds by viewModel.sessionBlockedAds.collectAsStateWithLifecycle()
    val adBlockUpdating by viewModel.adBlockUpdating.collectAsStateWithLifecycle()

    val activeTab = tabs.firstOrNull { it.id == activeTabId } ?: tabs.firstOrNull()
    val activeDownloadsCount = downloads.count {
        it.status == DownloadStatus.RUNNING || it.status == DownloadStatus.PENDING
    }

    // Voice Search Launcher
    val voiceLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartActivityForResult()
    ) { result ->
        if (result.resultCode == Activity.RESULT_OK) {
            val spoken = result.data?.getStringArrayListExtra(RecognizerIntent.EXTRA_RESULTS)
                ?.firstOrNull()
            if (!spoken.isNullOrBlank()) {
                viewModel.submitOmnibox(spoken)
            }
        }
    }

    // Notification Permission Launcher (Android 13+)
    val notifPermLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (!granted) {
            Toast.makeText(
                context,
                VelaLang.tr("Permissão de notificação negada", "Notification permission denied"),
                Toast.LENGTH_SHORT
            ).show()
        }
    }

    // Legacy Storage Permission Launcher (Android 9 and below)
    val legacyStorageLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            viewModel.retryPendingDownloadAfterPermission()
        } else {
            Toast.makeText(
                context,
                VelaLang.tr(
                    "Permissão de armazenamento necessária para baixar arquivos",
                    "Storage permission is required to download files"
                ),
                Toast.LENGTH_SHORT
            ).show()
        }
    }

    val hostActivity = context as? Activity
    val captureThen: ((() -> Unit)) -> Unit = { action ->
        val tabId = activeTab?.id
        if (route == VelaRoute.Main && !showTabsGrid && tabId != null && hostActivity != null) {
            ScreenCaptureHelper.captureExactWindow(hostActivity) { bitmap ->
                if (bitmap != null) {
                    viewModel.setTabThumbnail(tabId, bitmap)
                }
            }
        }
        action()
    }

    // App Lock (Device Credential) Launcher for Incognito
    val appLockLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartActivityForResult()
    ) { result ->
        if (result.resultCode == Activity.RESULT_OK) {
            viewModel.unlockIncognitoGrid()
        }
    }

    // Handle one-shot UI events
    LaunchedEffect(Unit) {
        viewModel.events.collect { event ->
            when (event) {
                is MainUiEvent.ShowMessage -> {
                    Toast.makeText(context, event.message, Toast.LENGTH_SHORT).show()
                }
                is MainUiEvent.RequestShare -> {
                    val shareIntent = Intent(Intent.ACTION_SEND).apply {
                        type = "text/plain"
                        putExtra(Intent.EXTRA_SUBJECT, event.title)
                        putExtra(Intent.EXTRA_TEXT, event.url)
                    }
                    context.startActivity(
                        Intent.createChooser(shareIntent, VelaLang.tr("Compartilhar página", "Share page"))
                    )
                }
                is MainUiEvent.RequestPinShortcut -> {
                    if (ShortcutManagerCompat.isRequestPinShortcutSupported(context)) {
                        val shortcutIntent = Intent(context, MainActivity::class.java).apply {
                            action = Intent.ACTION_VIEW
                            data = event.url.toUri()
                        }
                        val info = ShortcutInfoCompat.Builder(context, "vela_${event.url.hashCode()}")
                            .setShortLabel(event.title.take(24).ifBlank { "Vela" })
                            .setIcon(
                                IconCompat.createWithResource(
                                    context,
                                    AppIconManager.getLauncherIconRes(settings.accentVariant)
                                )
                            )
                            .setIntent(shortcutIntent)
                            .build()
                        ShortcutManagerCompat.requestPinShortcut(context, info, null)
                        Toast.makeText(
                            context,
                            VelaLang.tr("Atalho solicitado para a tela inicial", "Shortcut requested for home screen"),
                            Toast.LENGTH_SHORT
                        ).show()
                    } else {
                        Toast.makeText(
                            context,
                            VelaLang.tr("Launcher não suporta atalhos fixados", "Launcher does not support pinned shortcuts"),
                            Toast.LENGTH_SHORT
                        ).show()
                    }
                }
                MainUiEvent.RequestVoiceSearch -> {
                    try {
                        val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
                            putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
                            putExtra(RecognizerIntent.EXTRA_PROMPT, VelaLang.tr("Fale sua pesquisa", "Speak your search"))
                        }
                        voiceLauncher.launch(intent)
                    } catch (_: Exception) {
                        Toast.makeText(
                            context,
                            VelaLang.tr("Pesquisa por voz indisponível neste aparelho", "Voice search is unavailable on this device"),
                            Toast.LENGTH_SHORT
                        ).show()
                    }
                }
                MainUiEvent.RequestAppLockForIncognito -> {
                    val km = context.getSystemService(KeyguardManager::class.java)
                    @Suppress("DEPRECATION")
                    val confirmIntent = km?.createConfirmDeviceCredentialIntent(
                        VelaLang.tr("Guias anônimas", "Incognito tabs"),
                        VelaLang.tr(
                            "Confirme sua identidade para abrir as guias anônimas",
                            "Confirm your identity to open incognito tabs"
                        )
                    )
                    if (confirmIntent != null) {
                        appLockLauncher.launch(confirmIntent)
                    } else {
                        Toast.makeText(
                            context,
                            VelaLang.tr(
                                "Configure um PIN ou biometria no Android para usar o bloqueio",
                                "Set up a PIN or biometrics in Android to use app lock"
                            ),
                            Toast.LENGTH_SHORT
                        ).show()
                        viewModel.unlockIncognitoGrid()
                    }
                }
                MainUiEvent.RequestNotificationPermission -> {
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                        notifPermLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                    }
                }
                MainUiEvent.RequestLegacyStoragePermission -> {
                    if (Build.VERSION.SDK_INT <= Build.VERSION_CODES.P) {
                        legacyStorageLauncher.launch(Manifest.permission.WRITE_EXTERNAL_STORAGE)
                    }
                }
                MainUiEvent.RequestInstallPackagesSettings -> {
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                        try {
                            val installIntent = Intent(
                                Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES,
                                "package:${context.packageName}".toUri()
                            )
                            context.startActivity(installIntent)
                        } catch (_: Exception) {
                            Toast.makeText(
                                context,
                                VelaLang.tr(
                                    "Ative 'Instalar apps desconhecidos' para o Vela nas configurações",
                                    "Enable 'Install unknown apps' for Vela in settings"
                                ),
                                Toast.LENGTH_LONG
                            ).show()
                        }
                    }
                }
                MainUiEvent.OpenDefaultBrowserSettings -> {
                    try {
                        context.startActivity(Intent(Settings.ACTION_MANAGE_DEFAULT_APPS_SETTINGS))
                    } catch (_: Exception) {
                        Toast.makeText(
                            context,
                            VelaLang.tr("Abra Ajustes > Apps > Apps padrão", "Open Settings > Apps > Default apps"),
                            Toast.LENGTH_SHORT
                        ).show()
                    }
                }
            }
        }
    }

    // Back handling on main browser state
    if (route == VelaRoute.Main && !showTabsGrid && !showMenuSheet && !showSecuritySheet &&
        activeTab != null && (
            activeTab.url.isNotBlank() ||
                activeTab.homeBackUrl.isNotBlank() ||
                showFindInPage ||
                activeTab.isReaderMode ||
                isEditingShortcuts ||
                shortcutDialogState != null
            )
    ) {
        BackHandler { viewModel.popBack() }
    }

    val overscrollScope = rememberCoroutineScope()
    val maxPullPx = with(LocalDensity.current) { 84.dp.toPx() }
    val velaOverscrollFactory = remember(overscrollScope, maxPullPx) {
        VelaBounceOverscrollFactory(scope = overscrollScope, maxPullPx = maxPullPx)
    }
    val transitionAnchors = remember { VelaTransitionAnchors() }
    val dockLiftState = remember { VelaDockLiftState() }
    // Keep the dock lifted while navigating out of Main with the menu open so it stays in place
    // as the incoming screen (e.g., Settings) animates over it.
    val isBottomDockActive = (route == VelaRoute.Main && !showTabsGrid && activeTab != null) ||
        (showMenuSheet && activeTab != null)
    dockLiftState.isBottomDockLifted = isBottomDockActive
    dockLiftState.isIncognitoDock = activeTab?.url?.isBlank() == true && activeTab.isIncognito
    dockLiftState.onOpenMenu = { viewModel.toggleMenuSheet(true) }
    dockLiftState.onDismissMenu = { viewModel.toggleMenuSheet(false) }

    val indicationColor = MaterialTheme.colorScheme.secondary
    val velaIndication = remember(indicationColor) {
        VelaRoundedPressIndication(highlightColor = indicationColor)
    }

    val renderRouteContent: @Composable (VelaRoute) -> Unit = { targetRoute ->
        when (targetRoute) {
            VelaRoute.Splash -> SplashScreen(onFinished = viewModel::finishSplash)

            VelaRoute.Onboarding -> OnboardingScreen(
                settings = settings,
                onSetThemeMode = viewModel::setThemeMode,
                onSetAccentVariant = viewModel::setAccentVariant,
                onSelectSearchEngine = viewModel::setSearchEngine,
                onComplete = viewModel::completeOnboarding
            )

            VelaRoute.Main -> {
                val activePageContent: @Composable () -> Unit = {
                    val currentTab = activeTab
                    if (currentTab != null) {
                        var lastWebTab by remember { mutableStateOf<BrowserTab?>(null) }
                        SideEffect {
                            if (currentTab.url.isNotBlank()) {
                                lastWebTab = currentTab
                            }
                        }
                        val reduceAnims = settings.reduceAnimations
                        AnimatedContent(
                            targetState = currentTab.id to currentTab.url.isBlank(),
                            transitionSpec = {
                                val switchingTab = targetState.first != initialState.first
                                val enteringHome = targetState.second
                                if ((switchingTab || enteringHome) && !reduceAnims) {
                                    ContentTransform(
                                        targetContentEnter = slideInVertically(
                                            animationSpec = tween(durationMillis = 155, easing = FastOutSlowInEasing),
                                            initialOffsetY = { fullHeight -> fullHeight / 8 }
                                        ) + fadeIn(
                                            animationSpec = tween(durationMillis = 125, easing = FastOutSlowInEasing)
                                        ),
                                        initialContentExit = ExitTransition.None,
                                        targetContentZIndex = 1f
                                    )
                                } else {
                                    ContentTransform(
                                        targetContentEnter = EnterTransition.None,
                                        initialContentExit = ExitTransition.None,
                                        targetContentZIndex = 1f
                                    )
                                }
                            },
                            modifier = Modifier.fillMaxSize(),
                            label = "home_slide_up"
                        ) { (_, isHome) ->
                            if (isHome) {
                                HomeScreen(
                                    settings = settings,
                                    isIncognito = currentTab.isIncognito,
                                    normalTabCount = tabs.count { !it.isIncognito },
                                    shortcuts = shortcuts,
                                    recentHistory = recentHistory,
                                    isEditingShortcuts = isEditingShortcuts,
                                    shortcutDialogState = shortcutDialogState,
                                    onToggleTheme = viewModel::toggleTheme,
                                    onOpenTabs = {
                                        captureThen { viewModel.openTabsGridImmediate() }
                                    },
                                    onOpenOmnibox = { viewModel.openOmnibox("") },
                                    onOpenUrl = viewModel::loadUrlInActiveTab,
                                    onToggleEditingShortcuts = viewModel::toggleEditingShortcuts,
                                    onOpenAddShortcut = viewModel::openAddShortcutDialog,
                                    onOpenEditShortcut = viewModel::openEditShortcutDialog,
                                    onShortcutTitleChange = viewModel::updateShortcutDialogTitle,
                                    onShortcutUrlChange = viewModel::updateShortcutDialogUrl,
                                    onDismissShortcutDialog = viewModel::dismissShortcutDialog,
                                    onSaveShortcutDialog = viewModel::saveShortcutDialog,
                                    onMoveShortcut = viewModel::moveShortcut,
                                    onDeleteShortcut = viewModel::deleteShortcut,
                                    onOpenHistory = { viewModel.navigateTo(VelaRoute.History) },
                                    onOpenBookmarks = { viewModel.navigateTo(VelaRoute.Bookmarks) },
                                    onOpenDownloads = { viewModel.navigateTo(VelaRoute.Downloads) },
                                    onNewIncognitoTab = {
                                        captureThen { viewModel.createNewTab(isIncognito = true) }
                                    },
                                    onOpenMenu = { viewModel.toggleMenuSheet(!showMenuSheet) },
                                    onVoiceSearch = viewModel::requestVoiceSearch,
                                    canGoBack = currentTab.homeBackUrl.isNotBlank() || currentTab.canGoBack,
                                    canGoForward = currentTab.homeForwardUrl.isNotBlank() || currentTab.canGoForward,
                                    isMenuOpen = showMenuSheet,
                                    onBack = viewModel::goBack,
                                    onForward = viewModel::goForward,
                                    onHome = viewModel::goHomeInActiveTab,
                                    allHistory = history,
                                    openTabs = nonIncognitoTabs,
                                    searchSuggestions = searchSuggestions,
                                    onSearchQueryChange = viewModel::updateOmniboxSuggestions,
                                    onSubmitSearch = viewModel::submitOmnibox,
                                    onSwitchToTab = viewModel::selectTab,
                                    onClearSearchSuggestions = viewModel::clearOmniboxSuggestions,
                                    onExitIncognito = viewModel::exitIncognitoMode
                                )
                            } else {
                                val browserTab = if (currentTab.url.isNotBlank()) {
                                    currentTab
                                } else {
                                    lastWebTab?.takeIf { it.id == currentTab.id } ?: currentTab
                                }
                                BrowserScreen(
                                    tab = browserTab,
                                    tabCount = tabs.count { it.isIncognito == browserTab.isIncognito },
                                    settings = settings,
                                    isToolbarVisible = isToolbarVisible,
                                    showFindInPage = showFindInPage,
                                    findQuery = findQuery,
                                    findMatches = findMatches,
                                    viewModel = viewModel,
                                    onBack = viewModel::goBack,
                                    onForward = viewModel::goForward,
                                    onHome = {
                                        captureThen { viewModel.goHomeInActiveTab() }
                                    },
                                    onOpenTabs = {
                                        captureThen { viewModel.openTabsGridImmediate(browserTab.isIncognito) }
                                    },
                                    onOpenMenu = { viewModel.toggleMenuSheet(!showMenuSheet) },
                                    onOpenOmnibox = viewModel::openOmnibox,
                                    onOpenSecurity = { viewModel.toggleSecuritySheet(true) },
                                    onReloadOrStop = viewModel::reloadOrStop,
                                    onFindQueryChange = viewModel::updateFindQuery,
                                    onFindNext = viewModel::findNext,
                                    onCloseFind = viewModel::closeFindInPage,
                                    onCloseReaderMode = viewModel::toggleReaderMode,
                                    isMenuOpen = showMenuSheet,
                                    allHistory = history,
                                    openTabs = nonIncognitoTabs,
                                    searchSuggestions = searchSuggestions,
                                    onSearchQueryChange = viewModel::updateOmniboxSuggestions,
                                    onSubmitSearch = viewModel::submitOmnibox,
                                    onSwitchToTab = viewModel::selectTab,
                                    onVoiceSearch = viewModel::requestVoiceSearch,
                                    onClearSearchSuggestions = viewModel::clearOmniboxSuggestions
                                )
                            }
                        }
                    }
                }

                val tabsGridContent: @Composable () -> Unit = {
                    TabsScreen(
                        settings = settings,
                        allTabs = tabs,
                        activeTabId = activeTabId,
                        groups = tabGroups,
                        showingIncognito = tabsGridIncognito,
                        onSetIncognitoMode = viewModel::setTabsGridIncognito,
                        onSelectTab = viewModel::selectTab,
                        onCloseTab = viewModel::closeTab,
                        onCloseAll = viewModel::closeAllTabs,
                        onNewTab = { incognito -> viewModel.createNewTab(isIncognito = incognito) },
                        onCreateGroup = viewModel::createTabGroup,
                        onToggleGroupExpanded = viewModel::toggleGroupExpanded,
                        onToggleTheme = viewModel::toggleTheme,
                        onDismiss = {
                            transitionAnchors.selectedTabCardRect = null
                            viewModel.closeTabsGrid()
                        },
                        recentlyClosedTab = recentlyClosedTab?.tab,
                        onUndoCloseTab = viewModel::undoCloseTab,
                        onDismissUndoCloseTab = viewModel::dismissUndoClosedTab
                    )
                }

                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(com.example.ui.theme.rememberVelaScreenTones().screenBackground)
                ) {
                    activePageContent()

                    // Track when TabsScreen and the menu close together (e.g. selecting a tab)
                    // so the menu snaps shut behind the disappearing TabsScreen without flashing.
                    var prevShowTabsGrid by remember { mutableStateOf(showTabsGrid) }
                    val menuClosingFromTabs = prevShowTabsGrid && !showTabsGrid && !showMenuSheet
                    SideEffect {
                        prevShowTabsGrid = showTabsGrid
                    }

                    // Menu sheet lives inside Main so when navigating to Tabs/Settings/etc., the dock & menu
                    // stay lifted in place while the incoming screen animates smoothly over them.
                    VelaMenuSheet(
                        visible = showMenuSheet,
                        dockLiftState = dockLiftState,
                        activeTab = activeTab,
                        settings = settings,
                        isBookmarked = currentBookmarked,
                        activeDownloadsCount = activeDownloadsCount,
                        onDismiss = { viewModel.toggleMenuSheet(false) },
                        onToggleTheme = viewModel::toggleTheme,
                        onNewTab = {
                            captureThen { viewModel.createNewTab(isIncognito = false) }
                        },
                        onNewIncognitoTab = {
                            captureThen { viewModel.createNewTab(isIncognito = true) }
                        },
                        onToggleBookmark = viewModel::toggleBookmarkCurrentPage,
                        onShare = viewModel::shareCurrentPage,
                        onOpenBookmarks = { viewModel.navigateTo(VelaRoute.Bookmarks) },
                        onOpenHistory = { viewModel.navigateTo(VelaRoute.History) },
                        onOpenDownloads = { viewModel.navigateTo(VelaRoute.Downloads) },
                        onFindInPage = viewModel::openFindInPage,
                        onTranslatePage = viewModel::translateCurrentPage,
                        onToggleReaderMode = viewModel::toggleReaderMode,
                        onToggleDesktopMode = viewModel::toggleDesktopMode,
                        onAddToHomeScreen = viewModel::pinCurrentPageToHome,
                        onClearCache = viewModel::clearAppCache,
                        onOpenSettings = { viewModel.navigateTo(VelaRoute.Settings) },
                        snapClosedWhenHidden = menuClosingFromTabs,
                        enableBackHandler = route == VelaRoute.Main && !showTabsGrid
                    )

                    val reduceAnimsTabs = settings.reduceAnimations
                    AnimatedVisibility(
                        visible = showTabsGrid,
                        enter = if (reduceAnimsTabs) {
                            EnterTransition.None
                        } else {
                            slideInVertically(
                                animationSpec = tween(durationMillis = 155, easing = FastOutSlowInEasing),
                                initialOffsetY = { fullHeight -> fullHeight / 8 }
                            ) + fadeIn(
                                animationSpec = tween(durationMillis = 125, easing = FastOutSlowInEasing)
                            )
                        },
                        exit = ExitTransition.None,
                        modifier = Modifier
                            .fillMaxSize()
                            .zIndex(30f),
                        label = "tabs_slide_up"
                    ) {
                        tabsGridContent()
                    }
                }
            }

            VelaRoute.Omnibox -> OmniboxScreen(
                initialText = omniboxInitialText,
                isIncognito = activeTab?.isIncognito == true,
                settings = settings,
                history = history,
                tabs = nonIncognitoTabs,
                searchSuggestions = searchSuggestions,
                onQueryChange = viewModel::updateOmniboxSuggestions,
                onToggleTheme = viewModel::toggleTheme,
                onSubmit = viewModel::submitOmnibox,
                onSwitchToTab = viewModel::selectTab,
                onVoiceSearch = viewModel::requestVoiceSearch,
                onDismiss = {
                    viewModel.clearOmniboxSuggestions()
                    viewModel.popFrom(VelaRoute.Omnibox)
                }
            )

            VelaRoute.History -> HistoryScreen(
                settings = settings,
                history = history,
                onBack = { viewModel.popFrom(VelaRoute.History) },
                onToggleTheme = viewModel::toggleTheme,
                onOpenUrl = { url ->
                    viewModel.loadUrlInActiveTab(url)
                    viewModel.navigateTo(VelaRoute.Main)
                },
                onDeleteItem = viewModel::deleteHistoryItem,
                onClearAll = viewModel::clearHistory
            )

            VelaRoute.Bookmarks -> BookmarksScreen(
                settings = settings,
                bookmarks = bookmarks,
                folders = bookmarkFolders,
                onBack = { viewModel.popFrom(VelaRoute.Bookmarks) },
                onToggleTheme = viewModel::toggleTheme,
                onOpenUrl = { url ->
                    viewModel.loadUrlInActiveTab(url)
                    viewModel.navigateTo(VelaRoute.Main)
                },
                onCreateFolder = viewModel::createBookmarkFolder,
                onDeleteFolder = viewModel::deleteBookmarkFolder,
                onUpdateBookmark = viewModel::updateBookmark,
                onDeleteBookmark = viewModel::deleteBookmark
            )

            VelaRoute.Downloads -> DownloadsScreen(
                settings = settings,
                downloads = downloads,
                availableStorageBytes = freeStorage,
                onBack = { viewModel.popFrom(VelaRoute.Downloads) },
                onToggleTheme = viewModel::toggleTheme,
                onRefresh = viewModel::refreshDownloads,
                onOpenDownload = viewModel::openDownload,
                onRemoveDownload = viewModel::removeDownload,
                onOpenDownloadsFolder = viewModel::openDownloadsFolder,
                isApkDownload = viewModel::isApkDownload
            )

            VelaRoute.Settings -> SettingsScreen(
                settings = settings,
                sessionBlockedAds = sessionBlockedAds,
                onBack = { viewModel.popFrom(VelaRoute.Settings) },
                onToggleTheme = viewModel::toggleTheme,
                onOpenDonate = { viewModel.navigateTo(VelaRoute.Donate) },
                onOpenAppearance = { viewModel.navigateTo(VelaRoute.Appearance) },
                onOpenPrivacy = { viewModel.navigateTo(VelaRoute.Privacy) },
                onOpenDownloads = { viewModel.navigateTo(VelaRoute.Downloads) },
                onSelectSearchEngine = viewModel::setSearchEngine,
                onSetHomePage = viewModel::setHomePage,
                onSetBlockTrackers = viewModel::setBlockTrackers,
                onSetAskSaveLocation = viewModel::setAskWhereToSaveDownloads,
                onSetNotificationsEnabled = viewModel::setNotificationsEnabled,
                onSetForceZoom = viewModel::setForceZoom,
                onSetLanguage = viewModel::setLanguageTag,
                onSetHapticStrength = viewModel::setHapticStrengthPercent,
                onSetShowRecentHistoryOnHome = viewModel::setShowRecentHistoryOnHome,
                onSetReduceAnimations = viewModel::setReduceAnimations,
                onOpenDefaultBrowserSettings = viewModel::openDefaultBrowserSettings
            )

            VelaRoute.Appearance -> AppearanceScreen(
                settings = settings,
                onBack = { viewModel.popFrom(VelaRoute.Appearance) },
                onSetThemeMode = viewModel::setThemeMode,
                onSetAccentVariant = viewModel::setAccentVariant,
                onSetTextZoom = viewModel::setTextZoom
            )

            VelaRoute.Privacy -> PrivacyScreen(
                settings = settings,
                cacheSizeBytes = cacheSize,
                sessionBlockedAds = sessionBlockedAds,
                adBlockUpdating = adBlockUpdating,
                onRefreshCacheSize = viewModel::refreshCacheSize,
                onBack = { viewModel.popFrom(VelaRoute.Privacy) },
                onToggleTheme = viewModel::toggleTheme,
                onClearAllData = viewModel::clearAllBrowsingData,
                onSetBlockTrackers = viewModel::setBlockTrackers,
                onSetAutoUpdateAdBlock = viewModel::setAutoUpdateAdBlockLists,
                onRefreshAdBlockLists = { viewModel.refreshAdBlockListsNow(silent = false) },
                onAddAllowlistDomain = viewModel::addDomainToAllowlist,
                onRemoveAllowlistDomain = viewModel::removeDomainFromAllowlist,
                onSetHttpsOnly = viewModel::setHttpsOnly,
                onSetAppLock = viewModel::setAppLockForIncognito,
                onSetCookiePolicy = viewModel::setCookiePolicy
            )

            VelaRoute.Donate -> DonateScreen(
                settings = settings,
                onBack = { viewModel.popFrom(VelaRoute.Donate) },
                onToggleTheme = viewModel::toggleTheme
            )
        }
    }

    CompositionLocalProvider(
        LocalOverscrollFactory provides velaOverscrollFactory,
        LocalVelaTransitionAnchors provides transitionAnchors,
        LocalVelaDockLift provides dockLiftState,
        LocalIndication provides velaIndication,
        LocalReduceAnimations provides settings.reduceAnimations
    ) {
        Box(modifier = Modifier.fillMaxSize()) {
            AnimatedContent(
                targetState = navState,
                contentKey = { it.route },
                transitionSpec = {
                    if (settings.reduceAnimations || targetState.skipAnimation || (
                        initialState.route == VelaRoute.Splash &&
                            (targetState.route == VelaRoute.Main || targetState.route == VelaRoute.Onboarding)
                        )
                    ) {
                        EnterTransition.None togetherWith ExitTransition.None
                    } else {
                        velaHorizontalRouteTransition(
                            isPop = targetState.isPop,
                            reduceAnimations = settings.reduceAnimations,
                            targetZIndex = targetState.stackDepth.toFloat()
                        )
                    }
                },
                modifier = Modifier
                    .fillMaxSize()
                    .background(com.example.ui.theme.rememberVelaScreenTones().screenBackground),
                label = "vela_router"
            ) { state ->
                val isCurrentTop = state.route == route
                val livePrevRoute = if (isCurrentTop && routeStack.size > 1) {
                    routeStack.getOrNull(routeStack.lastIndex - 1)
                } else {
                    null
                }
                var cachedPrevRoute by remember(state.route) { mutableStateOf(livePrevRoute) }
                SideEffect {
                    if (livePrevRoute != null) {
                        cachedPrevRoute = livePrevRoute
                    }
                }
                val resolvedPrevRoute = livePrevRoute ?: cachedPrevRoute
                val allowSwipeBack = resolvedPrevRoute != null && isSwipeBackEnabledRoute(state.route)
                val screenBg = com.example.ui.theme.rememberVelaScreenTones().screenBackground

                VelaRouteLayer(
                    isPop = navState.isPop,
                    fromSplash = navState.fromSplash || navState.skipAnimation || settings.reduceAnimations
                ) {
                    if (allowSwipeBack && resolvedPrevRoute != null) {
                        VelaInteractiveSwipeBackBox(
                            key = state.route,
                            enabled = isCurrentTop,
                            backdropColor = screenBg,
                            dimPreviousScreen = !(resolvedPrevRoute == VelaRoute.Main && showMenuSheet),
                            reduceAnimations = settings.reduceAnimations,
                            onCommitBack = { viewModel.popFrom(state.route, skipAnimation = true) },
                            previousContent = { renderRouteContent(resolvedPrevRoute) },
                            currentContent = { renderRouteContent(state.route) }
                        )
                    } else {
                        renderRouteContent(state.route)
                    }
                }
            }
        }
    }

    // Spring Modal Bottom Sheet: Site Security & Permissions
    if (showSecuritySheet && activeTab != null) {
        val currentHost = com.example.data.UrlUtils.extractDomain(activeTab.url)
        SiteSecuritySheet(
            tab = activeTab,
            settings = settings,
            permissions = currentPermissions,
            sessionBlockedAds = sessionBlockedAds,
            isSiteAllowlisted = viewModel.isHostAllowlisted(currentHost),
            onToggleAllowlistSite = viewModel::toggleDomainAllowlist,
            onDismiss = { viewModel.toggleSecuritySheet(false) },
            onToggleTheme = viewModel::toggleTheme,
            onUpdatePermission = viewModel::updateSitePermission,
            onClearSiteData = viewModel::clearSiteData
        )
    }

    // One-time Update Notes dialog shown on first entry to the app after updating
    if (settingsLoaded &&
        route == VelaRoute.Main &&
        settings.lastSeenChangelogVersion < UserSettings.CURRENT_CHANGELOG_VERSION
    ) {
        VelaChangelogDialog(onDismiss = viewModel::markChangelogSeen)
    }
}

/**
 * Interactive right-swipe back container that translates the foreground screen rightward
 * and reveals the real previous screen underneath with parallax and dimming scrim.
 */
@Composable
private fun VelaInteractiveSwipeBackBox(
    key: Any,
    enabled: Boolean,
    backdropColor: Color,
    dimPreviousScreen: Boolean,
    reduceAnimations: Boolean,
    onCommitBack: () -> Unit,
    previousContent: @Composable () -> Unit,
    currentContent: @Composable () -> Unit
) {
    val scope = rememberCoroutineScope()
    val density = LocalDensity.current
    val latestCommitBack by rememberUpdatedState(onCommitBack)
    val latestEnabled by rememberUpdatedState(enabled)
    val latestReduce by rememberUpdatedState(reduceAnimations)
    var containerWidthPx by remember { mutableIntStateOf(1) }
    val dragOffsetPx = remember(key) { mutableFloatStateOf(0f) }
    val showPrevious by remember(key) {
        androidx.compose.runtime.derivedStateOf { dragOffsetPx.floatValue > 0.5f }
    }
    var crossedThreshold by remember(key) { mutableStateOf(false) }
    var swipeCommitted by remember(key) { mutableStateOf(false) }
    var settleJob by remember(key) { mutableStateOf<kotlinx.coroutines.Job?>(null) }

    val shadowWidthPx = remember(density) { with(density) { 18.dp.toPx() } }
    val edgeShadowBrush = remember(shadowWidthPx) {
        Brush.horizontalGradient(
            colors = listOf(
                Color.Transparent,
                Color.Black.copy(alpha = 0.22f)
            ),
            startX = 0f,
            endX = shadowWidthPx
        )
    }
    val swipeCornerShape = remember { RoundedCornerShape(topStart = 24.dp, bottomStart = 24.dp) }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .clipToBounds()
            .onSizeChanged { size ->
                if (size.width > 0) containerWidthPx = size.width
            }
            .pointerInput(key) {
                awaitEachGesture {
                    val down = awaitFirstDown(requireUnconsumed = false)
                    if (!latestEnabled || swipeCommitted) return@awaitEachGesture
                    // Cancel any in-flight snap-back animation so two coroutines never fight over dragOffsetPx
                    settleJob?.cancel()
                    settleJob = null
                    val touchSlop = viewConfiguration.touchSlop
                    var totalDx = 0f
                    var totalDy = 0f
                    var lastDx = 0f
                    var lockedHorizontal = false
                    var aborted = false
                    crossedThreshold = false

                    while (true) {
                        val event = awaitPointerEvent()
                        val change = event.changes.firstOrNull { it.id == down.id } ?: break
                        if (!change.pressed) break
                        if (!lockedHorizontal && change.isConsumed) {
                            aborted = true
                            break
                        }
                        val delta = change.positionChange()
                        totalDx += delta.x
                        totalDy += delta.y
                        lastDx = delta.x

                        if (!lockedHorizontal) {
                            if (abs(totalDy) > touchSlop && abs(totalDy) >= abs(totalDx)) {
                                aborted = true
                                break
                            }
                            if (totalDx > touchSlop && totalDx > abs(totalDy) * 1.25f) {
                                lockedHorizontal = true
                            }
                        }

                        if (lockedHorizontal) {
                            change.consume()
                            val widthF = containerWidthPx.coerceAtLeast(1).toFloat()
                            val next = (dragOffsetPx.floatValue + delta.x).coerceIn(0f, widthF)
                            dragOffsetPx.floatValue = next
                            val crossedNow = next >= widthF * 0.25f
                            if (crossedNow && !crossedThreshold) {
                                crossedThreshold = true
                                VelaHaptics.tick()
                            } else if (!crossedNow && crossedThreshold) {
                                crossedThreshold = false
                            }
                        }
                    }

                    val widthF = containerWidthPx.coerceAtLeast(1).toFloat()
                    if (!aborted && lockedHorizontal && dragOffsetPx.floatValue > 0f) {
                        val shouldCommit = dragOffsetPx.floatValue >= widthF * 0.25f ||
                            (lastDx > 16f && dragOffsetPx.floatValue > widthF * 0.10f)
                        if (shouldCommit && !swipeCommitted) {
                            swipeCommitted = true
                            if (latestReduce) {
                                dragOffsetPx.floatValue = widthF
                                latestCommitBack()
                            } else {
                                val startX = dragOffsetPx.floatValue
                                settleJob = scope.launch {
                                    Animatable(startX).animateTo(
                                        targetValue = widthF,
                                        animationSpec = tween(durationMillis = 155, easing = FastOutSlowInEasing)
                                    ) {
                                        dragOffsetPx.floatValue = value
                                    }
                                    latestCommitBack()
                                }
                            }
                        } else if (!swipeCommitted) {
                            if (latestReduce) {
                                dragOffsetPx.floatValue = 0f
                            } else {
                                val startX = dragOffsetPx.floatValue
                                settleJob = scope.launch {
                                    Animatable(startX).animateTo(
                                        targetValue = 0f,
                                        animationSpec = tween(durationMillis = 165, easing = FastOutSlowInEasing)
                                    ) {
                                        dragOffsetPx.floatValue = value
                                    }
                                    dragOffsetPx.floatValue = 0f
                                }
                            }
                        }
                    } else if (dragOffsetPx.floatValue > 0f && !swipeCommitted) {
                        if (latestReduce) {
                            dragOffsetPx.floatValue = 0f
                        } else {
                            val startX = dragOffsetPx.floatValue
                            settleJob = scope.launch {
                                Animatable(startX).animateTo(
                                    targetValue = 0f,
                                    animationSpec = tween(durationMillis = 165, easing = FastOutSlowInEasing)
                                ) {
                                    dragOffsetPx.floatValue = value
                                }
                                dragOffsetPx.floatValue = 0f
                            }
                        }
                    }
                }
            }
    ) {
        // Real previous screen revealed live underneath while dragging right (0 recompositions per frame)
        if (showPrevious) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(backdropColor)
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .graphicsLayer {
                            val w = containerWidthPx.coerceAtLeast(1).toFloat()
                            val p = (dragOffsetPx.floatValue / w).coerceIn(0f, 1f)
                            translationX = -w * 0.16f * (1f - p)
                        }
                ) {
                    previousContent()
                    if (dimPreviousScreen) {
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .graphicsLayer {
                                    val w = containerWidthPx.coerceAtLeast(1).toFloat()
                                    val p = (dragOffsetPx.floatValue / w).coerceIn(0f, 1f)
                                    alpha = 0.24f * (1f - p)
                                }
                                .background(Color.Black)
                        )
                    }
                }
            }
        }

        // Cached vertical edge shadow gliding flush along the foreground screen's left border
        if (showPrevious) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .graphicsLayer {
                        val w = containerWidthPx.coerceAtLeast(1).toFloat()
                        val p = (dragOffsetPx.floatValue / w).coerceIn(0f, 1f)
                        translationX = dragOffsetPx.floatValue - shadowWidthPx
                        alpha = (1f - p * 0.7f).coerceIn(0f, 1f)
                    }
                    .drawWithContent {
                        drawRect(
                            brush = edgeShadowBrush,
                            topLeft = Offset.Zero,
                            size = Size(shadowWidthPx, size.height)
                        )
                    }
            )
        }

        // Foreground screen gliding right with cached rounded left corners (no per-frame shape allocation)
        Box(
            modifier = Modifier
                .fillMaxSize()
                .graphicsLayer {
                    val ox = dragOffsetPx.floatValue
                    translationX = ox
                    if (ox > 0.5f) {
                        shape = swipeCornerShape
                        clip = true
                    } else {
                        shape = RectangleShape
                        clip = false
                    }
                }
        ) {
            currentContent()
        }
    }
}
