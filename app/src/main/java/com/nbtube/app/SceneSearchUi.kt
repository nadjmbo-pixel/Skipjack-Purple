package com.nbtube.app

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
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
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ClearAll
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.CloudOff
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.SearchOff
import androidx.compose.material.icons.rounded.Subtitles
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.draw.clip
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

/**
 * One timestamped transcript match: actual saved caption excerpt, video card, source label and
 * the time playback starts at. Tapping opens the video exactly there.
 */
@Composable
fun SceneMatchRow(
    result: SceneSearchResult,
    modifier: Modifier = Modifier,
    onClick: () -> Unit,
) {
    val c = MaterialTheme.colorScheme
    val video = result.video.toVideoItem()
    val time = formatDuration(result.startMs)
    Row(
        modifier
            .fillMaxWidth()
            .pressable(pressedScale = 0.98f, onClick = onClick)
            .padding(vertical = 8.dp),
        verticalAlignment = Alignment.Top,
    ) {
        Box(Modifier.width(124.dp)) {
            Thumbnail(result.video.thumbnail, Modifier.fillMaxWidth().aspectRatio(16f / 9f), radius = 16)
            if (result.video.durationSec > 0) {
                DurationPill(result.video.durationSec, Modifier.align(Alignment.BottomEnd).padding(6.dp), small = true)
            }
        }
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f)) {
            Text(
                result.excerpt,
                fontSize = 14.sp,
                lineHeight = 19.sp,
                fontWeight = FontWeight.SemiBold,
                maxLines = 3,
                overflow = TextOverflow.Ellipsis,
            )
            Spacer(Modifier.height(6.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                Row(
                    Modifier.clip(CircleShape).background(c.primaryContainer).padding(horizontal = 8.dp, vertical = 3.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Icon(Icons.Rounded.Subtitles, null, tint = c.onPrimaryContainer, modifier = Modifier.size(13.dp))
                    Spacer(Modifier.width(4.dp))
                    Text(
                        stringResource(R.string.scene_search_result_source) + " · " + time,
                        color = c.onPrimaryContainer,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.ExtraBold,
                    )
                }
                Spacer(Modifier.width(8.dp))
                Text(
                    video.channel,
                    color = c.onSurfaceVariant,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            Spacer(Modifier.height(4.dp))
            Text(
                video.title,
                color = c.onSurfaceVariant,
                fontSize = 12.sp,
                fontWeight = FontWeight.Medium,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

/**
 * The dedicated local Scene Search sheet: query saved caption lines, see indexing progress,
 * open any match at its exact timestamp, and delete individual videos or the whole index.
 * Nothing leaves the phone; searching works offline.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SceneSearchSheet(
    initialQuery: String,
    onOpenAt: (VideoItem, Long) -> Unit,
    onDismiss: () -> Unit,
) {
    val c = MaterialTheme.colorScheme
    var query by remember { mutableStateOf(initialQuery) }
    var results by remember { mutableStateOf<List<SceneSearchResult>>(emptyList()) }
    var searching by remember { mutableStateOf(false) }
    var failed by remember { mutableStateOf(false) }
    var videos by remember { mutableStateOf<List<SceneVideo>>(emptyList()) }
    var retry by remember { mutableIntStateOf(0) }
    val scope = rememberCoroutineScope()
    val indexing = SceneIndex.indexingIds.size
    val generation = SceneIndex.generation
    val guest = GuestMode.active

    // Reload the saved-caption list whenever the index changes (indexing finished, delete, clear).
    LaunchedEffect(generation) {
        videos = runCatching { SceneIndex.videos() }.getOrDefault(emptyList())
    }
    // Debounced local FTS search; cancellation is expected while typing.
    LaunchedEffect(query, generation, retry) {
        val q = query.trim()
        failed = false
        if (guest || q.isEmpty()) {
            results = emptyList()
            searching = false
            return@LaunchedEffect
        }
        searching = true
        delay(120)
        try {
            val found = SceneIndex.search(q, 40)
            results = found
            searching = false
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            AppLog.w(TAG, "scene search failed", e)
            results = emptyList()
            failed = true
            searching = false
        }
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        containerColor = c.surfaceContainerLow,
    ) {
        Column(Modifier.fillMaxWidth().navigationBarsPadding().padding(horizontal = 20.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text(
                        stringResource(R.string.scene_search_title),
                        fontFamily = RoundedHeavy,
                        fontWeight = FontWeight.ExtraBold,
                        fontSize = 22.sp,
                    )
                    Spacer(Modifier.height(2.dp))
                    Text(
                        stringResource(R.string.scene_search_privacy),
                        color = c.onSurfaceVariant,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold,
                        lineHeight = 16.sp,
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
                    .height(54.dp)
                    .clip(CircleShape)
                    .background(c.surfaceContainerHigh)
                    .padding(start = 18.dp, end = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Icon(Icons.Rounded.Subtitles, null, tint = c.primary, modifier = Modifier.size(20.dp))
                Spacer(Modifier.width(10.dp))
                Box(Modifier.weight(1f)) {
                    if (query.isEmpty()) {
                        Text(
                            stringResource(R.string.scene_search_hint),
                            color = c.onSurfaceVariant,
                            fontSize = 15.sp,
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                    BasicTextField(
                        value = query,
                        onValueChange = { query = it },
                        singleLine = true,
                        enabled = !guest,
                        textStyle = OwnDirectionText.merge(TextStyle(color = c.onSurface, fontSize = 15.sp, fontWeight = FontWeight.SemiBold)),
                        cursorBrush = SolidColor(c.primary),
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
                if (query.isNotEmpty()) {
                    Box(Modifier.size(44.dp).pressable { query = "" }, contentAlignment = Alignment.Center) {
                        Icon(Icons.Rounded.Close, stringResource(R.string.ui_clear_search), tint = c.onSurfaceVariant, modifier = Modifier.size(19.dp))
                    }
                }
            }
            if (!guest && (indexing > 0 || videos.isNotEmpty())) {
                Row(
                    Modifier.fillMaxWidth().padding(top = 10.dp, start = 4.dp, end = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    if (indexing > 0) {
                        CircularProgressIndicator(color = c.primary, strokeWidth = 2.dp, modifier = Modifier.size(14.dp))
                        Spacer(Modifier.width(8.dp))
                        Text(
                            stringResource(R.string.scene_search_indexing, indexing),
                            color = c.onSurfaceVariant,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold,
                            modifier = Modifier.weight(1f),
                        )
                    } else {
                        val segments = videos.sumOf { it.segments }
                        Text(
                            stringResource(R.string.scene_search_indexed, videos.size, segments),
                            color = c.onSurfaceVariant,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold,
                            modifier = Modifier.weight(1f),
                        )
                    }
                }
            }
            Spacer(Modifier.height(8.dp))
            when {
                guest -> EmptyState(
                    icon = Icons.Rounded.Subtitles,
                    title = stringResource(R.string.scene_search_title),
                    body = stringResource(R.string.scene_search_guest),
                )
                query.isBlank() -> LazyColumn(Modifier.fillMaxWidth().heightIn(max = 520.dp)) {
                    if (videos.isEmpty()) item(key = "empty-index") {
                        EmptyState(
                            icon = Icons.Rounded.Subtitles,
                            title = stringResource(R.string.scene_search_empty_title),
                            body = stringResource(R.string.scene_search_empty_index_body),
                        )
                    } else {
                        item(key = "saved-header") {
                            Row(
                                Modifier.fillMaxWidth().padding(horizontal = 4.dp, vertical = 4.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                SectionTitle(stringResource(R.string.scene_search_indexed_title), Modifier.weight(1f))
                                Row(
                                    Modifier.pressable(pressedScale = 0.96f) { scope.launch { SceneIndex.clear() } }.padding(8.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Icon(Icons.Rounded.ClearAll, null, tint = c.primary, modifier = Modifier.size(18.dp))
                                    Spacer(Modifier.width(4.dp))
                                    Text(
                                        stringResource(R.string.scene_search_clear),
                                        color = c.primary,
                                        fontSize = 13.sp,
                                        fontWeight = FontWeight.ExtraBold,
                                    )
                                }
                            }
                        }
                        items(videos, key = { it.videoId }) { video ->
                            Row(
                                Modifier.fillMaxWidth().padding(vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Box(Modifier.width(108.dp)) {
                                    Thumbnail(video.thumbnail, Modifier.fillMaxWidth().aspectRatio(16f / 9f), radius = 14)
                                }
                                Spacer(Modifier.width(12.dp))
                                Column(Modifier.weight(1f)) {
                                    Text(video.title, fontWeight = FontWeight.Bold, fontSize = 14.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                    Spacer(Modifier.height(2.dp))
                                    Text(
                                        listOfNotNull(video.channel.ifBlank { null }, stringResource(R.string.scene_search_lines, video.segments) + " · " + formatDuration(video.durationSec * 1000L)).joinDots(),
                                        color = c.onSurfaceVariant,
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                }
                                Box(
                                    Modifier.size(44.dp).pressable { scope.launch { SceneIndex.deleteVideo(video.videoId) } },
                                    contentAlignment = Alignment.Center,
                                ) {
                                    Icon(
                                        Icons.Rounded.Delete,
                                        stringResource(R.string.scene_search_delete, video.title),
                                        tint = c.onSurfaceVariant,
                                        modifier = Modifier.size(20.dp),
                                    )
                                }
                            }
                        }
                    }
                }
                failed -> EmptyState(
                    icon = Icons.Rounded.CloudOff,
                    title = stringResource(R.string.scene_search_error_title),
                    body = stringResource(R.string.scene_search_privacy),
                    action = { PillButton(stringResource(R.string.ui_try_again), { retry++ }) },
                )
                searching && results.isEmpty() -> Box(Modifier.fillMaxWidth().padding(36.dp), Alignment.Center) {
                    CircularProgressIndicator(color = c.primary, strokeWidth = 4.dp, modifier = Modifier.size(30.dp))
                }
                results.isEmpty() -> EmptyState(
                    icon = Icons.Rounded.SearchOff,
                    title = stringResource(R.string.scene_search_empty_title),
                    body = if (videos.isEmpty()) stringResource(R.string.scene_search_empty_index_body)
                    else stringResource(R.string.scene_search_empty_body, query.trim()),
                )
                else -> LazyColumn(Modifier.fillMaxWidth().heightIn(max = 520.dp)) {
                    itemsIndexed(results, key = { i, r -> "${r.key}-$i" }) { _, result ->
                        SceneMatchRow(result) { onOpenAt(result.video.toVideoItem(), result.openAtMs) }
                    }
                }
            }
            Spacer(Modifier.height(14.dp))
        }
    }
}

private const val TAG = "MyTube"
