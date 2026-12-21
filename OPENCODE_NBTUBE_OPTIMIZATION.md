# NBtube — UI Cleanup, Settings Access, Performance & Play Protect

**For:** OpenCode coding agent  
**Repository:** https://github.com/nadjmbo-pixel/nbtube  
**Priority:** Implement carefully and preserve all existing working features.

## Mission

Inspect the existing Android project and implement the tasks below in the current codebase. Do not rebuild the app from scratch, replace its architecture without evidence, or remove features to make the app appear lighter.

Before editing, inspect the project structure, current branch, navigation architecture, Home screen, Settings screen, account/sign-in flow, feed implementation, Gradle configuration, and GitHub Actions workflows. Read this file fully and make a short implementation plan.

## 1. Remove the Home-screen CTA

The supplied screenshot marks a blue button/card labelled **“Explore all NBtube features”** near the bottom of the Home feed, above the bottom navigation bar.

- Find the exact composable/view/component that renders this CTA.
- Remove this CTA from the Home screen completely.
- Remove only its now-unused UI code, imports, and state where safe.
- Do **not** remove the features it links to, their screens, navigation destinations, or settings.
- Do not remove other Home feed cards, regional discovery, recommendations, or bottom navigation.
- Check that feed content is not obscured and scrolling/layout remain correct.

## 2. Add direct Settings access for everyone

Current problem: tapping the profile/account icon sends a guest user to sign-in. The user then has to go back to find Settings.

Implement a separate, clearly visible **gear icon / Settings action** in the main app top bar, near the profile icon.

Requirements:
- It must open the existing Settings screen directly.
- It must work for signed-out guests and signed-in users.
- It must not require authentication and must not redirect through the sign-in flow.
- Keep the existing profile/account action and sign-in behavior unchanged.
- Reuse the existing Settings destination, ViewModel/state, and navigation route. Do not create duplicate settings screens or settings storage.
- Give the icon an accessibility/content description such as “Settings”.
- Ensure the action is visible and usable on narrow screens and respects existing visual styling.
- Add or update navigation/UI tests if the project has suitable test infrastructure.

## 3. Make NBtube lighter, faster, and smoother

The user reports that the app feels heavy and slow. Diagnose first, then optimize the actual bottlenecks. Do not make speculative rewrites.

### Inspect and improve
- Cold start and warm start; time until the first useful Home content appears.
- Home feed loading, pagination, refresh, retries, and duplicate network requests.
- Compose recomposition: stable parameters, state ownership, lifecycle-aware collection, and lazy-list keys/content types where appropriate.
- Scrolling and frame performance; avoid expensive work during composition and scrolling.
- Image loading: correctly sized thumbnails, downsampling, caching, placeholders, and avoiding repeated decoding/downloads.
- Coroutine scopes and cancellation: cancel obsolete work, avoid duplicate jobs, and do not block the main thread.
- Disk/database/preferences access: move blocking I/O off the main thread and use sensible caching.
- Background work and polling: avoid unnecessary wakeups and repeated work while preserving required behavior.
- Memory: avoid retaining Activities/Views/bitmaps unnecessarily, release player resources when appropriate, and investigate leaks.
- APK/dependency footprint: remove only dependencies and resources proven unused.

### Preserve all existing functionality
Do not remove or break video playback and player controls; Subscriptions, Shorts, Search, Library, and account functionality; regional/country discovery and country-specific results; recommendations and Home feed content; captions/subtitles, SponsorBlock, ML Kit, and existing learning/library tools; settings, preferences, navigation, or any other working NBtube feature.

Do not reduce video quality or disable useful functionality simply to improve a benchmark. Keep network behavior correct and handle loading, empty, offline, and error states.

### Verify performance
- Prefer release builds for performance evaluation; debug builds are not representative.
- Run available unit tests, UI tests, lint, and release build.
- Compare before/after measurements when the environment permits: startup, feed first-content time, scrolling/frame behavior, memory, and APK size.
- Do not invent benchmark results. Clearly report metrics that could not be measured.

## 4. Google Play Protect: fix trust and release quality, never bypass security

The supplied screenshot says **“App scan recommended”** and **“Play Protect hasn’t seen this app before”**. This message alone does not establish that the app is malicious; it indicates Google has not previously seen this app and recommends scanning it.

Repository inspection previously found:
- The workflow at .github/workflows/publish-apk.yml runs ./gradlew assembleDebug.
- It renames app-debug.apk to nbtube.apk.
- The workflow describes the artifact as a test/debug build, not a production-signed release.
- app/build.gradle.kts configures release signing with the debug signing config.

Correct the release process safely:
1. Inspect the current application ID, signing configuration, build types, versioning, and all release workflows.
2. Do not use the debug signing key for production releases.
3. Configure proper release signing using a dedicated keystore and GitHub Actions encrypted secrets. Never commit keystores, passwords, private keys, or signing credentials to the repository.
4. If signing secrets are not configured, fail safely or publish a clearly labelled unsigned/test artifact; do not silently produce a debug-signed APK labelled as production.
5. Build the intended release variant and verify its signature using Android build tools, for example apksigner verify --verbose --print-certs.
6. Keep package/application identity stable. Do not change the package ID to evade reputation checks.
7. Keep the APK artifact name nbtube.apk where appropriate, and clearly distinguish test builds from production releases.
8. Document the required repository secrets and safe release setup in the README or release documentation. Never print secret values.
9. Do not disable, suppress, patch, bypass, or advise users to bypass Google Play Protect. Do not modify Android security settings or hide app behavior.
10. Explain honestly that a correctly signed APK may still receive an unfamiliar-app scan prompt when distributed outside Google Play. For the strongest distribution trust, prepare the app for Google Play Console review and Play App Signing, subject to Google's policies.

## 5. Engineering constraints

- Preserve the existing package/application ID, app identity, branding, theme, colors, and working UX.
- Do not change unrelated features or perform broad refactors.
- Do not delete source files merely because they look unused; verify references first.
- Do not commit generated build output, local SDK paths, credentials, or secrets.
- Keep changes small, reviewable, and logically grouped.
- Follow the project's existing Kotlin/Compose and Gradle conventions.
- If an intended change cannot safely be completed, explain why and leave the working code intact.

## 6. Required final verification and report

After implementation:
- Run relevant tests and lint checks.
- Run the appropriate release build.
- Verify the APK signature if a release keystore is configured.
- Inspect the final diff for accidental feature removals, package ID changes, and secrets.
- Confirm the Home CTA is gone.
- Confirm Settings opens directly for a guest without sign-in.
- Summarize performance changes and include only measured before/after values.
- Report build/test outcomes, APK path/name, signing status, and any setup still required.
- List changed files and explain each change briefly.

**Completion criteria:** the unwanted Home CTA is removed; Settings is directly accessible to guests; measurable performance improvements are made where bottlenecks are found; and APK signing/distribution is handled securely without disabling Play Protect.