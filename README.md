# nbtube

**YouTube with the lights off.** An ad-free YouTube player for Android, rebuilt with its own identity: dark monochrome surfaces, one sky-blue accent, and the **nbtube** name and icon.

nbtube is based on [Skipjack](https://github.com/arnauluengo/Skipjack) by [@arnauluengo](https://github.com/arnauluengo), licensed under GPL-3.0. The upstream playback, library, download, sign-in and privacy functionality is retained alongside the additions below.

## Download

**[Open the latest GitHub Actions build](https://github.com/nadjmbo-pixel/Skipjack-Purple/actions/workflows/android.yml)** and select the newest successful run on `main`. In **Artifacts**, download **nbtube-debug**, extract the ZIP, then install the APK on Android 8.0 or newer.

If the workflow URL changes, use the [Actions page](https://github.com/nadjmbo-pixel/Skipjack-Purple/actions) and choose the newest successful Android build.

> The Actions artifact is a test/debug build, not a public signed release. Android may ask you to allow installation from your file manager. A release signed with the owner's private keystore is not published yet.

## NBTUBE features

### Original player features retained
- Ad-free YouTube playback, background audio, downloads and local library.
- SponsorBlock, Shorts, live streams, captions and translations.
- Sign-in and the upstream privacy/settings functionality.

### NBTUBE identity and interface
- App name **nbtube**, package **`com.nbtube.app`**, independently installable alongside Skipjack.
- **Midnight** dark-monochrome theme: Near Black `#101010`, Charcoal `#202020`, Graphite `#303030`, Light Grey `#BDBDBD`, Off White `#F2F2F2`, with a restrained sky-blue accent `#5BC8FF`.
- Custom monochrome launcher, notification and widget icon styling.
- **NBTUBE Dock** with an animated active marker, touch targets of at least 48dp, preserved destination/scroll position, and adaptive behavior around fullscreen playback and the keyboard.
- Refined player transition with reduced-motion support.

### Study and knowledge tools
- **Scene Search:** local SQLite FTS4 search through captions/translations already available on-device; results jump to the matching video timestamp. No visual-search claims and no external AI service.
- **Video Memory:** save timestamped moments with personal notes; edit, delete and export them locally.
- **Focus Trails:** create manual learning paths, organize videos into ordered steps, track progress, add notes and export.
- **Personal Knowledge Vault:** privately search and browse saved moments, learning trails, playlists and local video entries; export selected knowledge as Markdown. No cloud sync or automatic upload.
- **Adaptive Stream:** local quality ceiling based on Data Saver, battery, network conditions and screen size; quality reductions are immediate and upgrades wait 30 seconds to avoid oscillation. Manual quality selection remains respected.
- **Continue Watching:** local watch progress on Home, including while signed out.
- Search/Discover and Library include direct entry points to Scene Search and the Study shelf.

## Privacy and limitations
- Scene Search, Video Memory, Focus Trails and Knowledge Vault are local-first features; exports happen only when requested by the user.
- Guest Mode hides the private study/vault tools.
- Pulse Rooms is architecture documentation only; no live rooms or backend are implemented.
- Cloud sync is not implemented.
- Real-device FPS, memory and startup measurements are not yet available. See [performance plan](docs/performance.md) and [release readiness](docs/release-readiness.md).

## Build locally

Requires JDK 21 and the Android SDK:

```sh
./gradlew assembleDebug
```

APK output: `app/build/outputs/apk/debug/app-debug.apk`.

## Upstream and license

This is a modified version of Skipjack. Keep the GPL-3.0 license and upstream notices when using or redistributing builds. See [LICENSE](LICENSE), [CHANGELOG.md](CHANGELOG.md), and the [project documentation](docs/).
