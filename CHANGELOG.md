# Skipjack changes

What each release brings, in a line or two per change, written for the people using the app.
`scripts/publish-apk.sh` posts a version's section as its GitHub release notes, and the app's
What's new sheet shows them before installing.

Add every change someone would notice under **Unreleased**, under `### New`, `### Improved` or
`### Fixed`. Publishing renames Unreleased to the version. Leave out under-the-hood work unless it
changes something people see or feel (faster, fewer errors); then say that.

## Unreleased

## 1.9.10

### New
- **Skipjack 1 branding**: the red tile with white skip chevrons now brands the app icon, header mark, README banner, website and Android TV banner; the site uses the same red accent.

### Improved
- **App icon choices**: renamed to Skipjack 1, Skipjack 2, Pill 1 and Pill 2; Original and Original Light are gone, and anyone using them switches to Skipjack 1.
- **Notification history**: tapping a channel logo opens the channel, a Short plays in Shorts, and a comment or like notification plays its video or Short and opens the comments.

## 1.9.9

### New
- **Original Light app icon**: a clear-background version of the original green mark, in addition to Original, Skipjack Light, Skipjack Dark, Light Pill and Dark Pill.

### Improved
- **App icon names and header mark**: renamed the icons to Skipjack Light/Dark and Light/Dark Pill; the header mark follows the choice without a tile behind it.
- **Notification history**: shows every notification, including comment replies and Shorts, with the channel's logo.

### Fixed
- **Long playlist Play all**: playback starts immediately and remaining pages join the queue as they load; the spinner no longer sticks and the queue count reaches the real total.
- **Watch history**: videos played in the app are kept locally (up to 500) and shown in Library and the History page even when YouTube's remote history is missing or delayed. Watch starts send the same playback context and nonce as the web player, with a log line when YouTube returns no tracking URL.

## 1.9.8

### New
- **Notification history**: the Home bell opens YouTube's notifications, tap one to watch it.

### Improved
- **Feed filters in Settings**: Your feed's switches, shorter-than limit, muted words, blocked channels and subscriptions' Shorts row now live in Settings › Your feed; the header filter button is replaced by the bell.

### Fixed
- **Library continue watching**: shows the whole recent history row with progress on unfinished videos, instead of collapsing to a single card.

## 1.9.7

### New
- **Pinch zoom switch**: Settings › Playback turns fullscreen pinch-to-zoom on or off.

### Improved
- **App icons**: replaced Neon tube and Dark with Skipjack black and Dark Pill, each optically centred.
- **Reply box**: the cursor stays hidden while the placeholder shows, so it no longer hangs misaligned before the first letter.
- **Portrait player**: PiP takes the top comments button's place; comments stay on the card below.

### Fixed
- **Play all on long playlists**: loads every page before queueing, so a 300-video playlist queues all 300 instead of showing a spinner or stopping at 99.

## 1.9.6

### Improved
- **Balanced app icons**: every icon's play mark or chevrons now sits optically centred in its tile, and the original green mark in Settings matches its launcher icon.

## 1.9.5

### New
- **Aspect ratio in fullscreen**: choose Fit, Zoom or Fill (stretch) from the player's ⋮ card or Settings › Playback as the default; pinch in fullscreen to switch for the current video.
- **Hide the tab bar**: scrolling down on a phone hides the floating tab bar and the mini-player together; scrolling back up brings them back.
- **Original app icon**: Settings › Appearance adds the original green Skipjack mark to the icon choices, and the header brand follows whichever icon is picked.

## 1.9.4

### Improved
- **2026 Recap**: Library's December banner opens a bold black-and-red story on YouTube's palette: cover, minutes, videos, top channels with their photos (time per channel), topics and a time machine of earlier local years, plus outro. The minutes counter goes from 0 to the year's total in exactly 6 seconds and stops, filling its bottom bar in sync with four small stops; videos count up once; channels, topics and years rise from below with the top item highlighted; tapping the right or left side of the screen moves forward or back. Time machine only appears when earlier years exist. It opens at once from the cached YouTube history, uses YouTube's watched percentage, stays in every language as "2026 Recap", and shares any slide as an image with a compact Share button.
- **Synced history and playlists**: Library refreshes the account's history and playlists when opened, watch-time pings carry the signed-in headers, and saves from the phone's playlists upload to YouTube the first time. Settings › Account shows the minutes Skipjack has saved by skipping segments.
- **Anti-spoiler**: titles stay readable and only thumbnails are softly blurred until the video is watched; the channel picker saves each tap as you make it and keeps the selection when you leave.

### Fixed
- **Channels to blur**: the Done button stays visible below the list and closing the picker no longer resets it to All channels.


## 1.9.3

### Improved
- **Wrapped is a December story**: Library shows Wrapped only from December 1 to 31, as a full-screen swipeable story (minutes, stats, hours, top channels, top video and outro) with a bolder red design. When signed in it also reads the account's YouTube watch history, merged with local plays without storing it.

## 1.9.2

### New
- **December Recap**: from December 1 to 31, Library has a Recap tile (and a chip in Your watching) with the whole year's minutes, active days, longest streak, hours and top channels — like YouTube's recap, but private to this phone.
- **Merge duplicate lists**: Library offers a tap to merge same-named local playlists and drop repeated videos.
- **Screen lock for guest mode**: turning guest mode off now asks for the phone's PIN, pattern or biometrics first.

### Improved
- **Downloads share one limit**: every download counts toward the space setting. When it's full, watched downloads go first (oldest first), then the rest waits; nothing is deleted while it plays or without being watched. "Delete after watching" now applies to every download.
- **Your watching**: adds a streak and an hours-of-the-day chart.

## 1.9.1

### Improved
- **Time sheet**: tidier layout, a short field for a custom number of minutes and a visible Add button.

### Fixed
- **Custom feed**: Home no longer shows YouTube's empty "Custom feed" chip.

## 1.9

### New
- **Fit the queue to your time**: Home's clock button adds as many unwatched videos as fit in a chosen number of minutes, shortest first.
- **Search on this phone**: Search's folder looks through history, saved lists, downloads, subscribed channels and saved moments without going online.
- **Guest mode**: the avatar sheet's switch hides personal pages and saves nothing from this session — no history, stats, moments or watch-time pings.
- **Snooze a channel**: hide it for a week instead of forever, from its page or any video's menu.
- **Hide video titles**: Your feed has an anti-spoiler switch with a pick of channels (or all of them); titles and thumbnails stay hidden until you play.

## 1.8.9

### New
- **Your watching, in private**: a Library tile opens a 7 or 30 day summary of minutes watched, active days and your most watched channels. It comes from this phone only; no account and no uploads.
- **Moments**: save a spot in a video from the ⋮ menu, with an optional note. Dots on the seek bar show where they are, and tapping near one jumps there.

## 1.8.8

### Fixed
- **Delete a saved playlist**: open one of your local playlists and tap the trash icon at the top right; it asks before deleting.

## 1.8.7

### New
- **Playlists without an account**: save videos to playlists kept on the phone, open them from Library and remove videos with Undo.
- **Support Skipjack**: a Donate card at the bottom of Settings opens Ko-fi.

### Improved
- **Picture-in-picture**: rewind, play/pause and forward controls in the floating window, smoother transition from the video, and closing the window pauses playback.

## 1.8.6

### New
- **Choose the app icon**: Settings › Appearance offers Skipjack red (the new default), neon tube, pill and dark. The red mark replaces the old green one.

## 1.8.5

### Improved
- **Smoother playback in Auto quality**: the player waits for 10 s of buffer before raising resolution, so a quick drop in connection no longer starts an upgrade it has to undo.
- **Faster tab switching**: the page fades straight in instead of sliding and settling.
- **Home opens with last session's cards**: the first page is kept on the phone and shown straight away while the fresh one loads, and the Shorts bank no longer holds up the first frame.

### Fixed
- **Home keeps your place**: going to Subscriptions and back returns Home to where you were, instead of the top of the feed. Subscriptions does the same.

## 1.8.4

### Improved
- **The tab bar's light travels**: picking a tab now slides the tubelight pill and its glow from the old tab to the new one, in a spring, instead of cutting across. It respects "remove animations".

## 1.8.3

### New
- **Search inside a channel**: the channel page has a Search tab beside Playlists. It asks YouTube for that creator's videos only, pages on as you scroll, and says so when nothing in the channel matches. Works signed out too.

## 1.8.2

### New
- **A skeleton while a feed loads**: the first page of Home, Subscriptions, Search, a playlist or History now shows placeholder cards in the shape of the real ones (a grid on wide screens), with Home's chip row and, when subscriptions' Shorts are on, the Shorts shelf above them. No spinner, no jump when the videos land.

## 1.8.1

### Changed
- **The tab bar's selected tab is a tubelight**: a softly tinted pill with the icon and label in the theme's accent, under a small glowing tube at the top of the pill.

### Fixed
- **Home's topic chips are in the app's language**: "All", "Recently uploaded", "New to you" and the common topics (Gaming, Music, Movies, News, Sports, Comedy, Learning, Podcasts, Live, Fashion & beauty, Food, Travel) are translated; a creator's or a person's own topic keeps its name.
- **An update can't sign you out any more**: the encrypted account was deleted when the phone's Keystore was briefly unavailable (a reboot, a restore); now it's kept and read again. Updating itself keeps the account and downloads — uninstalling is what erases them.
- **Install help in Settings › About**: one row opens Android's "allow this app to install unknown apps" page, and a note explains the Play Protect virus warning (it's for any app outside the Play Store) and that the in-app installer updates silently after that.

## 1.8.0

### New
- **A new look, and a new name: Skipjack.** Night-vision green, a viewfinder around the skip chevrons, and the line "YouTube with the lights off." The app does the same things and keeps its package, so it updates over the old one.
- **The website has screens of the app now**, and both are at `arnauluengo.github.io/Skipjack` (the repository is Skipjack too).

### Improved
- The in-app brand mark matches the launcher icon, and the About page and banners carry the new name.

## 1.7.2

### Improved
- **Switching tabs has a short slide now**: the page comes in from the side you're moving towards, fading and settling in over ~280 ms, instead of appearing in place. It gives way at once if the phone asks for reduced motion.
- **Fullscreen comments sit beside the video**, not over it: the picture shrinks to its own side and the comments get a column of their own, so the video is never covered.
- **Ambient light is the video's own palette now**: instead of the whole picture stretched, it takes the **last rows** of the frame, squeezes them into 16 colours and stretches those down the page — soft vertical bands in the colours of the picture's bottom edge, following it at up to 30 frames a second.

## 1.7.1

### Improved
- **Ambient light fills the whole page now**, from the video down to the last card, instead of stopping at a hard edge under the comments. The page's own colour is laid over it, faint at the top and stronger at the bottom, so More videos still reads while the picture shows through everywhere.
- **Portrait player**: the audio-only and comments keys sit right next to the ⋮ instead of floating in the middle of the picture.
- **The launcher icon's skip glyph is smaller and centred**, with room on every side; the GitHub repository is called Skipjack too.

## 1.7.0

### New
- **The app is Skipjack now** — skip, as in skipping the ads — with a new icon: a violet-to-pink tile with two plays (the skip glyph). Same package as before, so it updates in place and keeps everything.
- **Contact**: the card at the bottom of Settings goes straight to the person behind the app (no address on screen).
- **Settings › Your feed**: the channels you've blocked, each with one tap to unblock, plus the Hide watched switch.
- **Hide videos made with AI** (Your feed, off by default): follows YouTube's own label on the card, so Home and Subscriptions leave them out when you ask.

### Improved
- **Ambient light, redone the way the "Ambient Light for YouTube" extension does it**: a tiny copy of the **whole** picture (not a strip), scaled up across the page so the scaling is the blur, a little more saturated, with the previous frame blended underneath so colour changes glide. It updates with the video — up to **30 frames a second**, slowing only if reading a frame turns out to cost too much — instead of once a second. And a wash of the page colour over it keeps the title readable.

## 1.6.0

### New
- **Updates install by themselves.** With **Install updates by itself** on (Settings › About, on by default), a release published on GitHub downloads over Wi-Fi and installs when you leave the app — never while something is playing, on mobile data, or without the install permission. The check runs every six hours now, not once a day.
- **Contact**: About has an **Email the developer** row, and problem reports go to it too.

## 1.5.0

### New
- **Focus mode.** Home shrinks to one card and a **Search** button (no feed to fall into), either until you turn it off or between two hours every day (7:00–14:00, or 22:00–06:00 and the like). Settings › Focus mode; "Turn off for now" on the card brings Home back for the rest of a scheduled stretch.
- **Long-press the avatar** opens the account switcher too, not just a double tap.

### Improved
- **Ambient light actually washes the page**: it now takes the video's own lower edge (not an average of the whole picture), stretched from a 32-pixel frame, and paints the page behind the video and the details, following the picture as it changes. Much stronger than before, and it reads in light and dark themes.

## 1.4.1

### Improved
- **The sleep timer fades the sound out** over its last four seconds instead of cutting it off mid-word.

## 1.4.0

### New
- **Translate a foreign video's title and description** with the Translate pill in the action row: the title changes too, and "Original" brings both back. On the phone, like the comments.

## 1.3.0

### New
- **Sleep timer on the TV** player (⋯ → Sleep timer): 15/30/45/60 minutes or the end of the video.
- **Remove all downloads** from the Downloads page (the broom in its header), with the space it frees.
- **Translate the description** of a foreign video into the app's language (on the phone, like comments and captions); "Original" puts it back.

### Improved
- **"Not interested" and "Don't recommend channel" can be undone** from the note that appears (nothing is lost from YouTube's side that matters: the card comes back here).

## 1.2.0

### New
- **Translate comments** into the app's language with one tap (the same on-phone translation as the captions; the model downloads the first time). "Translate" only shows on comments written in another language.
- **Block channels from Shorts and from a channel's page**, not just a video's menu. A blocked channel's page shows "Unblock".


## 1.1.0

### New
- **Block a channel** from any video's menu: its videos stop appearing in Home, Subscriptions, search and More videos. The filter button on Home (**Your feed**) lists them, one tap to unblock.
- **Dislike counts.** The dislike button shows how many people disliked the video, from Return YouTube Dislike (the video id is all it sends, like SponsorBlock).
- **Ambient light** (Appearance): the player's background takes the video's own colours and follows them as it plays, like YouTube's ambient mode. Off in one switch.
- **Comments beside the video** in fullscreen (the new Comments tile next to the chat one), Twitch-style: read and post without leaving the picture.

### Fixed
- **"Not interested" and "Don't recommend channel" now stick.** Before, they only lasted until the app restarted (YouTube's own feedback can lag or be forgotten for anonymous sessions); MyTube keeps them on the phone and applies them to search and More videos too.



## 1.0.0

### New
- **The app's own name, icon and package** (`com.nbtube.app`), and a README of its own.
- **Several accounts.** Sign in with more than one Google account and switch between them from the avatar (double tap) or **Settings › Account**, like Instagram. Each account keeps its own session, feeds, library and bells.
- **Sleep timer.** In the player's settings card: 15, 30, 45 or 60 minutes, or stop at the end of the video. It pauses in the background too, so audio doesn't play all night.
- **Home's topics** stay short: All, Recently updated, the first two topics YouTube sends, and New to you.
- **Mark a video as watched (or new again)** from its long-press menu: "Hide watched" and Watch later's "Hide watched" follow, and an automatic download that's watched still gets cleaned up.
- **Copy** a video's description and the whole transcript with one tap.
- **Download all** on a playlist page: pick a quality once and every video in the list (every page of it) queues up in Downloads.
- **Video quality** in Settings › Playback: what every new video starts at (Auto, 1080p, 720p, 480p), without opening a video first.
- **Updates in the app** work again: once a day MyTube checks its own GitHub releases and offers a newer version on Home.
- **Launcher shortcuts**: long-press MyTube's icon for Search, Downloads or Shorts.
- **Open in YouTube** from any video's long-press menu, next to Share, for when a stream won't play.

### Improved
- **Player controls are on the video by default.** The video's own settings (quality, speed, captions, audio track, audio only, picture-in-picture) sit behind one ⋮ button, so the picture stays clear.

### Fixed
- The About page keeps to what the app is; problem reports carry the log with them.


