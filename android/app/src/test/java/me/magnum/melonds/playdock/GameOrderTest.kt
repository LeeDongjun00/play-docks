package me.magnum.melonds.playdock

import org.junit.Assert.assertEquals
import org.junit.Test

class GameOrderTest {
    @Test
    fun moveAcrossColumnsKeepsIntermediateGamesInSequence() {
        val existing = listOf("a", "b", "c", "d")
        assertEquals(listOf("b", "c", "a", "d"), replaceVisibleOrder(existing, listOf("b", "c", "a", "d")))
    }

    @Test
    fun reorderInSearchKeepsHiddenGamesInTheirSlots() {
        val existing = listOf("a", "hidden", "b", "unavailable", "c")
        assertEquals(listOf("c", "hidden", "b", "unavailable", "a"), replaceVisibleOrder(existing, listOf("c", "b", "a")))
    }

    @Test
    fun duplicateOrDisappearedDragEntriesDoNotRemoveGames() {
        val existing = listOf("a", "b", "c")
        assertEquals(listOf("c", "b", "a"), replaceVisibleOrder(existing, listOf("c", "gone", "c", "a")))
    }
}
