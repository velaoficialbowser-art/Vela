package com.example.data

import com.example.ui.theme.ThemeMode
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

class VelaRepository(
    private val historyDao: HistoryDao,
    private val bookmarkDao: BookmarkDao,
    private val shortcutDao: ShortcutDao,
    private val sitePermissionDao: SitePermissionDao,
    val settings: SettingsDataStore,
    val downloads: DownloadTracker
) {
    val allHistory: Flow<List<HistoryEntity>> = historyDao.observeAll()
    val recentHistory: Flow<List<HistoryEntity>> = historyDao.observeRecent(5)
    val allBookmarks: Flow<List<BookmarkEntity>> = bookmarkDao.observeAllBookmarks()
    val allFolders: Flow<List<BookmarkFolderEntity>> = bookmarkDao.observeAllFolders()
    val allShortcuts: Flow<List<ShortcutEntity>> = shortcutDao.observeAll()
    val userSettings: Flow<UserSettings> = settings.settingsFlow

    fun searchHistory(query: String): Flow<List<HistoryEntity>> = historyDao.search(query)

    suspend fun recordVisit(url: String, title: String) {
        if (url.isBlank() || (!url.startsWith("http://") && !url.startsWith("https://"))) return
        val domain = UrlUtils.extractDomain(url)
        val cleanTitle = title.ifBlank { domain }
        historyDao.insert(HistoryEntity(url = url, title = cleanTitle, domain = domain))
    }

    suspend fun deleteHistoryItem(id: Long) = historyDao.deleteById(id)
    suspend fun clearHistory() = historyDao.clearAll()

    suspend fun isBookmarked(url: String): Boolean =
        url.isNotBlank() && bookmarkDao.findByUrl(url) != null

    suspend fun toggleBookmark(url: String, title: String): Boolean {
        if (url.isBlank()) return false
        val existing = bookmarkDao.findByUrl(url)
        return if (existing != null) {
            bookmarkDao.deleteBookmarkById(existing.id)
            false
        } else {
            bookmarkDao.insertBookmark(
                BookmarkEntity(
                    url = url,
                    title = title.ifBlank { UrlUtils.extractDomain(url) },
                    domain = UrlUtils.extractDomain(url)
                )
            )
            true
        }
    }

    suspend fun addBookmark(url: String, title: String, folderId: Long?) {
        val cleanUrl = if (url.startsWith("http://") || url.startsWith("https://")) url else "https://$url"
        bookmarkDao.insertBookmark(
            BookmarkEntity(
                url = cleanUrl,
                title = title.ifBlank { UrlUtils.extractDomain(cleanUrl) },
                domain = UrlUtils.extractDomain(cleanUrl),
                folderId = folderId
            )
        )
    }

    suspend fun updateBookmark(bookmark: BookmarkEntity) = bookmarkDao.updateBookmark(bookmark)
    suspend fun deleteBookmark(id: Long) = bookmarkDao.deleteBookmarkById(id)
    suspend fun createFolder(name: String, colorKey: String = "teal"): Long =
        bookmarkDao.insertFolder(BookmarkFolderEntity(name = name.trim(), colorKey = colorKey))

    suspend fun deleteFolder(folderId: Long) {
        bookmarkDao.clearFolderFromBookmarks(folderId)
        bookmarkDao.deleteFolderById(folderId)
    }

    suspend fun addShortcut(title: String, url: String) {
        val trimmedUrl = url.trim()
        if (trimmedUrl.isBlank()) return
        val cleanUrl = if (trimmedUrl.startsWith("http://", ignoreCase = true) ||
            trimmedUrl.startsWith("https://", ignoreCase = true)
        ) trimmedUrl else "https://$trimmedUrl"
        val domain = UrlUtils.extractDomain(cleanUrl)
        val nextOrder = shortcutDao.nextSortOrder()
        shortcutDao.insert(
            ShortcutEntity(
                title = title.trim().ifBlank { domain },
                url = cleanUrl,
                domain = domain,
                sortOrder = nextOrder
            )
        )
    }

    suspend fun updateShortcut(existing: ShortcutEntity, newTitle: String, newUrl: String) {
        val trimmedUrl = newUrl.trim()
        if (trimmedUrl.isBlank()) return
        val cleanUrl = if (trimmedUrl.startsWith("http://", ignoreCase = true) ||
            trimmedUrl.startsWith("https://", ignoreCase = true)
        ) trimmedUrl else "https://$trimmedUrl"
        val domain = UrlUtils.extractDomain(cleanUrl)
        shortcutDao.update(
            existing.copy(
                title = newTitle.trim().ifBlank { domain },
                url = cleanUrl,
                domain = domain
            )
        )
    }

    suspend fun reorderShortcuts(ordered: List<ShortcutEntity>) {
        if (ordered.isEmpty()) return
        val updated = ordered.mapIndexed { index, item ->
            item.copy(sortOrder = index)
        }
        shortcutDao.updateAll(updated)
    }

    suspend fun deleteShortcut(id: Long) = shortcutDao.deleteById(id)

    fun observeSitePermissions(domain: String): Flow<SitePermissions> =
        sitePermissionDao.observeForDomain(domain).map { entity ->
            if (entity == null) SitePermissions()
            else SitePermissions(
                location = enumValueOrAsk(entity.location),
                camera = enumValueOrAsk(entity.camera),
                microphone = enumValueOrAsk(entity.microphone),
                notifications = enumValueOrAsk(entity.notifications)
            )
        }

    suspend fun getSitePermissions(domain: String): SitePermissions {
        val entity = sitePermissionDao.getForDomain(domain) ?: return SitePermissions()
        return SitePermissions(
            location = enumValueOrAsk(entity.location),
            camera = enumValueOrAsk(entity.camera),
            microphone = enumValueOrAsk(entity.microphone),
            notifications = enumValueOrAsk(entity.notifications)
        )
    }

    suspend fun updateSitePermissions(domain: String, permissions: SitePermissions) {
        if (domain.isBlank()) return
        sitePermissionDao.upsert(
            SitePermissionEntity(
                domain = domain,
                location = permissions.location.name,
                camera = permissions.camera.name,
                microphone = permissions.microphone.name,
                notifications = permissions.notifications.name
            )
        )
    }

    suspend fun clearAllSitePermissions() = sitePermissionDao.clearAll()

    suspend fun setThemeMode(mode: ThemeMode) = settings.setThemeMode(mode)
    suspend fun incrementTrackers(delta: Long = 1L) = settings.incrementBlockedTrackers(delta)

    private fun enumValueOrAsk(name: String): PermissionDecision =
        PermissionDecision.entries.firstOrNull { it.name == name } ?: PermissionDecision.ASK
}
