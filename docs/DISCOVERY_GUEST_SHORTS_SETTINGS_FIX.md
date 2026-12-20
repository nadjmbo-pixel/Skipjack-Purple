# NBTUBE — Discovery, Guest Playback, Country and Settings Fix

> Mandatory implementation task for OpenCode. Read this file together with `OPENCODE_MASTER_BRIEF.md`, `CLAUDE.md`, and the existing Country Experience reference before changing code.

## User-reported defects

1. After signing in, Home continues showing mostly Arabic videos/channels from the user's existing followed/subscribed ecosystem, even after choosing another country.
2. Home sometimes shows a sign-in/search empty prompt instead of recommended videos.
3. Shorts refuses to load/play until the user signs in. Shorts discovery and playback must work in Guest Mode.
4. The Settings interface still looks like the old inherited project/settings design. Redesign it as a clearly original NBTUBE screen, consistent with the current dark monochrome identity.

## First: inspect, do not guess

- Work on this branch: `fix/discovery-guest-shorts-settings`.
- Inspect current code and history before editing. Country Experience already exists on the parent branch; do not reimplement or discard it.
- Trace `homeDiscoveryAllowed`, all Home composables/empty states, `GuestMode`, account session/cookie handling, `InnerTube.home`, `InnerTube.shorts`, Shorts seed/sequence loading, and every sign-in guard around feed loading and playback.
- The current Country branch contains `homeDiscoveryAllowed(signedIn, guestMode) = signedIn && !guestMode` in `Feeds.kt`. Determine every call site and whether it incorrectly blocks anonymous discovery. Do not merely change this helper without auditing account-only actions.
- Trace which request path supplies Home recommendations when signed in versus signed out. Identify whether the Arabic results come from account personalization/subscriptions, an account feed endpoint, stale cache, language parameter, or a parser fallback. Record the evidence in the PR.
- Do not use the UI language as a substitute for country. Keep `hl` (interface/parser language) separate from `gl` (discovery country).

## P0 — Home must always discover videos

- Home discovery must load useful public recommendations without requiring sign-in. Guest users should see real videos, not a sign-in wall.
- Signed-in users should also get a populated Home. A sign-in failure/expired cookie must fall back gracefully to public discovery rather than leave an empty screen.
- Keep account-only functions protected: subscriptions, history, likes, comments, account playlists, notifications and account mutations still require authentication where YouTube requires it.
- Separate public discovery from account data. Never present an account-only failure as an empty Home feed.
- When a chosen country is set, pass its country code into every supported public discovery request. Ensure the signed-in discovery path does not silently ignore the chosen country.
- Add an explicit discovery mode if technically needed: e.g. “For you” (account-personalized) and “Explore [country]” (public regional discovery). The regional mode must be available while signed in and must not require signing out. Clearly label any mode that remains personalized by YouTube.
- Country changes must cancel in-flight Home requests, invalidate only country-dependent discovery cache/tokens and reload Home. Never reuse continuation tokens across country/language contexts.
- Do not promise that this changes the country of the user's Google account or the recommendations for their uploaded videos.

## P0 — Country preference must actually shape discovery

- Audit the request builder and the exact endpoints used by Home, Explore/Search discovery and Shorts.
- Confirm `gl=<selected ISO country>` is sent in the supported request context; keep `hl` independent.
- For signed-in requests, inspect the account request builder's regional flag and all call sites. Do not let authentication automatically force the old default country.
- Explain endpoint limitations honestly in UI/docs.
- Persist selection across app restarts and refresh affected discovery screens immediately.
- Add regression tests for signed-in and guest request construction, country switching, stale continuations, and fallback behavior.

## P0 — Shorts works without an account

- A guest must be able to open the Shorts tab, fetch a public Shorts sequence, load video streams and play/swipe through videos without signing in.
- Separate discovery/playback from account actions. Guests can watch and swipe; actions such as like, subscribe, comment or save to account must show a focused sign-in prompt only when the user invokes that action.
- Audit Shorts seed selection, `InnerTube.shorts`, reel continuation, stream extraction, player creation, `ShortsBank`, and all `Account.signedIn` checks.
- If the signed-in feed fails (expired session/403/empty response), retry using the anonymous public seed/sequence where supported.
- Do not require account state for video extraction/playback. Do not silently swallow errors.
- Preserve country context in Shorts requests and invalidate the bank/continuations when country changes.
- Ensure disabling Shorts still stops its work and hides the tab as designed.

## P1 — Redesign Settings as NBTUBE, not legacy UI

Create a coherent original Settings experience. Do not only recolor old components or change the title.

### Visual direction
- Near-black background, graphite/charcoal surfaces, off-white primary text, muted grey secondary text, restrained sky-blue accent.
- No purple/violet legacy palette, no YouTube red, no copied upstream settings layout.
- Clear typography hierarchy, consistent spacing, restrained corner radii, accessible contrast and 48dp touch targets.
- Use lightweight Compose transitions only; avoid blur, heavy shadows, large animated surfaces or expensive recomposition.
- Maintain RTL, localization, font scaling, TalkBack and reduced-motion behavior.

### Information architecture
- A clean Settings landing page with a compact profile/account summary and searchable settings.
- Group settings into: Account & privacy; Playback; Discovery & country; Shorts; Appearance & language; Downloads & storage; Notifications; Accessibility; Diagnostics & about.
- Move the country picker into a clearly named Discovery & country section. Show selected country, Automatic option, searchable localized country list, selected state and a short explanation of what `gl` changes.
- Keep app language separate from discovery country.
- Preserve every existing setting and action; do not remove working functionality to simplify the redesign.
- Remove legacy visual motifs and inconsistent component styles. Use shared NBTUBE design tokens.

## Tests and verification required

Add/update tests covering at least:
- Guest Home loads public videos.
- Signed-in Home loads recommendations; expired/invalid account session falls back to public discovery.
- Country selection affects both signed-in and guest regional discovery requests where supported.
- Account-only actions remain gated while playback/discovery is not.
- Guest Shorts loads a sequence and can reach stream playback without account cookies.
- Shorts account actions prompt sign-in rather than blocking the feed.
- Country change resets regional continuation tokens and Shorts bank.
- Settings country selection persists and app language remains unchanged.
- Existing account, subscriptions, playback, download and settings tests remain green.

Run the project's required checks and builds (inspect Gradle/CI instructions first). At minimum run unit tests and assembleDebug; run the configured release build if CI expects it. Do not claim a test passed unless its command completed successfully. Inspect GitHub Actions after pushing.

## Delivery protocol

1. Implement in small commits on this branch. Preserve existing features and user data.
2. Update `CHANGELOG.md` and this document with what was actually changed.
3. Update README status only after implementation/tests/build results are verified.
4. Open a Pull Request into `main` with root-cause analysis, changed files, tests and remaining limitations.
5. Do not merge, publish a release, sign, install or flash automatically.
6. Final report must separate: implemented, tested, CI result, not tested on physical device, and remaining work. Include the APK artifact link only if a successful workflow actually produced it.
