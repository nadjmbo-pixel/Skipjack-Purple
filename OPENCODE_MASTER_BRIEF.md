# NBTUBE — MASTER PRODUCT & ENGINEERING BRIEF FOR OPENCODE

> **This is the single authoritative product, design, feature, and performance brief.**
> Read this file before every planning or implementation session.
> Replaces the obsolete `OPENCODE_REFERENCE.md`. Do not use the deleted document as guidance.
> Repository: https://github.com/nadjmbo-pixel/Skipjack-Purple
> Main branch: `main`
> App ID: `com.nbtube.app`
> Product name: `nbtube` (display casing may be NBTUBE in headings/branding only if consistent)
> Last brief revision: 2026-12-20

---

## 0. Non-negotiable mission

Turn the existing Android project into **NBTUBE**, a distinct, polished, fast video discovery and learning product—not a superficial recolor and not a screen-for-screen imitation of YouTube, Skipjack, or another app.

The owner explicitly requests:
1. A genuinely original interface and visual identity.
2. A redesigned bottom navigation and its motion/transition behavior.
3. A complete, coherent redesign of the main app surfaces, not just recoloring.
4. Real implementation of the differentiating features below, not mockups or claims.
5. A substantial performance pass: fast cold launch, smooth scrolling, stable playback, low memory pressure, and minimal dropped frames on mid-range Android devices.
6. Preservation of the existing working playback, downloads, accounts, accessibility, localization, and background behavior.

**Do not stop after writing a plan, producing a mockup, changing colors, or making one screen look better.** Work through the phases, commit in small logical units, run checks, and report exactly what is complete and what remains.

### Truth and safety rules
- Inspect the actual current `main` branch before editing. The handoff document may contain historical details; current source and CI are authoritative.
- Never assume a feature exists because it appears in this brief or an older document.
- Never claim a performance improvement without a before/after measurement on the same device/build/scenario.
- Never claim the app was tested on a phone unless it was installed and exercised on that phone.
- Never hide a crash by swallowing exceptions or adding broad catch blocks without a safe recovery path.
- Do not remove a working feature merely to make the redesign easier.
- No automatic flashing, installation, release publication, or destructive Git history rewrite.
- Do not add ad SDKs, invasive analytics, tracking SDKs, or secrets.
- Keep upstream GPL-3.0 notices and attribution. Originality means designing and implementing NBTUBE's own product experience—not concealing its open-source lineage or copying another app's protected branding/assets.

---

## 1. Product identity and visual system

### Positioning
**NBTUBE — Watch curious. Go deeper.**
A calm, intelligent video experience for discovering, watching, understanding, and remembering useful videos.

### Approved identity — do not contradict
- Dark monochrome foundation: near-black, charcoal, graphite, neutral greys, off-white.
- One restrained accent: **sky blue**.
- No purple/violet as the default brand accent. Do not restore the old purple concept.
- No rainbow palettes, neon glow, decorative gradients, or excessive glass effects.
- Avoid looking like a YouTube clone: do not reuse YouTube's red identity, familiar red play-button branding, or its exact page composition.
- Avoid looking like a lightly reskinned Skipjack: establish NBTUBE's own spacing, typography hierarchy, navigation geometry, card language, icon family, motion rules, and screen composition.

### Tokens
| Role | Value |
|---|---|
| App background | `#101010` |
| Elevated surface | `#202020` |
| Secondary surface | `#303030` |
| Divider / outline | `#777777` |
| Secondary text | `#BDBDBD` |
| Primary text | `#F2F2F2` |
| Dark-mode accent | `#5BC8FF` |
| Accent foreground | `#062033` |
| Light-mode accent | `#0369A1` |

Use theme roles and shared tokens. Avoid hard-coded colors inside individual screens. Keep contrast accessible and touch targets comfortable.

### Design language
Create a coherent NBTUBE design system:
- Distinctive editorial typography hierarchy; do not scatter oversized headings.
- Consistent 8dp-based spacing scale, measured card radii, restrained tonal elevation.
- Purpose-designed icons with consistent stroke/weight and optical alignment.
- Video thumbnails should be the visual focus; metadata should remain compact and readable.
- Use restrained transitions with clear spatial meaning.
- Empty, loading, offline, permission, and error states must look intentional.
- Support font scaling, RTL/localized strings, tablets, foldables, split screen, and TV behavior already supported by the app.

Do not copy a Figma frame blindly or reproduce fixed canvas coordinates. Translate the design into adaptive native Compose components. If the old Figma file still shows violet, it is outdated and must not override the approved tokens.

---

## 2. Redesign the bottom navigation — high priority

The current `NavBar.kt` contains a floating capsule/player morph and legacy visual assumptions. Audit it before changing it. The owner explicitly wants the **bottom navigation's shape, movement, and interaction redesigned**, not just recolored.

### New direction: NBTUBE Dock
Design a distinctive, compact bottom dock with:
- Five clear destinations where supported by current app behavior: **Home, Discover, Shorts, Library, Profile/Settings**.
- A quiet, stable base surface in charcoal/near-black; no oversized floating capsule that dominates the screen.
- A selected destination represented by a smoothly moving, restrained sky-blue indicator/tonal marker plus a clear label. The marker must travel to the selected item; do not animate all tabs independently in a distracting way.
- Unselected items remain legible and tappable. Keep minimum 48dp touch targets.
- Use a short, low-cost motion sequence: indicator travel, subtle icon/label state transition, and a small press response. No heavy blur, large shadows, shader effects, or continuous animation.
- Preserve selected destination and scroll position when navigating away and back.
- Respect Shorts being disabled: navigation must adapt without empty gaps.
- Hide or transform the dock appropriately in immersive fullscreen playback, keyboard/search states, and other contexts where it obstructs content.
- Keep mini-player and playback access available. The mini-player must not overlap the dock or consume excessive vertical space.
- Back navigation, accessibility semantics, keyboard/D-pad focus, RTL ordering, and reduced-motion settings must remain correct.

### Player transition
Do not simply reuse the old dock-to-player morph unchanged. Define a new NBTUBE transition:
1. The dock settles out of the way with a short fade/translation.
2. The mini-player expands into the player surface from a visually understandable anchor.
3. Playback controls appear in a small number of staggered groups, not dozens of separately animated elements.
4. Collapse returns to the previous browsing context and restores the dock without resetting the feed.
5. Gestures must not conflict with system navigation or vertical feed scrolling.

Use Compose layout/graphics-layer transforms where they avoid relayout. Keep animation duration modest (roughly 150–240ms for navigation; player transition may be longer only if measurement and usability justify it). When system animations are disabled, switch immediately and correctly.

### Navigation acceptance tests
- Rapidly tap all destinations: no wrong destination, frozen indicator, or dropped state.
- Switch tabs while audio/video is playing: playback continues.
- Open/collapse player repeatedly: no layout jump, state loss, or dock overlap.
- Test with Shorts enabled and disabled.
- Test RTL, large font, TalkBack semantics, keyboard focus, and reduced motion.
- Profile/Settings must remain discoverable; do not silently remove existing settings access.

---

## 3. Redesign the whole app experience

Redesign the following surfaces as one product, not isolated screens:

### Home
- Editorial discovery feed with a distinctive NBTUBE header and compact search entry.
- Clear content hierarchy and useful category/filter controls.
- Video cards with thumbnail, title, creator, duration, and restrained secondary metadata.
- Continue-watching and curated/topic sections only when backed by real data.
- Avoid cloning YouTube's exact thumbnail grid, header, chips, and spacing.

### Discover
- A dedicated search experience with recent searches, clear filters, and Scene Search entry.
- Search results distinguish ordinary title/channel results from timestamped scene/transcript matches.
- Do not show fake AI results or fabricated transcript excerpts.

### Shorts
- Preserve the existing short-form experience and its disable setting.
- Make gestures, controls, and navigation consistent with NBTUBE.
- Avoid expensive effects on every frame.

### Library
- Give Watch Later, playlists, history, downloads, liked videos, saved moments, and notes a coherent structure.
- Search and filtering should work against actual stored data.
- Keep download progress and offline states clear.

### Player
- Prioritize video area, readable controls, accurate progress, and one-handed reach.
- Keep queue, captions, chapters, playback speed, quality, SponsorBlock, and existing playback features.
- Distinguish player controls from secondary settings; do not overcrowd the screen.
- Preserve background playback, picture-in-picture, audio-only, live stream behavior, and MediaSession integration.

### Profile and Settings
- Group account, playback, appearance, privacy, downloads, notifications, accessibility, and diagnostics logically.
- Include a searchable settings index if it fits the existing architecture.
- Explain any network/AI processing in privacy settings.

### Design completion rule
A screen is not redesigned just because its background or icon changed. Each screen must have a deliberate layout, hierarchy, spacing, interaction states, loading/error/empty behavior, and responsive behavior. Capture before/after screenshots when an emulator or device is available.

---

## 4. NBTUBE differentiating features — implement, do not merely list

Implement in dependency order. Start with local, testable foundations before cloud/AI dependencies.

### P0 — Scene Search (signature feature)
Problem: “I remember a phrase, scene, explanation, or moment, but not the video title.”

First usable version:
- Index transcript/caption segments that the app can legitimately access.
- Store video ID, language, normalized text, start/end timestamp, and source.
- Support local full-text/keyword search first. Use SQLite FTS if compatible with the current storage architecture.
- Search phrases and return matching video, channel, thumbnail, timestamp, and actual transcript excerpt.
- Tapping a result opens the video at the exact matched timestamp.
- Label match source clearly: title/description, transcript, or future visual index.
- Include indexing progress, empty state, no-transcript state, offline behavior, and deletion controls.
- Do not invent transcript text or imply visual frame recognition exists.

Later enhancement:
- Semantic retrieval/embeddings only after the text index is reliable and performance/cost are understood.
- Visual scene search requires a real frame sampling/indexing pipeline and explicit privacy/cost design. Do not fake it with keyword search.

Acceptance:
- Tests prove the timestamp belongs to the returned video and opens at the correct point.
- No fabricated transcript.
- Search works on a local index without requiring a remote AI service.

### P1 — Video Memory
For a supported video:
- Timestamped bookmarks and personal notes.
- Chapter outline and key ideas grounded in actual captions/transcript segments.
- Optional AI-generated summary, visibly labelled as generated.
- Save moments into a searchable personal library.
- Edit, export, and delete notes/moments.

Acceptance:
- Every generated claim/highlight links to a source segment or timestamp.
- If transcript/AI is unavailable, notes and bookmarks still work.
- No blocking playback while summaries are generated.

### P1 — Focus Trails
A user-controlled learning path:
- Beginner → intermediate → advanced.
- Add/reorder/remove videos.
- Mark progress and attach notes.
- Explain why each video is included.
- Clearly label automatically generated suggestions; never call them expert-reviewed unless they were reviewed.

First deliver a local, manually editable trail. AI recommendations can follow.

### P2 — Personal Knowledge Vault
- Private searchable library of saved videos, timestamps, notes, summaries, and trails.
- Local-first persistence.
- Export, deletion, and optional transparent sync.
- No cloud upload without explicit opt-in.

### P2 — Adaptive Stream
- Recommend quality based on connection stability, data saver, battery, screen size, and user preference.
- Respect manual quality lock.
- Avoid frequent quality oscillation; add hysteresis and clear user override.
- Test on constrained networks and document the policy.

### P3 — Pulse Rooms
Synchronized group viewing:
- Room link/code, host controls, shared queue, play/pause/seek synchronization.
- Reconnect and drift correction, host transfer, privacy/report/block controls.
- Requires a real backend/realtime service and threat model.
- Do not ship a fake room screen or claim synchronization without a working service.
- If no backend is available, document architecture and deliver a clearly labelled disabled prototype only if useful.

### Feature priority rule
Complete P0 foundations and a useful P1 local experience before attempting P2/P3 infrastructure. Keep core playback fully usable when AI or network services are unavailable.

---

## 5. Performance mandate — treat as a product feature

The app has been reported as heavy, with low FPS and slow entry. This is a priority, not optional polish.

Target device class includes mid-range Android phones, with the owner's Redmi Note 10S as a practical reference device when it is available for testing. Do not assume that a debug build's performance represents release behavior.

### Phase A: measure before optimizing
Record:
- Exact commit, build variant, device model, Android version, refresh rate, and test scenario.
- Cold-start time (force-stop then launch), warm-start time, time to first usable Home content.
- Frame timing/jank during Home scroll, tab switching, opening/collapsing player, and Shorts.
- CPU and memory/PSS after launch and after a representative browsing session.
- APK size and installed footprint.
- Network and image-loading behavior.
Use Android Studio Profiler, Perfetto, Macrobenchmark/FrameTimingMetric, `adb shell am force-stop`, `adb shell monkey` or a repeatable launch intent, `dumpsys gfxinfo`, and `dumpsys meminfo` where available. Record raw output or a concise measurement table. Do not invent results if tooling/device access is unavailable.

### Phase B: startup and first frame
- Audit Application initialization, dependency injection, singleton initialization, startup network calls, database opening, and eager extraction.
- Move nonessential work off the main thread.
- Defer expensive work until the relevant screen/feature is opened.
- Avoid blocking first composition on network, account refresh, image decode, or large database scans.
- Show a useful local shell/skeleton quickly; load content asynchronously.
- Avoid initializing AI, translation models, or large indexes at startup.
- Use baseline profiles/startup profiles only when supported and verified.
- Do not add arbitrary splash delays.

### Phase C: Compose and rendering
- Inspect recomposition counts and state ownership in Home, navigation, player, and Shorts.
- Hoist only necessary state; keep rapidly changing playback/progress state isolated from large screen trees.
- Use stable keys in lazy lists and stable models where appropriate.
- Avoid creating new lambdas/collections/formatters on every recomposition when they can be remembered or moved out.
- Avoid nested scroll/layout structures that measure large content repeatedly.
- Avoid unnecessary `graphicsLayer`, `drawWithContent`, clipping, blur, shadow, alpha layers, and offscreen compositing.
- Do not animate layout dimensions when a simple translation/scale is sufficient.
- Never run infinite decorative animations in idle screens.
- Keep video progress updates from triggering whole-page recomposition.
- Profile before adding `derivedStateOf`; use it only where it reduces observable updates.
- Use lazy rendering for long lists and avoid rendering off-screen thumbnails unnecessarily.

### Phase D: images, memory, and storage
- Audit Coil image sizes, thumbnail requests, cache policies, placeholder behavior, and duplicate requests.
- Request thumbnail dimensions appropriate to their rendered size; avoid decoding full-resolution images for small cards.
- Bound caches and avoid holding large bitmaps in screen state.
- Cancel obsolete image/network work when list items leave or requests change.
- Avoid retaining Activity/View/Context in long-lived objects.
- Audit database queries, indexes, pagination, and repeated mapping.
- Do not preload many videos or images speculatively on a low-memory device.
- Preserve downloads and playback caches; optimize without deleting user data.

### Phase E: dependencies and binary size
- Review dependency tree for duplicate/heavy dependencies and unused libraries.
- Do not remove Media3, NewPipeExtractor, Compose, translation, or other working capabilities without a measured, documented reason.
- Avoid adding a new large dependency for a small animation or utility.
- Inspect native ABI packaging and release shrinking. Do not break ARM 32/64-bit support.
- Compare debug and minified release behavior.
- Do not disable R8/resource shrinking simply to hide a release issue.

### Performance targets and reporting
Use these as goals, not fabricated claims:
- Fast first usable frame; aim for cold start under 2 seconds on the reference mid-range device where feasible, and report actual measurement.
- Smooth 60Hz interaction where hardware/content allows; target p95 frame time at or below 16.7ms on standard navigation/feed scenarios. If the device is thermally constrained or running at a lower refresh rate, report the actual refresh rate and frame budget.
- No recurring long frames during ordinary scrolling or dock transitions.
- No avoidable main-thread network, disk, or bitmap work.
- Stable memory during a 10-minute representative session; no unexplained monotonic growth.
- Reduce APK/install size only when measured and without feature regressions.

Every optimization must include before/after measurements and a regression check. Do not claim “60 FPS” from a successful build.

---

## 6. Reliability, launch stability, and security

There was a historical report of immediate exit after opening the app. Confirm current status and reproduce before changing code.

Required:
1. Install the current debug APK on emulator/device when possible.
2. Capture `adb logcat` from process start through any failure.
3. Identify the first causal fatal exception and stack trace.
4. Check manifest/application initialization, Compose startup, Media3 service, providers, permissions, dependency compatibility, and R8 as evidence indicates.
5. Fix one root cause at a time and add regression coverage.
6. Re-test cold launch, warm launch, Home, search, video open, background/resume, offline, and permission-denied states.

Security/privacy:
- No secrets in source, logs, or commits.
- Keep account tokens in platform-secure storage; never log them.
- No tracking SDKs or ad SDKs without explicit owner approval.
- AI processing that sends content off-device must be opt-in and explained.
- Keep export/deletion controls for private notes and history.
- Review GPL-3.0 and third-party data licences. Upstream notes describe SponsorBlock data as CC BY-NC-SA; do not assume commercial redistribution is permitted. Obtain appropriate legal review or make a separately reviewed distribution decision.
- A dependency scan is not proof that an app is virus-free. Report the exact scanners and scope.

---

## 7. Architecture and implementation rules

Current repository uses Kotlin, Jetpack Compose, AndroidX Media3, and NewPipeExtractor. Current package is `com.nbtube.app`. Verify current source rather than copying outdated upstream paths.

Important files already inspected in the current repository:
- `app/src/main/java/com/nbtube/app/NavBar.kt` — current bottom navigation/player morph; redesign target.
- `app/src/main/java/com/nbtube/app/Motion.kt` — shared motion vocabulary and press interactions.
- `app/src/main/java/com/nbtube/app/Screens.kt` — main screen surfaces.
- `app/src/main/java/com/nbtube/app/Theme.kt` — theme tokens and legacy theme choices.
- `app/build.gradle.kts` — dependencies, build types, SDK and ABI settings.

Treat this list as a starting point, not a complete architecture map. Inspect call sites and state flows before modifying any of these files.

Rules:
- Preserve MediaSession/ExoPlayer lifecycle and queue invariants.
- Preserve downloads, account sessions, playback state, captions, live streams, SponsorBlock, accessibility, localization, and adaptive layouts.
- Use the existing established resource structure for strings. If a string-validation script exists, run it after edits.
- Do not rename internal types solely for cosmetic cleanliness if that creates broad risk.
- Avoid broad refactors while fixing a specific performance or UI issue.
- Prefer small components with explicit state inputs.
- Avoid global mutable state unless required by existing architecture and correctly initialized.
- Keep UI work on main thread and I/O/extraction/indexing on appropriate background dispatchers.
- Use cancellation and lifecycle-aware collection for asynchronous work.
- No unbounded coroutine scopes or leaked jobs.
- Keep errors visible and recoverable; no silent fake success.

---

## 8. Required implementation sequence

Work in this order. Do not jump to cloud features while launch/performance/navigation are unstable.

### Sprint 0 — Audit and baseline
- Fetch latest `main`; inspect working tree and recent commits.
- Read `CHATGPT_HANDOFF.md`, `README.md`, `CLAUDE.md`, `docs/features.md`, build workflow, and current architecture.
- Map existing screens/features and identify any features that are missing or broken.
- Build and run unit tests; record current CI status.
- Measure startup, memory, and frame timing on device/emulator if available.
- Deliver a concise audit report before broad code changes.

### Sprint 1 — Performance and startup
- Fix confirmed startup blockers.
- Profile Home, image loading, Compose recomposition, player state, and tab navigation.
- Implement the highest-impact low-risk optimizations.
- Add repeatable performance measurement instructions/results.
- Re-run tests and verify no playback regressions.

### Sprint 2 — Original NBTUBE design system and navigation
- Establish tokens, typography, components, iconography, and screen layout rules.
- Redesign the NBTUBE Dock and player transition as specified in section 2.
- Redesign Home, Discover, Library, Profile/Settings, and Player in coherent stages.
- Preserve all existing functionality.
- Validate phone, RTL, accessibility, reduced motion, and Shorts toggle.

### Sprint 3 — Scene Search
- Implement transcript segment model and local index.
- Implement timestamped search UI and deep-link playback.
- Add tests for indexing, query matching, timestamps, deletion, and no-transcript states.

### Sprint 4 — Video Memory and Focus Trails
- Implement local bookmarks, timestamped notes, searchable saved moments.
- Add transcript-grounded chapters/summaries only where supported.
- Implement editable local learning trails and progress.
- Add export/delete behavior and tests.

### Sprint 5 — Adaptive Stream and advanced roadmap
- Implement quality recommendation with manual override and stability.
- Design backend/privacy architecture before Pulse Rooms or sync.
- Do not fake unsupported services.

### Sprint 6 — Release readiness
- Test debug and minified release variants.
- Verify startup, playback, navigation, downloads, account behavior, permissions, localization, and performance.
- Set up a secure release signing process only with owner-approved key handling.
- Create a release candidate artifact; do not publish a public release without explicit approval.

---

## 9. Definition of done

A task is complete only when:
- The actual UI and state/data flow work—not a static mock.
- Relevant tests pass; any failures are disclosed.
- The app builds for the intended variant.
- Existing functionality in touched areas is regression-tested.
- Performance changes have comparable before/after measurements.
- Accessibility, RTL, large text, reduced motion, and empty/error/offline states are considered.
- No secrets, unwanted trackers, or unexplained dependencies are introduced.
- The commit contains only related changes and has an accurate message.
- The progress report identifies files changed, commands run, results, and remaining work.

For a new feature, record:
- Status: planned / in progress / implemented / tested on device.
- Files and data model.
- UI states and failure cases.
- Tests and evidence.
- Known limitations.

Never mark a proposed feature as implemented because a button or screen exists.

---

## 10. OpenCode session protocol

At the start of every session:
1. Read this file first.
2. Inspect the latest repository state and branch head.
3. Check for concurrent commits before writing.
4. Choose one bounded task from the implementation sequence.
5. Explain the task and affected files briefly, then implement it.
6. Run the narrowest relevant checks, then broader tests/build when practical.
7. Commit only verified changes.
8. Continue to the next task unless blocked by missing credentials, device access, backend, or a decision only the owner can make.

At the end of each session report:
- What was inspected and the exact commit.
- What was implemented.
- Exact files changed.
- Commands/tests/builds run and their actual results.
- Device/emulator measurements if available.
- What remains and why.
- The next concrete task.

**Owner's priority:** Make NBTUBE look and feel like its own product, redesign the moving bottom dock, implement the promised differentiating features, and make the app substantially lighter and smoother. Do not spend the whole session polishing a static mockup.
