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
import com.pushuprpg.core.ranking.Hype
import com.pushuprpg.core.ranking.Rival
import com.pushuprpg.core.ranking.Rivals
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.asSharedFlow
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
    val rank: Int? = null,
    /** How many places this session climbed, when the place before it was known. */
    val climbed: Int = 0,
    /** The next one up the board, and how many more it takes to pass them. */
    val nextUp: Rival? = null,
    val rankingConfigured: Boolean,
)

/** The bursts the run screen plays, as they happen. */
sealed interface WorkoutFx {
    data class Rep(val count: Int) : WorkoutFx
    data class Shout(val hype: Hype) : WorkoutFx
    data class Passed(val nickname: String) : WorkoutFx
    data object NewBest : WorkoutFx
}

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

    private val _fx = MutableSharedFlow<WorkoutFx>(extraBufferCapacity = 16)
    val fx: SharedFlow<WorkoutFx> = _fx.asSharedFlow()

    /** The board's people above zero, without this phone, once loaded; empty offline. */
    @Volatile private var rivals = Rivals(emptyList())
    private val _nextUp = MutableStateFlow<Rival?>(null)
    /** Who the count is chasing right now. */
    val nextUp: StateFlow<Rival?> = _nextUp.asStateFlow()

    @Volatile private var myBest = 0
    @Volatile private var rankBefore: Int? = null
    private val saved = AtomicBoolean(false)

    init {
        viewModelScope.launch {
            val me = container.profile.current()
            myBest = me.best(mode)
            val api = container.ranking
            if (!api.configured) return@launch
            runCatching {
                val board = mode.board
                val top = api.top(board)
                rankBefore = top.firstOrNull { it.playerId == me.playerId }?.rank(board)
                    ?: if (me.playerId.isNotEmpty()) api.player(me.playerId)?.rank(board) else null
                rivals = Rivals(top.filter { it.playerId != me.playerId }.map { Rival(it.nickname, it.score(board)) })
                _nextUp.value = rivals.next(score(_state.value))
            }
        }
    }

    private fun score(s: WorkoutState): Int = when (mode) {
        WorkoutMode.MAX -> s.current
        WorkoutMode.TEN_SETS -> s.total
    }

    /** On the pose thread. */
    fun onPoseFrame(frame: PoseFrame) {
        val (was, now) = synchronized(lock) {
            if (workout.state().phase == WorkoutPhase.DONE) return
            val tick = detector.onFrame(frame)
            _placement.value = coach.update(frame, tick)
            _skeleton.value = tick.render
            _depth.value = tick.depth
            val was = workout.state()
            was to workout.onTick(tick)
        }
        _state.value = now
        if (now.current > was.current) onReps(score(was), score(now), now.current)
        if (now.phase == WorkoutPhase.DONE) save(now)
    }

    private fun onReps(before: Int, after: Int, setCount: Int) {
        container.sound.rep(setCount)
        _fx.tryEmit(WorkoutFx.Rep(setCount))
        Hype.at(setCount)?.let {
            container.sound.hype()
            _fx.tryEmit(WorkoutFx.Shout(it))
        }
        val board = rivals
        val passed = board.passed(before, after)
        if (passed.isNotEmpty()) {
            container.sound.fanfare()
            _fx.tryEmit(WorkoutFx.Passed(passed.first().nickname))
        }
        if (myBest in 1 until after && myBest >= before) _fx.tryEmit(WorkoutFx.NewBest)
        _nextUp.value = board.next(after)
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
            if (score > 0) container.sound.fanfare()
            val api = container.ranking
            _result.value = WorkoutResult(score, newBest, rankingConfigured = api.configured)
            if (!api.configured || done.total <= 0) return@launch
            val me = runCatching { api.submit(after) }.getOrNull() ?: return@launch
            container.profile.setPlayerId(me.playerId)
            val rank = me.rank(mode.board)
            val best = me.score(mode.board)
            _result.value = _result.value?.copy(
                rank = rank,
                climbed = rankBefore?.let { b -> rank?.let { b - it } }?.coerceAtLeast(0) ?: 0,
                nextUp = rivals.next(best),
            )
        }
    }

    companion object {
        fun factory(container: AppContainer, mode: WorkoutMode): ViewModelProvider.Factory = viewModelFactory {
            initializer { WorkoutViewModel(container, mode) }
        }
    }
}
