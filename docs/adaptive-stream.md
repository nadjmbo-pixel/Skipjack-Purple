# NBTUBE Adaptive Stream (P2)

Adaptive Stream recommends a ceiling for **Auto** video quality from local device state. It never
contacts a service, never overrides a manual choice, and never runs while a downloaded video is
playing (downloads have one kept stream).

## Inputs and caps

All inputs are local: active network transport/metering/validation and the system link estimate,
Android Data Saver, Battery Saver, battery percentage, physical screen short side, and short-term
network stability (default network switches and extraction stalls observed by the app).

The recommendation is the **lowest** of these independent limits (standard heights: 144, 240, 360,
480, 720, 1080):

| Condition | Auto cap | Reason shown in logs |
|---|---:|---|
| Manual quality pick (Settings or player) | exact pick | `ManualLock` (hard lock, ignores all limits) |
| Unconstrained, 1080p+ screen | 1080p | `FullSpeed` |
| Data Saver enabled | 480p | `DataSaver` |
| Battery at 1–15% | 360p | `LowBattery` |
| Battery Saver enabled | 480p | `BatterySaver` |
| Offline / network not validated | 480p | `Offline` |
| Stability uncertain (one recent network change) | 720p | `UncertainConnection` |
| Stability unstable (recent loss/switch/stall) | 480p | `UnstableConnection` |
| Link estimate below 1.2 Mbps | 360p | `SlowConnection` |
| Link estimate 1.2–3 Mbps | 480p | `SlowConnection` |
| Link estimate 3–6 Mbps | 720p | `SlowConnection` |
| Metered connection (cellular/hotspot) | 720p | `MeteredConnection` |
| Display short side below 1080p | highest standard height the display can show | `ScreenLimit` |

For normal adaptive DASH playback the Auto ladder only includes rungs at or below the cap; the
player's own ABR still chooses the lower rung that fits real throughput. For live HLS/DASH the
manifest parser filters variants to the cap while keeping adaptation among the remaining variants.
Manual quality remains pinned to one stream as before (`StreamSelection.pick`).

## Hysteresis and override

- **Downgrades apply immediately** to protect playback when conditions worsen.
- **Upgrades wait 30 seconds** (`AdaptiveStreamPolicy.UPGRADE_HOLD_MS`) after the last height
  change, so a connection hovering around a threshold cannot flap between two rungs.
- The current decision and reason are recorded in playback log lines (`Auto 480p, DataSaver`).
- Any height chosen in the player or Settings › Playback › Video quality is a hard lock until Auto
  is selected again. Settings explains this under the quality chips.

## Tests and status

- Status: **implemented** in `AdaptiveStream.kt`, integrated with `StreamSelection` (`YouTube.kt`),
  `YouTubeMediaSourceFactory` and live parsers (`PlaybackService.kt`), application init/network
  callbacks (`MyTubeApplication.kt`), and Settings (`Settings.kt`).
- Unit tests: `AdaptiveStreamTest.kt` covers caps, combined constraints, screen limits, manual
  locking and hysteresis direction/timing.
- Not yet verified on physical phones under throttled networks; the link estimate from Android is
  an input, not a measured throughput test. Use a device/emulator with network throttling and log
  lines to validate before claiming real-network behavior.
