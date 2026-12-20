package com.nbtube.app

import android.content.SharedPreferences
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.yield
import org.json.JSONArray
import org.json.JSONObject
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import java.util.Locale

/** Country Experience (Issue #3): preference, request context, feed refresh/token/cache behaviour. */
class CountryExperienceTest {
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

    @Before
    fun setUp() {
        CountryPreference.resetForTest()
        InnerTube.resetTestSession()
    }

    @After
    fun tearDown() {
        CountryPreference.resetForTest()
        InnerTube.resetTestSession()
        ShortsBank.clear("test cleanup")
    }

    // ── Preference ───────────────────────────────────────────────────────────

    @Test
    fun acceptsOnlyIsoAlpha2CodesAndNormalizesCase() {
        assertEquals("SA", CountryPreference.normalizeCode(" sa "))
        assertEquals("GB", CountryPreference.normalizeCode("gb"))
        assertTrue(CountryPreference.isValidCode("US"))
        assertFalse(CountryPreference.isValidCode("XX"))
        assertFalse(CountryPreference.isValidCode("USA"))
        assertFalse(CountryPreference.isValidCode("S1"))
        assertFalse(CountryPreference.isValidCode(""))
        assertNull(CountryPreference.normalizeCode(null))
        assertEquals(249, CountryPreference.ISO_CODES.size)
        assertTrue(CountryPreference.ISO_CODES.all { CountryPreference.isValidCode(it) })
    }

    @Test
    fun automaticUsesThePreviousDefaultAndPersistsPicks() {
        val store = FakeCountryStorage()
        CountryPreference.load(store)
        assertNull(CountryPreference.code)
        assertTrue(CountryPreference.isAutomatic)
        assertEquals("US", CountryPreference.resolvedGl)
        assertEquals("hl=en;gl=US", CountryPreference.contextKey)

        CountryPreference.set("sa")
        assertEquals("SA", CountryPreference.code)
        assertEquals("SA", store.value)
        assertEquals("SA", CountryPreference.resolvedGl)
        assertEquals("hl=en;gl=SA", CountryPreference.contextKey)

        CountryPreference.set(null)
        assertTrue(CountryPreference.isAutomatic)
        assertNull(store.value)
        assertEquals("US", CountryPreference.resolvedGl)
    }

    @Test
    fun restoresAfterRestartAndClearsAnInvalidStoredCode() {
        val store = FakeCountryStorage("sa")
        CountryPreference.load(store)
        assertEquals("SA", CountryPreference.code)
        CountryPreference.set("EG")
        CountryPreference.resetForTest()

        CountryPreference.load(store)
        assertEquals("EG", CountryPreference.code)

        val broken = FakeCountryStorage("ZZ")
        CountryPreference.load(broken)
        assertNull(CountryPreference.code)
        assertNull("unknown stored code is cleared", broken.value)
        assertEquals("US", CountryPreference.resolvedGl)
    }

    @Test
    fun invalidPicksAreIgnoredAndListenersHearOnlyRealChanges() {
        val store = FakeCountryStorage()
        CountryPreference.load(store)
        val heard = mutableListOf<String?>()
        val listener: (String?) -> Unit = { heard += it }
        CountryPreference.addListener(listener)

        CountryPreference.set("ZZ")
        assertNull(CountryPreference.code)
        assertEquals(0, store.writes)
        assertEquals(emptyList<String?>(), heard)
        assertEquals(0, CountryPreference.revision)

        CountryPreference.set("SA")
        CountryPreference.set("sa")
        assertEquals(listOf("SA"), heard)
        assertEquals(1, store.writes)
        assertEquals(1, CountryPreference.revision)

        CountryPreference.set(null)
        assertEquals(listOf("SA", null), heard)
        assertEquals(2, CountryPreference.revision)

        CountryPreference.removeListener(listener)
        CountryPreference.set("FR")
        assertEquals(listOf("SA", null), heard)
        assertEquals("FR", store.value)
    }

    @Test
    fun localizedNamesAndSearchFindCodesNamesAndEnglishFallback() {
        assertEquals("Saudi Arabia", CountryPreference.displayName("SA", Locale.ENGLISH))
        assertEquals("ZZ", CountryPreference.displayName("ZZ", Locale.ENGLISH))
        assertTrue(CountryPreference.displayName("SA", Locale.forLanguageTag("ar")).isNotBlank())

        assertEquals(249, CountryPreference.search("", Locale.ENGLISH).size)
        assertTrue(CountryPreference.search("saudi", Locale.ENGLISH).any { it.code == "SA" })
        assertTrue(CountryPreference.search("gb", Locale.ENGLISH).any { it.code == "GB" })
        assertTrue(CountryPreference.search("cote", Locale.ENGLISH).any { it.code == "CI" })
        assertTrue(CountryPreference.search("zzzzzz", Locale.ENGLISH).isEmpty())
    }

    // ── Request context ──────────────────────────────────────────────────────

    private fun client(body: JSONObject) = body.getJSONObject("context").getJSONObject("client")

    private fun checkRegional(req: InnerTubeRequest, expectedEndpoint: String, gl: String = "SA") {
        assertEquals(expectedEndpoint, req.endpoint)
        assertTrue("${req.endpoint} is regional", req.regional)
        val body = InnerTube.applyRequestContext(req.body, req.regional)
        val client = client(body)
        assertEquals(gl, client.getString("gl"))
        assertEquals("en", client.getString("hl"))
        assertEquals("WEB", client.getString("clientName"))
    }

    @Test
    fun everySupportedRegionalDiscoveryRequestCarriesCountryWithIndependentEnglishHl() {
        CountryPreference.load(FakeCountryStorage("SA"))
        assertEquals("en", InnerTube.CLIENT_HL)

        val homeFirst = homeRequest()
        checkRegional(homeFirst, "browse")
        assertEquals("FEwhat_to_watch", homeFirst.body.getString("browseId"))
        assertFalse(homeFirst.body.has("continuation"))

        val homeNext = homeRequest("home-cont")
        checkRegional(homeNext, "browse")
        assertEquals("home-cont", homeNext.body.getString("continuation"))

        val searchFirst = searchRequest("cats", SearchFilters())
        checkRegional(searchFirst, "search")
        assertEquals("cats", searchFirst.body.getString("query"))
        assertFalse(searchFirst.body.has("params"))

        val searchFiltered = searchRequest("cats", SearchFilters(type = SearchType.Videos))
        checkRegional(searchFiltered, "search")
        assertEquals(SearchFilters(type = SearchType.Videos).params(), searchFiltered.body.getString("params"))

        val searchNext = searchRequest("cats", SearchFilters(), "search-cont")
        checkRegional(searchNext, "search")
        assertEquals("search-cont", searchNext.body.getString("continuation"))

        val sequence = shortsSequenceRequest("reel-seq")
        checkRegional(sequence, "reel/reel_watch_sequence")
        assertEquals("reel-seq", sequence.body.getString("sequenceParams"))

        val seedHome = shortsSeedHomeRequest()
        checkRegional(seedHome, "browse")
        assertEquals("FEwhat_to_watch", seedHome.body.getString("browseId"))

        val seedSearch = shortsSeedSearchRequest()
        checkRegional(seedSearch, "search")
        assertEquals("shorts", seedSearch.body.getString("query"))
    }

    @Test
    fun nonRegionalCallsKeepUsAndUnknownCountryFallsBackToUs() {
        CountryPreference.load(FakeCountryStorage("EG"))
        val subscriptions = InnerTube.applyRequestContext(
            JSONObject().put("browseId", "FEsubscriptions"), regional = false,
        )
        assertEquals("US", client(subscriptions).getString("gl"))
        assertEquals("en", client(subscriptions).getString("hl"))

        val invalidRegional = InnerTube.applyRequestContext(JSONObject(), regional = true, gl = "ZZ")
        assertEquals("US", client(invalidRegional).getString("gl"))
        assertEquals("en", client(invalidRegional).getString("hl"))

        // Changing country never changes the client language.
        CountryPreference.set("FR")
        val moved = InnerTube.applyRequestContext(homeRequest().body, regional = true)
        assertEquals("FR", client(moved).getString("gl"))
        assertEquals("en", client(moved).getString("hl"))
    }

    @Test
    fun continuationTokensOnlyMatchTheirExactRegionContext() {
        assertTrue(tokenMatchesContext("hl=en;gl=SA", "hl=en;gl=SA"))
        assertFalse(tokenMatchesContext("hl=en;gl=US", "hl=en;gl=SA"))
        assertFalse(tokenMatchesContext(null, "hl=en;gl=US"))
    }

    // ── Home / library feed ──────────────────────────────────────────────────

    @Test
    fun homePaginationUsesItsTokenAndRefusesTokensAfterCountryChange() = runBlocking {
        var ctx = "hl=en;gl=US"
        val calls = mutableListOf<String?>()
        val scope = CoroutineScope(SupervisorJob() + Dispatchers.Unconfined)
        val feed = FeedState(scope, contextKey = { ctx }) { next ->
            calls += next
            when (next) {
                null -> FeedPage(listOf(video("us-1")), "tok-us")
                "tok-us" -> FeedPage(listOf(video("us-2")), "tok-us-2")
                else -> FeedPage(emptyList(), null)
            }
        }
        feed.refresh()
        yield()
        assertEquals(listOf("us-1"), feed.videos.map { it.id })
        assertTrue(feed.hasMore)

        feed.loadMore()
        yield()
        assertEquals(listOf("us-1", "us-2"), feed.videos.map { it.id })
        assertEquals(listOf(null, "tok-us"), calls)
        assertTrue(feed.hasMore)

        // A country change without a reset (the UI path resets too): the old token must not be sent.
        ctx = "hl=en;gl=SA"
        feed.loadMore()
        yield()
        assertEquals(listOf(null, "tok-us"), calls)
        assertFalse(feed.hasMore)
    }

    @Test
    fun homeRejectsACategoryChipTokenFromAnotherCountry() = runBlocking {
        var ctx = "hl=en;gl=US"
        val calls = mutableListOf<String?>()
        val scope = CoroutineScope(SupervisorJob() + Dispatchers.Unconfined)
        val feed = FeedState(scope, contextKey = { ctx }) { next ->
            calls += next
            if (next == null) {
                FeedPage(
                    listOf(video("a")), null,
                    chips = listOf(FeedChip("All", null), FeedChip("Music", "chip-us")),
                )
            } else FeedPage(emptyList(), null)
        }
        feed.refresh()
        yield()
        assertEquals(2, feed.chips.size)

        ctx = "hl=en;gl=SA"
        feed.selectChip(FeedChip("Music", "chip-us"))
        yield()
        assertEquals(listOf(null), calls)
        assertEquals(listOf("a"), feed.videos.map { it.id })
        assertNull(feed.chip)
    }

    @Test
    fun countryChangeCancelsInFlightHomeLoadAndStartsOver() = runBlocking {
        var ctx = "hl=en;gl=US"
        var calls = 0
        val gate = CompletableDeferred<FeedPage>()
        var cancelled = false
        val scope = CoroutineScope(SupervisorJob() + Dispatchers.Unconfined)
        val feed = FeedState(scope, contextKey = { ctx }) {
            calls++
            if (calls == 1) {
                try {
                    gate.await()
                } catch (e: CancellationException) {
                    cancelled = true
                    throw e
                }
            } else FeedPage(listOf(video("new")), "tok-new")
        }
        feed.refresh()
        yield()
        assertTrue(feed.loading)

        ctx = "hl=en;gl=SA"
        feed.reset()
        feed.refresh()
        yield()
        assertTrue(cancelled)
        assertEquals(listOf("new"), feed.videos.map { it.id })
        assertTrue(feed.hasMore)

        gate.complete(FeedPage(listOf(video("old")), "tok-old"))
        yield()
        assertEquals(listOf("new"), feed.videos.map { it.id })
        assertFalse(feed.loading)
    }

    @Test
    fun inFlightHomePageFromOldCountryIsDiscardedEvenWithoutCancellation() = runBlocking {
        var ctx = "hl=en;gl=US"
        val gate = CompletableDeferred<FeedPage>()
        val scope = CoroutineScope(SupervisorJob() + Dispatchers.Unconfined)
        val feed = FeedState(scope, contextKey = { ctx }) { gate.await() }
        feed.refresh()
        yield()
        ctx = "hl=en;gl=SA"
        gate.complete(FeedPage(listOf(video("old")), "tok-old"))
        yield()
        assertTrue(feed.videos.isEmpty())
        assertFalse(feed.hasMore)
        assertFalse(feed.loading)
    }

    @Test
    fun countryChangeClearsOnlyHomeCacheAndKeepsAccountData() = runBlocking {
        val channelsJson = JSONArray()
            .put(JSONObject().put("id", "UC1").put("name", "Channel One").put("avatar", ""))
            .toString()
        val prefs = FakePrefs(mapOf(
            "home" to homeCacheJson(listOf(video("cached"))),
            "channels" to channelsJson,
            "marker" to "keep",
        ))
        var homeCalls = 0
        val scope = CoroutineScope(SupervisorJob() + Dispatchers.Unconfined)
        val lib = LibraryData(
            scope, prefs,
            LibraryData.Sources(
                home = { homeCalls++; FeedPage(emptyList(), null) },
                explore = { homeCalls++; FeedPage(emptyList(), null) },
            ),
            homeAllowed = { false },
        )
        assertEquals(listOf("cached"), lib.home.videos.map { it.id })
        assertEquals(listOf("UC1"), lib.channels.map { it.id })
        assertEquals(0, homeCalls)

        lib.onCountryChanged()
        yield()
        assertEquals(0, homeCalls)
        assertTrue(lib.home.videos.isEmpty())
        assertNull(prefs.getString("home", null))
        assertNull(prefs.getString("home_context", null))
        assertEquals(channelsJson, prefs.getString("channels", null))
        assertEquals(listOf("UC1"), lib.channels.map { it.id })
        assertEquals("keep", prefs.getString("marker", null))
    }

    @Test
    fun countryChangeReloadsHomeWhenAllowed() = runBlocking {
        val prefs = FakePrefs(mapOf("home" to homeCacheJson(listOf(video("cached")))))
        var calls = 0
        val scope = CoroutineScope(SupervisorJob() + Dispatchers.Unconfined)
        val lib = LibraryData(
            scope, prefs,
            LibraryData.Sources(
                home = { calls++; FeedPage(emptyList(), null) },
                explore = { calls++; FeedPage(emptyList(), null) },
            ),
            homeAllowed = { true },
        )
        yield()
        assertEquals(1, calls) // init refresh over the kept first page

        lib.onCountryChanged()
        yield()
        assertEquals(2, calls)
        assertTrue(lib.home.videos.isEmpty())
        assertEquals("[]", prefs.getString("home", null))
    }

    @Test
    fun publicDiscoveryWorksForEveryoneWhilePersonalizationStaysAccountGated() {
        assertTrue(homeDiscoveryAllowed(signedIn = true, guestMode = false))
        assertTrue(homeDiscoveryAllowed(signedIn = true, guestMode = true))
        assertTrue(homeDiscoveryAllowed(signedIn = false, guestMode = false))
        assertTrue(personalizationAllowed(signedIn = true, guestMode = false))
        assertFalse(personalizationAllowed(signedIn = true, guestMode = true))
        assertFalse(personalizationAllowed(signedIn = false, guestMode = false))

        val store = FakeCountryStorage()
        CountryPreference.load(store)
        CountryPreference.set("SA")
        assertEquals("hl=en;gl=SA", CountryPreference.contextKey)
        assertEquals("SA", store.value)
    }

    @Test
    fun settingsCountryPersistsWithoutChangingTheAppLanguagePreference() {
        val store = FakeCountryStorage()
        CountryPreference.load(store)
        val languageBefore = AppLanguage.picked
        CountryPreference.set("SA")

        assertEquals("SA", store.value)
        assertEquals("en", InnerTube.CLIENT_HL)
        assertEquals(languageBefore, AppLanguage.picked)
        assertEquals("hl=en;gl=SA", CountryPreference.contextKey)

        CountryPreference.resetForTest()
        CountryPreference.load(store)
        assertEquals("SA", CountryPreference.code)
        assertEquals("hl=en;gl=SA", CountryPreference.contextKey)
    }

    @Test
    fun settingsGroupsCoverEveryPageAndPutCountryUnderDiscovery() {
        assertEquals(9, SettingsGroup.entries.size)
        assertEquals(
            SettingsPage.entries.toSet(),
            SettingsGroup.entries.flatMap { it.pages }.toSet(),
        )
        assertEquals(SettingsGroup.DiscoveryCountry, settingsGroupOf(SettingsPage.YourFeed))
        assertEquals(SettingsGroup.DiscoveryCountry, settingsGroupOf(SettingsPage.Focus))
        assertEquals(SettingsGroup.Accessibility, settingsGroupOf(SettingsPage.Captions))
        assertEquals(
            listOf(
                SettingsGroup.AccountPrivacy, SettingsGroup.Playback, SettingsGroup.DiscoveryCountry,
                SettingsGroup.Shorts, SettingsGroup.AppearanceLanguage, SettingsGroup.DownloadsStorage,
                SettingsGroup.Notifications, SettingsGroup.Accessibility, SettingsGroup.DiagnosticsAbout,
            ),
            SettingsGroup.entries,
        )
    }

    // ── Search ───────────────────────────────────────────────────────────────

    @Test
    fun searchPaginationAndCountryChangeRefresh() = runBlocking {
        var ctx = "hl=en;gl=US"
        val calls = mutableListOf<Triple<String, SearchFilters, String?>>()
        val gate = CompletableDeferred<SearchPage>()
        val scope = CoroutineScope(SupervisorJob() + Dispatchers.Unconfined)
        val state = SearchState(
            scope,
            searchLoader = { q, f, c ->
                calls += Triple(q, f, c)
                when {
                    calls.size == 1 -> gate.await()
                    c == null -> SearchPage(listOf(SearchHit.Video(video("new"))), "tok-new")
                    else -> SearchPage(listOf(SearchHit.Video(video("more"))), null)
                }
            },
            contextKey = { ctx },
            sceneSearch = { emptyList() },
        )
        state.submit("cats")
        yield()
        assertTrue(state.loading)
        assertEquals(Triple("cats", SearchFilters(), null), calls.single())

        ctx = "hl=en;gl=SA"
        state.onCountryChanged()
        yield()
        assertEquals(2, calls.size)
        assertEquals(Triple("cats", SearchFilters(), null), calls[1])
        assertEquals(listOf("v-new"), state.hits.map { it.key })
        assertTrue(state.hasMore)

        gate.complete(SearchPage(listOf(SearchHit.Video(video("old"))), "tok-old"))
        yield()
        assertEquals(listOf("v-new"), state.hits.map { it.key })

        state.loadMore()
        yield()
        assertEquals(listOf("v-new", "v-more"), state.hits.map { it.key })
        assertEquals("tok-new", calls.last().third)
        assertFalse(state.hasMore)
    }

    @Test
    fun searchContinuationStopsWhenCountryChangesWithoutRefresh() = runBlocking {
        var ctx = "hl=en;gl=SA"
        val calls = mutableListOf<String?>()
        val scope = CoroutineScope(SupervisorJob() + Dispatchers.Unconfined)
        val state = SearchState(
            scope,
            searchLoader = { _, _, c ->
                calls += c
                if (c == null) SearchPage(listOf(SearchHit.Video(video("one"))), "tok-sa")
                else SearchPage(listOf(SearchHit.Video(video("two"))), null)
            },
            contextKey = { ctx },
            sceneSearch = { emptyList() },
        )
        state.submit("cats")
        yield()
        assertEquals(listOf("v-one"), state.hits.map { it.key })
        assertTrue(state.hasMore)

        ctx = "hl=en;gl=EG"
        state.loadMore()
        yield()
        assertEquals(listOf<String?>(null), calls)
        assertFalse(state.hasMore)
        assertEquals(listOf("v-one"), state.hits.map { it.key })
    }

    @Test
    fun existingSearchAndHomeParsingStillPaginate() {
        val search = InnerTube.parseSearch(fixture("search"))
        assertTrue(search.hits.isNotEmpty())
        assertNotNull(search.next)
        val home = InnerTube.parseFeed(fixture("home_chips"))
        assertTrue(home.videos.isNotEmpty())
        assertNotNull(home.next)
    }
}
