#!/usr/bin/env python3
"""Apply the Skipjack-Purple branding and navigation patch to an upstream checkout."""
from pathlib import Path

root = Path(__file__).resolve().parents[1] / "upstream"

def replace_once(path: str, old: str, new: str):
    p = root / path
    data = p.read_text(encoding="utf-8")
    count = data.count(old)
    if count != 1:
        raise SystemExit(f"Expected exactly one match in {path}, found {count}; upstream changed.")
    p.write_text(data.replace(old, new, 1), encoding="utf-8")

replace_once("app/src/main/java/com/mytube/app/Theme.kt",
    'ThemeChoice("Erica", SEED_AURORA, isNew = true),',
    'ThemeChoice("Violet", SEED_AURORA, isNew = true),')
replace_once("app/src/main/java/com/mytube/app/Theme.kt",
    'seed = p.getString("seed", null) ?: if (wallpaperAvailable) null else SEED_CREAM_ROSE',
    'seed = p.getString("seed", null) ?: SEED_AURORA')
replace_once("app/src/main/java/com/mytube/app/MainActivity.kt",
    """    Home(R.string.app_tab_home, Icons.Outlined.Home, Icons.Rounded.Home),
    Subscriptions(R.string.app_tab_subscriptions, Icons.Outlined.Subscriptions, Icons.Rounded.Subscriptions, R.string.app_tab_subscriptions_short),
    Shorts(R.string.app_tab_shorts, Icons.Outlined.SlowMotionVideo, Icons.Rounded.SlowMotionVideo),
    Search(R.string.app_tab_search, Icons.Rounded.Search, Icons.Rounded.Search),
    Library(R.string.app_tab_library, Icons.Outlined.VideoLibrary, Icons.Rounded.VideoLibrary);""",
    """    Home(R.string.app_tab_home, Icons.Outlined.Home, Icons.Rounded.Home),
    Search(R.string.app_tab_search, Icons.Rounded.Search, Icons.Rounded.Search),
    Shorts(R.string.app_tab_shorts, Icons.Outlined.SlowMotionVideo, Icons.Rounded.SlowMotionVideo),
    Subscriptions(R.string.app_tab_subscriptions, Icons.Outlined.Subscriptions, Icons.Rounded.Subscriptions, R.string.app_tab_subscriptions_short),
    Library(R.string.app_tab_library, Icons.Outlined.VideoLibrary, Icons.Rounded.VideoLibrary);""")
replace_once("app/build.gradle.kts",
    'applicationId = "com.mytube.app"',
    'applicationId = "com.mytube.skipjackpurple"')
replace_once("app/src/main/res/values/strings.xml",
    '<string name="app_name" translatable="false">Skipjack</string>',
    '<string name="app_name" translatable="false">Skipjack Purple</string>')
# This is a private fork. Do not poll the upstream release feed or attempt to install
# APKs signed by the upstream project: they cannot update this independently signed app.
replace_once("app/src/main/java/com/mytube/app/MyTubeApplication.kt",
    "        AppUpdate.init(this)\\n", "")
replace_once("app/src/main/java/com/mytube/app/MainActivity.kt",
    "        AppUpdate.checkIfDue()\\n", "")
replace_once("app/src/main/java/com/mytube/app/MainActivity.kt",
    "        AppUpdate.onWindowResumed(this)\\n", "")
replace_once("app/src/main/java/com/mytube/app/MainActivity.kt",
    "        // Leaving: an update that's ready installs itself (unless something's playing; Updater.installIfDue).\\n        if (!isChangingConfigurations) AppUpdate.installIfDue(this)\\n", "")
replace_once("app/src/main/AndroidManifest.xml",
    "    <!-- Self-update from GitHub releases (AppUpdate, off in this fork); the second lets Android 12+\\n         do it without a prompt once the app installed itself. -->\\n    <uses-permission android:name=\\"android.permission.REQUEST_INSTALL_PACKAGES\\" />\\n    <uses-permission android:name=\\"android.permission.UPDATE_PACKAGES_WITHOUT_USER_ACTION\\" />\\n", "")
replace_once("app/src/main/AndroidManifest.xml",
    "        <receiver\\n            android:name=\\".UpdateReceiver\\"\\n            android:exported=\\"false\\">\\n            <intent-filter>\\n                <action android:name=\\"android.intent.action.MY_PACKAGE_REPLACED\\" />\\n            </intent-filter>\\n        </receiver>\\n\\n", "")
print("Applied Violet branding, independent app ID, tab order, and disabled upstream self-updater.");
