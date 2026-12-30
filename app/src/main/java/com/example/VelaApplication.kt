package com.example

import android.app.Application
import com.example.data.DownloadTracker
import com.example.data.SettingsDataStore
import com.example.data.VelaDatabase
import com.example.data.VelaRepository

class VelaApplication : Application() {
    lateinit var repository: VelaRepository
        private set

    override fun onCreate() {
        super.onCreate()
        val database = VelaDatabase.getInstance(this)
        val settings = SettingsDataStore(this)
        val downloads = DownloadTracker(this)
        repository = VelaRepository(
            historyDao = database.historyDao(),
            bookmarkDao = database.bookmarkDao(),
            shortcutDao = database.shortcutDao(),
            sitePermissionDao = database.sitePermissionDao(),
            settings = settings,
            downloads = downloads
        )
    }
}
