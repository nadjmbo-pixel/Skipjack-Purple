# NBTUBE performance measurement plan and status

No physical device, emulator, ADB, or baseline APK is available in this environment. **No frame
rate, startup time, memory, APK size, or battery improvement is claimed here.** The steps below
make before/after measurements repeatable on the owner's reference device (Redmi Note 10S) and
any other test phone.

## Build/scenario record

For every run record: git commit SHA, build variant (`debug` for functional checks, minified
`release` for performance judgments), device model, Android version, refresh rate, screen
resolution/density, network (Wi-Fi/cellular, throttled?), battery/thermal state, and whether the
app was force-stopped first.

## Commands (device/emulator with ADB)

```bash
# Cold start, three runs after force-stop; record the reported TotalTime/WaitTime.
adb shell am force-stop com.nbtube.app
adb shell am start -W -n com.nbtube.app/com.nbtube.app.MainActivity

# Warm start.
adb shell am start -W -n com.nbtube.app/com.nbtube.app.MainActivity

# Frame timing during Home scroll / tab switching / opening and collapsing the player / Shorts.
adb shell dumpsys gfxinfo com.nbtube.app reset
# ...exercise one scenario for 10–15 seconds...
adb shell dumpsys gfxinfo com.nbtube.app

# Memory after launch and after a 10-minute browsing session.
adb shell dumpsys meminfo com.nbtube.app

# APK and installed footprint.
ls -lh app/build/outputs/apk/debug/app-debug.apk
adb shell pm path com.nbtube.app
```

For Perfetto/Macrobenchmark traces, capture the same scenarios and keep the raw trace files with
the run table. Record refresh rate (`adb shell dumpsys display | grep -i refresh`) so the frame
budget is known (16.7 ms at 60 Hz).

## Scenario checklist

1. Cold launch to first usable Home content (signed out and signed in).
2. Warm launch to Home.
3. Home vertical scroll for 10 seconds with real thumbnails.
4. Rapid dock tab switching across Home/Subscriptions/Shorts/Search/Library and back.
5. Open a video from Home (player transition), collapse back to the same scroll position.
6. Shorts vertical paging for 10 seconds.
7. Search: type a query, open Scene Search, return.
8. Library: open Knowledge Vault/trails/memory, search, export share sheet dismissed.
9. 10-minute mixed session memory/PSS and any increase over time.
10. Offline/airplane-mode launch and playback of a downloaded video.

## Implemented low-risk measures (pending device verification)

- Application startup: SceneIndex only binds its context and reads counts on `Dispatchers.Main`
  coroutine boundary; ShortsBank initialization runs on a named background thread; stream URL
  cache prewarm and extractor calls are off the main thread; no new startup network/AI calls.
- Scene Search writes are serialized off the UI path with a background dispatcher and in-memory
  dedupe of identical caption signatures; FTS queries are local SQLite only.
- Adaptive Stream makes pure synchronous decisions from already-available Android system properties
  and filters the Auto ladder before manifest creation; it adds no polling, wakelocks, or network
  calls.
- Knowledge Vault reads only existing in-memory/SharedPreferences stores and runs pure search over
  them; no new database or startup work.
- Images keep the existing Coil memory (25%) and disk (2%) cache caps. `Thumbnail` relies on
  layout-size resolution; tablets/TV request hq720, phones keep hqdefault.
- Animations use `graphicsLayer` transforms in the dock/player and press feedback uses no ripple or
  layout animation. No infinite decorative animation was added.

## Known unmeasured items / next steps

- Run the checklist on a physical device and publish a table with raw outputs.
- Compare release vs debug; inspect startup profile/baseline profile feasibility.
- Audit `gfxinfo` jank during Home scroll and player transitions; inspect Compose recomposition
  counts for Home/feed and player progress before changing state structures.
- Measure APK/installed size before/after any dependency or resource change; do not remove working
  capabilities without a measured reason.

## Static startup/I/O audit (2026-12-20, no device numbers)

Inspected `MyTubeApplication.onCreate`, `AppLog.init`, `Updater.init`, `CaptionTranslator.refresh`,
`SceneIndex`, Coil image loading, `Thumbnail` and the feed/card composition path. Found and fixed
three concrete main-thread/startup issues without changing feature behavior:

1. **Diagnostics log loading** (`Diagnostics.kt`): `AppLog.init` used to read the whole previous
   log synchronously on the application main thread. It now installs the log file and start marker
   immediately, then loads/prepends the previous lines on the existing single writer thread. New
   log lines are queued behind that job, so ordering is preserved and startup does not block on disk.
2. **Update APK cleanup** (`Updater.kt`): the cache-directory listing/deletion in `init` moved to
   `Dispatchers.IO`; only reading the small saved-release preference stays in `init`.
3. **Caption model listing** (`Captions.kt`): `CaptionTranslator.refresh()` now runs the ML Kit
   model query on `Dispatchers.IO` instead of dispatching it from a main-thread view of the call.

Already in place from earlier work: Shorts bank init on a named background thread; SceneIndex stats
and all search/index writes on `Dispatchers.IO`; stream prefetch/extraction off main; Adaptive
Stream is synchronous and makes no I/O; Knowledge Vault only reads in-memory stores; no new ad or
tracking SDKs, so no background telemetry work was added.

These are static/source audits only. Confirm the launch and scroll deltas against the device
checklist above before claiming any measured speed-up.

## Main-thread and feed-cost fixes (2026-12-21, static audit; no device numbers)

Further changes targeted concrete main-thread and composition bottlenecks:

4. **Downloads startup and persistence** (`Downloads.kt`): opening the SQLite-backed media cache,
   reading `downloads.json`, checking cached pieces, orphan pruning and scheduling now run off the
   main thread (`downloads-io` thread, results applied on main); `save()` snapshots on main and
   serializes/writes JSON in order on the I/O thread. This removes the largest Application.onCreate
   disk/database/JSON stall.
5. **LibraryData Home cache/channels** (`Feeds.kt`): production `LibraryData` opens prefs, parses the
   cached Home/channels JSON and checks the saved discovery mode on `Dispatchers.IO`, then seeds the
   feed on main; Home cache and channel writes are serialized/written via `StartupIo`. Tests that
   inject `FakePrefs` keep the synchronous seam. `FeedState` now distinguishes a seeded cache from
   a fetched network page so startup never starts a duplicate refresh.
6. **Preference JSON caches** (`FeedControls.kt`, `LocalPlaylists.kt`, `FocusTrails.kt`,
   `Moments.kt`, `Wrapped.kt`, `SearchHistory.kt`, `Resume.kt` WatchedStore/RecentVideos/ResumeStore/
   SavedSession, `Feeds.kt` Dismissed, `Live.kt` LiveReminders, `Bell.kt` Bells): shared `StartupIo`
   single background thread reads and decodes persisted lists off main and applies them on main;
   UI state objects still initialize on main before composition. Writes before a load lands are
   tracked/preserved so stale disk values never overwrite newer changes, and SavedSession writes
   serialize JSON on the background thread.
7. **Feed filtering/recomposition** (`Screens.kt`, `Feeds.kt`, `UiKit.kt`): Home and Subscriptions
   narrowed lists and filter-active flags use `derivedStateOf`, so unrelated recompositions and
   scrolling do not refilter/map the whole feed; lazy cards/rows declare stable content types; card
   meta text and omission line are remembered per video instead of rebuilding localized text on
   every recomposition. Header action spacing/padding is tightened so the new Settings gear plus
   profile action stay usable on 360 dp-wide screens.
8. **Keystore access and Settings landing** (`SecureStore.kt`, `Settings.kt`): secure-store reads/writes
   reuse the process's Android Keystore key handle instead of reopening `AndroidKeyStore` for every
   account value during startup; reopening Settings with the gear (`startPage = null`) resets to the
   Settings landing page, while rotation keeps the open page and direct links (Account, Your feed,
   Downloads) still open their requested page.

As above, these are source-level fixes only; no p50/p90/p95 frame time, jank percentage, cold-start
or memory measurements are claimed without a physical device.
