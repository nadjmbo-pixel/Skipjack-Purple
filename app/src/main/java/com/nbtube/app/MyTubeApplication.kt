package com.nbtube.app

import android.app.Application
import coil.ImageLoader
import coil.ImageLoaderFactory
import coil.disk.DiskCache
import coil.memory.MemoryCache
import org.schabi.newpipe.extractor.NewPipe
import kotlin.concurrent.thread

class MyTubeApplication : Application(), ImageLoaderFactory {

    /** The Shorts feed, players and bank: one per process, outliving any window. */
    val shorts by lazy { ShortsState(this, kotlinx.coroutines.MainScope()) }

    override fun onCreate() {
        super.onCreate()
        // Before anything that could crash, so its stack trace is kept (Settings › About › Crash report).
        CrashLog.install(this)
        // Then the notebook every log line goes into (Diagnostics.kt), read by the problem report.
        AppLog.init(this)
        // Queue the saved player session first so a widget/player restore finds it decoded off main.
        SavedSession.init(this)
        // First: everything below may already word something (str()).
        AppLanguage.init(this)
        // Start decrypting the saved account right away on its own background lane: the rest of
        // Application.onCreate then runs in parallel with Keystore work instead of after it.
        Account.init(this)
        // Country Experience: local preference used by discovery requests (default Automatic = US).
        CountryPreference.init(this)
        NewPipe.init(NewPipeDownloader.instance)
        // The iOS client only adds HLS livestream formats; live streams play from the DASH manifest the other
        // clients' answer already has (Live.kt), so that request is skipped.
        org.schabi.newpipe.extractor.services.youtube.extractors.YoutubeStreamExtractor.setFetchIosClient(false)
        ThemeSettings.init(this)
        AppIcon.init(this)
        QualityPreference.init(this)
        AdaptiveStream.init(this)
        AudioTrackPreference.init(this)
        PlaybackSpeed.init(this)
        AudioOnly.init(this)
        PlayerControls.init(this)
        FullscreenAspectSetting.init(this)
        FullscreenSwipes.init(this)
        SeekStep.init(this)
        ChaptersStayOpen.init(this)
        BackgroundPlay.init(this)
        AutoPip.init(this)
        LiveControls.init(this)
        LiveSetting.init(this)
        LiveReminders.init(this)
        CaptionSettings.init(this)
        CaptionTranslator.refresh()
        SearchHistory.init(this)
        ResumeStore.init(this)
        WatchedStore.init(this)
        RecentVideos.init(this)
        Wrapped.init(this)
        Moments.init(this)
        GuestMode.init(this)
        Dismissed.init(this)
        Ambient.init(this)
        FocusMode.init(this)
        FeedFilters.init(this)
        SubscriptionGroups.init(this)
        Downloads.init(this)
        LocalPlaylists.init(this)
        SceneIndex.init(this)
        FocusTrails.init(this)
        // A fresh process: widget buttons drawn by one Android killed may still expect a running player; redraw them,
        // after the first frames so the binder/widget work never competes with app entry.
        WidgetUpdater.updateLater(this)
        Bells.init(this)
        NewVideos.schedule(this)
        SponsorBlock.init(this)
        ShortsSetting.init(this)
        // Reads its index and opens the media cache on disk: off the main thread, so the first frame isn't held.
        thread(name = "shorts-bank-init") { ShortsBank.init(this) }
        AppUpdate.init(this)
        // Compose state kept in an object must be created here, on the main thread, before any
        // composition. An object first touched on a background thread (BotCheck from PlayerFallback's
        // request) made its state after the player's composition snapshot was taken, and reading it
        // there crashed: "Reading a state that was created after the snapshot was taken" (2026-11-21).
        listOf<Any>(BotCheck, StreamRecovery, ChannelNames, Dismissed, IncomingLinks, StatusBarOverVideo, SharedVideoTexture, LiveSetting, LiveReminders, Downloads, LocalPlaylists, WatchedStore, RecentVideos, Wrapped, Moments, GuestMode, FeedFilters, SubscriptionGroups, CountryPreference, OpenDownloads, AccountSwitcher, SleepTimer, Ambient, Dislikes, FocusMode, SceneIndex, FocusTrails)
            .forEach { it.hashCode() }
        // Stream URLs are bound to the network they were fetched on: forget them on a switch.
        getSystemService(android.net.ConnectivityManager::class.java)?.registerDefaultNetworkCallback(
            object : android.net.ConnectivityManager.NetworkCallback() {
                private var last: android.net.Network? = null
                /** Lost with nothing in its place yet: the next network to come up is a change even if it's the same one. */
                private var down = false

                override fun onAvailable(network: android.net.Network) {
                    // Any network that wasn't there before, the first one too (the app may have started offline).
                    val changed = last != network || down
                    if (last != null && changed) {
                        StreamCache.invalidateAll()
                        AdaptiveStream.noteNetworkChange()
                    }
                    if (last != network || down) AppLog.i("MyTube", "network: ${if (last == null) "connected" else if (last == network) "back" else "switched"}")
                    // Connections on the old network are dead; a load stuck on one starts over now.
                    if (changed) Net.networkChanged(up = true, first = last == null)
                    last = network
                    down = false
                }

                override fun onLost(network: android.net.Network) {
                    if (network == last) {
                        AppLog.i("MyTube", "network: lost")
                        down = true
                        AdaptiveStream.noteNetworkChange()
                        Net.networkChanged(up = false)
                    }
                }
            },
        )
    }

    // Thumbnails are in every list and the player; a short crossfade replaces pop-in.
    override fun newImageLoader(): ImageLoader = ImageLoader.Builder(this)
        .crossfade(180)
        .memoryCache { MemoryCache.Builder(this).maxSizePercent(0.25).build() }
        // Kept small: thumbnails are cheap to refetch and this lives in the cache dir (cleared by the system).
        .diskCache {
            DiskCache.Builder()
                .directory(cacheDir.resolve("image_cache"))
                .maxSizePercent(0.02)
                .build()
        }
        .build()
}
