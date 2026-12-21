package com.nbtube.app

import android.content.Context
import android.content.Intent
import android.content.SharedPreferences
import android.graphics.Bitmap
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.waitForUpOrCancellation
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.graphics.layer.GraphicsLayer
import androidx.compose.ui.graphics.layer.drawLayer
import androidx.compose.ui.graphics.rememberGraphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.core.content.FileProvider
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.io.FileOutputStream
import java.text.DateFormat
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.Month
import java.time.format.DateTimeFormatter
import java.time.format.FormatStyle
import java.time.format.TextStyle
import java.util.Date
import java.util.Locale

/** A video played on this phone, logged when it opens (not when it finishes). */
data class Played(
    val id: String, val title: String, val channel: String, val seconds: Long, val day: Long,
    /** Hour of day 0–23 when it opened; -1 when unknown. */
    val hour: Int = -1,
    val avatar: String? = null,
)

data class TopChannel(val name: String, val seconds: Long, val avatar: String?)

data class DayStat(val day: Long, val seconds: Long)

data class MonthStat(val month: Int, val seconds: Long)

data class TopicStat(val name: String, val seconds: Long)

data class YearSnapshot(
    val year: Int, val minutes: Long,
    val topChannel: String?, val channelSeconds: Long,
    val topTopic: String?, val topicSeconds: Long,
)

data class WrappedSummary(
    val plays: Int, val minutes: Long, val days: Int, val top: List<TopChannel>,
    /** Seconds watched in each hour of the day, 0–23 (from plays on this phone). */
    val hours: List<Long> = List(24) { 0L },
    /** Longest run of consecutive active days on this phone. */
    val streak: Int = 0,
    val topDay: DayStat? = null,
    val topMonth: MonthStat? = null,
    val topics: List<TopicStat> = emptyList(),
    val localPlays: Int = 0,
    val youtubePlays: Int = 0,
)

/**
 * Private watching stats. Local plays are kept on the phone; when signed in the Recap also folds in the
 * account's YouTube watch history, whose latest fetch is cached on disk so the screen opens at once.
 */
object Wrapped {
    private const val MAX = 1_500
    private var prefs: SharedPreferences? = null
    var plays by mutableStateOf(emptyList<Played>())
        private set
    private var channelAvatars = mutableMapOf<String, String>()

    fun init(context: Context) {
        StartupIo.loadPrefs("wrapped", context, "wrapped", { p ->
            val avatars = runCatching {
                val obj = p.getString("avatars", null)?.let(::JSONObject)
                buildMap {
                    if (obj != null) obj.keys().forEach { key -> obj.optString(key).takeIf { it.isNotBlank() }?.let { put(key, it) } }
                }
            }.getOrDefault(emptyMap())
            val savedPlays = runCatching {
                val a = JSONArray(p.getString("plays", "[]") ?: "[]")
                List(a.length()) { i ->
                    val o = a.getJSONObject(i)
                    Played(
                        o.getString("i"), o.optString("t"), o.optString("c"), o.getLong("s"), o.getLong("d"),
                        o.optInt("h", -1), o.optString("a").ifBlank { null },
                    )
                }
            }.getOrDefault(emptyList())
            avatars to savedPlays
        }) { p, (avatars, savedPlays) ->
            prefs = p
            channelAvatars.putAll(avatars)
            plays = savedPlays
        }
    }

    private fun persistAvatars() {
        val avatars = JSONObject()
        channelAvatars.forEach { (k, v) -> avatars.put(k, v) }
        prefs?.edit()?.putString("avatars", avatars.toString())?.apply()
    }

    private fun persist() {
        val a = JSONArray()
        plays.forEach {
            a.put(
                JSONObject().put("i", it.id).put("t", it.title).put("c", it.channel).put("s", it.seconds)
                    .put("d", it.day).put("h", it.hour).put("a", it.avatar ?: ""),
            )
        }
        val avatars = JSONObject()
        channelAvatars.forEach { (k, v) -> avatars.put(k, v) }
        prefs?.edit()?.putString("plays", a.toString())?.putString("avatars", avatars.toString())?.apply()
    }

    fun add(video: VideoItem) {
        if (GuestMode.active) return
        val now = LocalDateTime.now()
        if (video.channel.isNotBlank() && !video.avatar.isNullOrBlank()) channelAvatars[video.channel] = video.avatar
        plays = (plays + Played(
            video.id, video.title, video.channel, video.durationSec, now.toLocalDate().toEpochDay(), now.hour,
            video.avatar ?: channelAvatars[video.channel],
        )).takeLast(MAX)
        persist()
    }

    /** The player's details carry the channel's photo after the play is logged; keep it for the ranking. */
    fun rememberAvatar(channel: String, avatar: String?) {
        if (GuestMode.active || channel.isBlank() || avatar.isNullOrBlank() || channelAvatars[channel] == avatar) return
        channelAvatars[channel] = avatar
        var changed = false
        plays = plays.map {
            if (it.channel == channel && it.avatar != avatar) { changed = true; it.copy(avatar = avatar) } else it
        }
        if (changed) persist() else persistAvatars()
    }

    /** Dec 1–31: the yearly Recap is on offer. */
    fun recapAvailable(now: LocalDate = LocalDate.now()) = now.monthValue == 12

    fun recapYear(now: LocalDate = LocalDate.now()): Int? = if (recapAvailable(now)) now.year else null

    fun recap(year: Int = LocalDate.now().year, history: List<Played> = emptyList()) =
        recap(plays, year, history) { localWatchSeconds(it) }

    private fun localWatchSeconds(p: Played): Long =
        if (WatchedStore.watched(p.id)) p.seconds.coerceAtLeast(0L)
        else (ResumeStore.positions[p.id]?.first ?: 0L).let { ms -> (ms / 1000).coerceIn(0L, p.seconds.coerceAtLeast(0L)) }

    /** Earlier years kept on this phone (YouTube history has no dates), newest first. */
    fun timeMachine(year: Int = LocalDate.now().year): List<YearSnapshot> =
        timeMachine(plays, year) { localWatchSeconds(it) }

    internal fun timeMachine(
        local: List<Played>, year: Int, localSeconds: (Played) -> Long = { it.seconds },
    ): List<YearSnapshot> = local.filter { it.day >= 0 }
        .map { LocalDate.ofEpochDay(it.day).year }
        .distinct()
        .filter { it < year }
        .sortedDescending()
        .take(5)
        .map { y ->
            val s = recap(local, y, emptyList(), localSeconds)
            YearSnapshot(
                year = y, minutes = s.minutes,
                topChannel = s.top.firstOrNull()?.name, channelSeconds = s.top.firstOrNull()?.seconds ?: 0L,
                topTopic = s.topics.firstOrNull()?.name, topicSeconds = s.topics.firstOrNull()?.seconds ?: 0L,
            )
        }

    /** Last YouTube history kept for [accountId], so the next open is instant while it refreshes behind. */
    fun cachedHistory(accountId: String?): List<Played> {
        if (accountId.isNullOrBlank()) return emptyList()
        return runCatching {
            val root = JSONObject(prefs?.getString("history_$accountId", null) ?: return emptyList())
            val a = root.optJSONArray("items") ?: return emptyList()
            List(a.length()) { i ->
                val o = a.getJSONObject(i)
                Played(
                    o.getString("i"), o.optString("t"), o.optString("c"), o.getLong("s"), -1, -1,
                    o.optString("a").ifBlank { null },
                )
            }
        }.getOrDefault(emptyList())
    }

    fun cacheHistory(accountId: String?, list: List<Played>) {
        if (accountId.isNullOrBlank() || list.isEmpty()) return
        val a = JSONArray()
        list.forEach {
            a.put(
                JSONObject().put("i", it.id).put("t", it.title).put("c", it.channel)
                    .put("s", it.seconds).put("a", it.avatar ?: ""),
            )
        }
        prefs?.edit()?.putString("history_$accountId", JSONObject().put("at", System.currentTimeMillis()).put("items", a).toString())?.apply()
    }

    internal fun recap(
        local: List<Played>, year: Int, history: List<Played> = emptyList(),
        localSeconds: (Played) -> Long = { it.seconds },
    ): WrappedSummary {
        // Every play on this phone counts (a rewatch is another view); YouTube history is folded in
        // once per video, replacing the local estimate with YouTube's watched percentage when present.
        val localYear = local.filter { it.day >= 0 && LocalDate.ofEpochDay(it.day).year == year }
        val historyById = LinkedHashMap<String, Played>()
        history.filter { it.id.isNotBlank() }.forEach { h ->
            val old = historyById[h.id]
            historyById[h.id] = if (old == null) h else h.copy(seconds = maxOf(old.seconds, h.seconds))
        }
        val localIds = localYear.mapTo(HashSet()) { it.id }
        val entries = ArrayList<Played>()
        localYear.forEach { p ->
            entries += historyById[p.id]?.let { p.copy(seconds = it.seconds, avatar = it.avatar ?: p.avatar) }
                ?: p.copy(seconds = localSeconds(p))
        }
        historyById.forEach { (id, h) -> if (id !in localIds) entries += h }
        val minutes = entries.sumOf { it.seconds } / 60
        val top = entries.filter { it.channel.isNotBlank() && it.seconds > 0 }
            .groupBy { it.channel }
            .map { (channel, plays) ->
                TopChannel(channel, plays.sumOf { it.seconds }, plays.firstNotNullOfOrNull { it.avatar } ?: channelAvatars[channel])
            }
            .sortedByDescending { it.seconds }
            .take(5)
        return WrappedSummary(
            plays = entries.size,
            minutes = minutes,
            days = 0,
            top = top,
            topics = topicsOf(entries),
            localPlays = localYear.size,
            youtubePlays = entries.size - localYear.size,
        )
    }

    internal fun historyPlayed(list: List<HistoryPlay>): List<Played> = list.mapNotNull { hp ->
        val v = hp.item
        if (v.id.isBlank()) return@mapNotNull null
        Played(
            v.id, v.title, v.channel, watchedSeconds(v.durationSec, hp.percent), -1, -1,
            v.avatar ?: channelAvatars[v.channel],
        )
    }

    private val topicWords = Regex("[\\p{L}\\p{N}]{4,}")
    private val topicStop = setOf(
        "this","that","with","from","your","have","been","were","will","just","like","more","what","when","where",
        "which","their","there","they","them","then","than","into","about","after","before","because","would","could",
        "should","does","did","doing","done","make","made","only","also","very","much","many","some","every","most",
        "best","top","new","full","part","video","videos","shorts","short","official","music","live","episode","ep",
        "season","trailer","clip","highlights","review","explained","reaction","podcast","interview","documentary",
        "para","pero","como","este","esta","estos","estas","esto","desde","hasta","entre","sobre","cuando","donde",
        "porque","tiene","tienen","puede","pueden","hace","hacen","hacer","todo","todos","toda","todas","otro","otra",
        "otros","otras","mas","muy","sin","solo","sólo","aqui","aquí","alli","allí","asi","así","porque","visto",
        "parte","siguiente","nuevo","nueva","mejor","mejores","oficial","capitulo","capítulo","episodio","temporada",
    )

    /** Topic-like words repeated across watched titles, weighted by watch time. */
    private fun topicsOf(entries: List<Played>): List<TopicStat> {
        val totals = HashMap<String, Long>()
        entries.filter { it.seconds > 0 && it.title.isNotBlank() }.forEach { p ->
            topicWords.findAll(p.title.lowercase(Locale.ROOT)).map { it.value }
                .filter { word -> word !in topicStop && word.any { it.isLetter() } }
                .toSet()
                .forEach { word -> totals[word] = (totals[word] ?: 0L) + p.seconds }
        }
        return totals.entries
            .sortedByDescending { it.value }
            .take(5)
            .map { TopicStat(it.key.replaceFirstChar { c -> c.titlecase(Locale.ROOT) }, it.value) }
    }

    internal fun watchedSeconds(duration: Long, percent: Int?): Long =
        if (duration <= 0) 0
        else if (percent != null && percent in 1..100) duration * percent / 100
        else duration
}

// Recap's palette: YouTube's black, white and red, the same on any theme.
private val RecapBlack = Color(0xFF0F0F0F)
private val RecapSurface = Color(0xFF1F1F1F)
private val RecapRed = Color(0xFFFF0000)
private val RecapDarkRed = Color(0xFFB80000)
private val RecapWhite = Color(0xFFFFFFFF)
private val RecapMuted = Color(0xFFAAAAAA)

private enum class RecapSlide { Cover, Minutes, Videos, Channels, Topics, TimeMachine, Outro, Empty }

private const val BarDurationMs = 6_000

/** December's Library banner: a bold black-and-red doorway into the yearly {year} Recap. */
@Composable
fun WrappedBanner(year: Int, onClick: () -> Unit, modifier: Modifier = Modifier) {
    Box(
        modifier
            .fillMaxWidth()
            .height(136.dp)
            .pressable(pressedScale = 0.98f, onClick = onClick)
            .clip(RoundedCornerShape(26.dp))
            .background(RecapBlack),
    ) {
        Canvas(Modifier.fillMaxSize()) {
            drawCircle(RecapDarkRed.copy(alpha = 0.55f), radius = size.height * 0.9f, center = Offset(size.width * 0.98f, size.height * 0.08f))
            drawCircle(RecapRed.copy(alpha = 0.22f), radius = size.height * 0.68f, center = Offset(size.width * 0.72f, size.height * 0.95f))
        }
        Row(Modifier.fillMaxSize().padding(horizontal = 18.dp, vertical = 16.dp), verticalAlignment = Alignment.CenterVertically) {
            Box(
                Modifier.size(width = 58.dp, height = 42.dp).clip(RoundedCornerShape(11.dp)).background(RecapRed),
                contentAlignment = Alignment.Center,
            ) {
                Icon(Icons.Rounded.PlayArrow, null, tint = RecapWhite, modifier = Modifier.size(26.dp))
            }
            Spacer(Modifier.width(14.dp))
            Column(Modifier.weight(1f)) {
                Text(
                    stringResource(R.string.recap_title, year.toString()), color = RecapWhite, fontFamily = RoundedHeavy,
                    fontWeight = FontWeight.Black, fontSize = 24.sp, letterSpacing = (-0.8).sp, maxLines = 1,
                )
                Spacer(Modifier.height(2.dp))
                Text(
                    stringResource(R.string.wrapped_banner_line), color = RecapMuted, fontSize = 12.5.sp,
                    fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis,
                )
            }
            Box(Modifier.size(36.dp).clip(CircleShape).background(RecapRed), contentAlignment = Alignment.Center) {
                Icon(Icons.Rounded.ChevronRight, null, tint = RecapWhite, modifier = Modifier.size(22.dp))
            }
        }
    }
}

/** Full-screen story: one bold slide per page, swipe or tap Next; everything can be shared as an image. */
@OptIn(ExperimentalComposeUiApi::class)
@Composable
fun WrappedScreen(year: Int, onDismiss: () -> Unit) {
    val signedIn = Account.signedIn && !GuestMode.active
    val accountId = Account.activeId
    var history by remember(signedIn, accountId) {
        mutableStateOf(if (signedIn) Wrapped.cachedHistory(accountId) else emptyList())
    }
    var loading by remember(signedIn, accountId) {
        mutableStateOf(signedIn && history.isEmpty() && Wrapped.plays.none { LocalDate.ofEpochDay(it.day).year == year })
    }
    var refreshing by remember(signedIn, accountId) { mutableStateOf(signedIn) }
    LaunchedEffect(signedIn, accountId) {
        if (!signedIn) {
            refreshing = false
            loading = false
            return@LaunchedEffect
        }
        refreshing = true
        var next: String? = null
        var pages = 0
        val hadCache = history.isNotEmpty()
        var collected = ArrayList<Played>()
        var failed = false
        while (pages < 24) {
            val result = runCatching { InnerTube.historyPage(next) }.getOrNull()
            if (result == null) {
                failed = true
                if (pages == 0) loading = false
                break
            }
            val (page, token) = result
            if (page.isNotEmpty()) {
                val converted = Wrapped.historyPlayed(page)
                collected += converted
                // Keep the cached full year on screen while refreshing: only a cache-less first fetch fills in pages.
                if (!hadCache) history = history + converted
            }
            loading = false
            pages++
            next = token
            if (next == null) break
        }
        if (collected.isNotEmpty()) {
            if (!hadCache) history = collected
            if (!failed) {
                history = collected
                Wrapped.cacheHistory(accountId, collected)
            }
        }
        refreshing = false
    }
    val local = Wrapped.plays
    val summary = remember(local, history) { Wrapped.recap(year, history) }
    val machine = remember(local, year) { Wrapped.timeMachine(year) }
    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false, decorFitsSystemWindows = false),
    ) {
        Box(Modifier.fillMaxSize().background(RecapBlack)) {
            if (loading && summary.plays == 0) WrappedLoading(year)
            else WrappedStory(year, summary, machine, onDismiss)
        }
    }
}

@Composable
private fun WrappedLoading(year: Int) {
    val reduced = rememberReducedMotion()
    val pulse = if (reduced) 1f else {
        val transition = androidx.compose.animation.core.rememberInfiniteTransition(label = "recapLoading")
        val value by transition.animateFloat(
            0.86f, 1.06f,
            androidx.compose.animation.core.infiniteRepeatable(
                androidx.compose.animation.core.tween(1_100, easing = androidx.compose.animation.core.FastOutSlowInEasing),
                androidx.compose.animation.core.RepeatMode.Reverse,
            ),
            label = "recapPulse",
        )
        value
    }
    Box(Modifier.fillMaxSize().background(RecapBlack), contentAlignment = Alignment.Center) {
        Canvas(Modifier.fillMaxSize()) {
            drawCircle(RecapDarkRed.copy(alpha = 0.5f), radius = size.width * 0.65f, center = Offset(size.width * 0.95f, size.height * 0.1f))
            drawCircle(RecapRed.copy(alpha = 0.18f), radius = size.width * 0.42f, center = Offset(size.width * 0.05f, size.height * 0.85f))
        }
        Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.padding(horizontal = 28.dp)) {
            Box(
                Modifier.size(width = 92.dp, height = 64.dp).alpha(pulse.coerceAtMost(1f))
                    .clip(RoundedCornerShape(18.dp)).background(RecapRed),
                contentAlignment = Alignment.Center,
            ) {
                Icon(Icons.Rounded.PlayArrow, null, tint = RecapWhite, modifier = Modifier.size(40.dp))
            }
            Spacer(Modifier.height(26.dp))
            Text(
                stringResource(R.string.recap_title, year.toString()), color = RecapWhite, fontFamily = RoundedHeavy,
                fontWeight = FontWeight.Black, fontSize = 32.sp, letterSpacing = (-1).sp, maxLines = 1,
            )
            Spacer(Modifier.height(8.dp))
            Text(
                stringResource(R.string.wrapped_loading), color = RecapMuted, fontSize = 14.sp,
                fontWeight = FontWeight.SemiBold, textAlign = TextAlign.Center,
            )
            Spacer(Modifier.height(26.dp))
            CircularProgressIndicator(color = RecapRed, strokeWidth = 4.dp, modifier = Modifier.size(30.dp))
        }
    }
}

@OptIn(ExperimentalComposeUiApi::class)
@Composable
private fun WrappedStory(year: Int, s: WrappedSummary, machine: List<YearSnapshot>, onDismiss: () -> Unit) {
    val empty = s.plays == 0
    val hasMachine = machine.isNotEmpty()
    val slides = remember(empty, hasMachine) {
        if (empty) listOf(RecapSlide.Cover, RecapSlide.Empty)
        else buildList {
            addAll(listOf(RecapSlide.Cover, RecapSlide.Minutes, RecapSlide.Videos, RecapSlide.Channels, RecapSlide.Topics))
            if (hasMachine) add(RecapSlide.TimeMachine)
            add(RecapSlide.Outro)
        }
    }
    val pager = rememberPagerState(pageCount = { slides.size })
    val progress = remember { Animatable(0f) }
    val reduced = rememberReducedMotion()
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val layers = remember { mutableStateMapOf<Int, GraphicsLayer>() }
    var sharing by remember { mutableStateOf(false) }
    LaunchedEffect(pager.currentPage, slides.size) {
        progress.snapTo(0f)
        if (reduced) progress.snapTo(1f)
        else progress.animateTo(1f, tween(BarDurationMs, easing = LinearEasing))
    }
    val nextVisible by remember { derivedStateOf { progress.value >= 1f } }
    Box(Modifier.fillMaxSize().background(RecapBlack)) {
        HorizontalPager(
            state = pager,
            modifier = Modifier.fillMaxSize().pointerInput(pager.currentPage, slides.size) {
                awaitEachGesture {
                    awaitFirstDown(requireUnconsumed = false)
                    val up = waitForUpOrCancellation() ?: return@awaitEachGesture
                    val forward = up.position.x >= size.width / 2f
                    if (forward && pager.currentPage == slides.lastIndex) {
                        onDismiss()
                        return@awaitEachGesture
                    }
                    val target = (pager.currentPage + if (forward) 1 else -1).coerceIn(0, slides.lastIndex)
                    if (target != pager.currentPage && slides[pager.currentPage] != RecapSlide.Empty) {
                        scope.launch { pager.animateScrollToPage(target) }
                    }
                }
            },
        ) { page ->
            val layer = rememberGraphicsLayer()
            SideEffect { layers[page] = layer }
            val active = pager.currentPage == page
            val alpha by animateFloatAsState(if (active) 1f else 0.22f, tween(if (reduced) 0 else 280), label = "recapPage")
            Box(
                Modifier.fillMaxSize().alpha(alpha)
                    .drawWithContent {
                        layer.record { this@drawWithContent.drawContent() }
                        drawLayer(layer)
                    },
            ) {
                when (slides[page]) {
                    RecapSlide.Cover -> CoverSlide(year, active)
                    RecapSlide.Minutes -> MinutesSlide(s, active)
                    RecapSlide.Videos -> CountSlide(
                        s.plays.toLong(), pluralStringResource(R.plurals.recap_video_count, s.plays),
                        RecapBlack, RecapRed, active,
                    )
                    RecapSlide.Channels -> ChannelsSlide(s, active)
                    RecapSlide.Topics -> TopicsSlide(s, active)
                    RecapSlide.TimeMachine -> TimeMachineSlide(machine, active)
                    RecapSlide.Outro -> OutroSlide(year)
                    RecapSlide.Empty -> EmptySlide(year)
                }
            }
        }
        RecapTopBar(
            count = slides.size,
            current = pager.currentPage,
            progress = { progress.value },
            onDismiss = onDismiss,
            modifier = Modifier.align(Alignment.TopCenter),
        )
        if (slides[pager.currentPage] != RecapSlide.Empty) {
            Box(Modifier.align(Alignment.BottomStart).navigationBarsPadding().padding(start = 20.dp, bottom = 64.dp)) {
                SharePill(sharing) {
                    val layer = layers[pager.currentPage] ?: return@SharePill
                    if (sharing) return@SharePill
                    sharing = true
                    scope.launch {
                        runCatching { layer.toImageBitmap() }
                            .onSuccess { shareRecapImage(context, it, year) }
                        sharing = false
                    }
                }
            }
        }
        AnimatedVisibility(
            visible = nextVisible && pager.currentPage < slides.lastIndex && slides[pager.currentPage] != RecapSlide.Empty,
            modifier = Modifier.align(Alignment.BottomEnd).navigationBarsPadding().padding(end = 20.dp, bottom = 64.dp),
            enter = fadeIn(tween(if (reduced) 0 else 260)),
            exit = fadeOut(tween(if (reduced) 0 else 160)),
        ) {
            Row(
                Modifier.clip(RoundedCornerShape(50)).background(RecapWhite)
                    .pressable { scope.launch { pager.animateScrollToPage(pager.currentPage + 1) } }
                    .padding(start = 16.dp, end = 10.dp, top = 10.dp, bottom = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    stringResource(R.string.wrapped_next), color = RecapBlack,
                    fontSize = 13.sp, fontWeight = FontWeight.ExtraBold,
                )
                Icon(Icons.Rounded.ChevronRight, null, tint = RecapBlack, modifier = Modifier.size(20.dp))
            }
        }
    }
}

@Composable
private fun RecapTopBar(count: Int, current: Int, progress: () -> Float, onDismiss: () -> Unit, modifier: Modifier = Modifier) {
    val p = progress().coerceIn(0f, 1f)
    Row(
        modifier.fillMaxWidth().statusBarsPadding().padding(start = 14.dp, end = 12.dp, top = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Row(Modifier.weight(1f), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
            repeat(count) { i ->
                val fill = when {
                    i < current -> 1f
                    i == current -> p
                    else -> 0f
                }
                Box(
                    Modifier.weight(1f).height(3.dp).clip(CircleShape).background(RecapWhite.copy(alpha = 0.28f)),
                ) {
                    if (fill > 0f) Box(Modifier.fillMaxWidth(fill).fillMaxHeight().clip(CircleShape).background(RecapWhite))
                }
            }
        }
        Spacer(Modifier.width(10.dp))
        Box(
            Modifier.size(36.dp).clip(CircleShape).background(RecapWhite.copy(alpha = 0.16f))
                .pressable { onDismiss() },
            contentAlignment = Alignment.Center,
        ) {
            Icon(Icons.Rounded.Close, stringResource(R.string.ui_close), tint = RecapWhite, modifier = Modifier.size(19.dp))
        }
    }
}

@Composable
private fun SharePill(busy: Boolean, onClick: () -> Unit) {
    Row(
        Modifier.clip(RoundedCornerShape(50)).background(RecapWhite.copy(alpha = 0.16f))
            .pressable(enabled = !busy, onClick = onClick)
            .padding(start = 12.dp, end = 14.dp, top = 10.dp, bottom = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(Icons.Rounded.Share, null, tint = RecapWhite, modifier = Modifier.size(17.dp))
        Spacer(Modifier.width(7.dp))
        Text(
            stringResource(R.string.recap_share), color = RecapWhite,
            fontSize = 12.5.sp, fontWeight = FontWeight.ExtraBold, maxLines = 1,
        )
    }
}

private suspend fun shareRecapImage(context: Context, bitmap: ImageBitmap, year: Int) {
    val dir = File(context.cacheDir, "recap").apply { mkdirs() }
    val file = File(dir, "Recap-$year.png")
    withContext(Dispatchers.IO) {
        FileOutputStream(file).use { out -> bitmap.asAndroidBitmap().compress(Bitmap.CompressFormat.PNG, 100, out) }
    }
    val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
    val send = Intent(Intent.ACTION_SEND).setType("image/png")
        .putExtra(Intent.EXTRA_STREAM, uri)
        .addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
    context.startActivity(Intent.createChooser(send, null))
}

@Composable
private fun SlideFrame(
    background: Color,
    decor: @Composable () -> Unit = {},
    content: @Composable () -> Unit,
) {
    Box(Modifier.fillMaxSize().background(background)) {
        decor()
        Box(
            Modifier.fillMaxSize().systemBarsPadding().padding(start = 24.dp, end = 24.dp, top = 78.dp, bottom = 128.dp),
            contentAlignment = Alignment.Center,
        ) {
            Column(Modifier.fillMaxWidth().verticalScroll(rememberScrollState())) { content() }
        }
    }
}

@Composable
private fun RedCircles(decor: @Composable () -> Unit = {}) {
    Canvas(Modifier.fillMaxSize()) {
        drawCircle(RecapDarkRed.copy(alpha = 0.75f), radius = size.width * 0.66f, center = Offset(size.width * 0.98f, size.height * 0.16f))
        drawCircle(RecapDarkRed.copy(alpha = 0.42f), radius = size.width * 0.4f, center = Offset(size.width * 0.04f, size.height * 0.9f))
        drawCircle(RecapRed.copy(alpha = 0.2f), radius = size.width * 0.26f, center = Offset(size.width * 0.74f, size.height * 0.72f))
    }
}

@Composable
private fun BlackCircles() {
    Canvas(Modifier.fillMaxSize()) {
        drawCircle(RecapRed.copy(alpha = 0.14f), radius = size.width * 0.62f, center = Offset(size.width * 0.96f, size.height * 0.14f))
        drawCircle(RecapRed.copy(alpha = 0.08f), radius = size.width * 0.46f, center = Offset(size.width * 0.04f, size.height * 0.92f))
    }
}

@Composable
private fun PlayMark(size: Int = 82, color: Color = RecapRed) {
    Box(
        Modifier.size(width = size.dp, height = (size * 0.74f).dp).clip(RoundedCornerShape((size * 0.22f).dp)).background(color),
        contentAlignment = Alignment.Center,
    ) {
        Icon(Icons.Rounded.PlayArrow, null, tint = RecapWhite, modifier = Modifier.size((size * 0.48f).dp))
    }
}

@Composable
private fun CoverSlide(year: Int, active: Boolean) {
    SlideFrame(RecapBlack, decor = { BlackCircles() }) {
        Column(Modifier.fillMaxWidth().then(riseIn(active, 0))) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            PlayMark(54)
            Spacer(Modifier.width(12.dp))
            Text(
                "RECAP", color = RecapRed, fontWeight = FontWeight.Black,
                fontSize = 15.sp, letterSpacing = 3.8.sp,
            )
        }
        Spacer(Modifier.height(22.dp))
        Text(
            year.toString(), color = RecapWhite, fontFamily = RoundedHeavy, fontWeight = FontWeight.Black,
            fontSize = 106.sp, letterSpacing = (-5).sp, lineHeight = 100.sp, maxLines = 1,
        )
        Text(
            stringResource(R.string.wrapped_cover_line), color = RecapWhite, fontFamily = RoundedHeavy,
            fontWeight = FontWeight.ExtraBold, fontSize = 25.sp, lineHeight = 30.sp, letterSpacing = (-0.6).sp,
        )
        Spacer(Modifier.height(24.dp))
        Box(Modifier.width(72.dp).height(5.dp).clip(CircleShape).background(RecapRed))
        }
    }
}

@Composable
private fun MinutesSlide(s: WrappedSummary, active: Boolean) {
    val reduced = rememberReducedMotion()
    var progress by remember { mutableFloatStateOf(0f) }
    LaunchedEffect(active) {
        progress = 0f
        if (!active) return@LaunchedEffect
        if (reduced) { progress = 1f; return@LaunchedEffect }
        var start = 0L
        withFrameNanos { start = it }
        while (true) {
            val now = withFrameNanos { it }
            val t = (now - start) / 1_000_000_000f
            progress = recapProgress(t)
            if (t >= 6f) break
        }
        progress = 1f
    }
    val shown = (s.minutes * progress).toLong().coerceAtMost(s.minutes)
    val fill = progress.coerceIn(0f, 1f)
    SlideFrame(RecapRed, decor = { RedCircles() }) {
        Text(
            stringResource(R.string.wrapped_year_label), color = RecapWhite.copy(alpha = 0.72f),
            fontWeight = FontWeight.Black, fontSize = 13.sp, letterSpacing = 2.4.sp,
        )
        Spacer(Modifier.height(14.dp))
        Text(
            shown.toString(), color = RecapWhite, fontFamily = RoundedHeavy, fontWeight = FontWeight.Black,
            fontSize = 92.sp, letterSpacing = (-3.5).sp, lineHeight = 85.sp, maxLines = 1,
        )
        Spacer(Modifier.height(8.dp))
        Text(
            pluralStringResource(R.plurals.recap_minute_count, s.minutes.coerceAtMost(Int.MAX_VALUE.toLong()).toInt()),
            color = RecapWhite, fontFamily = RoundedHeavy, fontWeight = FontWeight.ExtraBold,
            fontSize = 24.sp, letterSpacing = (-0.4).sp,
        )
        Spacer(Modifier.height(28.dp))
        Box(Modifier.fillMaxWidth().height(8.dp).clip(CircleShape).background(RecapBlack.copy(alpha = 0.2f))) {
            Box(Modifier.fillMaxWidth(fill).height(8.dp).clip(CircleShape).background(RecapBlack))
        }
    }
}

@Composable
private fun CountSlide(value: Long, label: String, background: Color, accent: Color, active: Boolean) {
    SlideFrame(background, decor = { if (background == RecapBlack) BlackCircles() else RedCircles() }) {
        CountUp(value, fontSize = 108, color = if (background == RecapBlack) accent else RecapWhite, active = active)
        Spacer(Modifier.height(8.dp))
        Text(
            label, color = if (background == RecapBlack) RecapWhite else RecapWhite.copy(alpha = 0.9f),
            fontFamily = RoundedHeavy, fontWeight = FontWeight.ExtraBold, fontSize = 25.sp, letterSpacing = (-0.4).sp,
        )
        Spacer(Modifier.height(26.dp))
        Box(Modifier.width(72.dp).height(5.dp).clip(CircleShape).background(accent))
    }
}

@Composable
private fun StreakSlide(s: WrappedSummary) {
    SlideFrame(RecapBlack, decor = { BlackCircles() }) {
        Text(
            stringResource(R.string.wrapped_streak).uppercase(), color = RecapRed,
            fontWeight = FontWeight.Black, fontSize = 13.sp, letterSpacing = 2.4.sp,
        )
        Spacer(Modifier.height(10.dp))
        Row(verticalAlignment = Alignment.Bottom) {
            Text(
                s.streak.toString(), color = RecapWhite, fontFamily = RoundedHeavy, fontWeight = FontWeight.Black,
                fontSize = 108.sp, letterSpacing = (-5).sp, lineHeight = 102.sp, maxLines = 1,
            )
            Spacer(Modifier.width(10.dp))
            Text(
                pluralStringResource(R.plurals.recap_streak_days, s.streak), color = RecapMuted,
                fontWeight = FontWeight.ExtraBold, fontSize = 17.sp, modifier = Modifier.padding(bottom = 14.dp),
            )
        }
        Spacer(Modifier.height(14.dp))
        Box(Modifier.width(72.dp).height(5.dp).clip(CircleShape).background(RecapRed))
    }
}

@Composable
private fun HoursSlide(s: WrappedSummary) {
    val peak = s.hours.indices.maxByOrNull { s.hours[it] } ?: 0
    SlideFrame(RecapRed, decor = { RedCircles() }) {
        Text(
            stringResource(R.string.wrapped_hours), color = RecapWhite, fontFamily = RoundedHeavy,
            fontWeight = FontWeight.Black, fontSize = 28.sp, letterSpacing = (-0.8).sp,
        )
        Spacer(Modifier.height(6.dp))
        if (s.hours.any { it > 0 }) {
            Text(
                stringResource(R.string.wrapped_busy_hour, "%02d:00".format(peak)), color = RecapBlack,
                fontWeight = FontWeight.ExtraBold, fontSize = 15.sp,
            )
        }
        Spacer(Modifier.height(22.dp))
        HourBars(s.hours)
        Spacer(Modifier.height(12.dp))
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            listOf("00", "06", "12", "18", "23").forEach {
                Text(it, color = RecapWhite.copy(alpha = 0.7f), fontSize = 11.sp, fontWeight = FontWeight.Bold)
            }
        }
    }
}

@Composable
private fun HourBars(hours: List<Long>) {
    val max = hours.maxOrNull()?.coerceAtLeast(1L) ?: 1L
    Row(
        Modifier.fillMaxWidth().height(178.dp),
        horizontalArrangement = Arrangement.spacedBy(3.dp),
        verticalAlignment = Alignment.Bottom,
    ) {
        hours.forEach { v ->
            val frac = if (max <= 0) 0f else (v.toFloat() / max).coerceIn(0f, 1f)
            val h = if (v <= 0L) 4.dp else (14 + 164 * frac).dp
            Box(
                Modifier.weight(1f).height(h).clip(RoundedCornerShape(4.dp)).background(
                    if (v <= 0L) RecapWhite.copy(alpha = 0.24f) else if (v == max) RecapBlack else RecapWhite,
                ),
            )
        }
    }
}

@Composable
private fun ChannelsSlide(s: WrappedSummary, active: Boolean) {
    SlideFrame(RecapBlack, decor = { BlackCircles() }) {
        Text(
            stringResource(R.string.wrapped_top), color = RecapWhite, fontFamily = RoundedHeavy,
            fontWeight = FontWeight.Black, fontSize = 28.sp, lineHeight = 32.sp, letterSpacing = (-0.8).sp,
        )
        Spacer(Modifier.height(22.dp))
        if (s.top.isEmpty()) {
            Text(stringResource(R.string.wrapped_empty), color = RecapMuted, fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
        } else {
            val max = s.top.firstOrNull()?.seconds?.coerceAtLeast(1L) ?: 1L
            s.top.forEachIndexed { i, ch ->
                val top = i == 0
                val frac = (ch.seconds.toFloat() / max).coerceIn(0f, 1f)
                val fill by animateFloatAsState(
                    if (active) frac else 0f,
                    tween(if (top) 900 else 650, delayMillis = if (top) 180 else 220 + i * 100, easing = Motion.Emphasized),
                    label = "recapChannelBar",
                )
                Row(
                    Modifier.fillMaxWidth().then(riseIn(active, i))
                        .clip(RoundedCornerShape(22.dp))
                        .background(if (top) RecapRed.copy(alpha = 0.24f) else Color.Transparent)
                        .padding(horizontal = if (top) 10.dp else 0.dp, vertical = if (top) 12.dp else 0.dp)
                        .padding(bottom = if (top) 0.dp else 15.dp, top = if (top) 0.dp else 0.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        "%02d".format(i + 1), color = RecapRed, fontWeight = FontWeight.Black,
                        fontSize = if (top) 17.sp else 13.sp, modifier = Modifier.width(if (top) 30.dp else 25.dp),
                    )
                    ChannelAvatar(ch.avatar, ch.name, size = if (top) 58 else 42)
                    Spacer(Modifier.width(if (top) 13.dp else 11.dp))
                    Column(Modifier.weight(1f)) {
                        Text(
                            ch.name, color = RecapWhite, fontWeight = if (top) FontWeight.Black else FontWeight.ExtraBold,
                            fontSize = if (top) 18.5.sp else 14.5.sp, maxLines = 1, overflow = TextOverflow.Ellipsis,
                        )
                        Spacer(Modifier.height(if (top) 6.dp else 4.dp))
                        Box(Modifier.fillMaxWidth().height(if (top) 9.dp else 6.dp).clip(CircleShape).background(RecapSurface)) {
                            Box(
                                Modifier.fillMaxWidth(fill).height(if (top) 9.dp else 6.dp)
                                    .clip(CircleShape).background(RecapRed),
                            )
                        }
                    }
                    Spacer(Modifier.width(10.dp))
                    Text(
                        watchTimeLabel(ch.seconds), color = if (top) RecapWhite else RecapMuted,
                        fontSize = if (top) 13.sp else 11.5.sp, fontWeight = FontWeight.Bold, maxLines = 1,
                    )
                }
            }
        }
    }
}

@Composable
private fun TopicsSlide(s: WrappedSummary, active: Boolean) {
    SlideFrame(RecapRed, decor = { RedCircles() }) {
        Text(
            stringResource(R.string.recap_topics), color = RecapWhite, fontFamily = RoundedHeavy,
            fontWeight = FontWeight.Black, fontSize = 28.sp, lineHeight = 32.sp, letterSpacing = (-0.8).sp,
        )
        Spacer(Modifier.height(22.dp))
        if (s.topics.isEmpty()) {
            Text(stringResource(R.string.wrapped_empty), color = RecapWhite.copy(alpha = 0.86f), fontSize = 15.sp, fontWeight = FontWeight.SemiBold)
        } else {
            val max = s.topics.firstOrNull()?.seconds?.coerceAtLeast(1L) ?: 1L
            s.topics.forEachIndexed { i, topic ->
                val top = i == 0
                val frac = (topic.seconds.toFloat() / max).coerceIn(0f, 1f)
                val fill by animateFloatAsState(
                    if (active) frac else 0f,
                    tween(if (top) 900 else 650, delayMillis = if (top) 180 else 220 + i * 100, easing = Motion.Emphasized),
                    label = "recapTopicBar",
                )
                Column(
                    Modifier.fillMaxWidth().then(riseIn(active, i)).padding(bottom = if (top) 20.dp else 14.dp),
                ) {
                    Row(verticalAlignment = Alignment.Bottom) {
                        Text(
                            topic.name, color = RecapWhite, fontFamily = RoundedHeavy,
                            fontWeight = FontWeight.Black, fontSize = if (top) 31.sp else 22.sp,
                            letterSpacing = if (top) (-1).sp else (-0.5).sp, maxLines = 1, overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f),
                        )
                        Spacer(Modifier.width(10.dp))
                        Text(
                            watchTimeLabel(topic.seconds), color = if (top) RecapBlack else RecapWhite.copy(alpha = 0.86f),
                            fontSize = if (top) 14.sp else 12.sp, fontWeight = FontWeight.ExtraBold, maxLines = 1,
                        )
                    }
                    Spacer(Modifier.height(if (top) 8.dp else 6.dp))
                    Box(Modifier.fillMaxWidth().height(if (top) 10.dp else 7.dp).clip(CircleShape).background(RecapBlack.copy(alpha = 0.2f))) {
                        Box(
                            Modifier.fillMaxWidth(fill).height(if (top) 10.dp else 7.dp)
                                .clip(CircleShape).background(RecapBlack),
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun TimeMachineSlide(machine: List<YearSnapshot>, active: Boolean) {
    SlideFrame(RecapBlack, decor = { BlackCircles() }) {
        Text(
            stringResource(R.string.recap_time_machine), color = RecapWhite, fontFamily = RoundedHeavy,
            fontWeight = FontWeight.Black, fontSize = 28.sp, lineHeight = 32.sp, letterSpacing = (-0.8).sp,
        )
        Spacer(Modifier.height(22.dp))
        if (machine.isEmpty()) {
            Text(stringResource(R.string.recap_time_machine_empty), color = RecapMuted, fontSize = 15.sp, fontWeight = FontWeight.SemiBold)
        } else {
            machine.forEachIndexed { i, snap ->
                Column(
                    Modifier.fillMaxWidth().then(riseIn(active, i)).padding(bottom = 13.dp)
                        .clip(RoundedCornerShape(22.dp)).background(RecapSurface).padding(horizontal = 16.dp, vertical = 14.dp),
                ) {
                    Row(verticalAlignment = Alignment.Bottom) {
                        Text(
                            snap.year.toString(), color = RecapRed, fontFamily = RoundedHeavy,
                            fontWeight = FontWeight.Black, fontSize = 32.sp, letterSpacing = (-1).sp,
                        )
                        Spacer(Modifier.width(10.dp))
                        Text(
                            watchTimeLabel(snap.minutes * 60), color = RecapMuted, fontSize = 12.sp,
                            fontWeight = FontWeight.Bold, modifier = Modifier.padding(bottom = 4.dp),
                        )
                    }
                    Spacer(Modifier.height(8.dp))
                    snap.topChannel?.let {
                        Text(
                            stringResource(R.string.recap_time_machine_channel), color = RecapMuted,
                            fontSize = 10.5.sp, fontWeight = FontWeight.Black, letterSpacing = 1.4.sp,
                        )
                        Text(
                            "$it · ${watchTimeLabel(snap.channelSeconds)}", color = RecapWhite,
                            fontWeight = FontWeight.ExtraBold, fontSize = 14.sp, maxLines = 1, overflow = TextOverflow.Ellipsis,
                        )
                        Spacer(Modifier.height(5.dp))
                    }
                    snap.topTopic?.let {
                        Text(
                            stringResource(R.string.recap_time_machine_topic), color = RecapMuted,
                            fontSize = 10.5.sp, fontWeight = FontWeight.Black, letterSpacing = 1.4.sp,
                        )
                        Text(
                            "$it · ${watchTimeLabel(snap.topicSeconds)}", color = RecapWhite,
                            fontWeight = FontWeight.ExtraBold, fontSize = 14.sp, maxLines = 1, overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
            }
        }
    }
}

/** Entrance for rows and cards: fade and rise from below, staggered a little per [index]. */
@Composable
private fun riseIn(active: Boolean, index: Int): Modifier {
    val reduced = rememberReducedMotion()
    val appear = remember { Animatable(0f) }
    LaunchedEffect(active) {
        appear.snapTo(0f)
        if (active) {
            if (reduced) appear.snapTo(1f)
            else {
                delay(index * 110L)
                appear.animateTo(1f, tween(520, easing = Motion.Emphasized))
            }
        }
    }
    val offset = with(LocalDensity.current) { 240.dp.toPx() }
    return Modifier.graphicsLayer {
        val v = appear.value.coerceIn(0f, 1f)
        translationY = (1f - v) * offset
        alpha = v
    }
}

@Composable
private fun ActiveTimesSlide(s: WrappedSummary) {
    SlideFrame(RecapRed, decor = { RedCircles() }) {
        Text(
            stringResource(R.string.recap_active_times), color = RecapWhite, fontFamily = RoundedHeavy,
            fontWeight = FontWeight.Black, fontSize = 28.sp, lineHeight = 32.sp, letterSpacing = (-0.8).sp,
        )
        Spacer(Modifier.height(24.dp))
        if (s.topDay == null) {
            Text(stringResource(R.string.recap_no_dates), color = RecapWhite.copy(alpha = 0.86f), fontSize = 15.sp, fontWeight = FontWeight.SemiBold)
        } else {
            ActiveCard(stringResource(R.string.recap_most_active_day), dateLabel(s.topDay.day), watchTimeLabel(s.topDay.seconds))
            Spacer(Modifier.height(12.dp))
            s.topMonth?.let { month ->
                ActiveCard(stringResource(R.string.recap_most_active_month), monthLabel(month.month), watchTimeLabel(month.seconds))
            }
        }
    }
}

@Composable
private fun ActiveCard(title: String, value: String, detail: String) {
    Column(
        Modifier.fillMaxWidth().clip(RoundedCornerShape(24.dp)).background(RecapBlack.copy(alpha = 0.22f))
            .padding(horizontal = 18.dp, vertical = 16.dp),
    ) {
        Text(title.uppercase(), color = RecapWhite.copy(alpha = 0.7f), fontWeight = FontWeight.Black, fontSize = 11.5.sp, letterSpacing = 1.8.sp)
        Spacer(Modifier.height(6.dp))
        Text(value, color = RecapWhite, fontFamily = RoundedHeavy, fontWeight = FontWeight.Black, fontSize = 25.sp, letterSpacing = (-0.5).sp, maxLines = 2)
        Spacer(Modifier.height(4.dp))
        Text(detail, color = RecapWhite.copy(alpha = 0.82f), fontSize = 12.5.sp, fontWeight = FontWeight.Bold)
    }
}

@Composable
private fun OutroSlide(year: Int) {
    SlideFrame(RecapBlack, decor = { BlackCircles() }) {
        PlayMark(74)
        Spacer(Modifier.height(24.dp))
        Text(
            stringResource(R.string.wrapped_final_title, (year + 1).toString()), color = RecapWhite,
            fontFamily = RoundedHeavy, fontWeight = FontWeight.Black, fontSize = 42.sp, lineHeight = 46.sp, letterSpacing = (-1.6).sp,
        )
        Spacer(Modifier.height(12.dp))
        Text(
            stringResource(R.string.wrapped_final_line), color = RecapMuted, fontSize = 16.sp,
            fontWeight = FontWeight.SemiBold, lineHeight = 22.sp,
        )
        Spacer(Modifier.height(24.dp))
        Text(
            stringResource(R.string.recap_title, year.toString()), color = RecapRed, fontWeight = FontWeight.Black,
            fontSize = 14.sp, letterSpacing = 1.6.sp,
        )
    }
}

@Composable
private fun EmptySlide(year: Int) {
    SlideFrame(RecapBlack, decor = { BlackCircles() }) {
        Text(
            "RECAP", color = RecapRed, fontWeight = FontWeight.Black, fontSize = 13.sp, letterSpacing = 2.8.sp,
        )
        Spacer(Modifier.height(10.dp))
        Text(
            year.toString(), color = RecapWhite, fontFamily = RoundedHeavy, fontWeight = FontWeight.Black,
            fontSize = 82.sp, letterSpacing = (-3.5).sp, lineHeight = 78.sp,
        )
        Spacer(Modifier.height(16.dp))
        Text(
            stringResource(R.string.wrapped_empty), color = RecapMuted, fontSize = 16.sp,
            fontWeight = FontWeight.SemiBold, lineHeight = 23.sp,
        )
    }
}

@Composable
private fun CountUp(value: Long, fontSize: Int, color: Color, active: Boolean = true, durationMs: Int = 1_600) {
    val reduced = rememberReducedMotion()
    val progress = remember { Animatable(0f) }
    LaunchedEffect(active) {
        progress.snapTo(0f)
        if (!active) return@LaunchedEffect
        if (reduced) progress.snapTo(1f)
        else progress.animateTo(1f, tween(durationMs, easing = Motion.Emphasized))
        progress.snapTo(1f)
    }
    Text(
        (value * progress.value).toLong().coerceIn(0L, value).toString(), color = color, fontFamily = RoundedHeavy,
        fontWeight = FontWeight.Black, fontSize = fontSize.sp, letterSpacing = (-3.5).sp,
        lineHeight = (fontSize * 0.92f).sp, maxLines = 1,
    )
}

/** Minutes-count fraction at [t] seconds into the 6 s slide: five 1 s rises, four 0.25 s mini-stops. */
internal fun recapProgress(t: Float): Float {
    if (t <= 0f) return 0f
    if (t >= 6f) return 1f
    if (t < 5f) {
        val cycle = (t / 1.25f).toInt().coerceIn(0, 3)
        val local = t - cycle * 1.25f
        return if (local < 1f) (cycle + local) * 0.2f else (cycle + 1) * 0.2f
    }
    return 0.8f + (t - 5f) * 0.2f
}

internal fun watchTimeLabel(seconds: Long): String {
    val totalMin = (seconds / 60).coerceAtLeast(0)
    val h = totalMin / 60
    val m = totalMin % 60
    return when {
        h > 0 && m > 0 -> str(R.string.recap_time_hm, h.toString(), m.toString())
        h > 0 -> str(R.string.recap_time_h, h.toString())
        totalMin == 0L && seconds > 0 -> str(R.string.recap_time_under_min)
        else -> str(R.string.recap_time_m, m.toString())
    }
}

private fun dateLabel(dayEpoch: Long): String =
    DateTimeFormatter.ofLocalizedDate(FormatStyle.LONG).withLocale(AppLanguage.locale)
        .format(LocalDate.ofEpochDay(dayEpoch))

private fun monthLabel(month: Int): String =
    Month.of(month).getDisplayName(TextStyle.FULL, AppLanguage.locale).replaceFirstChar { it.titlecase(AppLanguage.locale) }
