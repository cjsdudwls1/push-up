package com.pushuprpg.core

import com.pushuprpg.core.ranking.Hype
import com.pushuprpg.core.ranking.Rival
import com.pushuprpg.core.ranking.Rivals
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class RivalsTest {
    private val board = Rivals(listOf(Rival("a", 30), Rival("b", 12), Rival("c", 12), Rival("d", 5), Rival("z", 0)))

    @Test
    fun `the next one up is the nearest at or above the count`() {
        assertEquals(5, board.next(0)?.score)
        assertEquals(12, board.next(6)?.score)
        assertEquals(12, board.next(12)?.score)
        assertEquals(30, board.next(13)?.score)
        assertNull(board.next(31))
    }

    @Test
    fun `passing someone is beating their number, not tying it`() {
        assertEquals(emptyList(), board.passed(11, 12))
        assertEquals(listOf("b", "c"), board.passed(12, 13).map { it.nickname }.sorted())
        assertEquals(listOf(30, 12, 12, 5), board.passed(0, 31).map { it.score })
        assertEquals(3, board.below(13))
    }

    @Test
    fun `the cheers come at their counts and every ten past a hundred`() {
        assertEquals(Hype.GOOD, Hype.at(5))
        assertEquals(Hype.FIRE, Hype.at(10))
        assertNull(Hype.at(11))
        assertEquals(Hype.HUMAN, Hype.at(100))
        assertEquals(Hype.HUMAN, Hype.at(130))
        assertNull(Hype.at(135))
    }
}
