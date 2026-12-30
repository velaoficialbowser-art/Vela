package com.example.data

import android.graphics.Bitmap

enum class SearchEngine(
    val id: String,
    val displayName: String,
    val description: String,
    val searchUrlTemplate: String
) {
    DUCKDUCKGO(
        id = "duckduckgo",
        displayName = "DuckDuckGo",
        description = "Busca privada sem rastreamento",
        searchUrlTemplate = "https://duckduckgo.com/?q=%s"
    ),
    GOOGLE(
        id = "google",
        displayName = "Google",
        description = "Resultados rápidos e abrangentes",
        searchUrlTemplate = "https://www.google.com/search?q=%s"
    ),
    STARTPAGE(
        id = "startpage",
        displayName = "Startpage",
        description = "Resultados do Google com anonimato",
        searchUrlTemplate = "https://www.startpage.com/sp/search?query=%s"
    ),
    ECOSIA(
        id = "ecosia",
        displayName = "Ecosia",
        description = "Plante árvores a cada pesquisa",
        searchUrlTemplate = "https://www.ecosia.org/search?q=%s"
    );

    companion object {
        fun fromId(id: String?): SearchEngine =
            entries.firstOrNull { it.id == id } ?: GOOGLE
    }
}

enum class ToolbarPosition { BOTTOM, TOP }

enum class CookiePolicy { BLOCK_THIRD_PARTY, BLOCK_ALL, ALLOW_ALL }

enum class HomePageMode { VELA_HOME, CUSTOM_URL }

enum class PermissionDecision(val label: String) {
    ASK("Perguntar sempre"),
    ALLOW("Permitida"),
    BLOCK("Bloqueada")
}

data class SitePermissions(
    val location: PermissionDecision = PermissionDecision.ASK,
    val camera: PermissionDecision = PermissionDecision.ASK,
    val microphone: PermissionDecision = PermissionDecision.ASK,
    val notifications: PermissionDecision = PermissionDecision.ASK
)

data class TabGroup(
    val id: String,
    val name: String,
    val colorHex: Long = 0xFF006A61,
    val isExpanded: Boolean = true
)

data class BrowserTab(
    val id: String,
    val url: String = "",
    val title: String = "Nova guia",
    val isIncognito: Boolean = false,
    val groupId: String? = null,
    val isLoading: Boolean = false,
    val progress: Float = 0f,
    val canGoBack: Boolean = false,
    val canGoForward: Boolean = false,
    val isSecure: Boolean = false,
    val certIssuer: String? = null,
    val errorState: PageErrorState? = null,
    val blockedTrackersOnPage: Int = 0,
    val isDesktopMode: Boolean = false,
    val isReaderMode: Boolean = false,
    val readerContent: ReaderArticle? = null,
    val thumbnail: Bitmap? = null,
    val lastUpdated: Long = System.currentTimeMillis(),
    val homeBackUrl: String = "",
    val homeBackTitle: String = "",
    val homeForwardUrl: String = "",
    val homeForwardTitle: String = "",
    val rendererGeneration: Int = 0
)

data class ReaderArticle(
    val title: String,
    val siteName: String,
    val paragraphs: List<String>
)

sealed class PageErrorState {
    data object Offline : PageErrorState()
    data class HttpOrLoadError(val code: Int, val description: String) : PageErrorState()
}

data class DownloadItem(
    val id: Long,
    val title: String,
    val fileName: String,
    val mimeType: String?,
    val bytesDownloaded: Long,
    val totalBytes: Long,
    val status: DownloadStatus,
    val localUri: String?,
    val lastModifiedMs: Long,
    val isPausedOrWaiting: Boolean = false
)

enum class DownloadStatus {
    RUNNING,
    PENDING,
    PAUSED,
    SUCCESSFUL,
    FAILED
}

data class UserSettings(
    val onboardingCompleted: Boolean = false,
    val themeMode: com.example.ui.theme.ThemeMode = com.example.ui.theme.ThemeMode.DARK,
    val accentVariant: com.example.ui.theme.AccentColorVariant = com.example.ui.theme.AccentColorVariant.ROSE,
    val searchEngine: SearchEngine = SearchEngine.GOOGLE,
    val toolbarPosition: ToolbarPosition = ToolbarPosition.BOTTOM,
    val textZoomPercent: Int = 100,
    val blockTrackers: Boolean = true,
    val httpsOnly: Boolean = true,
    val appLockForIncognito: Boolean = false,
    val cookiePolicy: CookiePolicy = CookiePolicy.BLOCK_THIRD_PARTY,
    val homePageMode: HomePageMode = HomePageMode.VELA_HOME,
    val customHomeUrl: String = "",
    val askWhereToSaveDownloads: Boolean = false,
    val notificationsEnabled: Boolean = true,
    val forceZoom: Boolean = false,
    val languageTag: String = "pt-BR",
    val hapticStrengthPercent: Int = 50,
    val showRecentHistoryOnHome: Boolean = true,
    val reduceAnimations: Boolean = false,
    val autoUpdateAdBlockLists: Boolean = true,
    val adBlockAllowlist: Set<String> = emptySet(),
    val adBlockLastUpdatedMs: Long = 0L,
    val adBlockRulesCount: Int = 0,
    val lastSeenChangelogVersion: Int = 0,
    val totalBlockedTrackers: Long = 0L
) {
    companion object {
        const val CURRENT_CHANGELOG_VERSION = 1
    }
}

sealed class VelaRoute {
    data object Splash : VelaRoute()
    data object Onboarding : VelaRoute()
    data object Main : VelaRoute() // Switches smoothly between Home, WebView, and Tabs Grid
    data object Omnibox : VelaRoute()
    data object History : VelaRoute()
    data object Bookmarks : VelaRoute()
    data object Downloads : VelaRoute()
    data object Settings : VelaRoute()
    data object Appearance : VelaRoute()
    data object Privacy : VelaRoute()
    data object Donate : VelaRoute()
}

data class RouteNavState(
    val route: VelaRoute,
    val isPop: Boolean = false,
    val fromSplash: Boolean = false,
    val skipAnimation: Boolean = false,
    val stackDepth: Int = 1
)

