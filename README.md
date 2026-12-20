<!-- NBTUBE project landing page -->
<p align="center">
  <img src="assets/nbtube-banner.svg" alt="NBTUBE — Watch freely. Learn deeply." width="100%">
</p>

<h1 align="center">NBTUBE — Video & Learning</h1>

<p align="center">
  <strong>Watch freely. Learn deeply.</strong><br>
  An ad-free Android video experience with private tools that turn what you watch into knowledge.
</p>

<p align="center">
  <a href="https://github.com/nadjmbo-pixel/nbtube/releases/tag/nightly"><img alt="Download APK" src="https://img.shields.io/badge/Download-Android%20APK-5BC8FF?style=for-the-badge&logo=android&logoColor=101010"></a>
  <a href="https://github.com/nadjmbo-pixel/nbtube/actions/workflows/publish-apk.yml"><img alt="Build APK" src="https://img.shields.io/github/actions/workflow/status/nadjmbo-pixel/nbtube/publish-apk.yml?branch=main&label=APK%20build&style=for-the-badge"></a>
  <a href="LICENSE"><img alt="GPL-3.0 license" src="https://img.shields.io/badge/License-GPL--3.0-9AA4B2?style=for-the-badge"></a>
</p>

**NBTUBE** is an open-source Android video player built around two ideas: enjoy videos without ad interruptions, then keep the useful things you learn. It combines a focused, dark interface with local-first study tools—timestamped notes, caption search, learning paths and a personal knowledge library.

> NBTUBE is an independent community project based on Skipjack. It is not affiliated with, endorsed by, or an official product of YouTube or Google.

## Download NBTUBE

<p align="center">
  <a href="https://github.com/nadjmbo-pixel/nbtube/releases/tag/nightly"><strong>⬇ Get the latest Android APK</strong></a>
</p>

1. Open the [latest NBTUBE release](https://github.com/nadjmbo-pixel/nbtube/releases/tag/nightly).
2. Download the APK asset.
3. Open it on your Android device and approve installation if Android asks.

**Build status:** this automated download is a test/debug build, not a production-signed release. If no APK is attached yet, check the [APK build workflow](https://github.com/nadjmbo-pixel/nbtube/actions/workflows/publish-apk.yml) and return when it completes successfully. A production release signed with the owner's private keystore is not published yet.

## Why NBTUBE?

| Feature | What it does |
| --- | --- |
| Ad-free video playback | Watch supported YouTube videos without in-player ad interruptions. |
| Background audio | Keep listening when the app is in the background. |
| SponsorBlock | Skip supported sponsored segments. |
| Shorts, live streams & captions | Keep the familiar video discovery and playback essentials. |
| Scene Search | Search captions and translations already available on-device, then jump to the matching timestamp. |
| Video Memory | Save an exact moment with a personal note; edit, revisit or export it. |
| Focus Trails | Build your own ordered learning paths and track progress. |
| Personal Knowledge Vault | Browse and search saved moments, trails, playlists and local video entries. |
| Adaptive Stream | Apply a local quality ceiling based on data saver, battery, network and screen size. |

## A calmer interface

NBTUBE uses an original **Midnight** visual identity: near-black surfaces, graphite layers, restrained typography and a single sky-blue accent. The custom NBTUBE Dock keeps navigation clear, with an animated active marker and touch targets designed for comfortable use.

## Privacy by design

- Study notes, learning trails and the knowledge vault are stored locally.
- Exports happen only when you request them.
- No NBTUBE cloud sync is implemented.
- Scene Search works with captions/translations already available on the device; it does not claim visual or AI-powered video understanding.
- Guest Mode hides private study and vault tools.

## Project status & honest limitations

- Android application; package ID: `com.nbtube.app`.
- Kotlin-based project.
- Pulse Rooms is documentation/architecture only; live rooms and a backend are not implemented.
- Real-device FPS, memory and startup benchmarks have not yet been published.
- The downloadable nightly APK is a debug/test build. Production signing is not configured.

See the [performance plan](docs/performance.md), [release readiness notes](docs/release-readiness.md) and [changelog](CHANGELOG.md).

## Country Experience — implementation brief

The planned Country Experience feature is tracked in [Issue #3](https://github.com/nadjmbo-pixel/nbtube/issues/3). The detailed implementation reference for coding agents is [docs/COUNTRY_EXPERIENCE_IMPLEMENTATION.md](docs/COUNTRY_EXPERIENCE_IMPLEMENTATION.md). OpenCode and contributors should read that document before implementing the feature. It is a specification; the feature is not considered implemented until code, tests and builds are complete.

## OpenCode implementation task — discovery, guest Shorts and Settings

The active engineering task is documented in [docs/DISCOVERY_GUEST_SHORTS_SETTINGS_FIX.md](docs/DISCOVERY_GUEST_SHORTS_SETTINGS_FIX.md). OpenCode must read that document and `OPENCODE_MASTER_BRIEF.md` before editing. It covers the reported signed-in Home recommendations issue, public Home fallback, guest Shorts playback, country-aware discovery for signed-in and guest users, and a complete NBTUBE-native Settings redesign. The task is not complete until source changes, regression tests and CI builds pass.

Implementation branch: [fix/discovery-guest-shorts-settings](https://github.com/nadjmbo-pixel/nbtube/tree/fix/discovery-guest-shorts-settings).

## Build from source

Requirements: JDK 21 and Android SDK.

```bash
git clone https://github.com/nadjmbo-pixel/nbtube.git
cd nbtube
./gradlew assembleDebug
```

APK output: `app/build/outputs/apk/debug/app-debug.apk`.

## Contributing

Bug reports, reproducible crash logs, translations, accessibility improvements and performance testing are welcome. Please read the project instructions before opening a pull request. Do not include private account data, session cookies or personal tokens in reports.

## Credits & license

NBTUBE is a modified version of [Skipjack](https://github.com/arnauluengo/Skipjack) by [@arnauluengo](https://github.com/arnauluengo). The project retains the upstream GPL-3.0 license and notices. See [LICENSE](LICENSE) and the [project documentation](docs/).

---

<p align="center"><sub>NBTUBE · Video & Learning · Open source Android project</sub></p>
