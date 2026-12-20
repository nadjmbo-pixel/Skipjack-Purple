# NBTUBE — Country Experience Implementation Reference

> FOR OPENCODE / CODING AGENTS: This is the authoritative implementation brief for GitHub Issue #3. Read this file completely before changing code. Then inspect the current repository and implement the feature in code. This document is a specification, not evidence that the feature is already implemented.

- Repository: https://github.com/nadjmbo-pixel/nbtube
- Issue: https://github.com/nadjmbo-pixel/nbtube/issues/3
- Package: com.nbtube.app
- Required feature branch: feature/country-experience
- Target: main

## Mission

Implement Country Experience in NBTUBE: let users choose the country/region used for supported YouTube discovery feeds (Explore / Trending / Browse), while keeping the app's interface language independent. The selected region must affect what the user browses where YouTube's request endpoints support it.

IMPORTANT DISTINCTION: This setting changes the regional context of content NBTUBE requests and displays to the user. It does NOT guarantee that YouTube will recommend the user's uploaded videos to viewers in that country. Do not claim otherwise.

## Mandatory first steps

1. Read the current handoff and relevant docs, especially performance and release-readiness notes.
2. Inspect the actual current source tree. Do not rely on stale paths or assumptions in this document.
3. Trace the existing YouTube / InnerTube request builder, Browse / Explore / Trending feed loaders, continuation-token handling, feed cache, Settings navigation, preferences storage, and localization conventions.
4. Identify exactly which endpoints accept region and language parameters. Confirm this from the implementation and safe request tests; do not invent unsupported API behavior.
5. Record a short implementation plan in the PR description before or alongside coding.

## Functional requirements

### Country preference

- Add a searchable country picker using ISO 3166-1 alpha-2 codes.
- Include an Automatic / Default option that restores the app's current default behavior.
- Persist the selected country locally and restore it after process/app restart.
- Keep country (gl) separate from language (hl). Changing country must not silently change the app UI language or caption language.
- Use the app's existing persistence approach where possible. Avoid adding a dependency for a simple preference.
- Do not change GPS, Android system region, Google account country, account settings, or require VPN/proxy use.
- Validate codes and handle unknown/unsupported countries gracefully.

### YouTube feed integration

- Thread the selected country into supported YouTube Browse / Explore / Trending requests using the correct request field/parameter (commonly gl where applicable).
- Keep hl sourced from the existing language setting/request context independently.
- Apply the setting consistently to first-page loads and refreshes.
- On country change, cancel/replace affected in-flight feed loads safely, invalidate only the affected regional discovery cache entries, and reload the relevant feed without corrupting unrelated account/library caches.
- Preserve continuation-token semantics. Never reuse a continuation token across incompatible country/language contexts unless the endpoint explicitly supports it.
- If a feed or endpoint does not support regional filtering, keep its existing behavior and document that limitation in code/docs/UI.
- Do not regress playback, stream extraction, downloads, subscriptions, history, sign-in, Shorts, or offline behavior.

### Settings UI

- Add a Country Experience entry under the most appropriate existing Settings category (prefer Your Feed if it fits the current architecture).
- Show the active country and an Automatic / Default choice.
- Provide a searchable, accessible country list with a clear selected state.
- Match the existing NBTUBE Midnight design system and Compose patterns.
- Keep UI lightweight: no heavy flags library, no unnecessary animations, no main-thread disk/network work.
- Explain concisely that this changes regional browsing content only where supported.

### Creator Audience Guide

Add a separate informational section (not a fake targeting control) with practical guidance:
- Publish in the audience's language.
- Localize titles/descriptions and add translated subtitles when appropriate.
- Consider audience time zones when scheduling.
- Study audience interests and retention/engagement.
- Make clear that the country picker does not control YouTube's recommendation distribution for creator uploads.

## Guest mode and privacy

- Country preference is a local app preference and may remain available in Guest Mode unless the existing architecture has a compelling reason otherwise.
- Do not transmit extra personal data or collect location.
- Do not add analytics, tracking, account permissions, or remote configuration for this feature.

## Localization

- Add correct strings for English and Arabic at minimum.
- Update all other currently supported locale resource files according to the repository's established translation policy; do not leave resource build failures or duplicate/missing keys.
- Keep translations concise and natural. Preserve RTL layout.

## Tests and verification

Add or update tests for:
- Valid/invalid country code handling.
- Automatic/default mode.
- Persistence and restoration.
- Independent gl and hl values.
- Request construction for every supported regional feed endpoint.
- Country change refresh/cancellation and scoped cache invalidation.
- Continuation tokens not leaking across incompatible region contexts.
- Guest Mode behavior.
- Existing feed parsing/pagination regression coverage.

Run the repository's actual checks, including:
- bash scripts/check-strings.sh
- ./gradlew testDebugUnitTest --console=plain
- ./gradlew assembleDebug --console=plain
- ./gradlew assembleRelease --console=plain

If a command cannot run, state why and do not report it as passing. Fix failures introduced by your changes.

## Git workflow and safety

- Create/use branch feature/country-experience from the latest main.
- Do not commit implementation changes directly to main.
- Keep changes focused and commit in logical units.
- Do not overwrite or remove existing functionality to make the feature easier.
- Do not change package ID, app identity, theme, navigation architecture, or unrelated features.
- Open a PR targeting main, link Issue #3, and include changed files, endpoint support/limitations, test results, and screenshots if available.
- Do not merge the PR unless explicitly asked.

## Definition of done

The feature is done only when the country choice is persisted, is demonstrably passed into supported regional discovery requests, causes correct feed refresh/cache behavior, has tests and localization, and the required builds/checks have actually passed. A settings-only UI or a document-only change is not implementation.

## OpenCode completion report

At the end, report:
1. Branch and PR URL.
2. Files changed.
3. Actual user-visible behavior.
4. Which requests receive the country code and how gl stays independent of hl.
5. Unsupported endpoints and limitations.
6. Test/build commands and their real results.
7. Any remaining work.

Do not stop after reading this brief. Inspect, implement, test, and open the PR.
