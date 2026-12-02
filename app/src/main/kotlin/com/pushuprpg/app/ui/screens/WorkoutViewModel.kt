package com.pushuprpg.app.ui.screens

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.pushuprpg.app.AppContainer
import com.pushuprpg.app.data.Board
import com.pushuprpg.core.detect.DetectorFactory
import com.pushuprpg.core.detect.ExerciseType
import com.pushuprpg.core.detect.Placement
import com.pushuprpg.core.detect.PlacementAdvice
import com.pushuprpg.core.detect.PlacementCoach
import com.pushuprpg.core.detect.RenderSkeleton
import com.pushuprpg.core.detect.RepEvent
import com.pushuprpg.core.detect.SkeletonMode
import com.pushuprpg.core.pose.PoseFrame
import com.pushuprpg.core.workout.PushupWorkout
import com.pushuprpg.core.workout.WorkoutMode
import com.pushuprpg.core.workout.WorkoutPhase
import com.pushuprpg.core.workout.WorkoutState
import java.util.concurrent.atomic.AtomicBoolean
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

/** What the ending shows once the session is saved. */
data class WorkoutResult(
    /** The number this mode is ranked by: the best set, or the ten sets' total. */
    val score: Int,
    /** Beat the best this phone had. */
    val newBest: Boolean,
    /** The rank on the shared board; null when it could not be reached or is not set up. */
    val rank: Int?,
    val rankingConfigured: Boolean,
)

/** The board a mode is ranked on. */
val WorkoutMode.board: Board
    get() = when (this) {
        WorkoutMode.MAX -> Board.SET
        WorkoutMode.TEN_SETS -> Board.TEN
    }

class WorkoutViewModel(
    private val container: AppContainer,
    val mode: WorkoutMode,
) : ViewModel() {

    private val detector = DetectorFactory.create(ExerciseType.PUSHUP).also { it.skeletonMode = SkeletonMode.FULL }
    private val coach = PlacementCoach(ExerciseType.PUSHUP, detector.config)
    private val workout = PushupWorkout(mode)

    /** The detector, the coach and the workout are single-threaded; frames and taps meet here. */
    private val lock = Any()

    private val _state = MutableStateFlow(workout.state())
    val state: StateFlow<WorkoutState> = _state.asStateFlow()

    private val _placement = MutableStateFlow(Placement(PlacementAdvice.STEP_INTO_VIEW))
    val placement: StateFlow<Placement> = _placement.asStateFlow()

    private val _skeleton = MutableStateFlow(RenderSkeleton.EMPTY)
    val skeleton: StateFlow<RenderSkeleton> = _skeleton.asStateFlow()

    private val _depth = MutableStateFlow(0f)
    val depth: StateFlow<Float> = _depth.asStateFlow()

    /** The detector's own lines, so the overlay's colours change where a rep counts. */
    val countLine: Float = detector.config.countEnter
    val deepLine: Float = detector.config.deepEnter

    private val _result = MutableStateFlow<WorkoutResult?>(null)
    val result: StateFlow<WorkoutResult?> = _result.asStateFlow()

    private val saved = AtomicBoolean(false)

    /** On the pose thread. */
    fun onPoseFrame(frame: PoseFrame) {
        val now = synchronized(lock) {
            if (workout.state().phase == WorkoutPhase.DONE) return
            val tick = detector.onFrame(frame)
            _placement.value = coach.update(frame, tick)
            _skeleton.value = tick.render
            _depth.value = tick.depth
            val before = workout.state().phase
            val now = workout.onTick(tick)
            if (before != WorkoutPhase.REST && tick.events.any { it is RepEvent.Strike }) container.sound.play()
            now
        }
        _state.value = now
        if (now.phase == WorkoutPhase.DONE) save(now)
    }

    fun skipRest() {
        _state.value = synchronized(lock) { workout.skipRest() }
    }

    /** 끝내기: what was done is kept. */
    fun finish() {
        val now = synchronized(lock) { workout.finish() }
        _state.value = now
        save(now)
    }

    private fun save(done: WorkoutState) {
        if (!saved.compareAndSet(false, true)) return
        val score = when (mode) {
            WorkoutMode.MAX -> done.bestSet
            WorkoutMode.TEN_SETS -> done.total
        }
        viewModelScope.launch {
            val before = container.profile.current()
            val after = container.profile.recordSession(
                reps = done.total,
                bestSet = done.bestSet,
                tenSets = if (mode == WorkoutMode.TEN_SETS) done.total else null,
            )
            val newBest = score > before.best(mode)
            val api = container.ranking
            _result.value = WorkoutResult(score, newBest, rank = null, rankingConfigured = api.configured)
            if (!api.configured || done.total <= 0) return@launch
            val me = runCatching { api.submit(after) }.getOrNull() ?: return@launch
            container.profile.setPlayerId(me.playerId)
            _result.value = _result.value?.copy(rank = me.rank(mode.board))
        }
    }

    companion object {
        fun factory(container: AppContainer, mode: WorkoutMode): ViewModelProvider.Factory = viewModelFactory {
            initializer { WorkoutViewModel(container, mode) }
        }
    }
}
