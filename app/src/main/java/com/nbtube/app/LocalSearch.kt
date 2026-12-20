package com.nbtube.app

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Bookmark
import androidx.compose.material.icons.rounded.DownloadDone
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.LibraryAdd
import androidx.compose.material.icons.rounded.Subscriptions
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

data class LocalHit(val key: String, val title: String, val line: String, val icon: ImageVector, val action: () -> Unit)

/** Everything kept on this phone: history, saved lists, downloads, subscribed channels and moments. */
internal fun localHits(
    query: String,
    channels: List<ChannelRef>,
    onOpen: (VideoItem) -> Unit,
    onOpenAt: (VideoItem, Long) -> Unit,
    onOpenPlaylist: (PlaylistRef) -> Unit,
    onChannel: (ChannelRef) -> Unit,
): List<LocalHit> {
    val q = foldWords(query.trim())
    if (q.length < 2) return emptyList()
    fun matches(vararg parts: String) = parts.any { foldWords(it).contains(q) }
    val out = mutableListOf<LocalHit>()
    val seen = HashSet<String>()
    fun video(v: VideoItem, line: String, icon: ImageVector, action: () -> Unit) {
        if (seen.add("v-" + v.id)) out += LocalHit("v-" + v.id, v.title, line, icon, action)
    }
    RecentVideos.items.forEach { v ->
        if (matches(v.title, v.channel)) video(v, str(R.string.localsearch_history), Icons.Rounded.History) { onOpen(v) }
    }
    Downloads.entries.values.forEach { e ->
        val v = e.item
        if (matches(v.title, v.channel)) video(v, str(R.string.localsearch_download), Icons.Rounded.DownloadDone) { onOpen(v) }
    }
    LocalPlaylists.refs().forEach { pl ->
        if (matches(pl.title)) out += LocalHit("p-" + pl.id, pl.title, str(R.string.localsearch_playlist), Icons.Rounded.LibraryAdd) { onOpenPlaylist(pl) }
        LocalPlaylists.videos(pl.id).forEach { v ->
            if (matches(v.title, v.channel)) video(v, pl.title, Icons.Rounded.LibraryAdd) { onOpen(v) }
        }
    }
    channels.forEach { ch ->
        if (matches(ch.name)) out += LocalHit("c-" + ch.id, ch.name, str(R.string.localsearch_channel), Icons.Rounded.Subscriptions) { onChannel(ch) }
    }
    Moments.byVideo.forEach { (id, marks) ->
        marks.forEach { m ->
            if (matches(m.note, id)) {
                val v = RecentVideos.items.firstOrNull { it.id == id } ?: Downloads.entries[id]?.item ?: VideoItem(
                    id = id, title = m.note, channel = "", channelUrl = null, thumbnail = null, avatar = null,
                    durationSec = 0, views = 0, uploaded = null,
                )
                out += LocalHit("m-$id-${m.ms}", m.note.ifBlank { id }, str(R.string.localsearch_moment) + " · " + formatDuration(m.ms), Icons.Rounded.Bookmark) { onOpenAt(v, m.ms) }
            }
        }
    }
    return out.take(40)
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LocalSearchSheet(
    channels: List<ChannelRef>,
    onOpen: (VideoItem) -> Unit,
    onOpenAt: (VideoItem, Long) -> Unit,
    onOpenPlaylist: (PlaylistRef) -> Unit,
    onChannel: (ChannelRef) -> Unit,
    onDismiss: () -> Unit,
) {
    val c = MaterialTheme.colorScheme
    var query by remember { mutableStateOf("") }
    val hits = localHits(query, channels, onOpen, onOpenAt, onOpenPlaylist, onChannel)
    ModalBottomSheet(onDismissRequest = onDismiss, sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true), containerColor = c.surfaceContainerLow) {
        Column(Modifier.fillMaxWidth().navigationBarsPadding().padding(horizontal = 20.dp)) {
            Text(stringResource(R.string.localsearch_title), fontFamily = RoundedHeavy, fontWeight = FontWeight.ExtraBold, fontSize = 21.sp)
            Spacer(Modifier.height(10.dp))
            BasicTextField(
                value = query,
                onValueChange = { query = it },
                singleLine = true,
                textStyle = androidx.compose.ui.text.TextStyle(color = c.onSurface, fontSize = 16.sp),
                modifier = Modifier.fillMaxWidth().padding(vertical = 12.dp),
            )
            LazyColumn(Modifier.fillMaxWidth()) {
                if (query.trim().length < 2 && RecentVideos.items.isNotEmpty()) item(key = "recent") {
                    Text(stringResource(R.string.localsearch_hint), color = c.onSurfaceVariant, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                }
                items(hits, key = { it.key }) { hit ->
                    Row(
                        Modifier.fillMaxWidth().pressable { hit.action() }.padding(horizontal = 4.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Icon(hit.icon, null, tint = c.onSurfaceVariant, modifier = Modifier.size(21.dp))
                        Spacer(Modifier.width(12.dp))
                        Column(Modifier.weight(1f)) {
                            Text(hit.title, fontWeight = FontWeight.Bold, fontSize = 14.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            Text(hit.line, color = c.onSurfaceVariant, fontSize = 12.sp, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                    }
                }
                if (query.trim().length >= 2 && hits.isEmpty()) item(key = "none") {
                    Text(stringResource(R.string.localsearch_empty), color = c.onSurfaceVariant, fontSize = 13.sp, modifier = Modifier.padding(vertical = 16.dp))
                }
            }
            Spacer(Modifier.height(16.dp))
        }
    }
}
