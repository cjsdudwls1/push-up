package com.pushuprpg.core.ranking

/** Someone on the board, as a set is played against them. */
data class Rival(val nickname: String, val score: Int)

/**
 * The people on the board a set is chasing, live: who is next above the count, and who it has just
 * gone past. Ties are not passed — to pass someone is to beat their number.
 */
class Rivals(rivals: List<Rival>) {

    /** Lowest first, so the next one up is the first above the count. */
    private val ladder = rivals.filter { it.score > 0 }.sortedBy { it.score }

    /** The next one above [score], or null when nobody on the board is above it. */
    fun next(score: Int): Rival? = ladder.firstOrNull { it.score >= score }

    /** Everyone [score] has gone past since it was [before], nearest first. */
    fun passed(before: Int, score: Int): List<Rival> =
        ladder.filter { it.score in before until score }.sortedByDescending { it.score }

    /** Everyone on the board below [score]. */
    fun below(score: Int): Int = ladder.count { it.score < score }
}

/** What the screen shouts at a count, if anything. */
enum class Hype(val at: Int) {
    GOOD(5), FIRE(10), CRAZY(20), MONSTER(30), LEGEND(50), HUMAN(100);

    companion object {
        /**
         * The shout for reaching [reps]: the named ones at their counts, and past the last named one
         * every further ten, so a long set keeps being cheered.
         */
        fun at(reps: Int): Hype? =
            entries.firstOrNull { it.at == reps }
                ?: if (reps > HUMAN.at && reps % 10 == 0) HUMAN else null
    }
}
