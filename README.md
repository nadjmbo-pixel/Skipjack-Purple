# NBtube — OpenCode implementation brief: incomplete discovery and account screens

> **Priority:** High — fix the existing implementation, not just the UI. This brief records the currently reported bugs and the acceptance criteria for the coding agent.

## Reported problems

1. **Selected-country videos are empty.** After choosing a country, its video/feed list is blank or never appears. The country selection may be saved, but the corresponding content is not loaded or rendered.
2. **Account/profile screen is empty.** Opening the account/profile area displays no useful content.
3. **Home screen recommendations are missing.** The main screen does not show recommended videos/content.

These are unfinished/broken behaviors, not requests to add decorative placeholder screens.

## Required work

### 1. Repair country-specific video feeds

- Trace the complete country-selection flow: UI selection → persisted country/preference → feed request or source query → response parsing → UI state → list rendering.
- Identify why the selected country's feed is empty. Check country/region code mapping, request parameters, repository/data-source logic, pagination, caching, coroutine lifecycle, error handling, and Compose/UI state collection as applicable to the existing architecture.
- Make changing the country trigger a fresh load for that country and update the visible list.
- Ensure loading, successful results, empty results, and errors have distinct UI states. Do not leave the screen permanently blank or silently swallow errors.
- Avoid stale results from the previously selected country appearing as if they belong to the new country.
- If a country/source does not provide a dedicated regional feed, use a clearly defined supported fallback or explain that no results are available; do not fabricate videos or claim the country filter worked when it did not.
- Preserve the selected country across app restarts if the current product design intends this preference to persist.

### 2. Complete the account/profile screen

- Inspect the existing account/profile navigation destination and determine why it renders empty.
- Implement the screen using the project's actual available data and current authentication/guest model.
- Support guest users without forcing account creation: show a useful guest state and the actions/features genuinely available to guests.
- If signed-in account data exists, load and display it with proper loading, empty, and error states.
- Make all visible actions functional and consistent with the app's current navigation. Do not invent a backend, account system, or user data that the project does not have.

### 3. Restore home recommendations

- Trace the home feed from its data source through repository/view-model/state to the UI.
- Load and render recommended videos on the home screen using the existing supported upstream/API/data-source implementation.
- Provide loading, retry/error, and legitimate empty states.
- Refresh recommendations when appropriate (for example, on initial entry or user refresh) without creating duplicate requests or breaking scrolling.
- Make sure recommendations work in guest mode if the existing content source supports guest browsing; do not require sign-in unless the underlying service truly requires it.
- Do not use hard-coded demo videos or fake recommendation cards as a substitute for real working data.

## Engineering instructions

1. **Inspect before editing.** Read the project structure, README, Gradle configuration, navigation, relevant screens, view models, repositories, network/API clients, and existing tests. Identify the actual upstream behavior and the root cause of each bug.
2. Follow the existing architecture, naming, Kotlin style, UI components, and dependency versions. Avoid broad rewrites.
3. Preserve all currently working features, including video playback, country selection, guest browsing, proxy/VPN compatibility, and existing learning/library features. Do not remove features to make the build pass.
4. Do not invent endpoints, API response fields, credentials, or capabilities. Verify any upstream/API assumptions against the code and available documentation.
5. Add or update tests for country changes/feed loading, account guest/signed-in states where applicable, and home recommendation loading/error/empty states.
6. Handle network failures, unavailable regional feeds, malformed responses, cancellation, and offline mode gracefully. Never silently convert an error into a permanent blank screen.
7. Keep accessibility, responsive layouts, and the NBtube Midnight visual identity consistent with the rest of the app.
8. Do not change the application ID, package name, release naming, signing configuration, or unrelated build/release workflows unless a verified fix requires it.

## Acceptance checklist

- [ ] Selecting a different country loads and displays content for that country, or a clear honest empty/error state.
- [ ] Switching countries does not keep showing stale results from the previous country.
- [ ] The account/profile destination is no longer an unexplained blank screen.
- [ ] Guest users see a useful account state and can continue browsing without forced registration.
- [ ] The home screen displays real recommendations when the configured source returns them.
- [ ] Home feed has working loading, retry, and empty/error states.
- [ ] No fake or hard-coded content is presented as live recommendations.
- [ ] Existing playback, country preference, guest mode, proxy/VPN behavior, and other working features remain intact.
- [ ] Relevant tests pass and a debug build completes successfully.

## Required completion report

When finished, report:
- The root cause found for each of the three issues.
- The exact files changed and what changed in each.
- Any upstream/API limitation that remains, with evidence from the code.
- Tests executed and their results.
- Build command and whether the APK build succeeded.

**Important:** Do not merely redesign these screens or mark the tasks complete. Trace the real data flow, fix the underlying causes, test the behavior, and preserve existing functionality.
