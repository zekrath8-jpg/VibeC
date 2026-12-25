package com.vibecomics.app

import android.app.Application
import androidx.compose.runtime.staticCompositionLocalOf
import com.vibecomics.app.core.AppPrefs
import com.vibecomics.app.data.BookmarkStore
import com.vibecomics.app.data.CollectionStore
import com.vibecomics.app.data.DownloadManager
import com.vibecomics.app.data.FolderStore
import com.vibecomics.app.data.ImageEnhancer
import com.vibecomics.app.data.LibraryStore
import com.vibecomics.app.data.Net
import com.vibecomics.app.data.NotesStore
import com.vibecomics.app.data.OnlineImageCache
import com.vibecomics.app.data.OnlineStore
import com.vibecomics.app.data.StatsStore
import com.vibecomics.app.data.TranslationPipeline
import com.vibecomics.app.data.Translator

class VibeApplication : Application() {
    lateinit var prefs: AppPrefs
    lateinit var library: LibraryStore
    lateinit var bookmarks: BookmarkStore
    lateinit var stats: StatsStore
    lateinit var folders: FolderStore
    lateinit var collections: CollectionStore
    lateinit var online: OnlineStore
    lateinit var notes: NotesStore
    lateinit var downloads: DownloadManager

    override fun onCreate() {
        super.onCreate()
        app = this
        prefs = AppPrefs(this)
        library = LibraryStore(this)
        bookmarks = BookmarkStore(this)
        stats = StatsStore(this)
        folders = FolderStore(this)
        collections = CollectionStore(this)
        online = OnlineStore(this)
        notes = NotesStore(this)
        downloads = DownloadManager(this)
        OnlineImageCache.init(this)
        Net.useRelay = prefs.onlineRelay
        Net.customProxy = prefs.onlineProxy
        Translator.init(filesDir)
        TranslationPipeline.init(filesDir)
        syncEngineConfig()
    }

    /** Pushes preference values into the background engines (translator, enhancer). */
    fun syncEngineConfig() {
        Translator.updateConfig(
            url = prefs.aiTranslateUrl,
            key = prefs.aiTranslateKey,
            model = prefs.aiTranslateModel,
            glossaryText = prefs.translatorGlossary,
            selectedEngine = prefs.translateEngine,
            promptText = prefs.aiTranslatePrompt,
        )
        ImageEnhancer.resourceMode = prefs.qualityResource
    }

    companion object {
        lateinit var app: VibeApplication
            private set
    }
}

val LocalApp = staticCompositionLocalOf<VibeApplication> { error("VibeApplication is not available") }
