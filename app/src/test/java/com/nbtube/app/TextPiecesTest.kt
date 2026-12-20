package com.nbtube.app

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/** How long text is cut for translation (Captions.kt textPieces). */
class TextPiecesTest {
    @Test
    fun shortTextIsOnePiece() {
        assertEquals(listOf("hello"), textPieces("hello"))
    }

    @Test
    fun emptyTextIsNothing() {
        assertTrue(textPieces("").isEmpty())
    }

    @Test
    fun longTextIsCutUnderTheLimitAndKeepsEverything() {
        val text = (1..500).joinToString("\n") { "line $it with some words" }
        val pieces = textPieces(text, 200)
        assertTrue(pieces.size > 1)
        assertTrue(pieces.all { it.length <= 200 })
        assertEquals(text, pieces.joinToString(""))
    }

    @Test
    fun prefersALineBreakInTheSecondHalf() {
        val text = "a".repeat(60) + "\n" + "b".repeat(60)
        assertEquals("a".repeat(60) + "\n", textPieces(text, 80).first())
    }
}
