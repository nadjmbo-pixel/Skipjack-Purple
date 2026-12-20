package com.nbtube.app

import org.junit.Assert.assertEquals
import org.junit.Test

/**
 * A channel's own search box is a browse continuation YouTube builds in the web player; if this
 * token drifts, the box answers with the channel's home instead of results.
 */
class ChannelSearchTest {
    @Test
    fun tokenMatchesTheWebPlayer() {
        assertEquals(
            "4qmFsgJtEhhVQ1g2T1EzRGtjc2JZTkU2SDh1UVF1VkEaIEVnWnpaV0Z5WTJnd0FUZ0JZQUY2QkVkQlFUMjRBUUE9WgNndGGaAilicm93c2UtZmVlZFVDWDZPUTNEa2NzYllORTZIOHVRUXVWQXNlYXJjaA==",
            InnerTube.channelSearchToken("UCX6OQ3DkcsbYNE6H8uQQuVA", "gta"),
        )
    }

    @Test
    fun tokenKeepsSpacesAndAccents() {
        assertEquals(
            "4qmFsgJ8EhhVQ1g2T1EzRGtjc2JZTkU2SDh1UVF1VkEaIEVnWnpaV0Z5WTJnd0FUZ0JZQUY2QkVkQlFUMjRBUUE9WhJtciBiZWFzdCBjaGFsbGVuZ2WaAilicm93c2UtZmVlZFVDWDZPUTNEa2NzYllORTZIOHVRUXVWQXNlYXJjaA==",
            InnerTube.channelSearchToken("UCX6OQ3DkcsbYNE6H8uQQuVA", "mr beast challenge"),
        )
        assertEquals(
            "4qmFsgJxEhhVQ3EtRmo1amtuTHNVZi1NV1N5NF9ickEaIEVnWnpaV0Z5WTJnd0FUZ0JZQUY2QkVkQlFUMjRBUUE9Wgdsb2ZpIMOxmgIpYnJvd3NlLWZlZWRVQ3EtRmo1amtuTHNVZi1NV1N5NF9ickFzZWFyY2g=",
            InnerTube.channelSearchToken("UCq-Fj5jknLsUf-MWSy4_brA", "lofi ñ"),
        )
    }
}
