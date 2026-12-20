# NBTUBE Personal Knowledge Vault (P2)

The Knowledge Vault is a private, local-first index over data the app already keeps on this
phone. It adds no account, server, analytics or background upload.

## Included local data

- **Saved moments and notes**: every timestamped `Moment` from `Moments`, resolved to a local video
  card when history, downloads or a local playlist knows it (otherwise shown by video id).
- **Focus Trails**: titles, goals, ordered steps, levels, reasons and notes from `FocusTrails`.
- **Local playlists**: playlists created on this phone with `LocalPlaylists`.
- **Local videos**: recently opened videos (`RecentVideos`), downloads and local-playlist entries.

Guest Mode hides the vault entirely and exports nothing. Remote account playlists/history are not
read by the vault.

## Search

`vaultSearch` is pure: it folds diacritics and case, requires every query token to appear in the
entry, and searches moment notes/ids/video metadata, trail titles/goals, trail-step video metadata,
levels, reasons and notes, local video metadata, and local playlist titles. A blank query shows
moments, trails and playlists grouped for browsing. No generated summaries, embeddings or remote
AI results are shown or implied.

## Export, deletion and sync

- **Export** produces plain markdown (`vaultExportText`) with exact `https://youtu.be/<id>?t=<s>`
  links for moments, every trail step's reason/note/progress, local playlist videos and remaining
  local videos. It is shared only when the user taps Export.
- **Delete** controls remove one moment, one trail step, one trail, or (after confirmation) all
  moments and trails. Watch history, downloads and playlists stay unless removed elsewhere.
- **Sync** is intentionally absent: there is no backend or cloud upload. Moving an export between
  devices is manual. Any future optional sync needs explicit opt-in, a privacy model and deletion
  semantics before it is added.

## Status

- Status: **implemented** in `KnowledgeVault.kt` (data snapshot, search, export) and `VaultUi.kt`
  (Library tile and sheet), wired through `Screens.kt` and `TrailsUi.kt`.
- Tests: `KnowledgeVaultTest.kt` covers blank browse, folded multi-token search, exact
  moment-to-video timestamp links, trail-step/video/playlist matching, limits and export contents.
- Not verified on a physical device; no screenshots or performance claims.
