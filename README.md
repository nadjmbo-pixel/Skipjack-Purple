<p align="center">
  <img src="assets/nbtube-banner.svg" alt="NBtube — Watch freely. Learn deeply." width="100%">
</p>

<h1 align="center">NBtube</h1>
<p align="center"><strong>Watch freely. Learn deeply.</strong></p>
<p align="center">A modern Android video experience with a personal space for learning, saving ideas and revisiting the moments that matter.</p>

<p align="center">
  <a href="https://github.com/nadjmbo-pixel/nbtube/releases/tag/nightly"><img alt="Download APK" src="https://img.shields.io/badge/Download-Android%20APK-55C8FF?style=for-the-badge&logo=android&logoColor=101820"></a>
  <a href="https://github.com/nadjmbo-pixel/nbtube/actions/workflows/publish-apk.yml"><img alt="Build APK" src="https://img.shields.io/github/actions/workflow/status/nadjmbo-pixel/nbtube/publish-apk.yml?branch=main&label=Build&style=for-the-badge"></a>
  <a href="LICENSE"><img alt="GPL-3.0" src="https://img.shields.io/badge/Open%20Source-GPL--3.0-9AA4B2?style=for-the-badge"></a>
</p>

<p align="center">
  <a href="docs/index.html">Download page</a> ·
  <a href="#features">Features</a> ·
  <a href="#getting-started">Getting started</a> ·
  <a href="#project">Project</a>
</p>

---

## Meet NBtube

NBtube brings video discovery and personal learning together in one focused app. Explore videos, enjoy a clean viewing experience, and turn useful moments into notes and learning paths you can return to anytime.

## Features

| Experience | What you can do |
| --- | --- |
| **Ad-free viewing** | Enjoy supported video playback without in-player ad interruptions. |
| **Background audio** | Keep listening while using other apps or with the screen off. |
| **SponsorBlock** | Skip supported sponsored segments. |
| **Shorts & live** | Explore short-form videos and live streams. |
| **Captions** | View available captions and translations. |
| **Country experience** | Choose a country for supported regional discovery feeds, independently from the app language. |
| **Guest browsing** | Explore content and watch without creating an in-app account. |
| **Scene Search** | Search available captions and jump directly to matching moments. |
| **Video Memory** | Save timestamps with personal notes and revisit them later. |
| **Focus Trails** | Organize videos into step-by-step learning paths and track progress. |
| **Knowledge Vault** | Keep saved moments, trails, playlists and local video entries together. |
| **Adaptive Stream** | Set a local quality ceiling based on data saver, battery, network and screen size. |

## Designed for focus

NBtube follows its **Midnight** visual identity: deep near-black backgrounds, layered graphite surfaces, clear typography and a sky-blue accent. Navigation is built around a custom NBtube Dock with a clear active state and comfortable touch targets.

## Your learning space

- Save a moment from a video with its timestamp.
- Add, edit and revisit your own notes.
- Search available captions to find a specific explanation.
- Arrange useful videos into Focus Trails.
- Browse your saved learning material in one Knowledge Vault.
- Export your saved material when you choose.

Your notes, trails and knowledge library are stored locally on your device.

## Getting started

1. Open the **[NBtube download page](https://github.com/nadjmbo-pixel/nbtube/blob/main/docs/index.html)** or visit [Latest Releases](https://github.com/nadjmbo-pixel/nbtube/releases/tag/nightly).
2. Download the latest Android APK.
3. Open the downloaded file on your Android device and follow the installation prompt.
4. Launch NBtube and start exploring.

<blockquote>
  <strong>Quick download</strong><br>
  <a href="https://github.com/nadjmbo-pixel/nbtube/releases/download/nightly/nbtube.apk">Download the latest NBtube APK</a>
</blockquote>

## Build from source

**Requirements:** JDK 21 and Android SDK.

```bash
git clone https://github.com/nadjmbo-pixel/nbtube.git
cd nbtube
./gradlew assembleDebug
```

The debug APK is generated at `app/build/outputs/apk/debug/app-debug.apk`; CI copies it to `nbtube.apk` only for clearly labelled test builds.

### Signed release builds

Release builds never use the debug signing key. Supply a **dedicated, owner-held release keystore** outside the repository through these environment variables (or Gradle properties of the same names):

| Variable | Meaning |
| --- | --- |
| `NBTUBE_RELEASE_STORE_FILE` | Path to the release keystore file |
| `NBTUBE_RELEASE_STORE_PASSWORD` | Keystore password |
| `NBTUBE_RELEASE_KEY_ALIAS` | Release key alias |
| `NBTUBE_RELEASE_KEY_PASSWORD` | Key password |

Then run `./gradlew assembleRelease --no-daemon` (a fresh Gradle process so it sees the exported variables; `-PNBTUBE_RELEASE_...` Gradle properties work too). The signed output is `app/build/outputs/apk/release/app-release.apk`; verify it with `apksigner verify --verbose --print-certs`. If the variables are absent, Gradle produces an **unsigned** `app-release-unsigned.apk`, which is not a production release; partial or missing-keystore configuration fails the build instead of silently falling back.

For GitHub Actions, store the same owner keystore and credentials as **encrypted repository secrets** (never commit them):

- `NBTUBE_RELEASE_KEYSTORE_BASE64` — the keystore encoded as `base64` (for example `base64 -w0 release.jks`)
- `NBTUBE_RELEASE_STORE_PASSWORD`
- `NBTUBE_RELEASE_KEY_ALIAS`
- `NBTUBE_RELEASE_KEY_PASSWORD`

When those four secrets exist, `publish-apk.yml` builds the minified release variant, verifies it with `apksigner`, and publishes `nbtube.apk` from that signed build. When they are absent it publishes only a clearly labelled debug test build and says so in the release notes.

Distribution outside Google Play can still show Android's/Play Protect's unfamiliar-app scan prompt even for a correctly signed APK, because Google has not previously seen that signing identity. Do not disable Play Protect; for the strongest distribution trust, publish through Google Play Console with Play App Signing.

## Project

- **Platform:** Android
- **Package:** `com.nbtube.app`
- **Language:** Kotlin
- **License:** GPL-3.0
- **Upstream project:** [Skipjack](https://github.com/arnauluengo/Skipjack)

NBtube is an independent open-source project based on Skipjack. It is not affiliated with or endorsed by YouTube or Google.

## Community

Contributions that improve the experience are welcome: bug reports, translations, accessibility improvements, documentation and code contributions.

---

<p align="center"><strong>NBtube</strong><br><sub>Watch freely. Learn deeply.</sub></p>
