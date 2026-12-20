# nbtube

**YouTube with the lights off.** An ad-free YouTube player for Android, rebuilt with its own identity:
dark monochrome surfaces, one violet accent and the **nbtube** name and icon.

nbtube is based on [Skipjack](https://github.com/arnauluengo/Skipjack) by
[@arnauluengo](https://github.com/arnauluengo), licensed under GPL-3.0. All playback, library,
download, sign-in and privacy functionality of the original project is preserved.

## What is different from upstream

- **Identity:** app name `nbtube`, application ID/package `com.nbtube.app`, independent install
  alongside Skipjack.
- **Look:** new default *Midnight* theme using the NBTUBE dark-monochrome palette (Near Black
  `#101010`, Charcoal `#202020`, Graphite `#303030`, Mid Grey `#777777`, Light Grey `#BDBDBD`,
  Off White `#F2F2F2`) with one restrained sky-blue accent (`#5BC8FF`) for primary actions: dark
  mode by default, greyscale surfaces and no violet/purple styling. All upstream themes remain
  available in Settings › Appearance.
- **Icons:** new monochrome play mark with a sky-blue accent, adaptive launcher icon set, notification and widget
  colours, and status-bar glyph.
- **Text & links:** user-visible strings, update checks and source links point to nbtube and this
  repository. Upstream contact/donation cards were removed from Settings.
- **Unchanged:** ad-free playback, background audio, downloads, SponsorBlock, Shorts, live streams,
  captions, translation, self-update mechanism and the rest of Skipjack's feature set.

## Install

Builds are produced by the GitHub Actions workflow and attached as the `nbtube-debug` artifact.
Install the APK on Android 8.0 or newer.

To build locally with JDK 21 and the Android SDK:

```sh
./gradlew assembleDebug
```

The APK is written to `app/build/outputs/apk/debug/app-debug.apk`.

## Upstream & license

This is a modified version of Skipjack. Original project:
<https://github.com/arnauluengo/Skipjack>. Keep the GPL-3.0 license and the upstream notices when
using or redistributing builds. See [LICENSE](LICENSE) and [CHANGELOG.md](CHANGELOG.md) for the
upstream history and feature documentation under [docs/](docs/).
