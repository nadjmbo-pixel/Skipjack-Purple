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
import androidx.compose.material.icons.rounded.Bookmark
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.DeleteSweep
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.LocalTextStyle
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/** Library entry into the on-phone Video Memory (moments, notes, export, delete). */
@Composable
fun MemoryTile(onClick: () -> Unit, modifier: Modifier = Modifier) {
    val c = MaterialTheme.colorScheme
    val count = Moments.byVideo.values.sumOf { it.size }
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
            Text(stringResource(R.string.memory_title), fontWeight = FontWeight.ExtraBold, fontSize = 16.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Spacer(Modifier.height(2.dp))
            Text(
                listOfNotNull(
                    stringResource(R.string.memory_tile_subtitle),
                    count.takeIf { it > 0 }?.let { stringResource(R.string.memory_count, it) },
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

private fun shareMemoryText(context: Context, text: String, subject: String) {
    val send = android.content.Intent(android.content.Intent.ACTION_SEND)
        .setType("text/plain")
        .putExtra(android.content.Intent.EXTRA_TEXT, text)
        .putExtra(android.content.Intent.EXTRA_SUBJECT, subject)
    context.startActivity(android.content.Intent.createChooser(send, subject))
}

/**
 * All saved moments and notes on the phone, grouped by video: play any moment at its exact
 * timestamp, edit a note, delete a single moment or one video's memories, export as text.
 * Works fully offline; nothing is uploaded.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MomentsSheet(
    onOpenAt: (VideoItem, Long) -> Unit,
    onDismiss: () -> Unit,
) {
    val c = MaterialTheme.colorScheme
    val context = LocalContext.current
    val byVideo = Moments.byVideo
    val total = byVideo.values.sumOf { it.size }
    var editing by remember { mutableStateOf<Triple<String, Moment, String>?>(null) }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        containerColor = c.surfaceContainerLow,
    ) {
        Column(Modifier.fillMaxWidth().navigationBarsPadding().padding(horizontal = 20.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text(
                        stringResource(R.string.memory_title),
                        fontFamily = RoundedHeavy,
                        fontWeight = FontWeight.ExtraBold,
                        fontSize = 22.sp,
                    )
                    Spacer(Modifier.height(2.dp))
                    Text(
                        stringResource(R.string.memory_subtitle),
                        color = c.onSurfaceVariant,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold,
                    )
                }
                Box(Modifier.size(44.dp).pressable(onClick = onDismiss), contentAlignment = Alignment.Center) {
                    Icon(Icons.Rounded.Close, stringResource(R.string.ui_close), tint = c.onSurfaceVariant, modifier = Modifier.size(21.dp))
                }
            }
            if (total > 0) {
                Spacer(Modifier.height(8.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Row(
                        Modifier
                            .pressable(pressedScale = 0.96f) {
                                val text = momentsExportText(byVideo) { id -> rememberedVideo(id)?.title }
                                shareMemoryText(context, text, str(R.string.memory_export_subject))
                            }
                            .clip(CircleShape)
                            .background(c.surfaceContainerHigh)
                            .padding(horizontal = 14.dp, vertical = 9.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Icon(Icons.Rounded.Share, null, tint = c.primary, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(stringResource(R.string.memory_export), color = c.primary, fontSize = 13.sp, fontWeight = FontWeight.ExtraBold)
                    }
                    Spacer(Modifier.width(10.dp))
                    Row(
                        Modifier
                            .pressable(pressedScale = 0.96f) { Moments.clear() }
                            .clip(CircleShape)
                            .background(c.surfaceContainerHigh)
                            .padding(horizontal = 14.dp, vertical = 9.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Icon(Icons.Rounded.DeleteSweep, null, tint = c.onSurfaceVariant, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(stringResource(R.string.memory_clear), color = c.onSurfaceVariant, fontSize = 13.sp, fontWeight = FontWeight.ExtraBold)
                    }
                }
            }
            Spacer(Modifier.height(8.dp))
            if (byVideo.isEmpty()) {
                EmptyState(
                    icon = Icons.Rounded.Bookmark,
                    title = stringResource(R.string.memory_empty_title),
                    body = stringResource(R.string.memory_empty_body),
                )
            } else {
                LazyColumn(Modifier.fillMaxWidth().heightIn(max = 540.dp)) {
                    byVideo.entries.sortedBy { it.key }.forEach { (id, moments) ->
                        val video = rememberedVideo(id)
                        val title = video?.title?.takeIf { it.isNotBlank() } ?: id
                        item(key = "head-$id") {
                            Row(
                                Modifier.fillMaxWidth().padding(top = 10.dp, bottom = 4.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Column(Modifier.weight(1f)) {
                                    Text(title, fontWeight = FontWeight.ExtraBold, fontSize = 15.sp, maxLines = 2, overflow = TextOverflow.Ellipsis)
                                    video?.channel?.takeIf { it.isNotBlank() }?.let { channel ->
                                        Text(channel, color = c.onSurfaceVariant, fontSize = 12.sp, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                    }
                                }
                                Box(
                                    Modifier.size(40.dp).pressable {
                                        Moments.removeVideo(id)
                                        if (editing?.first == id) editing = null
                                    },
                                    contentAlignment = Alignment.Center,
                                ) {
                                    Icon(Icons.Rounded.DeleteSweep, stringResource(R.string.memory_delete_video, title), tint = c.onSurfaceVariant, modifier = Modifier.size(19.dp))
                                }
                            }
                        }
                        moments.forEach { m ->
                            item(key = "m-$id-${m.ms}") {
                                Row(
                                    Modifier.fillMaxWidth().padding(vertical = 4.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Row(
                                        Modifier.weight(1f).pressable(pressedScale = 0.98f) {
                                            val item = video ?: VideoItem(
                                                id = id, title = title, channel = "", channelUrl = null, thumbnail = null,
                                                avatar = null, durationSec = 0, views = -1, uploaded = null,
                                            )
                                            onOpenAt(item, m.ms)
                                        }.padding(vertical = 4.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                    ) {
                                        Box(
                                            Modifier.clip(CircleShape).background(c.primaryContainer).padding(horizontal = 9.dp, vertical = 4.dp),
                                        ) {
                                            Text(
                                                formatDuration(m.ms),
                                                color = c.onPrimaryContainer,
                                                fontSize = 12.sp,
                                                fontWeight = FontWeight.ExtraBold,
                                            )
                                        }
                                        Spacer(Modifier.width(10.dp))
                                        Column(Modifier.weight(1f)) {
                                            Text(
                                                m.note.ifBlank { stringResource(R.string.memory_no_note) },
                                                fontWeight = FontWeight.SemiBold,
                                                fontSize = 14.sp,
                                                color = if (m.note.isBlank()) c.onSurfaceVariant else c.onSurface,
                                                maxLines = 3,
                                                overflow = TextOverflow.Ellipsis,
                                            )
                                        }
                                    }
                                    Box(
                                        Modifier.size(40.dp).pressable { editing = Triple(id, m, m.note) },
                                        contentAlignment = Alignment.Center,
                                    ) {
                                        Icon(Icons.Rounded.Edit, stringResource(R.string.memory_edit), tint = c.onSurfaceVariant, modifier = Modifier.size(18.dp))
                                    }
                                    Box(
                                        Modifier.size(40.dp).pressable { Moments.remove(id, m.ms) },
                                        contentAlignment = Alignment.Center,
                                    ) {
                                        Icon(
                                            Icons.Rounded.Delete,
                                            stringResource(R.string.memory_delete_note, formatDuration(m.ms)),
                                            tint = c.onSurfaceVariant,
                                            modifier = Modifier.size(18.dp),
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
            Spacer(Modifier.height(14.dp))
        }
    }

    editing?.let { (id, moment, initialNote) ->
        var note by remember(id, moment.ms) { mutableStateOf(initialNote) }
        AlertDialog(
            onDismissRequest = { editing = null },
            title = { Text(stringResource(R.string.memory_edit_title), fontFamily = RoundedHeavy, fontWeight = FontWeight.ExtraBold, fontSize = 18.sp) },
            text = {
                Column {
                    Text(formatDuration(moment.ms), color = c.onSurfaceVariant, fontSize = 13.sp, fontWeight = FontWeight.Bold)
                    Spacer(Modifier.height(10.dp))
                    BasicTextField(
                        value = note,
                        onValueChange = { note = it },
                        textStyle = LocalTextStyle.current.merge(TextStyle(color = c.onSurface, fontSize = 15.sp)),
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(14.dp))
                            .background(c.surfaceContainerHighest)
                            .padding(12.dp),
                    )
                }
            },
            confirmButton = {
                TextButton(onClick = {
                    Moments.update(id, moment.ms, moment.ms, note)
                    editing = null
                }) { Text(stringResource(R.string.moment_save)) }
            },
            dismissButton = {
                Row {
                    TextButton(onClick = {
                        Moments.remove(id, moment.ms)
                        editing = null
                    }) { Text(stringResource(R.string.moment_remove), color = c.error) }
                    TextButton(onClick = { editing = null }) { Text(stringResource(R.string.ui_cancel)) }
                }
            },
            containerColor = c.surfaceContainerHigh,
        )
    }
}
