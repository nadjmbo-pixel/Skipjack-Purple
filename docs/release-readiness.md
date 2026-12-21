# NBTUBE release readiness (2026-12-21)

## Verified by CI (GitHub Actions, Linux runner)

- `./scripts/check-strings.sh`: every localized `strings*.xml` has the same keys/placeholders as
  `values/`, including Vault, Trails, Adaptive Stream and NBTUBE UI additions.
- `./gradlew testDebugUnitTest --console=plain`: JVM unit tests for Adaptive Stream policy,
  Scene Search timestamp/FTS helpers, Video Memory, Focus Trails, Knowledge Vault and existing
  parser/selection logic.
- `./gradlew assembleDebug --console=plain`: debug APK with `applicationId com.nbtube.app`.
- `./gradlew assembleRelease --console=plain`: minified/shrunk release APK (R8 + resource
  shrinking), signed when the release secrets exist and otherwise unsigned (`app-release-unsigned.apk`).

No device/emulator, ADB, baseline profiles, cold-start timings or FPS measurements are available
in this environment. Statements below are build/static verifications, not on-device test results.

## Signing and distribution

- The `release` build type never uses the debug signing key. It is signed only when a dedicated
  release keystore is supplied through `NBTUBE_RELEASE_STORE_FILE`,
  `NBTUBE_RELEASE_STORE_PASSWORD`, `NBTUBE_RELEASE_KEY_ALIAS` and
  `NBTUBE_RELEASE_KEY_PASSWORD` (environment variables or Gradle properties), producing
  `app-release.apk`. When exporting environment variables, run Gradle with `--no-daemon` so a
  fresh process sees them. Partial/missing keystore configuration fails the build; with none set Gradle
  emits an unsigned `app-release-unsigned.apk`, which is not a production artifact.
- GitHub Actions reads the keystore and credentials from encrypted repository secrets:
  `NBTUBE_RELEASE_KEYSTORE_BASE64` (base64 of the keystore), `NBTUBE_RELEASE_STORE_PASSWORD`,
  `NBTUBE_RELEASE_KEY_ALIAS`, `NBTUBE_RELEASE_KEY_PASSWORD`. Never commit the keystore or values.
- With those secrets configured, `publish-apk.yml` builds the release variant, verifies it with
  `apksigner verify --verbose --print-certs`, and publishes that signed APK as `nbtube.apk`. Without
  them it publishes only a clearly labelled debug-signed test build and says so in the release
  notes/name; it never presents a debug-signed APK as a production release.
- Keep package `com.nbtube.app` unchanged. Generate any owner keystore outside the repository and
  back it up securely so future releases update over installed copies.
- Google Play Protect may still show an unfamiliar-app scan prompt for a correctly signed APK
  distributed outside Google Play. Do not disable or bypass Play Protect; for strongest trust,
  submit through Google Play Console with Play App Signing under Google's policies.
- Keep GPL-3.0 source/attribution available for distributed binaries. Reviewer should check
  third-party data licences (the app credits SponsorBlock data as CC BY-NC-SA 4.0) before any
  commercial distribution.

## Feature status

| Area | Status | Evidence / limitation |
|---|---|---|
| NBTUBE visual tokens + Dock/player transition | Implemented | Midnight sky-blue scheme; Dock geometry/motion; compile verified only |
| Scene Search P0 | Implemented (local) | SQLite FTS4 local index, timestamp seek, tests; no visual/semantic search |
| Video Memory P1 | Implemented (local) | Moments sheet/edit/export/delete + tests; notes are user-authored, no generated summaries |
| Focus Trails P1 | Implemented (local) | Manual trails, progress, notes, reorder/export + tests; not expert-reviewed |
| Knowledge Vault P2 | Implemented (local) | Search/browse/export/delete across moments, trails, playlists, local videos + tests; no cloud sync |
| Adaptive Stream P2 | Implemented (policy) | Pure cap/hysteresis/manual-lock decision logic + tests; not validated on throttled physical devices |
| Pulse Rooms P3 | Architecture only | `docs/pulse-rooms-architecture.md`; no backend/realtime service, no fake UI |
| Performance audit | Partially implemented | Static startup/I/O fixes + measurement plan; no before/after device numbers yet |

## Security/privacy checks

- Knowledge Vault, Focus Trails, Video Memory, Scene Search and Adaptive Stream add no network
  calls, ad SDKs, analytics or tracking SDKs.
- Vault export is user-initiated share text; Guest Mode hides all vault data and exports nothing.
- Scene Search runs local SQLite only; captions/transcripts/query never leave the device.
- Account token handling remains in the existing secure storage path; no tokens are logged.
- Crash/diagnostic logs stay local and are redacted by `AppLog.clean` before being shown/shared.

## Remaining before public release

1. Run the device checklist in `docs/performance.md` and record raw outputs for debug and release.
2. Exercise Dock/player transitions, RTL, TalkBack, D-pad focus, large font, reduced motion,
   Shorts toggled off, Guest Mode, offline playback and download flows on physical devices.
3. Add the owner release keystore as the four repository secrets above and publish a signed release candidate.
4. Have the licence/privacy review for SponsorBlock and any future optional sync/AI features.
