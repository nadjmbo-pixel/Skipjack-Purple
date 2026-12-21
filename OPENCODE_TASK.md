# NBtube — OpenCode implementation task

> Internal development brief for the coding agent. This file is not the public project description. Keep the public README unchanged.

## Reported problems

1. **Selected-country videos are empty or do not visibly change.** After choosing a country, its video/feed list may be blank, remain stale, or look identical to the previous country.
2. **Recommendations are generic and repetitive.** The same low-relevance recommendations (often music and low-value short clips) appear for different users and do not meaningfully respond to the selected country.
3. **Video/discovery surfaces may ignore the selected country.** Audit the Home feed, Explore/search fallback, Shorts discovery, category-chip feeds, and any related/recommended-video list that is genuinely region-sensitive.
4. **Account/profile screen is empty.** Opening the account/profile area displays no useful content.

These are broken or unfinished behaviors, not requests for decorative placeholder screens.

## Required work

### 1. Repair country-specific discovery end to end

- Trace the complete country-selection flow: Settings UI → persisted ISO country code → CountryPreference.revision/listener → request context → feed source → response parsing → UI state → list rendering.
- The current code already has `LibraryData.onCountryChanged()` and a `CountryPreference` listener in the app shell. Do not assume this listener is missing: verify it is registered for the active LibraryData instance and prove that the selected code reaches every intended discovery request.
- Verify the exact `gl` value in the serialized request body for at least two different countries (for example DZ and JP), while keeping `hl` independent from the country.
- Audit every discovery surface that is supposed to be regional: Home/Explore, search, Shorts seed and continuation, category chips, and related-video recommendations where supported by the existing API. Do not change playback-stream, account, subscription, history, or other non-discovery requests just to force a region.
- Country changes must cancel in-flight requests, clear old-country videos/chips/continuation tokens and relevant cache entries, reset scroll to the first item, and fetch a fresh first page. No old-country response may land after the switch.
- Continuation tokens and caches must be keyed to the exact country + language + discovery-mode context. Never send a token from one country under another.
- Add instrumentation/logging in debug builds (without cookies, credentials, or personal data) so a tester can confirm the effective country, source, fallback path, result count, and request generation.

### 2. Replace the one-size-fits-all recommendation fallback

- Inspect the current public Home behavior and the fixed `EXPLORE_FALLBACK_QUERY = "trending"` path. The logged-out `FEwhat_to_watch` response may contain no videos, which currently funnels users into the same broad generic search query. This is a likely reason Explore can look nearly identical for everyone; verify with tests/logs before declaring it the only root cause.
- Do not present a generic search for “trending” as a personalized recommendation system or as a verified country trending feed.
- Prefer a verified regional discovery source already supported by YouTube/InnerTube. If no reliable country-trending endpoint is available, keep the fallback honest and build a better regional discovery strategy from supported search requests; do not invent endpoints, browse IDs, response fields, or claim that `gl` guarantees local ranking.
- For signed-in users, make the distinction between account-personalized **For you** and public regional **Explore** clear. Verify that For you actually uses the authenticated session and that switching modes resets the correct feed and cache. Do not silently force all users into the same anonymous feed when a valid personalized source is available.
- For guest users, use only signals already stored locally and permitted by the app (such as recent watch/search interests) if a real, transparent local-interest ranking can be implemented. Keep guest browsing functional; do not require sign-in.
- If personalization signals are unavailable, use a region-aware and diverse public discovery fallback based on verified sources, not a fabricated feed. Explain limitations in the UI.
- Improve relevance and diversity: deduplicate videos, avoid repeatedly returning the same first page, down-rank or exclude dismissed videos/channels, and avoid overloading the feed with music/Shorts when better relevant content exists. Do not silently impose a hard ban on a category; provide clear user controls/preferences if topic exclusions are added.
- Do not add hard-coded sample videos, fake trending lists, fake popularity metrics, or arbitrary video IDs. Empty/error states are preferable to fabricated recommendations.

### 3. Repair video-page recommendations

- Identify exactly which screen/list the app uses for “related videos” or “up next” and trace its real upstream request.
- Where the upstream supports regional context, pass the selected country and bind continuation tokens to that country. Where it does not, document the limitation rather than pretending the country setting controls it.
- Preserve playback and the current video while refreshing only the recommendation list; do not restart playback or mutate stream URLs.
- Ensure recommendations refresh when the selected country changes and when the current video changes, without duplicate requests or stale results.

### 4. Complete the account/profile screen

- Inspect the existing account/profile navigation destination and determine why it renders empty.
- Implement the screen using the project's actual data and current authentication/guest model.
- Support guest users without forcing account creation. Show only actions and information that genuinely exist.
- If signed-in account data is supported, display it with loading, empty, and error states.
- Do not invent a backend, account system, or user data.

## Engineering requirements

1. Inspect the project structure, navigation, screens, view models/state holders, repositories, network/API clients, Gradle configuration, and tests before editing.
2. Identify and fix root causes; avoid superficial UI-only changes and broad rewrites.
3. Preserve all working features, especially video playback, country selection, guest browsing, VPN/Proxy compatibility, and existing learning/library features.
4. Do not invent endpoints, API response fields, credentials, or capabilities. Verify assumptions against the code and available documentation.
5. Add/update tests for country changes/feed loading, country-specific request context, stale response cancellation, cache/token isolation, recommendation relevance/diversity, account guest/signed-in states where applicable, and Home/related-video loading/error/empty states.
6. Handle network failures, malformed responses, cancellation, and offline mode gracefully.
7. Keep the existing NBtube visual identity and architecture consistent.
8. Do not change application ID, package name, release APK naming, signing configuration, or unrelated build/release workflows unless a verified fix requires it.
9. Do not mark a feature complete based only on compilation. Report which behaviors are covered by automated tests and which still need real-device/network verification.


### 5. Make the entire app feel smooth and responsive

Treat smoothness as a core product requirement, not as a cosmetic afterthought. Profile first, identify measurable bottlenecks, then fix their root causes.

- Audit cold start, warm start, Home/Explore entry, tab switching, country switching, search, opening a video, returning from playback, scrolling long feeds, and loading more pages.
- Keep network, parsing, database/file access, image processing, and other expensive work off the main thread. Check for accidental blocking calls and synchronous work during Compose rendering or navigation.
- Prevent duplicate requests and request storms. Use structured coroutine scopes, cancellation, request deduplication, and lifecycle-aware collection. A screen leaving composition must not keep unnecessary work alive.
- Make scrolling stable: use stable item keys, avoid rebuilding large lists, avoid unnecessary state writes/recompositions, preserve scroll position when appropriate, and append pages without resetting the list.
- Load thumbnails efficiently with the existing image-loading stack: correct sizing, caching, placeholders, failure fallbacks, and cancellation of obsolete image requests. Avoid decoding large images at feed-thumbnail size.
- Make pagination predictable: prefetch before the user reaches the end, prevent duplicate page loads, deduplicate appended items, and expose retry when a page fails.
- Country changes should feel immediate: show a clear lightweight loading state, cancel old requests, and never freeze the UI while the new feed loads.
- Keep video playback smooth while recommendations refresh in the background. Feed refreshes must not recreate the player, interrupt audio/video, or cause avoidable buffering.
- Use lightweight, purposeful transitions only. Avoid heavy blur, oversized shadows, continuous animations, or expensive effects on scrolling surfaces. Respect system animation/reduced-motion preferences where practical.
- Audit memory and lifecycle behavior: dispose listeners, cancel jobs, avoid retaining Activity/Context or old video lists, and prevent image/player leaks. Watch for memory spikes when rapidly switching tabs or videos.
- Test on a real mid-range/older Android device as well as emulator/CI when available. Do not claim real-device validation unless it was actually performed.

**Performance verification**
- Capture a baseline before changes and compare after changes for startup, navigation, feed scroll, and video opening where tooling permits.
- Use Android Studio Profiler / Perfetto / Macrobenchmark or existing project tooling if already configured. Do not add a large benchmarking framework unless justified.
- Check frame jank, main-thread stalls, repeated network calls, memory growth, and crash/ANR logs. Report concrete measurements where available; otherwise state exactly what could not be measured.
- Add regression tests for duplicate pagination, cancellation on navigation/country switch, and stable feed state. Keep all existing tests passing.

## Acceptance checklist

- [ ] Selecting another country produces a new request with that exact `gl` value on every supported regional discovery surface.
- [ ] Selecting another country clears the old feed, chips, cache, and continuation tokens; old responses cannot overwrite the new feed.
- [ ] Home and Explore clearly distinguish public regional discovery from account-personalized For you.
- [ ] The generic fixed “trending” query is no longer misrepresented as country-specific or personalized recommendations.
- [ ] Different countries can produce different results when the upstream source supports regional results; any upstream limitation is explicit and evidenced.
- [ ] Signed-in For you uses the real authenticated source when available; guest users can still browse without forced registration.
- [ ] Recommendations are deduplicated, refreshed, diverse, and respect existing dismissed-video/channel feedback.
- [ ] Video/related recommendations refresh on country change where the upstream supports it, without interrupting playback.
- [ ] The account/profile destination is no longer an unexplained blank screen.
- [ ] Home and related-video feeds have working loading, retry, and empty/error states.
- [ ] No fake content is presented as live recommendations.
- [ ] Existing playback, country preference, guest mode, VPN/Proxy behavior, and other working features remain intact.
- [ ] Relevant tests pass and a debug APK build succeeds.
- [ ] Startup, navigation, scrolling, pagination, and country switching are profiled where tooling permits; no avoidable main-thread blocking or duplicate requests remain.
- [ ] Playback continues uninterrupted while recommendation/feed updates run.
- [ ] Lifecycle cleanup and memory behavior are checked; no obvious listener/job/player leaks remain.
- [ ] Any real-device performance claims are backed by an actual device test.

## Required completion report

When finished, report:
- Root cause of each reported issue, with exact file/function references.
- Whether the fixed `trending` fallback was responsible for generic results, and evidence from tests/logs.
- Exact files changed and what changed in each.
- Which discovery surfaces truly support regional targeting and which do not.
- Tests executed and their results.
- Build command and whether APK generation succeeded.
- What still requires real-device/network testing.

**Important:** Read this file and the project source before implementation. Do not edit the public README to store these instructions.