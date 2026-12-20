# NBTUBE release readiness (2026-12-20)

## Verified by CI (GitHub Actions, Linux runner)

- `./scripts/check-strings.sh`: every localized `strings*.xml` has the same keys/placeholders as
  `values/`, including Vault, Trails, Adaptive Stream and NBTUBE UI additions.
- `./gradlew testDebugUnitTest --console=plain`: JVM unit tests for Adaptive Stream policy,
  Scene Search timestamp/FTS helpers, Video Memory, Focus Trails, Knowledge Vault and existing
  parser/selection logic.
- `./gradlew assembleDebug --console=plain`: debug APK with `applicationId com.nbtube.app`.
- `./gradlew assembleRelease --console=plain`: minified/shrunk release APK (R8 + resource
  shrinking), artifact `nbtube-release`.

No device/emulator, ADB, baseline profiles, cold-start timings or FPS measurements are available
in this environment. Statements below are build/static verifications, not on-device test results.

## Signing and distribution

- The current `release` build type signs with the debug key for sideloaded personal builds.
  Do **not** publish a public release with that configuration.
- For a public/owner-distributed release, generate an owner-held keystore outside the repository
  and inject it through CI secrets/Gradle properties; never commit keys or passwords.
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
3. Replace debug signing with owner-approved release signing and build the release candidate.
4. Have the licence/privacy review for SponsorBlock and any future optional sync/AI features.
