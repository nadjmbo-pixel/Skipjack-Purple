package com.nbtube.app

import kotlinx.coroutines.runBlocking
import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/** Account & privacy state comes from the real signed-in profile model, or the guest state. */
class AccountProfileStateTest {
    @Test
    fun guestStateIsExplicitAndCarriesNoInventedAccount() {
        assertEquals(AccountUiState.Guest, accountUiState(profile = null, accounts = emptyList()))
        assertEquals(AccountUiState.Guest, accountUiState(profile = null, accounts = listOf(AccountSummary("acc-1", "Old", null, null))))
        assertFalse(Account.signedIn)
    }

    @Test
    fun signedInStateShowsTheRealProfileAndSavedAccounts() {
        val profile = Profile("Alex Rivera", "@alex", "https://example.invalid/avatar.jpg")
        val accounts = listOf(
            AccountSummary("alex", "Alex Rivera", "@alex", profile.avatar),
            AccountSummary("work", "Alex Work", null, null),
        )
        val state = accountUiState(profile, accounts)
        assertTrue(state is AccountUiState.SignedIn)
        state as AccountUiState.SignedIn
        assertEquals(profile, state.profile)
        assertEquals(accounts, state.accounts)
    }

    @Test
    fun accountMenuParserReadsTheActiveHeaderAndItsAvatar() {
        val menu = JSONObject(
            """
            {
              "onResponseReceivedActions": [{
                "appendContinuationItemsAction": {
                  "continuationItems": [{
                    "accountItemSectionRenderer": {
                      "contents": [{
                        "accountItem": {
                          "accountName": { "runs": [{ "text": "  Real Name  " }] },
                          "channelHandle": { "simpleText": "  @real  " },
                          "accountPhoto": {
                            "thumbnails": [
                              { "url": "https://example.invalid/small.jpg", "width": 88, "height": 88 },
                              { "url": "https://example.invalid/large.jpg", "width": 176, "height": 176 }
                            ]
                          }
                        }
                      }]
                    }
                  }, {
                    "activeAccountHeaderRenderer": {
                      "accountName": { "simpleText": "Alex Rivera" },
                      "channelHandle": { "simpleText": " @alex " },
                      "accountPhoto": {
                        "thumbnails": [
                          { "url": "https://example.invalid/small.jpg" },
                          { "url": "https://example.invalid/avatar.jpg" }
                        ]
                      }
                    }
                  }]
                }
              }]
            }
            """.trimIndent(),
        )
        assertEquals(
            Profile("Alex Rivera", "@alex", "https://example.invalid/avatar.jpg"),
            parseAccountProfile(menu),
        )
    }

    @Test
    fun accountMenuParserReturnsNullForMissingOrBlankHeader() {
        val noHeader = JSONObject("""{"contents": {"accountItemSectionRenderer": {"contents": []}}}""")
        assertNull(parseAccountProfile(noHeader))

        val blankName = JSONObject(
            """{"contents": {"activeAccountHeaderRenderer": {"accountName": {"simpleText": "   "}, "channelHandle": {"simpleText": "@ghost"}}}}""",
        )
        assertNull(parseAccountProfile(blankName))

        val nameWithoutHandleOrPhoto = JSONObject(
            """{"contents": {"activeAccountHeaderRenderer": {"accountName": "Plain Name", "channelHandle": "  "}}}""",
        )
        assertEquals(Profile("Plain Name", null, null), parseAccountProfile(nameWithoutHandleOrPhoto))
    }

    @Test
    fun profileRefreshRefusesWithoutASignedInSession() = runBlocking {
        var thrown: Throwable? = null
        try {
            Account.refreshProfile()
        } catch (e: Throwable) {
            thrown = e
        }
        assertTrue(thrown is NotSignedInException)
    }
}
