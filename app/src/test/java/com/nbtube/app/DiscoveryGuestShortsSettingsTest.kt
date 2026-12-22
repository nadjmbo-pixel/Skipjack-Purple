package com.nbtube.app

import android.content.SharedPreferences
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.yield
import org.json.JSONArray
import org.json.JSONObject
import org.junit.After
import kotlinx.coroutines.CompletableDeferred
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import java.io.IOException

/** Discovery, guest Shorts playback and country-aware request regressions. */
class DiscoveryGuestShortsSettingsTest {
    private class FakeCountryStorage(initial: String? = null) : CountryStorage {
        var value: String? = initial
        var writes = 0
        override fun read(): String? = value
        override fun write(code: String?) { value = code; writes++ }
    }

    private class FakePrefs(initial: Map<String, Any?> = emptyMap()) : SharedPreferences {
        val data = LinkedHashMap<String, Any?>(initial)
        override fun getAll(): MutableMap<String, *> = HashMap(data)
        override fun getString(key: String?, defValue: String?): String? = data[key] as? String ?: defValue
        override fun getStringSet(key: String?, defValues: MutableSet<String>?): MutableSet<String>? =
            @Suppress("UNCHECKED_CAST") (data[key] as? MutableSet<String>) ?: defValues
        override fun getInt(key: String?, defValue: Int): Int = data[key] as? Int ?: defValue
        override fun getLong(key: String?, defValue: Long): Long = data[key] as? Long ?: defValue
        override fun getFloat(key: String?, defValue: Float): Float = data[key] as? Float ?: defValue
        override fun getBoolean(key: String?, defValue: Boolean): Boolean = data[key] as? Boolean ?: defValue
        override fun contains(key: String?): Boolean = data.containsKey(key)
        override fun registerOnSharedPreferenceChangeListener(listener: SharedPreferences.OnSharedPreferenceChangeListener?) = Unit
        override fun unregisterOnSharedPreferenceChangeListener(listener: SharedPreferences.OnSharedPreferenceChangeListener?) = Unit
        override fun edit(): SharedPreferences.Editor = object : SharedPreferences.Editor {
            private val puts = HashMap<String, Any?>()
            private val removals = HashSet<String>()
            private var clearing = false
            override fun putString(key: String?, value: String?): SharedPreferences.Editor = also { puts[key.orEmpty()] = value }
            override fun putStringSet(key: String?, values: MutableSet<String>?): SharedPreferences.Editor = also { puts[key.orEmpty()] = values }
            override fun putInt(key: String?, value: Int): SharedPreferences.Editor = also { puts[key.orEmpty()] = value }
            override fun putLong(key: String?, value: Long): SharedPreferences.Editor = also { puts[key.orEmpty()] = value }
            override fun putFloat(key: String?, value: Float): SharedPreferences.Editor = also { puts[key.orEmpty()] = value }
            override fun putBoolean(key: String?, value: Boolean): SharedPreferences.Editor = also { puts[key.orEmpty()] = value }
            override fun remove(key: String?): SharedPreferences.Editor = also { removals += key.orEmpty() }
            override fun clear(): SharedPreferences.Editor = also { clearing = true }
            override fun commit(): Boolean { apply(); return true }
            override fun apply() {
                if (clearing) data.clear()
                removals.forEach { data.remove(it) }
                puts.forEach { (k, v) -> data[k] = v }
            }
        }
    }

    private fun video(id: String) = VideoItem(
        id = id, title = id, channel = "Channel " + id, channelUrl = null, thumbnail = null, avatar = null,
        durationSec = 60, views = 10, uploaded = null,
    )

    private fun fixture(name: String) = JSONObject(javaClass.classLoader!!.getResource("$name.json")!!.readText())

    private fun client(call: InnerTubeTestCall) = call.body.getJSONObject("context").getJSONObject("client")

    private fun reelJson(ids: List<String>, next: String? = null): JSONObject {
        val entries = JSONArray()
        ids.forEach { id ->
            entries.put(JSONObject().put("command", JSONObject().put("reelWatchEndpoint", JSONObject().put("videoId", id))))
        }
        val root = JSONObject().put("entries", entries)
        if (next != null) root.put("continuationEndpoint", JSONObject().put("continuationCommand", JSONObject().put("token", next)))
        return root
    }

    private fun assertRegional(call: InnerTubeTestCall, expectedGl: String) {
        val c = client(call)
        assertEquals(expectedGl, c.getString("gl"))
        assertEquals("en", c.getString("hl"))
    }

    @Before
    fun setUp() {
        CountryPreference.resetForTest()
        CountryPreference.load(FakeCountryStorage("SA"))
        InnerTube.resetTestSession()
        ShortsBank.clear("test setup")
    }

    @After
    fun tearDown() {
        CountryPreference.resetForTest()
        InnerTube.resetTestSession()
        ShortsBank.clear("test cleanup")
    }

    // ── Home ─────────────────────────────────────────────────────────────────

    @Test
    fun guestHomeModeCallsPublicRegionalExploreWithoutAnAccount() = runBlocking {
        val prefs = FakePrefs()
        val scope = CoroutineScope(SupervisorJob() + Dispatchers.Unconfined)
        var exploreCalls = 0
        var accountCalls = 0
        val lib = LibraryData(
            scope, prefs,
            LibraryData.Sources(
                home = { accountCalls++; FeedPage(listOf(video("account")), null) },
                explore = { exploreCalls++; FeedPage(listOf(video("public")), null) },
            ),
            homeAllowed = { true },
            canPersonalize = { false },
        )
        assertEquals(DiscoveryMode.Explore, lib.effectiveDiscoveryMode)
        lib.home.refresh()
        yield()
        assertEquals(listOf("public"), lib.home.videos.map { it.id })
        assertEquals(1, exploreCalls)
        assertEquals(0, accountCalls)
        assertFalse(lib.home.fallback)
        assertFalse(lib.home.error != null)
        // Public discovery is allowed without a signed-in account.
        assertTrue(homeDiscoveryAllowed(signedIn = false, guestMode = false))
        assertTrue(homeDiscoveryAllowed(signedIn = false, guestMode = true))

        // A guest cannot switch to the account-personalized mode.
        lib.setDiscoveryMode(DiscoveryMode.ForYou)
        assertEquals(DiscoveryMode.Explore, lib.effectiveDiscoveryMode)
        assertEquals(DiscoveryMode.Explore, lib.discoveryMode)
        assertEquals(0, accountCalls)
    }

    @Test
    fun signedInHomeLoadsRecommendationsWithCountryAndFallsBackWhenSessionExpires() = runBlocking {
        val calls = mutableListOf<InnerTubeTestCall>()
        InnerTube.testSession = InnerTubeTestSession(
            signedIn = true,
            respond = { call ->
                calls += call
                if (call.endpoint != "browse") error("unexpected ${call.endpoint}")
                when {
                    call.authenticated -> fixture("home_chips")
                    else -> fixture("home_chips")
                }
            },
        )
        val signed = InnerTube.home()
        assertTrue(signed.videos.isNotEmpty())
        assertFalse(signed.fallback)
        assertEquals(1, calls.size)
        assertTrue(calls.single().authenticated)
        assertEquals("SAPISID=test", calls.single().cookie)
        assertRegional(calls.single(), "SA")

        // Expired/invalid account session: signed-in Home falls back to anonymous public Explore.
        calls.clear()
        InnerTube.testSession = InnerTubeTestSession(
            signedIn = true,
            respond = { call ->
                calls += call
                if (call.authenticated) throw YouTubeRefusedException(401) else fixture("home_chips")
            },
        )
        val fallback = InnerTube.home()
        assertTrue(fallback.videos.isNotEmpty())
        assertTrue(fallback.fallback)
        assertEquals(2, calls.size)
        assertTrue(calls[0].authenticated)
        assertFalse(calls[1].authenticated)
        assertNull(calls[1].cookie)
        assertNull(calls[1].authorization)
        calls.forEach { assertRegional(it, "SA") }
    }

    @Test
    fun signedInHomeModeIsExplicitAndReloadsItsOwnCacheOnSwitch() = runBlocking {
        val prefs = FakePrefs()
        val scope = CoroutineScope(SupervisorJob() + Dispatchers.Unconfined)
        var exploreCalls = 0
        var accountCalls = 0
        val lib = LibraryData(
            scope, prefs,
            LibraryData.Sources(
                home = { accountCalls++; FeedPage(listOf(video("account")), null, fallback = true) },
                explore = { exploreCalls++; FeedPage(listOf(video("public")), null) },
            ),
            homeAllowed = { true },
            canPersonalize = { true },
        )
        lib.home.refresh()
        yield()
        assertEquals(listOf("public"), lib.home.videos.map { it.id })
        assertEquals(1, exploreCalls)
        assertEquals(0, accountCalls)

        lib.setDiscoveryMode(DiscoveryMode.ForYou)
        yield()
        assertEquals(DiscoveryMode.ForYou, lib.effectiveDiscoveryMode)
        assertEquals("for_you", prefs.getString("home_mode", null))
        assertEquals(listOf("account"), lib.home.videos.map { it.id })
        assertTrue(lib.home.fallback)
        assertEquals(1, accountCalls)
        assertTrue(prefs.getString("home_context", null)!!.contains("for_you"))
        assertTrue(prefs.getString("home_context", null)!!.contains("gl=SA"))

        lib.setDiscoveryMode(DiscoveryMode.Explore)
        yield()
        assertEquals(listOf("public"), lib.home.videos.map { it.id })
        assertFalse(lib.home.fallback)
        assertEquals(2, exploreCalls)
        assertTrue(prefs.getString("home_context", null)!!.contains("explore"))
    }

    @Test
    fun signedInHomeFallbackContinuationsStayAnonymous() = runBlocking {
        val prefs = FakePrefs(mapOf("home_mode" to "for_you"))
        val scope = CoroutineScope(SupervisorJob() + Dispatchers.Unconfined)
        var homeCalls = 0
        val exploreTokens = mutableListOf<String?>()
        val lib = LibraryData(
            scope, prefs,
            LibraryData.Sources(
                home = { next ->
                    homeCalls++
                    assertNull(next)
                    FeedPage(listOf(video("fallback")), "public-token", fallback = true)
                },
                explore = { next ->
                    exploreTokens += next
                    FeedPage(listOf(video("more")), null)
                },
            ),
            homeAllowed = { true },
            canPersonalize = { true },
        )
        lib.home.refresh()
        yield()
        assertTrue(lib.home.fallback)
        assertEquals(listOf("fallback"), lib.home.videos.map { it.id })
        assertEquals(1, homeCalls)

        // The next token came from anonymous public Explore: continue anonymously, never with the account source.
        lib.home.loadMore()
        yield()
        assertEquals(listOf("public-token"), exploreTokens)
        assertEquals(1, homeCalls)
        assertEquals(listOf("fallback", "more"), lib.home.videos.map { it.id })
        assertTrue(lib.home.fallback)
    }

    @Test
    fun exploreIsAlwaysAnonymousEvenForSignedInSessions() = runBlocking {
        val calls = mutableListOf<InnerTubeTestCall>()
        InnerTube.testSession = InnerTubeTestSession(
            signedIn = true,
            respond = { call -> calls += call; fixture("home_chips") },
        )
        val page = InnerTube.explore()
        assertTrue(page.videos.isNotEmpty())
        assertFalse(page.fallback)
        assertFalse(page.searchFallback)
        assertFalse(calls.single().authenticated)
        assertNull(calls.single().cookie)
        assertRegional(calls.single(), "SA")
    }

    @Test
    fun publicExploreFallsBackToAnonymousRegionalSearchWhenHomeHasNoVideos() = runBlocking {
        val calls = java.util.Collections.synchronizedList(mutableListOf<InnerTubeTestCall>())
        InnerTube.testSession = InnerTubeTestSession(
            signedIn = true,
            respond = { call ->
                calls += call
                when (call.endpoint) {
                    "browse" -> JSONObject() // feedNudge-only public Home: zero videos
                    "search" -> fixture("search")
                    else -> error("unexpected ${call.endpoint}")
                }
            },
        )
        val page = InnerTube.explore()
        assertTrue(page.searchFallback)
        assertFalse(page.fallback)
        assertTrue(page.videos.isNotEmpty())
        assertNotNull(page.next)
        assertTrue(page.chips.isEmpty())
        assertEquals(1, calls.count { it.endpoint == "browse" })
        val searches = calls.filter { it.endpoint == "search" }
        assertEquals(ExploreMix.QUERIES_PER_PAGE, searches.size)
        calls.forEach {
            assertFalse(it.authenticated)
            assertNull(it.cookie)
            assertNull(it.authorization)
            assertRegional(it, "SA")
        }
        val queries = searches.map { it.body.getString("query") }
        assertTrue(queries.all { it in ExploreMix.TOPICS })
        assertEquals(queries.size, queries.toSet().size)
        assertFalse(queries.any { it.equals("trending", ignoreCase = true) })
        searches.forEach {
            assertEquals(SearchFilters(type = SearchType.Videos).params(), it.body.getString("params"))
            assertFalse(it.body.has("continuation"))
        }
        val decoded = ExploreMix.decodeToken(page.next)
        assertNotNull(decoded)
        assertEquals(CountryPreference.contextKey, decoded!!.context)
        assertEquals(queries.toSet(), decoded.cursors.map { it.query }.toSet())

        // Next pages continue each topic with its own YouTube token, still anonymous and regional,
        // wrapped in the local composite token bound to the country/language context.
        calls.clear()
        InnerTube.testSession = InnerTubeTestSession(
            signedIn = true,
            respond = { call ->
                calls += call
                fixture("search_more")
            },
        )
        val more = InnerTube.exploreSearch(page.next)
        assertEquals(ExploreMix.QUERIES_PER_PAGE, calls.size)
        assertTrue(calls.all { it.endpoint == "search" })
        assertEquals(decoded.cursors.map { it.token }.toSet(), calls.map { it.body.getString("continuation") }.toSet())
        calls.forEach {
            assertFalse(it.authenticated)
            assertNull(it.cookie)
            assertNull(it.authorization)
            assertRegional(it, "SA")
        }
        assertTrue(more.searchFallback)
        assertTrue(more.videos.isNotEmpty())
    }

    @Test
    fun publicExploreRecoversFromAPrimaryFailureButNeverSwallowsBothFailures() = runBlocking {
        // The public Home browse is refused, but the search fallback answers with real videos.
        val calls = java.util.Collections.synchronizedList(mutableListOf<InnerTubeTestCall>())
        InnerTube.testSession = InnerTubeTestSession(
            signedIn = false,
            respond = { call ->
                calls += call
                when (call.endpoint) {
                    "browse" -> throw YouTubeRefusedException(500)
                    "search" -> fixture("search")
                    else -> error("unexpected ${call.endpoint}")
                }
            },
        )
        val recovered = InnerTube.explore()
        assertTrue(recovered.searchFallback)
        assertTrue(recovered.videos.isNotEmpty())
        assertEquals(1, calls.count { it.endpoint == "browse" })
        assertEquals(ExploreMix.QUERIES_PER_PAGE, calls.count { it.endpoint == "search" })

        // Both empty: an honest empty page (never an invented video).
        InnerTube.testSession = InnerTubeTestSession(signedIn = false, respond = { JSONObject() })
        val empty = InnerTube.explore()
        assertTrue(empty.videos.isEmpty())
        assertTrue(empty.searchFallback)
        assertNull(empty.next)

        // Public Home empty, fallback offline: the error surfaces instead of a permanent blank page.
        InnerTube.testSession = InnerTubeTestSession(
            signedIn = false,
            respond = { call -> if (call.endpoint == "browse") JSONObject() else throw IOException("YouTube offline") },
        )
        var thrown: Throwable? = null
        try {
            InnerTube.explore()
        } catch (e: IOException) {
            thrown = e
        }
        assertNotNull(thrown)
        assertTrue(thrown!!.message!!.contains("offline"))
    }

    @Test
    fun homeSearchFallbackContinuationsStayInSearchAndResetOnCountryChange() = runBlocking {
        val prefs = FakePrefs()
        val scope = CoroutineScope(SupervisorJob() + Dispatchers.Unconfined)
        val exploreTokens = mutableListOf<String?>()
        val searchTokens = mutableListOf<String?>()
        var homeCalls = 0
        val lib = LibraryData(
            scope, prefs,
            LibraryData.Sources(
                home = { homeCalls++; FeedPage(listOf(video("account")), null) },
                explore = { next ->
                    exploreTokens += next
                    if (next == null && CountryPreference.resolvedGl == "SA") {
                        FeedPage(listOf(video("sa-search")), "search-token-sa", searchFallback = true)
                    } else if (next == null) {
                        FeedPage(listOf(video("us-primary")), "browse-token-us", searchFallback = false)
                    } else {
                        FeedPage(listOf(video("us-more")), null)
                    }
                },
                exploreSearch = { next ->
                    searchTokens += next
                    FeedPage(listOf(video("search-more")), null, searchFallback = true)
                },
            ),
            homeAllowed = { true },
            canPersonalize = { false },
        )
        lib.home.refresh()
        yield()
        assertEquals(listOf("sa-search"), lib.home.videos.map { it.id })
        assertTrue(lib.home.searchFallback)
        assertEquals(0, homeCalls)

        // The fallback page's next token is a search token, so paging goes to exploreSearch (never browse).
        lib.home.loadMore()
        yield()
        assertEquals(listOf("search-token-sa"), searchTokens)
        assertEquals(listOf<String?>(null), exploreTokens)
        assertEquals(listOf("sa-search", "search-more"), lib.home.videos.map { it.id })

        // Changing country drops the fallback routing: the new country's first page decides again.
        CountryPreference.set("US")
        lib.onCountryChanged()
        yield()
        assertEquals(listOf("us-primary"), lib.home.videos.map { it.id })
        assertFalse(lib.home.searchFallback)
        assertEquals(listOf(null, null), exploreTokens)
        lib.home.loadMore()
        yield()
        assertEquals(listOf("us-primary", "us-more"), lib.home.videos.map { it.id })
        assertEquals(listOf(null, null, "browse-token-us"), exploreTokens)
        assertEquals(listOf("search-token-sa"), searchTokens)
    }

    @Test
    fun homeLoadingErrorAndEmptyStatesAreDistinctAndRefreshDoesNotDuplicateRequests() = runBlocking {
        val prefs = FakePrefs()
        val scope = CoroutineScope(SupervisorJob() + Dispatchers.Unconfined)
        val gate = CompletableDeferred<FeedPage>()
        var calls = 0
        val lib = LibraryData(
            scope, prefs,
            LibraryData.Sources(
                home = { FeedPage(emptyList(), null) },
                explore = { _ ->
                    calls++
                    when (calls) {
                        1 -> gate.await()
                        2 -> throw IOException("YouTube offline")
                        3 -> FeedPage(emptyList(), null, searchFallback = true)
                        else -> FeedPage(listOf(video("recommended")), null, searchFallback = true)
                    }
                },
            ),
            homeAllowed = { true },
            canPersonalize = { false },
        )
        // A repeated ensureLoaded while the first page is in flight never starts another request.
        lib.home.ensureLoaded()
        lib.home.ensureLoaded()
        yield()
        assertEquals(1, calls)
        assertTrue(lib.home.loading)
        assertFalse(lib.home.loadedEmpty)
        assertNull(lib.home.error)

        // Refresh cancels the old in-flight load and shows the failure state (not an empty page).
        lib.home.refresh()
        yield()
        assertEquals(2, calls)
        assertFalse(lib.home.loading)
        assertNotNull(lib.home.error)
        assertFalse(lib.home.loadedEmpty)

        // Retry succeeds with an honest empty page: distinct from both loading and error.
        lib.home.refresh()
        yield()
        assertEquals(3, calls)
        assertFalse(lib.home.loading)
        assertNull(lib.home.error)
        assertTrue(lib.home.loadedEmpty)
        assertTrue(lib.home.searchFallback)

        // Retry again brings real recommendations; the cancelled first response never lands over them.
        lib.home.refresh()
        yield()
        assertEquals(4, calls)
        assertEquals(listOf("recommended"), lib.home.videos.map { it.id })
        assertFalse(lib.home.loadedEmpty)
        assertTrue(lib.home.searchFallback)
        gate.complete(FeedPage(listOf(video("stale-first")), null))
        yield()
        assertEquals(listOf("recommended"), lib.home.videos.map { it.id })
        assertFalse(lib.home.fallback)
    }

    // ── Shorts ───────────────────────────────────────────────────────────────

    @Test
    fun guestShortsLoadsPublicSequenceWithoutAccountCookies() = runBlocking {
        val calls = mutableListOf<InnerTubeTestCall>()
        val seedId = "seedShort01"
        InnerTube.testSession = InnerTubeTestSession(
            signedIn = false,
            respond = { call ->
                calls += call
                when (call.endpoint) {
                    "search" -> reelJson(listOf(seedId))
                    "reel/reel_watch_sequence" -> fixture("reel_sequence")
                    else -> error("unexpected ${call.endpoint}")
                }
            },
        )
        val page = InnerTube.shorts()
        assertEquals(seedId, page.videos.first().id)
        assertTrue(page.videos.size >= 2)
        assertEquals(listOf("search", "reel/reel_watch_sequence"), calls.map { it.endpoint })
        calls.forEach {
            assertFalse(it.authenticated)
            assertNull(it.cookie)
            assertNull(it.authorization)
            assertRegional(it, "SA")
        }

        // Paging on also stays anonymous: the continuation token is a public reel sequence token.
        val nextToken = page.next ?: error("fixture should carry a continuation token")
        val more = InnerTube.shorts(nextToken)
        assertTrue(more.videos.isNotEmpty())
        assertRegional(calls.last(), "SA")
        assertFalse(calls.last().authenticated)
        assertNull(calls.last().cookie)
        assertNull(calls.last().authorization)
    }

    @Test
    fun signedInShortsRetriesAnonymouslyWhenSeedOrSequenceFails() = runBlocking {
        val calls = mutableListOf<InnerTubeTestCall>()
        val seedId = "homeSeed001"
        InnerTube.testSession = InnerTubeTestSession(
            signedIn = true,
            respond = { call ->
                calls += call
                when (call.endpoint) {
                    "browse" -> if (call.authenticated) {
                        reelJson(listOf(seedId))
                    } else fixture("home_chips")
                    "reel/reel_watch_sequence" -> {
                        if (call.authenticated) throw YouTubeRefusedException(403)
                        fixture("reel_sequence")
                    }
                    else -> error("unexpected ${call.endpoint}")
                }
            },
        )
        val page = InnerTube.shorts()
        assertEquals(seedId, page.videos.first().id)
        assertTrue(page.videos.size >= 2)
        val browse = calls.filter { it.endpoint == "browse" }
        val sequence = calls.filter { it.endpoint == "reel/reel_watch_sequence" }
        assertEquals(1, browse.size)
        assertTrue(browse.single().authenticated)
        assertEquals(2, sequence.size)
        assertTrue(sequence[0].authenticated)
        assertFalse(sequence[1].authenticated)
        assertNull(sequence[1].cookie)
        assertEquals(sequence[0].body.getString("sequenceParams"), sequence[1].body.getString("sequenceParams"))
        calls.forEach { assertRegional(it, "SA") }

        // Signed-in Home seed failure also falls back to the public search seed, anonymously.
        calls.clear()
        InnerTube.testSession = InnerTubeTestSession(
            signedIn = true,
            respond = { call ->
                calls += call
                when (call.endpoint) {
                    "browse" -> throw YouTubeRefusedException(403)
                    "search" -> reelJson(listOf("searchSeed1"))
                    "reel/reel_watch_sequence" -> fixture("reel_sequence")
                    else -> error("unexpected ${call.endpoint}")
                }
            },
        )
        val second = InnerTube.shorts()
        assertTrue(second.videos.isNotEmpty())
        assertEquals(listOf("browse", "search", "reel/reel_watch_sequence"), calls.map { it.endpoint })
        assertTrue(calls[0].authenticated)
        assertFalse(calls[1].authenticated)
        assertFalse(calls[2].authenticated)
        assertNull(calls[1].cookie)
        assertNull(calls[2].cookie)
        calls.forEach { assertRegional(it, "SA") }
    }

    @Test
    fun shortsAccountActionsPromptForSignInOnlyWhenSignedOut() {
        assertEquals(R.string.shorts_sign_in_to_like, shortsSignInPromptFor(ShortsAccountAction.Like, signedIn = false))
        assertEquals(R.string.shorts_sign_in_to_subscribe, shortsSignInPromptFor(ShortsAccountAction.Subscribe, signedIn = false))
        assertEquals(R.string.shorts_sign_in_to_comment, shortsSignInPromptFor(ShortsAccountAction.Comment, signedIn = false))
        ShortsAccountAction.entries.forEach { action ->
            assertNull(shortsSignInPromptFor(action, signedIn = true))
        }
    }

    @Test
    fun countryChangeInvalidatesRegionalTokensAndShortsBank() {
        ShortsBank.setNext("tok-sa")
        assertEquals("tok-sa", ShortsBank.next)
        assertEquals("hl=en;gl=SA", ShortsBank.nextContext)

        CountryPreference.set("FR")
        assertFalse(tokenMatchesContext(ShortsBank.nextContext, CountryPreference.contextKey))
        ShortsBank.clear("country changed in test")
        assertNull(ShortsBank.next)
        assertNull(ShortsBank.nextContext)
    }
}
