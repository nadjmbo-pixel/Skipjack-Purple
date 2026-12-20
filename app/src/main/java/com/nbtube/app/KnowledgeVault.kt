package com.nbtube.app

/** A saved moment joined with the best locally known card for its video. */
data class VaultMoment(
    val videoId: String,
    val video: VideoItem?,
    val ms: Long,
    val note: String,
)

/** A playlist kept on this phone. */
data class VaultPlaylist(val id: String, val title: String, val videos: List<VideoItem>)

enum class VaultSource { History, Download, Playlist }

/** A local video card and where it was found. */
data class VaultVideo(val video: VideoItem, val source: VaultSource, val detail: String? = null)

/** A private, local-only snapshot of everything the Knowledge Vault can search and export. */
data class VaultData(
    val moments: List<VaultMoment> = emptyList(),
    val trails: List<FocusTrail> = emptyList(),
    val playlists: List<VaultPlaylist> = emptyList(),
    val videos: List<VaultVideo> = emptyList(),
)

sealed class VaultHit {
    abstract val key: String

    data class Moment(val moment: VaultMoment) : VaultHit() {
        override val key: String = "moment:${moment.videoId}:${moment.ms}"
    }

    data class Trail(val trail: FocusTrail) : VaultHit() {
        override val key: String = "trail:${trail.id}"
    }

    data class Step(val trail: FocusTrail, val step: TrailStep) : VaultHit() {
        override val key: String = "step:${trail.id}:${step.video.id}"
    }

    data class Video(val entry: VaultVideo) : VaultHit() {
        override val key: String = "video:${entry.video.id}"
    }

    data class Playlist(val playlist: VaultPlaylist) : VaultHit() {
        override val key: String = "playlist:${playlist.id}"
    }
}

internal fun vaultMatches(query: String, vararg fields: String): Boolean {
    val tokens = foldWords(query).split(' ', '\t', '\n').filter { it.isNotBlank() }
    if (tokens.isEmpty()) return false
    val haystack = foldWords(fields.joinToString(" "))
    return tokens.all { haystack.contains(it) }
}

private fun trailMatches(trail: FocusTrail, query: String): Boolean =
    vaultMatches(query, trail.title, trail.goal)

private fun stepMatches(trail: FocusTrail, step: TrailStep, query: String): Boolean =
    vaultMatches(query, step.video.title, step.video.channel, step.why, step.note, step.level.name)

private fun momentMatches(moment: VaultMoment, query: String): Boolean =
    vaultMatches(query, moment.note, moment.videoId, moment.video?.title.orEmpty(), moment.video?.channel.orEmpty())

private fun videoMatches(entry: VaultVideo, query: String): Boolean =
    vaultMatches(query, entry.video.title, entry.video.channel, entry.video.id, entry.detail.orEmpty())

private fun playlistMatches(playlist: VaultPlaylist, query: String): Boolean =
    vaultMatches(query, playlist.title)

/**
 * Search everything in the local vault: moment notes and timestamps, trails and their steps
 * (video, level, reason, note), local videos and local playlists. Blank queries return a
 * browsable list of moments, trails and playlists. Pure and deterministic for unit tests.
 */
internal fun vaultSearch(data: VaultData, query: String, limit: Int = 80): List<VaultHit> {
    if (limit <= 0) return emptyList()
    val out = LinkedHashMap<String, VaultHit>()
    fun add(hit: VaultHit) {
        if (out.size >= limit) return
        if (!out.containsKey(hit.key)) out[hit.key] = hit
    }
    if (query.isBlank()) {
        data.moments.forEach { add(VaultHit.Moment(it)) }
        data.trails.forEach { add(VaultHit.Trail(it)) }
        data.playlists.forEach { add(VaultHit.Playlist(it)) }
        return out.values.toList()
    }
    data.moments.forEach { if (momentMatches(it, query)) add(VaultHit.Moment(it)) }
    data.trails.forEach { trail ->
        if (trailMatches(trail, query)) add(VaultHit.Trail(trail))
        trail.steps.forEach { step -> if (stepMatches(trail, step, query)) add(VaultHit.Step(trail, step)) }
    }
    data.videos.forEach { if (videoMatches(it, query)) add(VaultHit.Video(it)) }
    data.playlists.forEach { if (playlistMatches(it, query)) add(VaultHit.Playlist(it)) }
    return out.values.toList()
}

private fun vaultLine(text: String): String = text.replace('\n', ' ').replace('\r', ' ').trim()

/**
 * Plain-text export of the private vault. Nothing is generated: each line comes from a stored
 * moment, trail step, playlist or local video card, and every timestamped moment carries the
 * same exact link used to open it.
 */
internal fun vaultExportText(data: VaultData): String {
    val lines = ArrayList<String>()
    lines += "# NBTUBE Knowledge Vault"
    if (data.moments.isNotEmpty()) {
        lines += ""
        lines += "## Saved moments"
        data.moments
            .sortedWith(compareBy<VaultMoment>({ foldWords(it.video?.title ?: it.videoId) }, { it.ms }))
            .groupBy { it.videoId }
            .forEach { (id, moments) ->
                val title = moments.firstNotNullOfOrNull { m -> m.video?.title?.takeIf { it.isNotBlank() } } ?: id
                lines += "### ${vaultLine(title)}"
                moments.forEach { m ->
                    val note = vaultLine(m.note).ifBlank { "(no note)" }
                    lines += "- [${momentClock(m.ms)}] $note — https://youtu.be/$id?t=${m.ms / 1000L}"
                }
            }
    }
    if (data.trails.isNotEmpty()) {
        lines += ""
        lines += "## Focus Trails"
        data.trails.forEach { trail ->
            lines += ""
            lines += focusTrailExportText(trail)
        }
    }
    if (data.playlists.isNotEmpty()) {
        lines += ""
        lines += "## Local playlists"
        data.playlists.forEach { playlist ->
            lines += "### ${vaultLine(playlist.title)}"
            if (playlist.videos.isEmpty()) {
                lines += "- (empty)"
            } else {
                playlist.videos.forEach { v ->
                    val channel = v.channel.takeIf { it.isNotBlank() }?.let { " — ${vaultLine(it)}" }.orEmpty()
                    lines += "- ${vaultLine(v.title)}$channel — https://youtu.be/${v.id}"
                }
            }
        }
    }
    val savedIds = data.playlists.flatMap { pl -> pl.videos.map { it.id } }.toSet()
    val extraVideos = data.videos.filter { it.video.id !in savedIds }.distinctBy { it.video.id }
    if (extraVideos.isNotEmpty()) {
        lines += ""
        lines += "## Videos on this phone"
        extraVideos.forEach { entry ->
            val source = when (entry.source) {
                VaultSource.History -> "history"
                VaultSource.Download -> "download"
                VaultSource.Playlist -> entry.detail?.let { "playlist: ${vaultLine(it)}" } ?: "playlist"
            }
            val channel = entry.video.channel.takeIf { it.isNotBlank() }?.let { " — ${vaultLine(it)}" }.orEmpty()
            lines += "- ${vaultLine(entry.video.title)}$channel ($source) — https://youtu.be/${entry.video.id}"
        }
    }
    if (lines.size == 1) lines += "\n(No saved moments, trails, playlists or videos on this phone.)"
    return lines.joinToString("\n")
}

/** Snapshot of the local stores. Guest Mode shows and exports nothing. */
internal fun currentVault(): VaultData {
    if (GuestMode.active) return VaultData()
    val moments = Moments.byVideo.flatMap { (id, marks) ->
        val card = rememberedVideo(id)
        marks.map { m -> VaultMoment(id, card, m.ms, m.note) }
    }.sortedWith(compareBy<VaultMoment>({ foldWords(it.video?.title ?: it.videoId) }, { it.ms }))
    val playlists = LocalPlaylists.lists.map { VaultPlaylist(it.id, it.title, it.videos) }
    val videos = ArrayList<VaultVideo>()
    val seen = HashSet<String>()
    RecentVideos.items.forEach { v -> if (seen.add(v.id)) videos += VaultVideo(v, VaultSource.History) }
    Downloads.entries.values.sortedBy { it.item.id }.forEach { e ->
        if (seen.add(e.item.id)) videos += VaultVideo(e.item, VaultSource.Download)
    }
    LocalPlaylists.lists.forEach { pl ->
        pl.videos.forEach { v -> if (seen.add(v.id)) videos += VaultVideo(v, VaultSource.Playlist, pl.title) }
    }
    return VaultData(
        moments = moments,
        trails = FocusTrails.trails.toList(),
        playlists = playlists,
        videos = videos,
    )
}
