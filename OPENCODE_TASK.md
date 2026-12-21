# NBtube — OpenCode implementation task

> Internal development brief for the coding agent. This file is not the public project description. Keep the public README unchanged.

## Reported problems

1. **Selected-country videos are empty.** After choosing a country, its video/feed list is blank or never appears.
2. **Account/profile screen is empty.** Opening the account/profile area displays no useful content.
3. **Home recommendations are missing.** The main screen does not show recommended videos/content.

These are broken or unfinished behaviors, not requests for decorative placeholder screens.

## Required work

### 1. Repair country-specific video feeds

- Trace the complete country-selection flow: UI selection → persisted preference → feed request/source query → response parsing → UI state → list rendering.
- Find the actual cause: inspect country/region code mapping, request parameters, repository/data-source logic, pagination, caching, coroutine lifecycle, error handling, and UI state collection.
- Make changing the country trigger a fresh load for that country and update the visible list.
- Distinguish loading, successful results, legitimate empty results, and errors. Never leave the screen silently blank.
- Prevent stale results from the previously selected country appearing as results for the new country.
- If a regional feed is not supported by the current source, use only a verified fallback or clearly report the limitation. Do not fabricate videos.

### 2. Complete the account/profile screen

- Inspect the existing account/profile navigation destination and determine why it renders empty.
- Implement the screen using the project's actual data and current authentication/guest model.
- Support guest users without forcing account creation. Show only actions and information that genuinely exist.
- If signed-in account data is supported, display it with loading, empty, and error states.
- Do not invent a backend, account system, or user data.

### 3. Restore home recommendations

- Trace the home feed from its data source through repository/view-model/state to the UI.
- Load and render real recommendations using the existing supported upstream/API/data-source implementation.
- Provide loading, retry/error, and legitimate empty states.
- Refresh appropriately without duplicate requests or broken scrolling.
- Support guest browsing if the current source allows it; do not impose sign-in without a real technical requirement.
- Never use hard-coded demo videos or fake cards as live recommendations.

## Engineering requirements

1. Inspect the project structure, navigation, screens, view models, repositories, network/API clients, Gradle configuration, and tests before editing.
2. Identify and fix root causes; avoid superficial UI-only changes and broad rewrites.
3. Preserve all working features, especially video playback, country selection, guest browsing, VPN/Proxy compatibility, and existing learning/library features.
4. Do not invent endpoints, API response fields, credentials, or capabilities. Verify assumptions against the code and available documentation.
5. Add/update tests for country changes/feed loading, account guest/signed-in states where applicable, and home recommendation loading/error/empty states.
6. Handle network failures, malformed responses, cancellation, and offline mode gracefully.
7. Keep the existing NBtube visual identity and architecture consistent.
8. Do not change application ID, package name, release APK naming, signing configuration, or unrelated build/release workflows unless a verified fix requires it.

## Acceptance checklist

- [ ] Selecting another country loads that country's content, or shows a clear honest empty/error state.
- [ ] Switching countries does not display stale results.
- [ ] The account/profile destination is no longer an unexplained blank screen.
- [ ] Guest users see a useful account state and can browse without forced registration.
- [ ] The home screen displays real recommendations when the configured source returns them.
- [ ] Home feed has working loading, retry, and empty/error states.
- [ ] No fake content is presented as live recommendations.
- [ ] Existing playback, country preference, guest mode, VPN/Proxy behavior, and other working features remain intact.
- [ ] Relevant tests pass and a debug APK build succeeds.

## Required completion report

When finished, report:
- Root cause of each reported issue.
- Exact files changed and what changed in each.
- Any remaining upstream/API limitation, supported by evidence.
- Tests executed and their results.
- Build command and whether APK generation succeeded.

**Important:** Read this file and the project source before implementation. Do not edit the public README to store these instructions.