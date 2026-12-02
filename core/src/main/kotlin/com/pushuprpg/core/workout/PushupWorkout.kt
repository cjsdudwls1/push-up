package com.pushuprpg.core.workout

import com.pushuprpg.core.detect.PoseTick
import com.pushuprpg.core.detect.RepEvent

/** The two things the app ranks. */
enum class WorkoutMode(
    /** How many sets a session is. */
    val sets: Int,
) {
    /** 한 번에 최대로: one set, as many as possible. Ranked by that set. */
    MAX(1),

    /** 10세트: ten sets with a rest between them. Ranked by the total. */
    TEN_SETS(10),
}

enum class WorkoutPhase {
    /** Waiting for the set's first rep. Nothing ends a set before it has begun. */
    READY,

    /** A set is on: it ends [PushupWorkout.idleEndMs] after its last rep, or when the user ends it. */
    SET,

    /** Between two sets of [WorkoutMode.TEN_SETS]. */
    REST,

    /** Over: every set done, or ended by the user. */
    DONE,
}

data class WorkoutState(
    val mode: WorkoutMode,
    val phase: WorkoutPhase = WorkoutPhase.READY,
    /** Every finished set's reps, in order. */
    val sets: List<Int> = emptyList(),
    /** Reps in the set being played; 0 outside one. */
    val current: Int = 0,
    /** While resting, how long is left. */
    val restLeftMs: Long = 0,
    /** While a set is on and it has gone quiet, how long until it ends; null while reps keep coming. */
    val endsInMs: Long? = null,
) {
    /** Which set is being played or waited for, from 1. */
    val setNumber: Int get() = (sets.size + 1).coerceAtMost(mode.sets)

    /** The best one set so far, the one in progress included: the 한 번에 ranking's number. */
    val bestSet: Int get() = maxOf(sets.maxOrNull() ?: 0, current)

    /** Every rep of the session: the 10세트 ranking's number. */
    val total: Int get() = sets.sum() + current
}

/**
 * A session of pushups: one set or ten, as [WorkoutMode] says.
 *
 * Reps come from the detector as [RepEvent.Strike]s — it alone decides whether a rep counts — and
 * time comes from the tick, never a clock, so a session replays in a plain JVM test.
 *
 * A set starts at its first rep and ends [idleEndMs] after its last, so nobody has to walk back to
 * the phone to end it. Ten sets have [restMs] between them, which [skipRest] cuts short.
 */
class PushupWorkout(
    val mode: WorkoutMode,
    val restMs: Long = REST_MS,
    val idleEndMs: Long = IDLE_END_MS,
) {
    private var state = WorkoutState(mode)
    private var lastRepMs = 0L
    private var restEndsMs = 0L

    fun state(): WorkoutState = state

    fun onTick(tick: PoseTick): WorkoutState {
        val t = tick.tMs
        val strikes = tick.events.count { it is RepEvent.Strike }
        state = when (state.phase) {
            WorkoutPhase.READY ->
                if (strikes > 0) {
                    lastRepMs = t
                    state.copy(phase = WorkoutPhase.SET, current = strikes, endsInMs = null)
                } else state

            WorkoutPhase.SET ->
                if (strikes > 0) {
                    lastRepMs = t
                    state.copy(current = state.current + strikes, endsInMs = null)
                } else {
                    val quiet = t - lastRepMs
                    if (quiet >= idleEndMs) endSet(t)
                    else state.copy(endsInMs = if (quiet >= idleEndMs - WARN_MS) idleEndMs - quiet else null)
                }

            WorkoutPhase.REST ->
                if (t >= restEndsMs) state.copy(phase = WorkoutPhase.READY, restLeftMs = 0)
                else state.copy(restLeftMs = restEndsMs - t)

            WorkoutPhase.DONE -> state
        }
        return state
    }

    /** The rest card's 건너뛰기: the next set now, waiting for its first rep. */
    fun skipRest(): WorkoutState {
        if (state.phase == WorkoutPhase.REST) state = state.copy(phase = WorkoutPhase.READY, restLeftMs = 0)
        return state
    }

    /**
     * The user ended the session. A set under way keeps its reps; a set not yet begun is not a set,
     * so ending while waiting adds no 0 to the list.
     */
    fun finish(): WorkoutState {
        if (state.phase == WorkoutPhase.DONE) return state
        val sets = if (state.phase == WorkoutPhase.SET) state.sets + state.current else state.sets
        state = WorkoutState(mode, WorkoutPhase.DONE, sets)
        return state
    }

    private fun endSet(t: Long): WorkoutState {
        val sets = state.sets + state.current
        return if (sets.size >= mode.sets) {
            WorkoutState(mode, WorkoutPhase.DONE, sets)
        } else {
            restEndsMs = t + restMs
            WorkoutState(mode, WorkoutPhase.REST, sets, restLeftMs = restMs)
        }
    }

    companion object {
        /** The rest between sets, by the owner's decision: a minute, with a skip. */
        const val REST_MS = 60_000L

        /** A set ends this long after its last rep. */
        const val IDLE_END_MS = 10_000L

        /** How long before a quiet set ends the screen starts saying so. */
        const val WARN_MS = 5_000L
    }
}
