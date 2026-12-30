package com.example.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.core.stringSetPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.ui.theme.AccentColorVariant
import com.example.ui.theme.ThemeMode
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import java.io.IOException

private val Context.velaDataStore: DataStore<Preferences> by preferencesDataStore(name = "vela_settings")

class SettingsDataStore(private val context: Context) {

    private object Keys {
        val ONBOARDING_DONE = booleanPreferencesKey("onboarding_done")
        val THEME_MODE = stringPreferencesKey("theme_mode")
        val ACCENT_VARIANT = stringPreferencesKey("accent_variant")
        val SEARCH_ENGINE = stringPreferencesKey("search_engine")
        val TOOLBAR_POSITION = stringPreferencesKey("toolbar_position")
        val TEXT_ZOOM = intPreferencesKey("text_zoom")
        val BLOCK_TRACKERS = booleanPreferencesKey("block_trackers")
        val HTTPS_ONLY = booleanPreferencesKey("https_only")
        val APP_LOCK_INCOGNITO = booleanPreferencesKey("app_lock_incognito")
        val COOKIE_POLICY = stringPreferencesKey("cookie_policy")
        val HOME_PAGE_MODE = stringPreferencesKey("home_page_mode")
        val CUSTOM_HOME_URL = stringPreferencesKey("custom_home_url")
        val ASK_SAVE_LOCATION = booleanPreferencesKey("ask_save_location")
        val NOTIFICATIONS_ENABLED = booleanPreferencesKey("notifications_enabled")
        val FORCE_ZOOM = booleanPreferencesKey("force_zoom")
        val LANGUAGE_TAG = stringPreferencesKey("language_tag")
        val HAPTIC_STRENGTH = intPreferencesKey("haptic_strength_percent")
        val SHOW_HOME_HISTORY = booleanPreferencesKey("show_recent_history_on_home")
        val REDUCE_ANIMATIONS = booleanPreferencesKey("reduce_animations")
        val AUTO_UPDATE_ADBLOCK = booleanPreferencesKey("auto_update_adblock_lists")
        val ADBLOCK_ALLOWLIST = stringSetPreferencesKey("adblock_allowlist_domains")
        val ADBLOCK_LAST_UPDATED_MS = longPreferencesKey("adblock_last_updated_ms")
        val ADBLOCK_RULES_COUNT = intPreferencesKey("adblock_rules_count")
        val LAST_CHANGELOG_VERSION = intPreferencesKey("last_seen_changelog_version")
        val TOTAL_BLOCKED_TRACKERS = longPreferencesKey("total_blocked_trackers")
    }

    val settingsFlow: Flow<UserSettings> = context.velaDataStore.data
        .catch { error ->
            if (error is IOException) emit(emptyPreferences()) else throw error
        }
        .map { prefs ->
        UserSettings(
            onboardingCompleted = prefs[Keys.ONBOARDING_DONE] ?: false,
            themeMode = prefs[Keys.THEME_MODE]?.let { name ->
                ThemeMode.entries.firstOrNull { it.name == name }
            } ?: ThemeMode.DARK,
            accentVariant = prefs[Keys.ACCENT_VARIANT]?.let { name ->
                AccentColorVariant.entries.firstOrNull { it.name == name }
            } ?: AccentColorVariant.ROSE,
            searchEngine = SearchEngine.fromId(prefs[Keys.SEARCH_ENGINE]),
            toolbarPosition = prefs[Keys.TOOLBAR_POSITION]?.let { name ->
                ToolbarPosition.entries.firstOrNull { it.name == name }
            } ?: ToolbarPosition.BOTTOM,
            textZoomPercent = (prefs[Keys.TEXT_ZOOM] ?: 100).coerceIn(75, 150),
            blockTrackers = prefs[Keys.BLOCK_TRACKERS] ?: true,
            httpsOnly = prefs[Keys.HTTPS_ONLY] ?: true,
            appLockForIncognito = prefs[Keys.APP_LOCK_INCOGNITO] ?: false,
            cookiePolicy = prefs[Keys.COOKIE_POLICY]?.let { name ->
                CookiePolicy.entries.firstOrNull { it.name == name }
            } ?: CookiePolicy.BLOCK_THIRD_PARTY,
            homePageMode = prefs[Keys.HOME_PAGE_MODE]?.let { name ->
                HomePageMode.entries.firstOrNull { it.name == name }
            } ?: HomePageMode.VELA_HOME,
            customHomeUrl = prefs[Keys.CUSTOM_HOME_URL] ?: "",
            askWhereToSaveDownloads = prefs[Keys.ASK_SAVE_LOCATION] ?: false,
            notificationsEnabled = prefs[Keys.NOTIFICATIONS_ENABLED] ?: true,
            forceZoom = prefs[Keys.FORCE_ZOOM] ?: false,
            languageTag = prefs[Keys.LANGUAGE_TAG] ?: "pt-BR",
            hapticStrengthPercent = (prefs[Keys.HAPTIC_STRENGTH] ?: 50).coerceIn(0, 100),
            showRecentHistoryOnHome = prefs[Keys.SHOW_HOME_HISTORY] ?: true,
            reduceAnimations = prefs[Keys.REDUCE_ANIMATIONS] ?: false,
            autoUpdateAdBlockLists = prefs[Keys.AUTO_UPDATE_ADBLOCK] ?: true,
            adBlockAllowlist = prefs[Keys.ADBLOCK_ALLOWLIST] ?: emptySet(),
            adBlockLastUpdatedMs = prefs[Keys.ADBLOCK_LAST_UPDATED_MS] ?: 0L,
            adBlockRulesCount = prefs[Keys.ADBLOCK_RULES_COUNT] ?: 0,
            lastSeenChangelogVersion = prefs[Keys.LAST_CHANGELOG_VERSION] ?: 0,
            totalBlockedTrackers = prefs[Keys.TOTAL_BLOCKED_TRACKERS] ?: 0L
        )
    }

    suspend fun setOnboardingCompleted(completed: Boolean) {
        context.velaDataStore.edit { it[Keys.ONBOARDING_DONE] = completed }
    }

    suspend fun setThemeMode(mode: ThemeMode) {
        context.velaDataStore.edit { it[Keys.THEME_MODE] = mode.name }
    }

    suspend fun setAccentVariant(variant: AccentColorVariant) {
        context.velaDataStore.edit { it[Keys.ACCENT_VARIANT] = variant.name }
    }

    suspend fun setSearchEngine(engine: SearchEngine) {
        context.velaDataStore.edit { it[Keys.SEARCH_ENGINE] = engine.id }
    }

    suspend fun setToolbarPosition(position: ToolbarPosition) {
        context.velaDataStore.edit { it[Keys.TOOLBAR_POSITION] = position.name }
    }

    suspend fun setTextZoom(percent: Int) {
        context.velaDataStore.edit { it[Keys.TEXT_ZOOM] = percent.coerceIn(75, 150) }
    }

    suspend fun setBlockTrackers(enabled: Boolean) {
        context.velaDataStore.edit { it[Keys.BLOCK_TRACKERS] = enabled }
    }

    suspend fun setHttpsOnly(enabled: Boolean) {
        context.velaDataStore.edit { it[Keys.HTTPS_ONLY] = enabled }
    }

    suspend fun setAppLockForIncognito(enabled: Boolean) {
        context.velaDataStore.edit { it[Keys.APP_LOCK_INCOGNITO] = enabled }
    }

    suspend fun setCookiePolicy(policy: CookiePolicy) {
        context.velaDataStore.edit { it[Keys.COOKIE_POLICY] = policy.name }
    }

    suspend fun setHomePage(mode: HomePageMode, customUrl: String) {
        context.velaDataStore.edit {
            it[Keys.HOME_PAGE_MODE] = mode.name
            it[Keys.CUSTOM_HOME_URL] = customUrl.trim()
        }
    }

    suspend fun setAskWhereToSaveDownloads(enabled: Boolean) {
        context.velaDataStore.edit { it[Keys.ASK_SAVE_LOCATION] = enabled }
    }

    suspend fun setNotificationsEnabled(enabled: Boolean) {
        context.velaDataStore.edit { it[Keys.NOTIFICATIONS_ENABLED] = enabled }
    }

    suspend fun setForceZoom(enabled: Boolean) {
        context.velaDataStore.edit { it[Keys.FORCE_ZOOM] = enabled }
    }

    suspend fun setLanguageTag(tag: String) {
        context.velaDataStore.edit { it[Keys.LANGUAGE_TAG] = tag }
    }

    suspend fun setHapticStrengthPercent(percent: Int) {
        context.velaDataStore.edit { it[Keys.HAPTIC_STRENGTH] = percent.coerceIn(0, 100) }
    }

    suspend fun setShowRecentHistoryOnHome(enabled: Boolean) {
        context.velaDataStore.edit { it[Keys.SHOW_HOME_HISTORY] = enabled }
    }

    suspend fun setReduceAnimations(enabled: Boolean) {
        context.velaDataStore.edit { it[Keys.REDUCE_ANIMATIONS] = enabled }
    }

    suspend fun setAutoUpdateAdBlockLists(enabled: Boolean) {
        context.velaDataStore.edit { it[Keys.AUTO_UPDATE_ADBLOCK] = enabled }
    }

    suspend fun setAdBlockAllowlist(domains: Set<String>) {
        context.velaDataStore.edit {
            it[Keys.ADBLOCK_ALLOWLIST] = domains
                .map { d -> d.trim().lowercase().removePrefix("www.") }
                .filter { d -> d.isNotBlank() }
                .toSet()
        }
    }

    suspend fun setAdBlockMetadata(updatedAtMs: Long, rulesCount: Int) {
        context.velaDataStore.edit {
            if (updatedAtMs > 0L) it[Keys.ADBLOCK_LAST_UPDATED_MS] = updatedAtMs
            it[Keys.ADBLOCK_RULES_COUNT] = rulesCount
        }
    }

    suspend fun setLastSeenChangelogVersion(version: Int) {
        context.velaDataStore.edit { it[Keys.LAST_CHANGELOG_VERSION] = version }
    }

    suspend fun incrementBlockedTrackers(delta: Long = 1L) {
        context.velaDataStore.edit {
            val current = it[Keys.TOTAL_BLOCKED_TRACKERS] ?: 0L
            it[Keys.TOTAL_BLOCKED_TRACKERS] = current + delta
        }
    }

    suspend fun resetBlockedTrackers() {
        context.velaDataStore.edit { it[Keys.TOTAL_BLOCKED_TRACKERS] = 0L }
    }
}
