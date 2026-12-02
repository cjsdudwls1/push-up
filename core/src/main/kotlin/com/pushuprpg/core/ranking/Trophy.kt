package com.pushuprpg.core.ranking

/**
 * The trophy a player's page turns: the better their best place on any ranking, the grander it is.
 * The first place on any board gets the grandest.
 */
enum class TrophyTier {
    /** 1위 on some board. */
    GOLD,

    /** 2위. */
    SILVER,

    /** 3위. */
    BRONZE,

    /** 4-10위. */
    TOP10,

    /** Everyone else; each still gets a colour of their own. */
    PLAIN;

    companion object {
        /** From the player's places on the boards they are on; null or below 1 means not on that board. */
        fun of(ranks: Collection<Int?>): TrophyTier {
            val best = ranks.filterNotNull().filter { it >= 1 }.minOrNull() ?: return PLAIN
            return when {
                best == 1 -> GOLD
                best == 2 -> SILVER
                best == 3 -> BRONZE
                best <= 10 -> TOP10
                else -> PLAIN
            }
        }
    }
}
