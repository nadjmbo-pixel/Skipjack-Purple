# NBTUBE — OpenCode Project Reference
> Primary product, design, architecture, and implementation brief for the OpenCode coding agent.
> Read this file before planning or changing anything. Treat it as the project's source of truth until the owner approves a change.

## 0. Mission and working rules

Build **NBTUBE**, a polished Android video-discovery and playback app based on the Skipjack Android player codebase. The product should feel like a distinct premium app, not a superficial recolor.

- Work autonomously in small, verifiable steps. Inspect the repository, Gradle configuration, source tree, CI, and upstream notes before editing.
- **Important repository state at the time this reference was written:** `nadjmbo-pixel/Skipjack-Purple` was reachable but reported size 0 and had no committed source tree. Do not assume the Android source is present. Confirm the current state first. If still empty, explain the bootstrap plan and import/adapt the approved upstream source before attempting app changes.
- Upstream project: https://github.com/arnauluengo/Skipjack
- Upstream working notes: https://github.com/arnauluengo/Skipjack/blob/main/CLAUDE.md
- Upstream product/feature overview: https://github.com/arnauluengo/Skipjack
- Design reference (editable Figma): https://www.figma.com/design/QrFMmrFtA4I2HFWDu90ATW
- This document describes both inherited baseline capabilities and proposed NBTUBE differentiators. **Do not present proposed features as implemented until code, tests, and UI prove they work.**
- Do not delete existing working features just to simplify a redesign. Preserve account, playback, downloads, accessibility, localization, and background playback behavior unless a deliberate, documented decision says otherwise.
- Never claim a build, test, install, malware scan, or runtime fix succeeded unless it was actually run and its result inspected.
- Before every substantial change: state the root cause or goal, identify affected files, make the smallest safe patch, run relevant checks, and summarize exact results.
- Never commit secrets, API keys, signing keys, cookies, user tokens, or private account data.

## 1. Product identity

**Name:** NBTUBE  
**Tagline:** WATCH CURIOUS. GO DEEPER.  
**Positioning:** A calm, intelligent video experience that helps people discover, watch, understand, and remember useful videos.

### Visual direction

Premium dark / monochrome interface with one distinctive accent colour. The supplied visual preference is elegant black/grey with a single memorable accent. Use NBTUBE violet as the main accent; do not introduce a rainbow of competing colours.

| Token | Hex | Use |
|---|---|---|
| Near Black | `#101010` | Main app background |
| Charcoal | `#202020` | Elevated surfaces and navigation |
| Graphite | `#303030` | Cards and secondary surfaces |
| Mid Grey | `#777777` | Secondary labels and dividers |
| Light Grey | `#BDBDBD` | Muted text and icons |
| Off White | `#F2F2F2` | Primary text |
| Single accent | **Not fixed yet** | Use sparingly for primary actions only; do not assume violet/purple. Match the latest approved identity reference. |

Replace the previous purple Figma variables with monochrome tokens when the design file is next updated. Keep contrast accessible, tap targets comfortable, typography readable, and layouts responsive. Avoid glow, colourful gradients, coloured surfaces, and decorative effects. Surfaces should be distinguished mainly by grayscale tone, spacing, and hierarchy.

### Figma screens already designed

The Figma file was initially created with a purple concept and is now OUTDATED relative to the owner's updated dark-monochrome direction. Update its brand system and all four concept screens before treating it as the visual source of truth. The target direction is black/charcoal/grey, with at most one restrained accent colour if explicitly retained by the owner. The file contains an editable brand system and four concept screens:
1. **Home / Discovery Feed** — curated video discovery and a clear search entry point.
2. **Discover / Scene Search** — search by a remembered scene, phrase, subject, or moment.
3. **Player / Video Memory** — playback with chapter/summary/notes concepts.
4. **Pulse / Watch Rooms** — shared viewing / synchronized room concept.

These are **design concepts**, not proof that the corresponding product behavior exists. Inspect the actual Figma file before implementing when Figma MCP access is available. Match its visual hierarchy and tokens, but translate layouts into native responsive Compose components rather than copying fixed canvas coordinates.

## 2. Product experience and navigation

Use a simple primary navigation, adapted to the inherited app's working navigation rather than breaking it:
- **Home** — personalized or general discovery feed.
- **Discover** — standard search plus NBTUBE Scene Search.
- **Shorts** — short-form feed; allow users to disable it.
- **Library** — Watch Later, playlists, history, downloads, saved moments, notes.
- **Profile / Settings** — accounts, preferences, privacy, diagnostics.

The player should remain easy to reach from every browsing surface. Keep mini-player behavior and playback state when navigating. On tablets, foldables, split-screen, and TV, use adaptive layouts instead of stretching a phone screen.

## 3. Inherited Skipjack baseline — preserve and understand

The upstream project describes itself as a native Android YouTube player built with Kotlin, Jetpack Compose, AndroidX Media3, and NewPipeExtractor. It is sideloaded; it has no ad SDK and no analytics SDK. Verify the exact dependency versions and implementation in the checked-out source before changing them.

Baseline capabilities documented upstream include:

### Playback
- Ad-free playback of available YouTube streams (DASH/HLS), including high-resolution video and separate audio tracks.
- Background audio, audio-only mode, picture-in-picture, zoom-to-fill, and press-and-hold 2× playback.
- Double-tap seeking, chapters, storyboard previews while scrubbing, configurable seek step.
- Sleep timer (preset durations or end of video), including background audio.
- SponsorBlock categories with per-category skip / ask / show / off behavior and timeline markers.
- Live streams, chat, replay support, scheduled streams, and reminders.
- Creator and auto-generated captions, transcript search/copy, and on-device translation where supported.
- Persistent default video quality preference.
- Ambient-light player background, with an off switch.
- Translation of descriptions and comments on-device where supported.
- Comments alongside fullscreen video.

### Library and feeds
- Offline downloads for video or audio, resume support, auto-download Watch Later, playlist downloads.
- Reorderable playback queue; quick queue action from cards.
- Continue watching, history, Watch Later, Liked, playlists, search within lists, mark watched/unwatched.
- Shorts feed with an option to disable it.
- Personalized or general feed, hide watched, muted words/channels, minimum length and sorting rules.
- Comments: sort, like, reply, post when signed in, and translate.
- Channel blocking, persistent “not interested” behavior, hide videos marked as AI-made, dislike counts.

### Accounts and device support
- Signed-out search, channels, playlists, downloads, Shorts, and playback.
- Optional Google sign-in for account feeds and actions such as subscriptions, likes, Watch Later, history, and comments.
- Multiple accounts and account switcher.
- Phone, tablet, foldable, TV/leanback, and split-screen support.
- Home-screen widgets, Material 3 themes, AMOLED option, and localization.

Do not assume every upstream feature is present in this repository. Confirm each feature in source before refactoring, and record any differences.

## 4. How the inherited app works — architecture map

The upstream working notes describe the following responsibilities. Use this as a navigation map only; verify actual filenames and package names in the checked-out revision.

Root package in upstream notes: `app/src/main/java/com/mytube/app/`

| Area / upstream file | Responsibility |
|---|---|
| `YouTube.kt` | Models, extraction, stream cache/selection, quality and decoder limits |
| `PlaybackService.kt` | MediaSessionService + ExoPlayer, link recovery, SponsorBlock, sleep timer, live guard, watch-time pings |
| `PlayerState.kt` | UI state over MediaController; open/queue/like/subscribe, comments, captions, tracks, live, translation, download hand-off |
| `PlayerUi.kt` | Portrait watch screen, details, More videos, ambient-light background |
| `VideoView.kt` | Video surface, overlay controls, fullscreen, quality/speed controls |
| `PlayerMorph.kt`, `NavBar.kt`, `PlayerBar.kt` | Mini-player/player transition and player navigation bar |
| `Screens.kt` | Home, Focus mode, Subscriptions, Search, Library, playlists |
| `Feeds.kt`, `FeedControls.kt` | Feed paging, feed rules, dismissed content, cards |
| `Channel.kt`, `Comments.kt`, `CommentFeed.kt`, `Captions*.kt`, `Shorts.kt`, `ShortsBank.kt` | Major content surfaces |
| `Live.kt`, `LiveChat.kt`, `LiveUi.kt`, `LiveActivity.kt` | Live playback, chat, reminders, live notifications |
| `Downloads.kt`, `DownloadsUi.kt` | Offline download logic and UI |
| `Account.kt`, `SignIn.kt`, `SecureStore.kt` | Sessions, multiple accounts, secure storage |
| `Settings.kt` | Settings categories, search, time pickers, contact/help |
| `Theme.kt`, `UiKit.kt`, `Motion.kt`, `Language.kt`, `Net.kt` | Design system, reusable UI, motion, localization, networking |
| `Updater.kt`, `Diagnostics.kt`, `Crash.kt` | Updates, diagnostics, crash handling |
| `FocusMode.kt`, `Ambient.kt`, `Dislikes.kt`, `Bell.kt`, `NewVideos.kt` | Focus, ambient display, dislike data, reminders, new videos |
| `Adaptive.kt`, `Rail.kt`, `Tabletop.kt`, `Tv.kt` | Large screens, foldables, tabletop and TV |

### Important upstream implementation rules

- Queue model is `[current, ...queue]`; preserve its invariants.
- Player controls live on the video by default; detailed settings are grouped behind the player menu.
- Seek/skip and sleep-timer stopping should fade audio rather than abruptly cut it.
- No tap ripple in upstream UI; press feedback uses a scale/spring interaction. Preserve the intended feel if the design system is retained.
- Avoid 1 dp outlines; use tonal surface separation.
- Use theme-provided content colours rather than hard-coded text colours.
- Fresh content lists start at the top; tapping the selected tab returns its list to the top.
- Disabled/hidden controls must not intercept taps.
- Fix root causes. Do not hide errors with broad `runCatching` unless state or a safe fallback is handled.
- Compose state held in singleton objects must be initialized on the main thread before composition if required by the upstream architecture.
- Keep localized strings in the project's established resource structure. Run its string validation script after string changes if present.
- Release builds matter: R8/minification can expose playback/extractor problems not seen in debug builds. Test both when practical.

## 5. NBTUBE differentiating features — product proposals

These are planned differentiators. They may be novel in this combination, but do not claim no competitor offers them without a current competitive audit.

### P0 — Scene Search (signature feature)
**User problem:** “I remember a scene, phrase, explanation, or moment, but I cannot remember the video title.”

User can search in natural language, for example:
- “The video where someone explains economies of scale using a car factory.”
- “The moment the speaker mentions battery degradation.”
- “A scene with a red car in the rain.”

Expected result card:
- Video title, channel, thumbnail, and a confidence/relevance explanation.
- Best matching timestamp; tapping opens the video at that moment.
- Matching transcript excerpt when available.
- Clear distinction between transcript match, title/description match, and any future visual-frame match.

Implementation path:
1. Build transcript/caption indexing for content the app can legitimately access.
2. Store normalized text segments with video ID, language, start/end timestamps, and source.
3. Start with keyword/full-text search; add embeddings/semantic retrieval only after a reliable index exists.
4. Return timestamped matches and deep-link into the player.
5. Do not claim visual understanding until an actual frame-indexing pipeline exists. Avoid uploading private media without explicit consent.

Acceptance criteria:
- Search results link to the correct video and timestamp.
- No transcript is fabricated when none is available.
- Search remains useful without signing in where source data permits.
- Loading, empty, offline, permission, and error states are designed.

### P1 — Video Memory
For supported videos, offer:
- AI-assisted summary, chapter outline, key ideas, and timestamped highlights.
- Personal notes and bookmarks tied to timestamps.
- “Continue where I left off” and a searchable saved-moments library.
- Copy/share a concise note with a source link and timestamp.

Requirements:
- Clearly label generated summaries as AI-generated.
- Ground every highlight in an actual transcript segment or verified timestamp.
- Allow correction/deletion of notes and saved data.
- Do not block basic playback when AI services are unavailable.

### P1 — Focus Trails
A structured learning path through videos on a topic:
- Beginner → intermediate → advanced.
- Explain why each video is included and what the viewer should learn.
- Track completed videos and saved notes.
- Let users reorder, remove, and add videos.
- Avoid presenting generated curricula as expert-verified unless reviewed.

### P2 — Pulse Rooms
Synchronized group viewing:
- Invite link / room code, host controls, shared queue, play/pause/seek sync.
- Lightweight reactions and optional chat.
- Clear privacy controls and report/block controls.
- Handle reconnects, drift correction, host changes, and unsupported video states.
- Requires a backend/realtime service; a static mockup is not a working room.

### P2 — Personal Knowledge Vault
Private searchable library of saved videos, timestamps, notes, summaries, and learning trails. Prefer local-first storage, transparent sync, export, and deletion controls.

### P2 — Adaptive Stream
Choose quality with awareness of connection stability, data saver, battery, screen size, and user preference. Never override an explicit manual quality lock.

## 6. Privacy, safety, legal, and trust requirements

- No advertising SDK and no analytics/tracking SDK unless the owner explicitly approves a documented privacy change.
- Explain any third-party request in the privacy screen. Upstream notes mention SponsorBlock receives video IDs and segment-related requests; Return YouTube Dislike receives video IDs; on-device ML Kit translation runs locally. Re-check actual network behavior in the selected source revision.
- Store tokens and credentials only using platform-secure storage. Never log them.
- Give users control over search history, notes, downloads, account sessions, and AI processing.
- Make AI features opt-in where they send content off-device. Prefer on-device processing when feasible.
- Respect upstream GPL-3.0 licensing and preserve required notices when adapting the upstream code. Review all dependency licences and data licences before distribution.
- SponsorBlock data is documented upstream as CC BY-NC-SA; upstream notes say this imposes non-commercial restrictions. **Do not assume NBTUBE can be monetized while using that data.** Obtain a proper licensing/legal review or make the integration optional/remove it for a commercial edition.
- Do not bypass access controls, paid access, age restrictions, or platform security. Do not redistribute media.
- Never describe the app as “virus-free” based only on a dependency scan. Use dependency/SBOM checks, static analysis, secret scanning, and runtime inspection; report what each check can and cannot establish.

## 7. Stability and crash-prevention priorities

The app previously had a reported symptom of closing immediately after launch. Treat this as a high-priority issue when the source is available.

Before redesigning:
1. Build the untouched baseline and record the exact command, variant, commit, and output.
2. Run unit tests and inspect Gradle dependency resolution.
3. Reproduce startup on an emulator/device and capture `adb logcat` from process start through crash.
4. Identify the first fatal exception and its causal stack; do not guess based on the final symptom.
5. Check Application initialization, dependency injection, Compose startup, Media3 service registration, manifest permissions/providers, R8 rules, and incompatible dependencies as evidence indicates.
6. Fix one root cause at a time and add a regression test where possible.
7. Re-test cold start, warm start, opening Home, opening a video, backgrounding/resuming, and offline/error states.
8. Do not install or flash anything automatically. Produce an APK artifact only when asked or when the project workflow explicitly requires it.

## 8. Build, test, and CI expectations

Upstream documented baseline environment:
- JDK 21.
- Android SDK platform 36 and build-tools 36 (verify current project requirements).
- Typical commands, only if the repository contains the matching Gradle project:
  - `./gradlew assembleDebug`
  - `./gradlew testDebugUnitTest`
  - `./gradlew assembleRelease`
- The upstream project mentions `scripts/check-strings.sh`; check whether it exists before running it.
- Never assume a debug-signed release is suitable for public distribution. Keep the same signing identity for upgrade continuity, protect release keys, and do not commit them.

CI should:
- Use a pinned JDK and Android SDK setup.
- Run unit tests and string/resource validation.
- Build debug APK on pull requests.
- Upload artifacts with clear commit/version metadata.
- Run release packaging only on approved tags or manual dispatch.
- Never auto-flash or silently publish a release.
- Avoid exposing signing secrets in logs.

## 9. Recommended implementation sequence

### Phase 0 — Repository and source audit
- Confirm repository is populated and identify the actual branch, package ID, version, Gradle modules, manifest, CI workflows, licence, and upstream commit.
- Read `CLAUDE.md`, `docs/features.md`, and any architecture notes if present.
- Compare fork and upstream; identify existing local changes before syncing.
- Establish reproducible baseline build/test results.

### Phase 1 — Reliability and brand foundation
- Fix verified launch/build defects first.
- Apply the approved dark-monochrome NBTUBE theme tokens and typography through the existing design system; remove leftover purple/violet styling.
- Create reusable buttons, chips, cards, navigation, loading/empty/error states.
- Preserve player and library behavior.
- Implement Home and Discover screens to match Figma.

### Phase 2 — Core experience
- Refine player, queue, library, account switcher, settings, and responsive layouts.
- Add local saved moments and timestamped notes.
- Ensure accessibility, localization, offline behavior, and performance.

### Phase 3 — Intelligence
- Build transcript ingestion/index and timestamped Scene Search.
- Add grounded Video Memory summaries/chapters.
- Add editable Focus Trails.

### Phase 4 — Connected experiences
- Design backend architecture and threat model before implementing Pulse Rooms or cloud sync.
- Add authentication, rate limits, privacy controls, abuse prevention, monitoring without invasive tracking, and operational cost controls.

## 10. Engineering quality gates

Before marking any task complete:
- [ ] App compiles for the intended variant.
- [ ] Relevant unit/instrumentation tests pass; failures are reported honestly.
- [ ] No new fatal startup crash.
- [ ] Existing playback, queue, downloads, accounts, and navigation regressions checked for touched areas.
- [ ] UI matches Figma intent and approved dark-monochrome NBTUBE tokens on phone; adaptive layouts checked where relevant.
- [ ] Accessibility: content descriptions, focus order, contrast, scalable text, touch targets.
- [ ] Loading, empty, error, offline, and permission-denied states exist.
- [ ] No secrets or unexpected tracking dependencies added.
- [ ] Licence and third-party data obligations reviewed.
- [ ] Commit message states the actual change; no unrelated formatting churn.

## 11. How OpenCode should report progress

For each work session, report:
1. What was inspected.
2. The confirmed current state (not assumptions).
3. Root cause or implementation plan.
4. Exact files changed.
5. Commands/tests run and their real results.
6. Remaining risks, blockers, or unimplemented parts.

**Do not stop at a pretty mockup.** A feature is complete only when its UI, state, data flow, error handling, tests, and privacy behavior work together. When backend/API credentials are unavailable, build a clean interface with an explicit disabled/demo state rather than pretending the feature is live.

---
## Source references

- NBTUBE editable Figma: https://www.figma.com/design/QrFMmrFtA4I2HFWDu90ATW
- Skipjack upstream repository and product overview: https://github.com/arnauluengo/Skipjack
- Skipjack upstream working notes / architecture map: https://github.com/arnauluengo/Skipjack/blob/main/CLAUDE.md
- Skipjack upstream licence: inspect the repository's current LICENSE file before distribution.
