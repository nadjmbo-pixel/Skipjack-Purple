# MyTube backlog — what people ask for, and where MyTube stands

Sources: GitHub issue trackers of the players people use instead of the YouTube app
(`docs/backlog-research.md` is the raw log, refreshed by `scripts/research-requests.sh`),
plus r/youtube, r/NewPipe, r/AfterVanced threads.

Already in MyTube (nothing to do): no ads, no tracking, SponsorBlock, background audio,
Shorts (and a switch to turn them off), downloads (per video, audio-only, watched cleanup),
live streams + chat, captions (incl. on-phone translation), dubbing/audio tracks, queue with
reorder, swipe-to-queue, playlist search, watch history, Continue watching, "don't recommend
channel", hide watched, muted words/channels, comment sort, search filters (date/type/length),
chapters, storyboards, PiP, zoom to fill, hold for 2×, double-tap seek, sleep-safe resume,
Chromecast-free TV build, widgets, tablet/fold/TV layouts.

## Done in this fork

- Rebrand (name, icon, `com.nbtube.app`), own release channel, no developer card.
- Player controls default to on-the-video; video settings behind one ⋮ card.
- Home chips limited to All · Recently updated · first two topics · New to you.
- Multiple accounts with a switcher (avatar double tap or Settings › Account).
- Sleep timer (15/30/45/60 min or end of video).
- Mark as watched / unwatched by hand.
- Copy description / whole transcript.
- Download all of a playlist at one quality.
- Video quality in Settings › Playback (Auto / 1080p / 720p / 480p).
- In-app updates from this fork's own GitHub releases.
- Launcher shortcuts (Search / Downloads / Shorts) and "Open in YouTube" on any card.
- Block channels everywhere (feeds, search, More videos), with a list to unblock.
- Return YouTube Dislike's count next to the dislike button.
- "Not interested" / "Don't recommend channel" kept on the phone, so they survive a restart and work signed out.
- Ambient light: the player's background follows the video's colours.
- Comments beside the video in fullscreen (Twitch-style pane), plus a comments tile on the portrait video.
- Comment translation into the app's language (ML Kit, on the phone), one tap per comment.
- Blocking from Shorts and from a channel's page (the long-press menu, the short's channel card, the channel header).
- Search inside a channel (the channel page's Search tab, beside Playlists).
- Private watching stats (Wrapped) in Library, from videos played on this phone.
- Moments: save a timestamp with a note from the player's ⋮ card; dots on the seek bar jump to it.

## Requested, worth doing (ranked)

Done: sleep timer, bulk download of a playlist, copy transcript/description, mark watched by
hand, launcher shortcuts, "Open in YouTube".

1. **Sync between devices** (NewPipe #5325, asked in chat about Supabase): metadata only
   (resume spots, queue, downloads list) — media stays local. Needs a backend decision.
2. **Cast to TV** (NewPipe #5060): Chromecast needs the Google Cast SDK and a receiver page.
   Big; skip unless it becomes the main ask.
3. **AI-content filter / slop blocklists** (SmartTube #6023, LibreTube #8534): a channel list
   imported from the community lists, on top of the existing muted words/channels.
4. **New videos from belled channels as a page** (notifications exist already): read the RSS
   feeds the worker already fetches into one list.

## Rejected or out of reach

- Ad skipping on YouTube's own player: not applicable (MyTube plays streams directly).
- PO-token / bot-check fixes: upstream NewPipeExtractor work (SABR clients), not an app feature.
- DeArrow "clean" titles/thumbnails: rejected by the original author for this app's design.
- Sign-in suspension workarounds: the app already does what it can; iOS/TV clients need the
  player JS which the extractor can't run.
