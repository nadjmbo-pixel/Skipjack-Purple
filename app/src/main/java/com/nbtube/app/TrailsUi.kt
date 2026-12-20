package com.nbtube.app

import android.content.Context
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.DeleteSweep
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.RadioButtonUnchecked
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.Toc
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

private fun sharePlainText(context: Context, text: String, title: String) {
    val send = android.content.Intent(android.content.Intent.ACTION_SEND)
        .setType("text/plain")
        .putExtra(android.content.Intent.EXTRA_TEXT, text)
        .putExtra(android.content.Intent.EXTRA_SUBJECT, title)
    context.startActivity(android.content.Intent.createChooser(send, title))
}

/** Library entry into local Focus Trails. */
@Composable
fun TrailsTile(onClick: () -> Unit, modifier: Modifier = Modifier) {
    val c = MaterialTheme.colorScheme
    val count = FocusTrails.trails.size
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
            Icon(Icons.Rounded.Toc, null, tint = c.onPrimaryContainer, modifier = Modifier.size(22.dp))
        }
        Spacer(Modifier.width(14.dp))
        Column(Modifier.weight(1f)) {
            Text(stringResource(R.string.trail_title), fontWeight = FontWeight.ExtraBold, fontSize = 16.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Spacer(Modifier.height(2.dp))
            Text(
                listOfNotNull(
                    stringResource(R.string.trail_tile_subtitle),
                    count.takeIf { it > 0 }?.let { stringResource(R.string.trail_count, it) },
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

@Composable
internal fun trailLevelLabel(level: TrailLevel): String = stringResource(
    when (level) {
        TrailLevel.Beginner -> R.string.trail_beginner
        TrailLevel.Intermediate -> R.string.trail_intermediate
        TrailLevel.Advanced -> R.string.trail_advanced
    },
)

private data class StepEdit(val trailId: String, val videoId: String, val why: Boolean, val initial: String)

/**
 * Focus Trails: create manual learning paths, add videos from any video menu, set level,
 * explain why each video is included, take notes, mark progress, reorder or remove steps,
 * export as text and delete trails. Stored only on this phone.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TrailsSheet(
    onOpen: (VideoItem) -> Unit,
    onDismiss: () -> Unit,
    startTrailId: String? = null,
) {
    val c = MaterialTheme.colorScheme
    val context = LocalContext.current
    val trails = FocusTrails.trails
    var selectedId by remember(startTrailId) {
        mutableStateOf(startTrailId?.takeIf { id -> trails.any { it.id == id } })
    }
    var creating by remember { mutableStateOf(false) }
    var editing by remember { mutableStateOf<StepEdit?>(null) }
    val selected = trails.firstOrNull { it.id == selectedId }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        containerColor = c.surfaceContainerLow,
    ) {
        Column(Modifier.fillMaxWidth().navigationBarsPadding().padding(horizontal = 20.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                if (selected != null) {
                    Box(Modifier.size(44.dp).pressable { selectedId = null }, contentAlignment = Alignment.Center) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, stringResource(R.string.trail_back), tint = c.onSurface, modifier = Modifier.size(21.dp))
                    }
                    Spacer(Modifier.width(4.dp))
                }
                Column(Modifier.weight(1f)) {
                    Text(
                        selected?.title ?: stringResource(R.string.trail_title),
                        fontFamily = RoundedHeavy,
                        fontWeight = FontWeight.ExtraBold,
                        fontSize = 22.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Spacer(Modifier.height(2.dp))
                    Text(
                        stringResource(if (selected == null) R.string.trail_subtitle else R.string.trail_manual_note),
                        color = c.onSurfaceVariant,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                Box(Modifier.size(44.dp).pressable(onClick = onDismiss), contentAlignment = Alignment.Center) {
                    Icon(Icons.Rounded.Close, stringResource(R.string.ui_close), tint = c.onSurfaceVariant, modifier = Modifier.size(21.dp))
                }
            }
            Spacer(Modifier.height(8.dp))

            if (selected == null) {
                Row(Modifier.fillMaxWidth().padding(vertical = 4.dp)) {
                    PillButton(stringResource(R.string.trail_new), { creating = true }, icon = Icons.Rounded.Add)
                }
                Spacer(Modifier.height(8.dp))
                if (trails.isEmpty()) {
                    EmptyState(
                        icon = Icons.Rounded.Toc,
                        title = stringResource(R.string.trail_empty_title),
                        body = stringResource(R.string.trail_empty_body),
                    )
                } else {
                    LazyColumn(Modifier.fillMaxWidth().heightIn(max = 520.dp)) {
                        items(trails, key = { it.id }) { trail ->
                            val done = trailDoneCount(trail)
                            Column(
                                Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 5.dp)
                                    .pressable(pressedScale = 0.98f) { selectedId = trail.id }
                                    .clip(RoundedCornerShape(20.dp))
                                    .background(c.surfaceContainerLow)
                                    .padding(14.dp),
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Column(Modifier.weight(1f)) {
                                        Text(trail.title, fontWeight = FontWeight.ExtraBold, fontSize = 16.sp, maxLines = 2, overflow = TextOverflow.Ellipsis)
                                        if (trail.goal.isNotBlank()) {
                                            Text(trail.goal, color = c.onSurfaceVariant, fontSize = 13.sp, maxLines = 2, overflow = TextOverflow.Ellipsis)
                                        }
                                    }
                                    Box(
                                        Modifier.size(40.dp).pressable {
                                            FocusTrails.delete(trail.id)
                                            if (selectedId == trail.id) selectedId = null
                                        },
                                        contentAlignment = Alignment.Center,
                                    ) {
                                        Icon(Icons.Rounded.Delete, stringResource(R.string.trail_delete), tint = c.onSurfaceVariant, modifier = Modifier.size(19.dp))
                                    }
                                }
                                Spacer(Modifier.height(6.dp))
                                Text(
                                    stringResource(R.string.trail_progress, done, trail.steps.size),
                                    color = c.onSurfaceVariant,
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Bold,
                                )
                                Spacer(Modifier.height(5.dp))
                                TrailProgressBar(done, trail.steps.size)
                            }
                        }
                    }
                }
            } else {
                if (selected.goal.isNotBlank()) {
                    Text(selected.goal, color = c.onSurfaceVariant, fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
                    Spacer(Modifier.height(8.dp))
                }
                val done = trailDoneCount(selected)
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        stringResource(R.string.trail_progress, done, selected.steps.size),
                        color = c.onSurfaceVariant,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.weight(1f),
                    )
                    Row(
                        Modifier
                            .pressable(pressedScale = 0.96f) {
                                val text = FocusTrails.exportText(selected.id)
                                if (text.isNotBlank()) sharePlainText(context, text, selected.title)
                            }
                            .clip(CircleShape)
                            .background(c.surfaceContainerHigh)
                            .padding(horizontal = 12.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Icon(Icons.Rounded.Share, null, tint = c.primary, modifier = Modifier.size(15.dp))
                        Spacer(Modifier.width(5.dp))
                        Text(stringResource(R.string.trail_export), color = c.primary, fontSize = 12.sp, fontWeight = FontWeight.ExtraBold)
                    }
                    Spacer(Modifier.width(8.dp))
                    Box(
                        Modifier.size(40.dp).pressable { FocusTrails.delete(selected.id); selectedId = null },
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(Icons.Rounded.DeleteSweep, stringResource(R.string.trail_delete), tint = c.error, modifier = Modifier.size(19.dp))
                    }
                }
                Spacer(Modifier.height(6.dp))
                TrailProgressBar(done, selected.steps.size)
                Spacer(Modifier.height(8.dp))
                if (selected.steps.isEmpty()) {
                    EmptyState(Icons.Rounded.Toc, stringResource(R.string.trail_empty_title), stringResource(R.string.trail_no_steps))
                } else {
                    LazyColumn(Modifier.fillMaxWidth().heightIn(max = 500.dp)) {
                        items(selected.steps, key = { it.video.id }) { step ->
                            val index = selected.steps.indexOfFirst { it.video.id == step.video.id }
                            Column(
                                Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 5.dp)
                                    .clip(RoundedCornerShape(20.dp))
                                    .background(c.surfaceContainerLow)
                                    .padding(12.dp),
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Box(Modifier.width(88.dp).pressable(pressedScale = 0.97f) { onOpen(step.video) }) {
                                        Thumbnail(step.video.thumbnail, Modifier.fillMaxWidth().aspectRatio(16f / 9f), radius = 14)
                                    }
                                    Spacer(Modifier.width(10.dp))
                                    Column(Modifier.weight(1f)) {
                                        Text(step.video.title, fontWeight = FontWeight.Bold, fontSize = 14.sp, maxLines = 2, overflow = TextOverflow.Ellipsis)
                                        Text(step.video.channel, color = c.onSurfaceVariant, fontSize = 12.sp, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                    }
                                    Box(
                                        Modifier.size(42.dp).pressable { FocusTrails.setDone(selected.id, step.video.id, !step.done) },
                                        contentAlignment = Alignment.Center,
                                    ) {
                                        Icon(
                                            if (step.done) Icons.Rounded.CheckCircle else Icons.Rounded.RadioButtonUnchecked,
                                            stringResource(if (step.done) R.string.trail_mark_not_done else R.string.trail_mark_done),
                                            tint = if (step.done) c.primary else c.onSurfaceVariant,
                                            modifier = Modifier.size(23.dp),
                                        )
                                    }
                                }
                                Spacer(Modifier.height(8.dp))
                                Row(horizontalArrangement = androidx.compose.foundation.layout.Arrangement.spacedBy(6.dp)) {
                                    TrailLevel.entries.forEach { level ->
                                        val on = step.level == level
                                        Text(
                                            trailLevelLabel(level),
                                            color = if (on) c.onPrimaryContainer else c.onSurfaceVariant,
                                            fontSize = 11.sp,
                                            fontWeight = FontWeight.ExtraBold,
                                            modifier = Modifier
                                                .pressable(pressedScale = 0.96f) { FocusTrails.setLevel(selected.id, step.video.id, level) }
                                                .clip(CircleShape)
                                                .background(if (on) c.primaryContainer else c.surfaceContainerHigh)
                                                .padding(horizontal = 10.dp, vertical = 5.dp),
                                        )
                                    }
                                }
                                Spacer(Modifier.height(4.dp))
                                Row(
                                    Modifier.fillMaxWidth().pressable(pressedScale = 0.98f) {
                                        editing = StepEdit(selected.id, step.video.id, why = true, initial = step.why)
                                    }.padding(vertical = 5.dp),
                                    verticalAlignment = Alignment.Top,
                                ) {
                                    Icon(Icons.Rounded.Edit, null, tint = c.onSurfaceVariant, modifier = Modifier.padding(top = 2.dp).size(15.dp))
                                    Spacer(Modifier.width(8.dp))
                                    Column(Modifier.weight(1f)) {
                                        Text(stringResource(R.string.trail_step_why), color = c.onSurfaceVariant, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                                        Text(
                                            step.why.ifBlank { stringResource(R.string.trail_step_why_empty) },
                                            color = if (step.why.isBlank()) c.onSurfaceVariant else c.onSurface,
                                            fontSize = 13.sp,
                                            fontWeight = FontWeight.SemiBold,
                                            maxLines = 3,
                                            overflow = TextOverflow.Ellipsis,
                                        )
                                    }
                                }
                                Row(
                                    Modifier.fillMaxWidth().pressable(pressedScale = 0.98f) {
                                        editing = StepEdit(selected.id, step.video.id, why = false, initial = step.note)
                                    }.padding(vertical = 5.dp),
                                    verticalAlignment = Alignment.Top,
                                ) {
                                    Icon(Icons.Rounded.Edit, null, tint = c.onSurfaceVariant, modifier = Modifier.padding(top = 2.dp).size(15.dp))
                                    Spacer(Modifier.width(8.dp))
                                    Column(Modifier.weight(1f)) {
                                        Text(stringResource(R.string.trail_step_note), color = c.onSurfaceVariant, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                                        Text(
                                            step.note.ifBlank { stringResource(R.string.memory_no_note) },
                                            color = if (step.note.isBlank()) c.onSurfaceVariant else c.onSurface,
                                            fontSize = 13.sp,
                                            fontWeight = FontWeight.SemiBold,
                                            maxLines = 3,
                                            overflow = TextOverflow.Ellipsis,
                                        )
                                    }
                                }
                                Row(Modifier.fillMaxWidth(), horizontalArrangement = androidx.compose.foundation.layout.Arrangement.End) {
                                    Box(
                                        Modifier.size(40.dp).pressable(enabled = index > 0) { FocusTrails.moveStep(selected.id, index, -1) },
                                        contentAlignment = Alignment.Center,
                                    ) {
                                        Icon(
                                            Icons.Rounded.ExpandLess,
                                            stringResource(R.string.trail_move_up),
                                            tint = if (index > 0) c.onSurface else c.onSurfaceVariant.copy(alpha = 0.35f),
                                            modifier = Modifier.size(22.dp),
                                        )
                                    }
                                    Box(
                                        Modifier.size(40.dp).pressable(enabled = index < selected.steps.lastIndex) { FocusTrails.moveStep(selected.id, index, 1) },
                                        contentAlignment = Alignment.Center,
                                    ) {
                                        Icon(
                                            Icons.Rounded.ExpandMore,
                                            stringResource(R.string.trail_move_down),
                                            tint = if (index < selected.steps.lastIndex) c.onSurface else c.onSurfaceVariant.copy(alpha = 0.35f),
                                            modifier = Modifier.size(22.dp),
                                        )
                                    }
                                    Box(
                                        Modifier.size(40.dp).pressable { FocusTrails.removeStep(selected.id, step.video.id) },
                                        contentAlignment = Alignment.Center,
                                    ) {
                                        Icon(
                                            Icons.Rounded.Delete,
                                            stringResource(R.string.trail_remove_step, step.video.title),
                                            tint = c.onSurfaceVariant,
                                            modifier = Modifier.size(19.dp),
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

    if (creating) {
        var name by remember { mutableStateOf("") }
        var goal by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { creating = false },
            title = { Text(stringResource(R.string.trail_new_title), fontFamily = RoundedHeavy, fontWeight = FontWeight.ExtraBold, fontSize = 18.sp) },
            text = {
                Column {
                    TrailField(name, { name = it }, stringResource(R.string.trail_name_hint))
                    Spacer(Modifier.height(10.dp))
                    TrailField(goal, { goal = it }, stringResource(R.string.trail_goal_hint))
                }
            },
            confirmButton = {
                TextButton(onClick = {
                    val id = FocusTrails.create(name, goal)
                    creating = false
                    if (id.isNotEmpty()) selectedId = id
                }) { Text(stringResource(R.string.trail_create)) }
            },
            dismissButton = { TextButton(onClick = { creating = false }) { Text(stringResource(R.string.ui_cancel)) } },
            containerColor = c.surfaceContainerHigh,
        )
    }

    editing?.let { edit ->
        var text by remember(edit) { mutableStateOf(edit.initial) }
        AlertDialog(
            onDismissRequest = { editing = null },
            title = {
                Text(
                    stringResource(if (edit.why) R.string.trail_edit_why else R.string.trail_edit_note),
                    fontFamily = RoundedHeavy,
                    fontWeight = FontWeight.ExtraBold,
                    fontSize = 18.sp,
                )
            },
            text = { TrailField(text, { text = it }, "") },
            confirmButton = {
                TextButton(onClick = {
                    if (edit.why) FocusTrails.setWhy(edit.trailId, edit.videoId, text) else FocusTrails.setNote(edit.trailId, edit.videoId, text)
                    editing = null
                }) { Text(stringResource(R.string.moment_save)) }
            },
            dismissButton = { TextButton(onClick = { editing = null }) { Text(stringResource(R.string.ui_cancel)) } },
            containerColor = c.surfaceContainerHigh,
        )
    }
}

@Composable
private fun TrailProgressBar(done: Int, total: Int) {
    val c = MaterialTheme.colorScheme
    val fraction = if (total <= 0) 0f else done.toFloat() / total
    Box(Modifier.fillMaxWidth().height(6.dp).clip(CircleShape).background(c.surfaceContainerHigh)) {
        if (fraction > 0f) Box(Modifier.fillMaxWidth(fraction).height(6.dp).clip(CircleShape).background(c.primary))
    }
}

@Composable
private fun TrailField(value: String, onChange: (String) -> Unit, hint: String) {
    val c = MaterialTheme.colorScheme
    BasicTextField(
        value = value,
        onValueChange = onChange,
        textStyle = LocalTextStyle.current.merge(TextStyle(color = c.onSurface, fontSize = 15.sp)),
        modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp)).background(c.surfaceContainerHighest).padding(12.dp),
    )
    if (value.isEmpty() && hint.isNotBlank()) {
        Text(hint, color = c.onSurfaceVariant, fontSize = 12.sp, fontWeight = FontWeight.SemiBold, modifier = Modifier.padding(start = 12.dp, top = 3.dp))
    }
}

/**
 * Adds one video to an existing trail or creates a new trail with it. Opened from any video's
 * long-press menu. Never recommends or auto-classifies: the user writes the trail and reason.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TrailPickerSheet(
    video: VideoItem,
    onMessage: (String) -> Unit,
    onDismiss: () -> Unit,
) {
    val c = MaterialTheme.colorScheme
    val trails = FocusTrails.trails
    var name by remember { mutableStateOf("") }
    var duplicate by remember { mutableStateOf(false) }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        containerColor = c.surfaceContainerLow,
    ) {
        Column(Modifier.fillMaxWidth().navigationBarsPadding().padding(horizontal = 20.dp)) {
            Text(
                stringResource(R.string.trail_picker_title),
                fontFamily = RoundedHeavy,
                fontWeight = FontWeight.ExtraBold,
                fontSize = 22.sp,
            )
            Spacer(Modifier.height(10.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(Modifier.width(88.dp)) {
                    Thumbnail(video.thumbnail, Modifier.fillMaxWidth().aspectRatio(16f / 9f), radius = 14)
                }
                Spacer(Modifier.width(10.dp))
                Column(Modifier.weight(1f)) {
                    Text(video.title, fontWeight = FontWeight.Bold, fontSize = 14.sp, maxLines = 2, overflow = TextOverflow.Ellipsis)
                    Text(video.channel, color = c.onSurfaceVariant, fontSize = 12.sp, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
            }
            Spacer(Modifier.height(12.dp))
            if (trails.isNotEmpty()) {
                LazyColumn(Modifier.fillMaxWidth().heightIn(max = 240.dp)) {
                    items(trails, key = { it.id }) { trail ->
                        Row(
                            Modifier
                                .fillMaxWidth()
                                .padding(vertical = 4.dp)
                                .pressable(pressedScale = 0.98f) {
                                    if (FocusTrails.addVideo(trail.id, video)) {
                                        onMessage(str(R.string.trail_added, trail.title))
                                        onDismiss()
                                    } else {
                                        duplicate = true
                                    }
                                }
                                .clip(RoundedCornerShape(18.dp))
                                .background(c.surfaceContainerLow)
                                .padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Column(Modifier.weight(1f)) {
                                Text(trail.title, fontWeight = FontWeight.ExtraBold, fontSize = 14.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                Text(
                                    stringResource(R.string.trail_progress, trailDoneCount(trail), trail.steps.size),
                                    color = c.onSurfaceVariant, fontSize = 12.sp, fontWeight = FontWeight.SemiBold,
                                )
                            }
                            Icon(Icons.Rounded.Add, null, tint = c.primary, modifier = Modifier.size(20.dp))
                        }
                    }
                }
            }
            if (duplicate) {
                Text(stringResource(R.string.trail_already), color = c.onSurfaceVariant, fontSize = 12.sp, fontWeight = FontWeight.SemiBold, modifier = Modifier.padding(top = 4.dp))
            }
            Spacer(Modifier.height(10.dp))
            Text(stringResource(R.string.trail_picker_new), fontWeight = FontWeight.ExtraBold, fontSize = 14.sp)
            Spacer(Modifier.height(6.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(Modifier.weight(1f)) {
                    TrailField(name, { name = it; duplicate = false }, stringResource(R.string.trail_name_hint))
                }
                Spacer(Modifier.width(10.dp))
                PillButton(stringResource(R.string.trail_create), {
                    val title = name.trim()
                    val id = FocusTrails.create(title)
                    if (id.isNotEmpty() && FocusTrails.addVideo(id, video)) {
                        onMessage(str(R.string.trail_added, title))
                        onDismiss()
                    }
                }, icon = Icons.Rounded.Add)
            }
            Spacer(Modifier.height(18.dp))
        }
    }
}
