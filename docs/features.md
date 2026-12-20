# How Skipjack is put together

Skipjack is a native YouTube player for Android. This page is for whoever works on the code next:
what each feature is, and where it lives.

The app id is `com.nbtube.app` (kept from an earlier name so installed copies update in place) and
the display name, launcher icon, TV banner and strings are Skipjack's. Releases come from this
repository's GitHub releases, and the app updates itself from them.

## Player

- **Controls on the video by default** (`PlayerControls`, `PlaybackModes.kt`): the portrait player
  draws the fullscreen-style overlay instead of the morphing bottom bar. The video's settings
  (quality, speed, captions, audio track, audio only, sleep timer) are one `SettingsDrop` card
  behind the ⋮ key, shared with fullscreen's gear. Portrait's top overlay has PiP in place of the
  comments tile: the comments panel is one tap away at the bottom.
- **Fullscreen aspect ratio** (`FullscreenAspectSetting`, `PlaybackModes.kt`; `fullscreenScale`,
  `VideoView.kt`): Fit (whole picture with bars), Zoom (cropped to fill) or Fill (stretched to the
  screen's shape). Settings › Playback has the default and a switch for fullscreen pinch zoom;
  fullscreen's ⋮ card (`AspectRows`) switches the aspect too. Pinching fullscreen (when enabled)
  changes it for that video only (`PlayerState.fullscreenAspect`).
- **Sleep timer** (`SleepTimer`, `PlaybackService.kt`): lives in the service so background audio
  stops too; 15/30/45/60 minutes or the end of the video, and the last four seconds fade the volume
  down. Rows in the settings card (`SleepRows`) and a panel on TV (`TvPanel.Sleep`).
- **Ambient light** (`Ambient.kt`, on by default): every frame the TextureView draws (`onFrame`,
  throttled to 33 ms and slower if a read costs too much) is copied into a 32×18 bitmap; its bottom
  15% is squeezed into one row of 16 colours (`paletteOf`), and `PlayerScreen`'s `drawBehind` draws
  that row stretched down the whole page (bilinear, so it reads as soft vertical bands of the
  picture's edge), the previous frame underneath it (smooth motion), through a 1.7× saturation
  ColorMatrix and under a page-colour wash that is stronger toward the bottom so the words read.
  A poll every 2 s is the fallback for a still picture. Switch in Settings › Appearance.
- **Comments beside the video** (fullscreen): `PlayerState.fullscreenComments` + `CommentsColumn`
  (`Comments.kt`) draw a Twitch-like pane over the picture's right edge; the overlay's Comments
  tile opens it (and the chat tile closes it, so the two never overlap). The portrait overlay has
  the same tile, opening the usual comments panel.
- **Dislike counts**: `Dislikes.kt` asks Return YouTube Dislike
  (`returnyoutubedislikeapi.com/votes?videoId=`), throttled to one request at a time and cached for
  the run; the count sits on the dislike pill (`displayDislikes`, `PlayerState`).
- **Video quality setting** (Settings › Playback): `QualityPreference.height`, the same pref the
  player's quality list writes; changes the open video too (`PlayerState.setQuality`).
- **Translate a video's title and description**: `PlayerState.translateDescription()` detects the
  language with ML Kit's `TextLanguage` (`Captions.kt`), downloads the model on first use
  (`CaptionTranslator`) and translates the title, then the description in pieces (`textPieces`).
  The Translate pill appears in the action row only when the video is in another language.
- **Moments** (`Moments.kt`): the ⋮ card's Save a moment stores the current position and an optional note per video (prefs `moments`); the `Scrubber` draws a dot for each mark above the line, and a normal tap near it seeks there. Saving again at the same spot edits the note; Remove deletes it.
- **Copy the description / whole transcript** (`CopyAction`, `UiKit.kt`).
- **Open in YouTube** on any card's long-press menu.

## Feeds and lists

- **Auto-hiding tab bar** (`NavAutoHide`, `MainActivity.kt`): on the phone's floating tab bar and the
  mini-player over it, scrolling a page down hides both; scrolling back up brings them back. Switching
  tabs or opening another page resets them; wide windows' rail and the Shorts bar stay put.
- **Play all / Shuffle** (`PlaylistScreen` in `Screens.kt`): plays the loaded videos immediately and
  appends later pages to the queue as `FeedState.loadAll` fetches them (`PlayerState.appendPlayAll`),
  so the queue count grows to the real total without blocking the player.
- **Notification history** (`InnerTube.parseNotifications`, `NotificationsScreen`): Home's signed-in
  bell opens every account notification, including comment replies, comment likes and Shorts; items
  without a video still show (synthetic `n:` id), and each card uses YouTube's channel thumbnail as
  its avatar. Tapping the logo opens the channel, a Short plays in the Shorts pager, and a comment
  notification opens the comments panel. (New-video notifications also route Shorts to the Shorts
  pager.)
- **Block a channel** (`FeedFilters.mutedChannels` + `blockChannel`): reachable from a video's
  long-press menu, a Short's channel card and a channel page's header. Its videos are left out of
  Home, Subscriptions, search results (videos and the channel itself), More videos, the
  subscriptions' Shorts row and the TV/wide lists. The list lives in **Your feed** (the filter
  button on Home), one tap to unblock. Not filtered: the Shorts feed itself (its items carry no
  channel until their details load) and your own History / Watch later.
- **Snooze a channel** (`FeedFilters.snoozed`): one week, from a channel page or a video's ⋮ menu;
  `blocksChannel` checks the expiry so it comes back on its own. Undo from the same places.
- **Anti-spoiler** (`FeedFilters.antiSpoiler` / `spoilerChannels`): Settings › Your feed's switch plus
  a channel picker (empty = all); `FeedFilters.apply` keeps the title and blurs the thumbnail
  (`VideoItem.spoiler`) until the video is played. Matches by channel id, falling back to name when
  the card has no id link. Home and Subscriptions only.
- **Fit the queue to a time** (`TimeFit.kt`): Home's clock button opens a sheet with 10/15/30/60 min
  or a custom number; `fitVideos` takes unseen videos shortest-first without going over the budget and
  hands them to `addToQueue`.
- **Settings › Your feed** (`YourFeedPage`): Hide watched, Hide videos with AI, shorter-than limit,
  background Shorts row, anti-spoiler, muted words, and the blocked channels with one-tap unblocking.
  Home's filter link and Subscriptions' empty-filter link open this page; the header's bell opens
  YouTube's notification history (`InnerTube.notifications`, `NotificationsScreen`).
- **AI-labelled videos**: `InnerTube.isAiLabeled` reads YouTube's own label from a card's badges
  only (never its title), `VideoItem.ai` carries it, and `FeedFilters.hideAi` (off by default)
  leaves those cards out of Home and Subscriptions. If YouTube moves the label, add its words to
  `AI_MARKERS` / `AI_BADGE_KEYS` in `Account.kt`.
- **"Not interested" / "Don't recommend channel" that stick** (`Dismissed`, `Feeds.kt`): they apply
  on the phone first (and are kept in prefs `dismissed`, so a restart doesn't bring the card back),
  then tell YouTube when the card carried its feedback tokens. The note has an Undo. They are
  offered on every card, not only on signed-in ones.
- **Mark as watched / unwatched** (`WatchedStore.unmark`, the long-press menu). "Hide watched",
  Watch later's filter and Downloads' watched cleanup follow.
- **Download all** on a playlist page (and on Watch later / Liked): one quality for the list,
  `Downloads.requestAll` saves and schedules once, and every page is added as it loads.
- **Library continue watching** (`LibraryScreen`, `Screens.kt`): the recent-history row shows local
  plays (`RecentVideos`, up to 500) merged with the account's history (`mergeWatchHistory`), not only
  unfinished videos; unfinished ones use the progress card. HistoryScreen uses the same merge, so
  plays stay visible signed out or when YouTube's watch-time pings are rejected. `Account.startWatch`
  sends `cpn` and `playbackContext` and logs when the player answer has no `playbackTracking`.
- **Remove all downloads**: the broom in Downloads' header, with a confirmation that says how much
  space it frees (each row's bytes go after the Undo window, as a single removal does).
- **One space limit for every download** (`Downloads.limitGb`, `evictionsFor`): all downloads count
  toward the space setting. When it's full, ready watched downloads go first (oldest watched first)
  until it fits, never the one playing; if nothing watched can go, queued downloads wait and their
  rows say so. "Delete after watching" (`Downloads.clearWatched`) applies to every download.
- **Merge duplicate local playlists** (`LocalPlaylists.mergeDuplicates`, `mergeLocalPlaylists`):
  Library's Merge duplicates pill appears when same-named lists or repeated videos exist, joins
  same-named lists (ignoring case and outer spaces) and keeps each video once.
- **Search inside a channel** (`ChannelState.runSearch`, `InnerTube.channelSearch`): the channel's
  Search tab, beside Playlists. YouTube's own channel box is a browse continuation holding the
  channel, the "search" tab and the query, built in `channelSearchToken` (its format is pinned by
  `ChannelSearchTest`); later pages come from the answer's own continuation.
- **Home topics** (`curatedChips`, `Screens.kt`): All, Recently updated, the first two topics
  YouTube sent, New to you.

## Accounts and the app itself

- **Wrapped / {year} Recap** (`Wrapped.kt`): `RecentVideos.add` logs a played video (id, title, channel, length, day, hour, avatar) into prefs `wrapped`, capped at 1,500 entries. Only from Dec 1 to 31 (`Wrapped.recapYear`) does Library show its black-and-red `WrappedBanner`, opening a full-screen story (`WrappedScreen`) with cover, minutes (6 s counter with four mini-stops, synced bottom bar), videos (count-up), top channels with avatars (highlighted #1, staggered rise), topics (repeated title words), time machine of earlier local years (only if any) and outro; tap left/right to move slides. No day/hour stats (YouTube history has no dates). Signed in, it reads the account's YouTube watch history page by page (`InnerTube.historyPage`, latest 24 pages), caches the last fetch per account (`Wrapped.cachedHistory`) for an instant open, and merges it with local plays without duplicates using YouTube's watched percentage (`Wrapped.watchedSeconds`); phone-only plays use ResumeStore positions or WatchedStore for their watched time, never the full video length. Each slide records a `GraphicsLayer` and shares a PNG via `FileProvider`; the top bar fills over 6 s and then reveals Next.
- **Guest mode** (`GuestMode.kt`): a switch in the avatar sheet, kept in prefs `guest`. While on, Home and Library show the signed-out pages, the Subscriptions tab is gone, and the sinks (`WatchedStore.mark`, `ResumeStore.save`, `RecentVideos.add`, `Wrapped.add`, `Moments`, `LocalPlaylists`, `Account.startWatch` / `pingWatchtime`) write nothing. Existing data is untouched; turning the switch off asks for the screen lock first (biometrics or PIN/pattern via `confirmWithBiometrics`, falling back to `KeyguardManager`) and brings it back.
- **Search on this phone** (`LocalSearch.kt`): Search's folder opens a sheet over history, local playlists and their videos, downloads, subscribed channels and moments (with a jump to the timestamp). `foldWords` matches; no network request.
- **Several Google accounts** (`Account.kt`): an encrypted list of sessions (`SecureStore` key
  `sessions`), `activeId`, `revision`; `switchTo()` rebuilds the feeds, library and player state
  (MainActivity watches `Account.revision`). The switcher is `AccountSwitcherSheet` (`SignIn.kt`),
  opened by double-tapping the avatar or from Settings › Account.
- **Own releases and in-app updates**: `AppUpdate.RELEASES_URL` points at
  `api.github.com/repos/arnauluengo/Skipjack/releases`; releases are published by
  `scripts/publish-apk.sh` (tag `v<versionName>`, asset `Skipjack.apk`) with notes from
  `CHANGELOG.md`. **Every release must be signed with the same key** or Android refuses to install
  it over the app.
- **Launcher shortcuts** (`res/xml/shortcuts.xml`, the `shortcut` intent extra): Search,
  Downloads, Shorts.
- **App icon and header brand** (`AppIcon.kt`, `res/mipmap-anydpi-v26/ic_launcher_*.xml`): Skipjack 1
  (red tile, white chevrons) by default; Settings › Appearance picks Skipjack 1, Skipjack 2, Pill 1 or
  Pill 2 by enabling the matching `<activity-alias>` in `AndroidManifest.xml` and disabling the rest.
  `BrandMark` in `UiKit.kt` uses each choice's `markRes` glyph only, tinted without a tile behind it.
  Older "Original" / "Original Light" choices fall back to Skipjack 1 in `AppIcon.init`.
- **Focus mode** (`FocusMode.kt`): by hand or between two hours every day (start after end =
  overnight), Home (`FocusHome` in `Screens.kt`) shows one card and a search button instead of the
  feed. The clock ticks from `SkipjackApp` every 30 s; "Turn off for now" skips the rest of a
  scheduled stretch (`skippedUntil`). Settings › Focus mode has the switches and two
  `TimePickerDialog`s. It only changes Home: search, Subscriptions, Library and the player are as
  usual.
- **Long-press the avatar** opens the account switcher as well as a double tap (`AccountAction`).
- **Strings**: `scripts/check-strings.sh` checks every translation has every name and the same
  placeholders; the CI workflow runs it, the unit tests and `assembleDebug`.
- No upstream developer card, and problem reports go through the share sheet (`DeveloperEmail` is
  empty).

## Not here, on purpose

- **No dislike count toggle, no ads, no analytics.** The only third-party calls are SponsorBlock's
  segments and Return YouTube Dislike's count (the video id and nothing else) and ML Kit, which
  runs on the phone.
- **No self-hosted sync / Chromecast.** Both are big; see `docs/backlog-mytube.md`.
