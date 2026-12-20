package com.nbtube.app

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.ExperimentalMaterial3Api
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/** Fits as many unseen videos as possible into [minutes], shortest first, without going over. */
internal fun fitVideos(videos: List<VideoItem>, minutes: Int): List<VideoItem> {
    val budget = minutes * 60L
    if (budget <= 0) return emptyList()
    val picked = mutableListOf<VideoItem>()
    var used = 0L
    videos.filterNot { WatchedStore.watched(it.id) }
        .filter { it.durationSec in 1..budget }
        .sortedBy { it.durationSec }
        .forEach { v ->
            if (used + v.durationSec <= budget) { picked += v; used += v.durationSec }
        }
    return picked
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TimeFitSheet(onPick: (Int) -> Unit, onDismiss: () -> Unit) {
    val c = MaterialTheme.colorScheme
    var custom by remember { mutableStateOf("") }
    val minutes = custom.toIntOrNull()
    ModalBottomSheet(onDismissRequest = onDismiss, sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true), containerColor = c.surfaceContainerLow) {
        Column(Modifier.fillMaxWidth().navigationBarsPadding().padding(start = 20.dp, end = 20.dp, bottom = 20.dp)) {
            Text(stringResource(R.string.timefit_title), fontFamily = RoundedHeavy, fontWeight = FontWeight.ExtraBold, fontSize = 21.sp)
            Text(
                stringResource(R.string.timefit_line), color = c.onSurfaceVariant, fontSize = 13.sp,
                fontWeight = FontWeight.SemiBold, lineHeight = 18.sp, modifier = Modifier.padding(top = 3.dp),
            )
            Spacer(Modifier.height(18.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf(10, 15, 30, 60).forEach { n ->
                    FilterPill(stringResource(R.string.timefit_minutes, n.toString()), selected = false) { onPick(n) }
                }
            }
            Spacer(Modifier.height(18.dp))
            Text(stringResource(R.string.timefit_custom), color = c.onSurfaceVariant, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
            Spacer(Modifier.height(7.dp))
            Row(
                Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp)).background(c.surfaceContainerHighest).padding(horizontal = 13.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Box(Modifier.width(60.dp), contentAlignment = Alignment.CenterStart) {
                    BasicTextField(
                        value = custom,
                        onValueChange = { custom = it.filter(Char::isDigit).take(3) },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        textStyle = TextStyle(color = c.onSurface, fontSize = 16.sp, fontWeight = FontWeight.Bold),
                        decorationBox = { inner ->
                            if (custom.isEmpty()) Text("0", color = c.onSurfaceVariant, fontSize = 16.sp)
                            inner()
                        },
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
                Text(stringResource(R.string.timefit_minute_unit), color = c.onSurfaceVariant, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                Spacer(Modifier.weight(1f))
                val ready = minutes != null && minutes > 0
                Box(
                    Modifier.clip(RoundedCornerShape(13.dp))
                        .background(if (ready) c.primary else c.surfaceContainerHighest)
                        .pressable(enabled = ready) { minutes?.let(onPick) }
                        .padding(horizontal = 14.dp, vertical = 8.dp),
                ) {
                    Text(
                        stringResource(R.string.timefit_go), color = if (ready) c.onPrimary else c.onSurfaceVariant,
                        fontWeight = FontWeight.ExtraBold, fontSize = 13.sp,
                    )
                }
            }
            Spacer(Modifier.height(4.dp))
        }
    }
}
