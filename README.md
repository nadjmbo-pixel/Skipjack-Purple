# Skipjack Purple

An independently installable purple-branded build of [Skipjack](https://github.com/arnauluengo/Skipjack).

## Customizations
- Purple/Violet is the default theme (seed `#6C2BD9`).
- Theme picker label changed from Erica to Violet.
- Bottom navigation order: Home, Search, Shorts, Subscriptions, Library.
- Independent Android application ID: `com.mytube.skipjackpurple`.
- Launcher label: Skipjack Purple.
- Existing upstream functionality is retained. The patch stops if upstream code no longer matches the expected source snippets.

## Build an APK
Open **Actions → Build Skipjack Purple APK → Run workflow**. The workflow checks out the public upstream source, applies the customizations, builds the debug APK, and uploads it as the `Skipjack-Purple-debug` artifact.

This repository stores the reproducible customization and build workflow, not a copied fork of all upstream source files. No APK exists until the GitHub Actions build completes successfully.

## Upstream
- Source: https://github.com/arnauluengo/Skipjack
- Preserve upstream license and notices when using or redistributing builds.
