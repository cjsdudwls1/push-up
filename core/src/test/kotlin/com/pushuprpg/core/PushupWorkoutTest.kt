package com.pushuprpg.core

import com.pushuprpg.core.detect.CalibrationSnapshot
import com.pushuprpg.core.detect.CalibrationState
import com.pushuprpg.core.detect.DepthSource
import com.pushuprpg.core.detect.DetectorFactory
import com.pushuprpg.core.detect.ExerciseType
import com.pushuprpg.core.detect.PoseQuality
import com.pushuprpg.core.detect.PoseTick
import com.pushuprpg.core.detect.RenderSkeleton
import com.pushuprpg.core.detect.RepEvent
import com.pushuprpg.core.detect.RepGrade
import com.pushuprpg.core.detect.RepPhase
import com.pushuprpg.core.trace.PoseTrace
import com.pushuprpg.core.trace.TraceReplay
import com.pushuprpg.core.workout.PushupWorkout
import com.pushuprpg.core.workout.WorkoutMode
import com.pushuprpg.core.workout.WorkoutPhase
import java.util.zip.GZIPInputStream
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class PushupWorkoutTest {

    private val calibration = CalibrationSnapshot(
        ExerciseType.PUSHUP, 0f, 0f, 0f, CalibrationState.CONVERGED, 0, 70f, 88f,
    )

    private fun tick(t: Long, reps: Int = 0) = PoseTick(
        tMs = t, depth = 0f, depthVelocity = 0f, depthSource = DepthSource.PRIMARY,
        phase = RepPhase.READY_TOP, quality = PoseQuality.OK, repCount = 0, combo = 0, maxCombo = 0,
        calibration = calibration, render = RenderSkeleton.EMPTY,
        events = List(reps) { RepEvent.Strike(t, it, RepGrade.COUNTED, 75f, 1) },
    )

    /** Feeds a frame every 100 ms from [from] to [to], with a rep at each time in [reps]. */
    private fun PushupWorkout.play(from: Long, to: Long, reps: Set<Long> = emptySet()) {
        var t = from
        while (t <= to) {
            onTick(tick(t, if (t in reps) 1 else 0))
            t += 100
        }
    }

    @Test
    fun `a set waits for its first rep however long that takes`() {
        val w = PushupWorkout(WorkoutMode.MAX)
        w.play(0, 60_000)
        assertEquals(WorkoutPhase.READY, w.state().phase)
    }

    @Test
    fun `one set ends ten seconds after its last rep and is the whole of MAX`() {
        val w = PushupWorkout(WorkoutMode.MAX)
        w.play(0, 3_000, reps = setOf(1_000, 2_000, 3_000))
        assertEquals(WorkoutPhase.SET, w.state().phase)
        assertEquals(3, w.state().current)
        w.play(3_100, 12_900)
        assertEquals(WorkoutPhase.SET, w.state().phase)
        w.play(13_000, 13_000)
        assertEquals(WorkoutPhase.DONE, w.state().phase)
        assertEquals(listOf(3), w.state().sets)
        assertEquals(3, w.state().bestSet)
    }

    @Test
    fun `a quiet set says when it will end and stops saying so at the next rep`() {
        val w = PushupWorkout(WorkoutMode.MAX)
        w.play(0, 0, reps = setOf(0))
        w.play(100, 4_900)
        assertNull(w.state().endsInMs)
        w.play(5_000, 6_000)
        assertEquals(4_000, w.state().endsInMs)
        w.play(6_100, 6_100, reps = setOf(6_100))
        assertNull(w.state().endsInMs)
        assertEquals(2, w.state().current)
    }

    @Test
    fun `ten sets rest a minute between them, and a skip starts the next at once`() {
        val w = PushupWorkout(WorkoutMode.TEN_SETS)
        w.play(0, 0, reps = setOf(0))
        w.play(100, 10_000)
        assertEquals(WorkoutPhase.REST, w.state().phase)
        w.play(10_100, 69_900)
        assertEquals(WorkoutPhase.REST, w.state().phase)
        w.play(70_000, 70_000)
        assertEquals(WorkoutPhase.READY, w.state().phase)
        assertEquals(2, w.state().setNumber)

        w.play(80_000, 80_200, reps = setOf(80_000, 80_100, 80_200))
        w.play(80_300, 90_200)
        assertEquals(WorkoutPhase.REST, w.state().phase)
        w.skipRest()
        assertEquals(WorkoutPhase.READY, w.state().phase)
        assertEquals(listOf(1, 3), w.state().sets)
    }

    @Test
    fun `the tenth set ends the session with every rep in the total`() {
        val w = PushupWorkout(WorkoutMode.TEN_SETS)
        var t = 0L
        repeat(10) { set ->
            val reps = (0..set).map { t + it * 100L }.toSet()
            w.play(t, t + set * 100L, reps)
            w.play(t + set * 100L + 100, t + set * 100L + 10_000)
            w.skipRest()
            t += 20_000
        }
        assertEquals(WorkoutPhase.DONE, w.state().phase)
        assertEquals((1..10).toList(), w.state().sets)
        assertEquals(55, w.state().total)
        assertEquals(10, w.state().bestSet)
    }

    @Test
    fun `ending keeps a set under way and adds no empty one`() {
        val w = PushupWorkout(WorkoutMode.TEN_SETS)
        w.play(0, 200, reps = setOf(0, 100, 200))
        assertEquals(listOf(3), w.finish().sets)

        val waiting = PushupWorkout(WorkoutMode.TEN_SETS)
        waiting.play(0, 0, reps = setOf(0))
        waiting.play(100, 10_000)
        waiting.skipRest()
        assertEquals(listOf(1), waiting.finish().sets)
    }

    @Test
    fun `a real set filmed from the head counts every rep and then ends by itself`() {
        val trace = javaClass.getResourceAsStream("/traces/pushup-head-camera.json.gz")!!
            .use { PoseTrace.decode(GZIPInputStream(it).readBytes().decodeToString()) }
        val detector = DetectorFactory.create(ExerciseType.PUSHUP)
        val w = PushupWorkout(WorkoutMode.MAX)
        var last = 0L
        for (frame in TraceReplay.frames(trace)) {
            w.onTick(detector.onFrame(frame))
            last = frame.timestampMs
        }
        assertEquals(5, w.state().bestSet)
        // Quiet frames after the recording: the set ends by itself.
        w.play(last + 100, last + 11_000)
        assertEquals(WorkoutPhase.DONE, w.state().phase)
        assertEquals(listOf(5), w.state().sets)
    }
}
