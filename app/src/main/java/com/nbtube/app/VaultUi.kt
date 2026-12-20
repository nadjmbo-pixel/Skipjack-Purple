package com.nbtube.app

import android.content.Context
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.rounded.PlaylistPlay
import androidx.compose.material.icons.rounded.Bookmark
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.DeleteSweep
import androidx.compose.material.icons.rounded.DownloadDone
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.LibraryAdd
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.Toc
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

private fun shareVaultText(context: Context, text: String, subject: String) {
    val send = android.content.Intent(android.content.Intent.ACTION_SEND)
        .setType("text/plain")
        .putExtra(android.content.Intent.EXTRA_TEXT, text)
        .putExtra(android.content.Intent.EXTRA_SUBJECT, subject)
    context.startActivity(android.content.Intent.createChooser(send, subject))
}

/** Library entry into the private, local-only Knowledge Vault. */
@Composable
fun VaultTile(onClick: () -> Unit, modifier: Modifier = Modifier) {
    val c = MaterialTheme.colorScheme
    val data = currentVault()
    Row(
        modifier
            .fillMaxWidth()
            .pressable(pressedScale = 0.98f, onClick = onClick)
            .clip(RoundedCornerShape(24.dp))
            .background(c.surfaceContainerLow)
            .padding(horizontal = 16.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            Modifier.size(44.dp).clip(CircleShape).background(c.primaryContainer),
            contentAlignment = Alignment.Center,
        ) {
            Icon(Icons.Rounded.Bookmark, null, tint = c.onPrimaryContainer, modifier = Modifier.size(22.dp))
        }
        Spacer(Modifier.width(14.dp))
        Column(Modifier.weight(1f)) {
            Text(stringResource(R.string.vault_title), fontWeight = FontWeight.ExtraBold, fontSize = 16.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Spacer(Modifier.height(2.dp))
            Text(
                listOfNotNull(
                    stringResource(R.string.vault_tile_subtitle),
                    if (data.moments.isNotEmpty() || data.trails.isNotEmpty()) {
                        stringResource(R.string.vault_count, data.moments.size, data.trails.size)
                    } else null,
                ).joinDots(),
                color = c.onSurfaceVariant,
                fontSize = 12.sp,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
        Icon(Icons.AutoMirrored.Rounded.KeyboardArrowRight, null, tint = c.onSurfaceVariant, modifier = Modifier.size(20.dp))
    }
}

private fun momentCard(moment: VaultMoment): VideoItem = moment.video ?: VideoItem(
    id = moment.videoId,
    title = moment.videoId,
    channel = "",
    channelUrl = null,
    thumbnail = null,
    avatar = null,
    durationSec = 0,
    views = 0,
    uploaded = null,
)

/**
 * Knowledge Vault: search all notes, moments, Focus Trails, local videos and local playlists
 * kept on this phone. Export everything as plain text, delete individual moments/steps/trails,
 * or clear all moments and trails at once. Guest Mode shows nothing.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun VaultSheet(
    onOpen: (VideoItem) -> Unit,
    onOpenAt: (VideoItem, Long) -> Unit,
    onOpenPlaylist: (PlaylistRef) -> Unit,
    onOpenTrail: (String) -> Unit,
    onDismiss: () -> Unit,
) {
    val c = MaterialTheme.colorScheme
    val context = LocalContext.current
    val data = currentVault()
    var query by remember { mutableStateOf("") }
    var confirming by remember { mutableStateOf(false) }
    val hits = vaultSearch(data, query)
    val exportSubject = stringResource(R.string.vault_export_subject)

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        containerColor = c.surfaceContainerLow,
    ) {
        Column(Modifier.fillMaxWidth().navigationBarsPadding().padding(horizontal = 20.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text(
                        stringResource(R.string.vault_title),
                        fontFamily = RoundedHeavy,
                        fontWeight = FontWeight.ExtraBold,
                        fontSize = 22.sp,
                    )
                    Spacer(Modifier.height(2.dp))
                    Text(
                        stringResource(R.string.vault_subtitle),
                        color = c.onSurfaceVariant,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold,
                    )
                }
                Box(Modifier.size(44.dp).pressable(onClick = onDismiss), contentAlignment = Alignment.Center) {
                    Icon(Icons.Rounded.Close, stringResource(R.string.ui_close), tint = c.onSurfaceVariant, modifier = Modifier.size(21.dp))
                }
            }
            Spacer(Modifier.height(10.dp))
            Row(
                Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(16.dp))
                    .background(c.surfaceContainerHigh)
                    .padding(horizontal = 14.dp, vertical = 11.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Icon(Icons.Rounded.Search, null, tint = c.primary, modifier = Modifier.size(19.dp))
                Spacer(Modifier.width(10.dp))
                Box(Modifier.weight(1f)) {
                    if (query.isEmpty()) {
                        Text(stringResource(R.string.vault_search_hint), color = c.onSurfaceVariant, fontSize = 15.sp, fontWeight = FontWeight.Medium)
                    }
                    BasicTextField(
                        value = query,
                        onValueChange = { query = it },
                        singleLine = true,
                        textStyle = TextStyle(color = c.onSurface, fontSize = 15.sp, fontWeight = FontWeight.SemiBold),
                        cursorBrush = SolidColor(c.primary),
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
                if (query.isNotEmpty()) {
                    Box(Modifier.size(36.dp).pressable { query = "" }, contentAlignment = Alignment.Center) {
                        Icon(Icons.Rounded.Close, stringResource(R.string.ui_close), tint = c.onSurfaceVariant, modifier = Modifier.size(17.dp))
                    }
                }
            }
            if (data.moments.isNotEmpty() || data.trails.isNotEmpty()) {
                Spacer(Modifier.height(10.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Row(
                        Modifier
                            .pressable(pressedScale = 0.96f) {
                                shareVaultText(context, vaultExportText(data), exportSubject)
                            }
                            .clip(CircleShape)
                            .background(c.surfaceContainerHigh)
                            .padding(horizontal = 13.dp, vertical = 9.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Icon(Icons.Rounded.Share, null, tint = c.primary, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(stringResource(R.string.vault_export), color = c.primary, fontSize = 12.sp, fontWeight = FontWeight.ExtraBold)
                    }
                    Spacer(Modifier.width(8.dp))
                    Row(
                        Modifier
                            .pressable(pressedScale = 0.96f) { confirming = true }
                            .clip(CircleShape)
                            .background(c.surfaceContainerHigh)
                            .padding(horizontal = 13.dp, vertical = 9.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Icon(Icons.Rounded.DeleteSweep, null, tint = c.error, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(stringResource(R.string.vault_clear), color = c.error, fontSize = 12.sp, fontWeight = FontWeight.ExtraBold)
                    }
                }
            }
            Spacer(Modifier.height(8.dp))
            if (hits.isEmpty()) {
                if (query.isBlank()) {
                    EmptyState(
                        icon = Icons.Rounded.Bookmark,
                        title = stringResource(R.string.vault_empty_title),
                        body = stringResource(R.string.vault_empty_body),
                    )
                } else {
                    Text(
                        stringResource(R.string.vault_no_results),
                        color = c.onSurfaceVariant,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.SemiBold,
                        modifier = Modifier.padding(vertical = 24.dp),
                    )
                }
            } else {
                LazyColumn(Modifier.fillMaxWidth().heightIn(max = 520.dp)) {
                    var lastGroup = ""
                    hits.forEach { hit ->
                        val group = when (hit) {
                            is VaultHit.Moment -> "m"
                            is VaultHit.Trail -> "t"
                            is VaultHit.Step -> ""
                            is VaultHit.Video -> ""
                            is VaultHit.Playlist -> "p"
                        }
                        if (query.isBlank() && group.isNotEmpty() && group != lastGroup) {
                            lastGroup = group
                            item(key = "vault-header-$group") {
                                Text(
                                    stringResource(
                                        when (group) {
                                            "m" -> R.string.vault_section_moments
                                            "t" -> R.string.vault_section_trails
                                            else -> R.string.vault_section_playlists
                                        },
                                    ),
                                    color = c.onSurfaceVariant,
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                    letterSpacing = 0.6.sp,
                                    modifier = Modifier.padding(start = 4.dp, top = 8.dp, bottom = 4.dp),
                                )
                            }
                        }
                        item(key = hit.key) {
                            VaultRow(
                                hit = hit,
                                onOpen = onOpen,
                                onOpenAt = onOpenAt,
                                onOpenPlaylist = onOpenPlaylist,
                                onOpenTrail = onOpenTrail,
                                onDeleteMoment = { moment -> Moments.remove(moment.videoId, moment.ms) },
                                onDeleteTrail = { trail -> FocusTrails.delete(trail.id) },
                                onRemoveStep = { trail, step -> FocusTrails.removeStep(trail.id, step.video.id) },
                            )
                        }
                    }
                }
            }
            Spacer(Modifier.height(16.dp))
        }
    }

    if (confirming) {
        val momentCount = data.moments.size
        val trailCount = data.trails.size
        AlertDialog(
            onDismissRequest = { confirming = false },
            title = {
                Text(
                    stringResource(R.string.vault_clear_title),
                    fontFamily = RoundedHeavy,
                    fontWeight = FontWeight.ExtraBold,
                    fontSize = 18.sp,
                )
            },
            text = { Text(stringResource(R.string.vault_clear_body, momentCount, trailCount)) },
            confirmButton = {
                TextButton(onClick = {
                    Moments.clear()
                    FocusTrails.trails.toList().forEach { FocusTrails.delete(it.id) }
                    confirming = false
                }) { Text(stringResource(R.string.vault_clear_confirm), color = c.error) }
            },
            dismissButton = {
                TextButton(onClick = { confirming = false }) { Text(stringResource(R.string.ui_cancel)) }
            },
            containerColor = c.surfaceContainerHigh,
        )
    }
}

@Composable
private fun VaultRow(
    hit: VaultHit,
    onOpen: (VideoItem) -> Unit,
    onOpenAt: (VideoItem, Long) -> Unit,
    onOpenPlaylist: (PlaylistRef) -> Unit,
    onOpenTrail: (String) -> Unit,
    onDeleteMoment: (VaultMoment) -> Unit,
    onDeleteTrail: (FocusTrail) -> Unit,
    onRemoveStep: (FocusTrail, TrailStep) -> Unit,
) {
    val c = MaterialTheme.colorScheme
    val icon: ImageVector
    val title: String
    val line: String
    val action: () -> Unit
    val delete: (() -> Unit)?
    val deleteLabel: String?
    when (hit) {
        is VaultHit.Moment -> {
            val m = hit.moment
            val videoTitle = m.video?.title?.takeIf { it.isNotBlank() }
            icon = Icons.Rounded.Bookmark
            title = m.note.ifBlank { videoTitle ?: m.videoId }
            line = listOfNotNull(videoTitle?.takeIf { m.note.isNotBlank() }, momentClock(m.ms)).joinDots()
            action = { onOpenAt(momentCard(m), m.ms) }
            delete = { onDeleteMoment(m) }
            deleteLabel = stringResource(R.string.vault_delete_moment)
        }
        is VaultHit.Trail -> {
            val trail = hit.trail
            icon = Icons.Rounded.Toc
            title = trail.title
            line = listOfNotNull(
                trail.goal.takeIf { it.isNotBlank() },
                stringResource(R.string.vault_trail_snippet, trailDoneCount(trail), trail.steps.size),
            ).joinDots()
            action = { onOpenTrail(trail.id) }
            delete = { onDeleteTrail(trail) }
            deleteLabel = stringResource(R.string.vault_delete_trail)
        }
        is VaultHit.Step -> {
            val step = hit.step
            icon = Icons.AutoMirrored.Rounded.PlaylistPlay
            title = step.video.title
            val detail = step.why.ifBlank { step.note }
            line = listOfNotNull(
                hit.trail.title,
                trailLevelLabel(step.level),
                detail.takeIf { it.isNotBlank() },
            ).joinDots()
            action = { onOpen(step.video) }
            delete = { onRemoveStep(hit.trail, step) }
            deleteLabel = stringResource(R.string.vault_remove_step)
        }
        is VaultHit.Video -> {
            val entry = hit.entry
            icon = when (entry.source) {
                VaultSource.History -> Icons.Rounded.History
                VaultSource.Download -> Icons.Rounded.DownloadDone
                VaultSource.Playlist -> Icons.Rounded.LibraryAdd
            }
            title = entry.video.title
            val source = when (entry.source) {
                VaultSource.History -> stringResource(R.string.vault_source_history)
                VaultSource.Download -> stringResource(R.string.vault_source_download)
                VaultSource.Playlist -> stringResource(R.string.vault_source_playlist, entry.detail.orEmpty())
            }
            line = listOfNotNull(entry.video.channel.takeIf { it.isNotBlank() }, source).joinDots()
            action = { onOpen(entry.video) }
            delete = null
            deleteLabel = null
        }
        is VaultHit.Playlist -> {
            val playlist = hit.playlist
            icon = Icons.Rounded.LibraryAdd
            title = playlist.title
            line = stringResource(R.string.vault_playlist_subtitle, playlist.videos.size)
            action = {
                onOpenPlaylist(PlaylistRef(playlist.id, playlist.title, playlist.videos.firstOrNull()?.thumbnail, null))
            }
            delete = null
            deleteLabel = null
        }
    }
    Row(
        Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp)
            .clip(RoundedCornerShape(18.dp))
            .background(c.surfaceContainerHigh)
            .pressable(pressedScale = 0.98f, onClick = action)
            .padding(start = 12.dp, end = 4.dp, top = 9.dp, bottom = 9.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            Modifier.size(36.dp).clip(CircleShape).background(c.surfaceContainerHighest),
            contentAlignment = Alignment.Center,
        ) {
            Icon(icon, null, tint = c.primary, modifier = Modifier.size(18.dp))
        }
        Spacer(Modifier.width(10.dp))
        Column(Modifier.weight(1f)) {
            Text(title, fontWeight = FontWeight.Bold, fontSize = 14.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
            if (line.isNotBlank()) {
                Spacer(Modifier.height(2.dp))
                Text(line, color = c.onSurfaceVariant, fontSize = 12.sp, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
        }
        val deleteAction = delete
        val deleteText = deleteLabel
        if (deleteAction != null && deleteText != null) {
            Box(
                Modifier.size(40.dp).pressable(pressedScale = 0.94f, onClick = deleteAction),
                contentAlignment = Alignment.Center,
            ) {
                Icon(Icons.Rounded.Delete, deleteText, tint = c.onSurfaceVariant, modifier = Modifier.size(18.dp))
            }
        } else {
            Spacer(Modifier.width(8.dp))
        }
    }
}
