# nbtube — working notes

A native YouTube **player** for Android (not a YouTube client with uploads): Kotlin, Jetpack Compose,
Media3, NewPipeExtractor. Sideloaded, no ads, no analytics, single user. The app id is
`com.nbtube.app`: an independent package that installs alongside upstream Skipjack; the Kotlin
package was renamed from `com.mytube.app` and all features are unchanged.

Every feature and the files behind it are listed in `docs/features.md`.

## Product decisions

- Tabs: Home / Subscriptions / Shorts / Search / Library. No upload, no inbox: a player.
- Google sign-in is optional; signed in it reads the account's feeds and writes likes, subscribes,
  Watch later and watch history. Signed out, search, channels, playlists, downloads, Shorts and
  playback work.
- No ad SDK, ever. SponsorBlock is per-category (skip / ask / show / off) and CC BY-NC-SA: no
  commercial use.
- Player controls live **on the video** by default; the video's own settings (quality, speed,
  captions, audio track, audio only, PiP, sleep timer) are one card behind the ⋮ key.
- The queue is `[current, ...queue]`; swipe a card right to queue it, left to remove it from a
  playlist. Long-press any video for the full menu.
- Home's topics are curated to All, Recently updated, the first two topics and New to you.
- Several Google accounts, switched from the avatar (double tap or long press) or Settings.
- Focus mode: Home is one card and a search button, by hand or between two hours every day.
- Channel blocking applies to Home, Subscriptions, search and More videos; the list is in Your feed.
- Updates install themselves when the app is left (never while something plays or on mobile data).

## UI rules

1. No tap ripple. Press feedback is `Modifier.pressable` (scale + spring).
2. Never animate a colour to `Color.Transparent`; animate alpha.
3. No 1 dp outlines: tone separates surfaces.
4. Text colour comes from `LocalContentColor` (set in the theme).
5. Every list starts at the top on fresh content; tapping the selected tab scrolls it there.
6. `Modifier.pressable(enabled = false)` attaches nothing, so hidden controls don't eat taps.
7. Seek/skip fades audio, never hard-cuts (the sleep timer fades too).
8. Root-cause fixes only; a `runCatching` around a side effect needs a state change or fallback.
9. Strings go in `res/values*/strings_<area>.xml`, all 14 locales, `%1$s` placeholders; run
   `scripts/check-strings.sh` after touching them.
10. Compose state held in an `object` must be created on the main thread at startup
    (`MyTubeApplication` touches them all), or a background thread can create it after the
    composition snapshot and crash the player.

## Build and verify

```sh
export JAVA_HOME=/path/to/jdk-21
export ANDROID_HOME=/path/to/android-sdk
./gradlew assembleDebug          # ~4 min here
./gradlew testDebugUnitTest      # parser and logic tests
./gradlew assembleRelease        # ~16 min here (R8 under swap)
```

- Judge feel and playback on the **release** build: R8 has bitten before (the extractor is kept in
  `proguard-rules.pro`). Check `adb logcat -s MyTube:I | grep "media source"` says
  "video itag … + audio itag …", never "combined fallback".
- The release is signed with this machine's debug key. **Releases must keep the same key** or
  Android refuses to install them over the app.
- `scripts/check-strings.sh` is also run by the CI workflow with the unit tests and `assembleDebug`.

## Releases

`scripts/publish-apk.sh` builds, tags `v<versionName>` and publishes `nbtube.apk` with the notes
in `CHANGELOG.md`. The app checks
`api.github.com/repos/nadjmbo-pixel/Skipjack-Purple/releases` every six hours and installs a newer release by
itself when the app is left.

## Map (`app/src/main/java/com/nbtube/app/`)

- `YouTube.kt` — models, extraction, `StreamCache`, `StreamSelection`, quality and decoder limits.
- `PlaybackService.kt` — MediaSessionService + ExoPlayer, link recovery, SponsorBlock skipping,
  sleep timer, live guard, watch-time pings.
- `PlayerState.kt` — UI state over a MediaController: open/queue/like/subscribe, comments, captions,
  audio tracks, live, translation, downloads hand-off.
- `PlayerUi.kt` — portrait watch screen, details, More videos, ambient-light background.
- `VideoView.kt` — the video surface and overlay controls, fullscreen player, quality/speed drops.
- `PlayerMorph.kt`, `NavBar.kt`, `PlayerBar.kt` — mini-player ↔ player morph and the player's bar.
- `Screens.kt` — Home (and Focus mode), Subscriptions, Search, Library, playlists.
- `Feeds.kt`, `FeedControls.kt` — paging, Your feed rules, Dismissed, cards.
- `Channel.kt`, `Comments.kt`, `CommentFeed.kt`, `Captions*.kt`, `Shorts.kt`, `ShortsBank.kt` — the
  big surfaces.
- `Live.kt`, `LiveChat.kt`, `LiveUi.kt`, `LiveActivity.kt` — live streams, chat, reminders, the
  Android 16 QL live-update notification.
- `Downloads.kt`, `DownloadsUi.kt` — offline downloads and their page.
- `Account.kt`, `SignIn.kt`, `SecureStore.kt` — sessions, multi-account, the switcher.
- `Settings.kt` — the Settings page (categories, search, time pickers, contact card).
- `Theme.kt`, `UiKit.kt`, `Motion.kt`, `Language.kt`, `Net.kt` — the design system and plumbing.
- `Updater.kt`, `Diagnostics.kt`, `Crash.kt` — self-updates, the problem-report notebook, crashes.
- `FocusMode.kt`, `Ambient.kt`, `Dislikes.kt`, `Bell.kt`, `NewVideos.kt` — the newer additions.
- `Adaptive.kt`, `Rail.kt`, `Tabletop.kt`, `Tv.kt` — wide screens, foldables, tabletop and Android TV.

Tests live in `app/src/test/java/com/mytube/app/` (parsers on real captured responses plus the
logic that can be tested without a phone).
