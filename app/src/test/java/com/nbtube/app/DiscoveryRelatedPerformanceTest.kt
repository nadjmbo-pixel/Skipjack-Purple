package com.nbtube.app

import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withContext
import kotlinx.coroutines.yield
import org.json.JSONObject
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import java.io.IOException
import java.util.Collections

/** Regional search-mix fallback, related videos and feed-state performance regressions. */
class DiscoveryRelatedPerformanceTest {
    private class FakeCountryStorage(initial: String? = null) : CountryStorage {
        var value: String? = initial
        override fun read(): String? = value
        override fun write(code: String?) { value = code }
    }

    private fun video(
        id: String,
        channel: String = "Channel $id",
        channelId: String = "UC$id",
        seconds: Long = 300,
        short: Boolean = false,
    ) = VideoItem(
        id = id, title = "Title $id", channel = channel,
        channelUrl = "https://www.youtube.com/channel/$channelId",
        thumbnail = null, avatar = null, durationSec = seconds, views = 100, uploaded = null, short = short,
    )

    private fun fixture(name: String) = JSONObject(javaClass.classLoader!!.getResource("$name.json")!!.readText())

    private fun client(call: InnerTubeTestCall) = call.body.getJSONObject("context").getJSONObject("client")

    private fun assertRegional(call: InnerTubeTestCall, gl: String) {
        assertEquals(gl, client(call).getString("gl"))
        assertEquals("en", client(call).getString("hl"))
    }

    @Before
    fun setUp() {
        CountryPreference.resetForTest()
        CountryPreference.load(FakeCountryStorage("SA"))
        InnerTube.resetTestSession()
        InnerTube.resetExploreRoundForTest()
    }

    @After
    fun tearDown() {
        CountryPreference.resetForTest()
        InnerTube.resetTestSession()
        InnerTube.resetExploreRoundForTest()
    }

    // ── Public Explore search-mix fallback ──────────────────────────────────

    @Test
    fun exploreFallbackRotatesGeneralTopicsAndNeverUsesTrending() = runBlocking {
        val calls = Collections.synchronizedList(mutableListOf<InnerTubeTestCall>())
        InnerTube.testSession = InnerTubeTestSession(
            signedIn = false,
            respond = { call -> calls += call; fixture("search") },
        )
        val first = InnerTube.exploreSearch()
        val firstQueries = calls.map { it.body.getString("query") }
        assertEquals(ExploreMix.QUERIES_PER_PAGE, firstQueries.size)
        assertTrue(firstQueries.all { it in ExploreMix.TOPICS })
        assertFalse(firstQueries.any { it.equals("trending", ignoreCase = true) })
        assertTrue(first.searchFallback)
        assertTrue(first.videos.isNotEmpty())
        assertNotNull(ExploreMix.decodeToken(first.next))

        calls.clear()
        val second = InnerTube.exploreSearch()
        val secondQueries = calls.map { it.body.getString("query") }
        assertEquals(ExploreMix.QUERIES_PER_PAGE, secondQueries.size)
        assertTrue(secondQueries.all { it in ExploreMix.TOPICS })
        assertTrue("refresh rotates topics", firstQueries != secondQueries)
        assertTrue(second.searchFallback)
        calls.forEach {
            assertFalse(it.authenticated)
            assertRegional(it, "SA")
            assertEquals("search", it.endpoint)
        }
    }

    @Test
    fun searchMixDeduplicatesRoundRobinAndDownranksWithoutHardBanning() {
        val pageA = SearchPage(listOf("a", "b", "x").map { SearchHit.Video(video(it)) }, null)
        val pageB = SearchPage(listOf("x", "c").map { SearchHit.Video(video(it)) }, null)
        assertEquals(listOf("a", "x", "b", "c"), ExploreMix.mixPages(listOf(pageA, pageB)).map { it.id })

        val ordered = diverseDiscoveryOrder(
            listOf(
                video("music", channel = "Artist - Topic"),
                video("short", channel = "ShortChan", seconds = 30, short = true),
                video("a1", channel = "ChanA", channelId = "UCa"),
                video("a2", channel = "ChanA", channelId = "UCa"),
                video("music2", channel = "SingerVEVO"),
                video("b1", channel = "ChanB", channelId = "UCb"),
            ),
        ).map { it.id }
        assertEquals(listOf("a1", "b1", "music", "short", "a2", "music2"), ordered)
        // Music/shorts are deferred when better candidates exist, but never hard-banned.
        assertEquals(
            setOf("only", "clip"),
            diverseDiscoveryOrder(listOf(video("only", channel = "X - Topic"), video("clip", seconds = 20))).map { it.id }.toSet(),
        )
    }

    @Test
    fun searchMixDropsDismissedVideosAndBlockedChannels() {
        val dismissed = video("dismissed")
        val blockedChannel = ChannelRef("UCblocked", "Blocked", null)
        val blocked = video("blocked", channel = "Blocked", channelId = "UCblocked")
        Dismissed.hide(dismissed, channel = false)
        FeedFilters.blockChannel(blockedChannel)
        try {
            val result = ExploreMix.candidates(listOf(dismissed, blocked, video("ok"), video("ok")))
            assertEquals(listOf("ok"), result.map { it.id })
        } finally {
            Dismissed.restore(dismissed, channel = false)
            FeedFilters.unmute(blockedChannel)
        }
    }

    @Test
    fun searchMixCompositeTokenIsBoundToCountryAndRejectsMalformedTokens() = runBlocking {
        val calls = Collections.synchronizedList(mutableListOf<InnerTubeTestCall>())
        InnerTube.testSession = InnerTubeTestSession(signedIn = false, respond = { call -> calls += call; fixture("search") })
        val page = InnerTube.exploreSearch()
        val token = page.next
        assertNotNull(token)
        assertEquals(CountryPreference.contextKey, ExploreMix.decodeToken(token)!!.context)
        assertEquals(null, ExploreMix.decodeToken("not-a-token"))
        assertEquals(null, ExploreMix.decodeToken("nbtube-mix-v1.!!!"))
        calls.clear()

        CountryPreference.set("FR")
        val stale = InnerTube.exploreSearch(token)
        assertTrue(stale.videos.isEmpty())
        assertNull(stale.next)
        assertTrue("out-of-context token sends no request", calls.isEmpty())
    }

    @Test
    fun searchMixNextPageKeepsGoingWhenOneTopicFails() = runBlocking {
        val calls = Collections.synchronizedList(mutableListOf<InnerTubeTestCall>())
        InnerTube.testSession = InnerTubeTestSession(signedIn = false, respond = { call -> calls += call; fixture("search") })
        val first = InnerTube.exploreSearch()
        val decoded = ExploreMix.decodeToken(first.next)!!
        val oldToken = decoded.cursors.first().token
        calls.clear()
        var failedOnce = false

        InnerTube.testSession = InnerTubeTestSession(
            signedIn = false,
            respond = { call ->
                calls += call
                // Continuation pages carry only the continuation token, not the query string.
                if (!failedOnce) { failedOnce = true; throw IOException("topic offline") }
                fixture("search_more")
            },
        )
        val more = InnerTube.exploreSearch(first.next)
        assertTrue(more.searchFallback)
        assertTrue(more.videos.isNotEmpty())
        val next = ExploreMix.decodeToken(more.next)
        assertNotNull(next)
        // The failed topic keeps its previous continuation cursor; the others advance.
        assertEquals(decoded.cursors.map { it.query }.toSet(), next!!.cursors.map { it.query }.toSet())
        assertEquals(1, next.cursors.count { it.token == oldToken })
        assertEquals(3, calls.size)
        calls.forEach {
            assertFalse(it.authenticated)
            assertEquals("search", it.endpoint)
            assertRegional(it, "SA")
        }
    }

    // ── Related videos ──────────────────────────────────────────────────────

    @Test
    fun relatedUsesAnonymousRegionalWatchNextAndParsesRealFixture() = runBlocking {
        val calls = mutableListOf<InnerTubeTestCall>()
        InnerTube.testSession = InnerTubeTestSession(
            signedIn = true,
            respond = { call -> calls += call; fixture("next") },
        )
        val related = InnerTube.related("vid00000001")
        assertTrue(related.isNotEmpty())
        assertEquals(related.size, related.map { it.id }.toSet().size)
        val call = calls.single()
        assertEquals("next", call.endpoint)
        assertEquals("vid00000001", call.body.getString("videoId"))
        assertFalse(call.authenticated)
        assertNull(call.cookie)
        assertNull(call.authorization)
        assertRegional(call, "SA")

        calls.clear()
        CountryPreference.set("JP")
        InnerTube.related("vid00000002")
        assertRegional(calls.single(), "JP")
        assertEquals("vid00000002", calls.single().body.getString("videoId"))
        assertFalse(calls.single().authenticated)
    }

    @Test
    fun relatedParserReturnsEmptyRatherThanInventingRecommendations() {
        assertTrue(InnerTube.parseRelated(JSONObject()).isEmpty())
        val emptySecondary = JSONObject(
            """{"contents":{"twoColumnWatchNextResults":{"secondaryResults":{"secondaryResults":{"results":[]}}}}}""",
        )
        assertTrue(InnerTube.parseRelated(emptySecondary).isEmpty())
    }

    @Test
    fun relatedFeedLoadsOncePerVideoAndRefreshesOnCountryChange() = runBlocking {
        val scope = CoroutineScope(SupervisorJob() + Dispatchers.Unconfined)
        val calls = mutableListOf<Pair<String, String>>()
        val gate = CompletableDeferred<List<VideoItem>>()
        val feed = RelatedFeed(
            scope,
            loader = { id, gl ->
                calls += id to gl
                if (id == "v1" && calls.size == 1) gate.await() else listOf(video("$id-$gl"))
            },
            errorText = { "error" },
        )
        feed.load("v1")
        feed.load("v1") // duplicate while loading is ignored
        assertEquals(1, calls.size)
        assertTrue(feed.loading)
        assertTrue(feed.items.isEmpty())
        gate.complete(listOf(video("v1-SA")))
        yield()
        assertEquals(listOf("v1-SA"), feed.items.map { it.id })
        assertFalse(feed.loading)
        assertNull(feed.error)

        feed.load("v1") // already loaded for this video/context
        assertEquals(1, calls.size)

        CountryPreference.set("JP")
        feed.load("v1", force = true)
        assertEquals(listOf("v1" to "SA", "v1" to "JP"), calls)
        assertEquals(listOf("v1-JP"), feed.items.map { it.id })
        assertFalse(feed.loading)
    }

    @Test
    fun relatedFeedDiscardsStaleResponsesAndSupportsErrorRetryAndReset() = runBlocking {
        val scope = CoroutineScope(SupervisorJob() + Dispatchers.Unconfined)
        val staleGate = CompletableDeferred<List<VideoItem>>()
        var calls = 0
        var failFirst = true
        val feed = RelatedFeed(
            scope,
            loader = { id, gl ->
                calls++
                when {
                    id == "stale" -> withContext(NonCancellable) { staleGate.await() }
                    id == "error" && failFirst -> { failFirst = false; throw IOException("offline") }
                    else -> listOf(video("$id-$gl"))
                }
            },
            errorText = { "friendly: ${it.message}" },
        )

        feed.load("stale")
        feed.load("fresh")
        assertEquals(2, calls)
        assertEquals(listOf("fresh-SA"), feed.items.map { it.id })
        staleGate.complete(listOf(video("stale-SA")))
        yield()
        assertEquals("stale answer never overwrites newer video", listOf("fresh-SA"), feed.items.map { it.id })

        feed.load("error", force = true)
        assertTrue(feed.items.isEmpty())
        assertEquals("friendly: offline", feed.error)
        assertFalse(feed.loading)
        feed.retry()
        assertEquals(listOf("error-SA"), feed.items.map { it.id })
        assertNull(feed.error)

        feed.reset()
        assertTrue(feed.items.isEmpty())
        assertFalse(feed.loading)
        assertNull(feed.error)
    }

    @Test
    fun relatedFeedDiscardsInFlightAnswerWhenContextChanges() = runBlocking {
        val scope = CoroutineScope(SupervisorJob() + Dispatchers.Unconfined)
        val gate = CompletableDeferred<List<VideoItem>>()
        val calls = mutableListOf<Pair<String, String>>()
        val feed = RelatedFeed(
            scope,
            loader = { id, gl ->
                calls += id to gl
                if (calls.size == 1) withContext(NonCancellable) { gate.await() } else listOf(video("$id-$gl"))
            },
            errorText = { "error" },
        )
        feed.load("v1")
        CountryPreference.set("FR")
        gate.complete(listOf(video("old-SA")))
        yield()
        assertTrue(feed.items.isEmpty())
        assertFalse(feed.loading)

        feed.load("v1")
        assertEquals(listOf("v1" to "SA", "v1" to "FR"), calls)
        assertEquals(listOf("v1-FR"), feed.items.map { it.id })
    }

    // ── Feed pagination / cancellation regressions ──────────────────────────

    @Test
    fun duplicateLoadMoreCallsSendOneRequestAndAppendDedupedPages() = runBlocking {
        val scope = CoroutineScope(SupervisorJob() + Dispatchers.Unconfined)
        val gate = CompletableDeferred<FeedPage>()
        val calls = mutableListOf<String?>()
        val feed = FeedState(scope) { next ->
            calls += next
            when (next) {
                null -> FeedPage(listOf(video("a"), video("b")), "tok-1")
                "tok-1" -> gate.await()
                else -> FeedPage(emptyList(), null)
            }
        }
        feed.refresh()
        yield()
        assertEquals(1, feed.generation)

        feed.loadMore()
        feed.loadMore()
        feed.loadMore()
        yield()
        assertEquals(listOf(null, "tok-1"), calls)
        assertTrue(feed.loading)
        gate.complete(FeedPage(listOf(video("b"), video("c")), "tok-2"))
        yield()
        assertEquals(listOf("a", "b", "c"), feed.videos.map { it.id })
        assertEquals(1, feed.generation) // appending never resets the list/scroll
        assertTrue(feed.hasMore)
        assertFalse(feed.loading)
    }

    @Test
    fun supersededLoadAllCannotClearNewRefreshFlagsAndResetDropsTokens() = runBlocking {
        val scope = CoroutineScope(SupervisorJob() + Dispatchers.Unconfined)
        val oldGate = CompletableDeferred<FeedPage>()
        val newGate = CompletableDeferred<FeedPage>()
        var initial = true
        val feed = FeedState(scope) { next ->
            when {
                next == null && initial -> { initial = false; FeedPage(listOf(video("a")), "old-token") }
                next == "old-token" -> withContext(NonCancellable) { oldGate.await() }
                else -> newGate.await()
            }
        }
        feed.refresh()
        yield()
        assertTrue(feed.hasMore)

        feed.loadAll()
        yield()
        assertTrue(feed.loadingAll)

        // A refresh supersedes loadAll; the cancelled old job must not clear the new load's flags.
        feed.refresh()
        yield()
        assertTrue(feed.loading)
        assertFalse(feed.loadingAll)
        oldGate.complete(FeedPage(listOf(video("old-more")), null))
        yield()
        assertTrue(feed.loading)
        newGate.complete(FeedPage(listOf(video("new")), "new-token"))
        yield()
        assertFalse(feed.loading)
        assertEquals(listOf("new"), feed.videos.map { it.id })
        assertTrue(feed.hasMore)

        feed.reset()
        assertTrue(feed.videos.isEmpty())
        assertFalse(feed.hasMore)
        assertFalse(feed.loading)
        assertNull(feed.error)
        feed.loadMore()
        yield()
        assertTrue(feed.videos.isEmpty())
    }

    @Test
    fun loadAllWaitsForInFlightPageAndContinuesWithoutDuplicatingRequests() = runBlocking {
        val scope = CoroutineScope(SupervisorJob() + Dispatchers.Unconfined)
        val gate = CompletableDeferred<FeedPage>()
        val calls = mutableListOf<String?>()
        val feed = FeedState(scope) { next ->
            calls += next
            when (next) {
                null -> FeedPage(listOf(video("a")), "tok-1")
                "tok-1" -> gate.await()
                "tok-2" -> FeedPage(listOf(video("d")), null)
                else -> error("duplicate request for $next")
            }
        }
        feed.refresh()
        yield()
        feed.loadMore()
        yield()
        assertEquals(listOf(null, "tok-1"), calls)
        assertTrue(feed.loading)

        // "Play all" / list search starts while a page is in flight: it waits for that page to land
        // and continues from its next token instead of sending the same token twice.
        feed.loadAll()
        assertTrue(feed.loadingAll)
        gate.complete(FeedPage(listOf(video("b"), video("c")), "tok-2"))
        yield()
        assertEquals(listOf(null, "tok-1", "tok-2"), calls)
        assertEquals(listOf("a", "b", "c", "d"), feed.videos.map { it.id })
        assertFalse(feed.hasMore)
        assertFalse(feed.loading)
        assertFalse(feed.loadingAll)
        assertFalse(feed.refreshing)
        assertNull(feed.error)
    }
}
