package com.example.yoouutt

import android.app.Application
import coil.ImageLoader
import coil.ImageLoaderFactory
import coil.disk.DiskCache
import coil.memory.MemoryCache
import com.example.yoouutt.data.network.OkHttpDownloader
import com.example.yoouutt.data.repository.WatchHistoryRepository
import com.example.yoouutt.di.AppContainer
import com.example.yoouutt.di.DefaultAppContainer
import com.example.yoouutt.playback.PlaybackManager
import com.example.yoouutt.ui.icon.AppIconManager
import com.example.yoouutt.ui.language.LanguageManager
import com.example.yoouutt.ui.theme.ThemeManager
import com.example.yoouutt.util.GlobalCrashHandler
import com.example.yoouutt.util.NetworkMonitor
import org.schabi.newpipe.extractor.NewPipe
import org.schabi.newpipe.extractor.localization.ContentCountry
import org.schabi.newpipe.extractor.localization.Localization
import java.util.Locale

class YoouuttApp : Application(), ImageLoaderFactory {

    lateinit var container: AppContainer
        private set

    lateinit var networkMonitor: NetworkMonitor
        private set

    val historyRepository: WatchHistoryRepository
        get() = container.historyRepository

    val playbackManager: PlaybackManager
        get() = container.playbackManager

    override fun onCreate() {
        super.onCreate()
        instance = this
        GlobalCrashHandler.install(this)
        networkMonitor = NetworkMonitor(this)
        container = DefaultAppContainer(this)
        ThemeManager.init(this)
        LanguageManager.init(this)
        AppIconManager.init(this)
        val locale = LanguageManager.resolveLocale(LanguageManager.currentLanguage.value)
        val localization = Localization(locale.language, locale.country)
        val contentCountry = ContentCountry(locale.country)
        NewPipe.init(OkHttpDownloader(), localization, contentCountry)
    }

    override fun newImageLoader(): ImageLoader {
        return ImageLoader.Builder(this)
            .memoryCache {
                MemoryCache.Builder(this)
                    .maxSizePercent(0.20)
                    .build()
            }
            .diskCache {
                DiskCache.Builder()
                    .directory(cacheDir.resolve("image_cache"))
                    .maxSizeBytes(100L * 1024L * 1024L)
                    .build()
            }
            .respectCacheHeaders(false)
            .crossfade(true)
            .build()
    }

    companion object {
        lateinit var instance: YoouuttApp
            private set
    }
}
