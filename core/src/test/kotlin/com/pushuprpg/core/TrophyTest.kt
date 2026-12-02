package com.pushuprpg.core

import com.pushuprpg.core.ranking.TrophyTier
import kotlin.test.Test
import kotlin.test.assertEquals

class TrophyTest {
    @Test
    fun `the best place on any board decides the trophy`() {
        assertEquals(TrophyTier.GOLD, TrophyTier.of(listOf(40, 1, null)))
        assertEquals(TrophyTier.SILVER, TrophyTier.of(listOf(2, 5, 9)))
        assertEquals(TrophyTier.BRONZE, TrophyTier.of(listOf(null, 3, null)))
        assertEquals(TrophyTier.TOP10, TrophyTier.of(listOf(10, 11)))
        assertEquals(TrophyTier.PLAIN, TrophyTier.of(listOf(11, null)))
        assertEquals(TrophyTier.PLAIN, TrophyTier.of(listOf(null, null, null)))
        assertEquals(TrophyTier.PLAIN, TrophyTier.of(emptyList()))
    }
}
