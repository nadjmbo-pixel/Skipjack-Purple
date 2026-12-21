#!/usr/bin/env bash
# Builds the release APK and publishes it as the newest GitHub Release, so the one download link
#   https://github.com/<owner>/nbtube/releases/latest/download/nbtube.apk
# always serves the latest build. The release is tagged v<versionName>; publishing the same
# version again replaces that release's APK and notes.
#
# Release signing uses a dedicated owner-held keystore through the environment variables
# NBTUBE_RELEASE_STORE_FILE, NBTUBE_RELEASE_STORE_PASSWORD, NBTUBE_RELEASE_KEY_ALIAS and
# NBTUBE_RELEASE_KEY_PASSWORD (same names Gradle reads). Debug signing is never used.
#
# Release notes (issue #30): CHANGELOG.md's section for this version becomes the release's notes,
# which the app's What's new sheet shows before updating. Changes go under "## Unreleased" as they're
# made; publishing renames that section to the version (commit CHANGELOG.md afterwards). No notes =
# no release.
#
#   scripts/publish-apk.sh            # build, then publish
#   scripts/publish-apk.sh --no-build # publish the APK already in app/build
set -euo pipefail
cd "$(dirname "$0")/.."

export JAVA_HOME="${JAVA_HOME:-/Applications/Android Studio.app/Contents/jbr/Contents/Home}"
GH="$(command -v gh || echo "$HOME/.local/bin/gh")"

: "${NBTUBE_RELEASE_STORE_FILE:?Set NBTUBE_RELEASE_STORE_FILE to the dedicated release keystore}"
: "${NBTUBE_RELEASE_STORE_PASSWORD:?Set NBTUBE_RELEASE_STORE_PASSWORD (never commit it)}"
: "${NBTUBE_RELEASE_KEY_ALIAS:?Set NBTUBE_RELEASE_KEY_ALIAS}"
: "${NBTUBE_RELEASE_KEY_PASSWORD:?Set NBTUBE_RELEASE_KEY_PASSWORD (never commit it)}"
[[ -f "$NBTUBE_RELEASE_STORE_FILE" ]] || { echo "Release keystore not found: $NBTUBE_RELEASE_STORE_FILE" >&2; exit 1; }

version="$(sed -n 's/.*versionName = "\(.*\)".*/\1/p' app/build.gradle.kts)"
tag="v$version"

# The lines under "## <heading>" up to the next "## ".
section() { awk -v h="$1" '/^## /{ if (on) exit; on = (substr($0, 4) == h); next } on' CHANGELOG.md; }
from="$version"
notes="$(section "$version")"
if ! grep -q '^[-*] ' <<<"$notes"; then
  from="Unreleased"
  notes="$(section Unreleased)"
  grep -q '^[-*] ' <<<"$notes" || { echo "CHANGELOG.md has no notes for $version: add them under '## Unreleased'" >&2; exit 1; }
fi

# --no-daemon: a fresh Gradle process inherits the exported signing environment.
[[ "${1:-}" == "--no-build" ]] || ./gradlew assembleRelease --console=plain --no-daemon

release_apk="app/build/outputs/apk/release/app-release.apk"
test -s "$release_apk" || { echo "Signed release APK missing: $release_apk" >&2; exit 1; }
sdk="${ANDROID_SDK_ROOT:-${ANDROID_HOME:-$HOME/Library/Android/sdk}}"
apksigner="$(find "$sdk" -path '*/build-tools/*/apksigner' -type f 2>/dev/null | sort -V | tail -n 1 || true)"
if [[ -n "$apksigner" ]]; then
  "$apksigner" verify --verbose --print-certs "$release_apk"
else
  echo "apksigner not found under $sdk; skipping signature verification" >&2
fi

apk="$(mktemp -d)/nbtube.apk"
cp "$release_apk" "$apk"
body="$(dirname "$apk")/notes.md"
printf '%s\n\n---\n\nInstall nbtube.apk on Android (allow installs from your browser or file manager). Installed copies update from the Update button on Home.\n' \
  "$(sed -e '/./,$!d' <<<"$notes")" >"$body"

if "$GH" release view "$tag" >/dev/null 2>&1; then
  "$GH" release upload "$tag" "$apk" --clobber
  "$GH" release edit "$tag" --latest --notes-file "$body"
else
  "$GH" release create "$tag" "$apk" --title "nbtube $version" --latest --notes-file "$body"
fi

# The published notes become this version's section; a fresh, empty Unreleased goes above it.
if [[ "$from" == "Unreleased" ]]; then
  V="$version" perl -0pi -e 's/^## Unreleased\n/## Unreleased\n\n## $ENV{V}\n/m' CHANGELOG.md
  echo "CHANGELOG.md: Unreleased is now $version (commit it)"
fi

repo="$("$GH" repo view --json nameWithOwner -q .nameWithOwner)"
echo "Published $tag: https://github.com/$repo/releases/latest/download/nbtube.apk"
