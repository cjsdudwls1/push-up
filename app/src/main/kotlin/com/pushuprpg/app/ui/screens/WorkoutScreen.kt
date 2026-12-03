package com.pushuprpg.app.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.pushuprpg.app.R
import com.pushuprpg.app.pose.CameraPreview
import com.pushuprpg.app.pose.PoseLandmarkerSource
import com.pushuprpg.app.ui.components.FramingGuide
import com.pushuprpg.app.ui.components.FxLayer
import com.pushuprpg.app.ui.components.PlacementBanner
import com.pushuprpg.app.ui.components.SkeletonOverlay
import com.pushuprpg.app.ui.components.rememberFxField
import com.pushuprpg.app.ui.theme.AppColors
import com.pushuprpg.app.ui.theme.GameFont
import com.pushuprpg.core.detect.ExerciseType
import com.pushuprpg.core.ranking.Hype
import com.pushuprpg.core.workout.WorkoutMode
import com.pushuprpg.core.workout.WorkoutPhase
import kotlin.math.ceil
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

/** Big game text: the pixel face, with a hard dark shadow so it reads over the camera. */
private fun game(size: TextUnit, color: Color) = TextStyle(
    fontFamily = GameFont,
    fontSize = size,
    color = color,
    shadow = Shadow(Color.Black.copy(alpha = 0.85f), Offset(0f, 6f), 0f),
)

@Composable
fun WorkoutScreen(
    vm: WorkoutViewModel,
    poseSource: PoseLandmarkerSource,
    onHome: () -> Unit,
    onRanking: () -> Unit,
) {
    val state by vm.state.collectAsState()
    val placement by vm.placement.collectAsState()
    val skeleton by vm.skeleton.collectAsState()
    val depth by vm.depth.collectAsState()
    val result by vm.result.collectAsState()
    val nextUp by vm.nextUp.collectAsState()
    val poseReady by poseSource.ready.collectAsState()
    val stalled by poseSource.stalled.collectAsState()
    var cameraFailed by remember { mutableStateOf(false) }
    var cameraAttempt by remember { mutableIntStateOf(0) }
    val done = state.phase == WorkoutPhase.DONE

    BackHandler { if (done) onHome() else vm.finish() }
    KeepScreenOn()
    FollowPhoneRotation()

    // The game feel: the count punches, shards fly, the screen shakes on a shout.
    val field = rememberFxField()
    val punch = remember { Animatable(1f) }
    val flash = remember { Animatable(0f) }
    val shake = remember { Animatable(0f) }
    val edge = remember { Animatable(0f) }
    var countCentre by remember { mutableStateOf(Offset.Zero) }
    var shout by remember { mutableStateOf<String?>(null) }
    val shoutScale = remember { Animatable(1f) }
    var banner by remember { mutableStateOf<String?>(null) }
    val shouts = Hype.entries.associateWith { stringResource(it.line) }
    val resources = LocalContext.current.resources
    val newBestLine = stringResource(R.string.fx_new_best)

    LaunchedEffect(vm) {
        vm.fx.collect { fx ->
            when (fx) {
                is WorkoutFx.Rep -> {
                    launch { punch.snapTo(1.45f); punch.animateTo(1f, spring(Spring.DampingRatioMediumBouncy, Spring.StiffnessMedium)) }
                    launch { flash.snapTo(1f); flash.animateTo(0f, tween(450)) }
                    field.burst(countCentre, power = (1f + fx.count / 40f).coerceAtMost(2f))
                    field.float(countCentre + Offset(0f, -120f), "+1")
                }
                is WorkoutFx.Shout -> {
                    shout = shouts[fx.hype]
                    launch { shoutScale.snapTo(3f); shoutScale.animateTo(1f, spring(Spring.DampingRatioLowBouncy, Spring.StiffnessMediumLow)) }
                    launch { edge.snapTo(1f); edge.animateTo(0f, tween(700)) }
                    launch { repeat(8) { i -> shake.snapTo(if (i % 2 == 0) 18f else -18f); delay(30) }; shake.animateTo(0f) }
                    field.burst(countCentre, power = 2.5f)
                    launch { delay(1300); shout = null }
                }
                is WorkoutFx.Passed -> {
                    banner = resources.getString(R.string.fx_passed, fx.nickname)
                    launch { delay(1800); banner = null }
                }
                WorkoutFx.NewBest -> {
                    banner = newBestLine
                    launch { delay(1800); banner = null }
                }
            }
        }
    }

    BoxWithConstraints(Modifier.fillMaxSize().background(AppColors.Background)) {
        val widthPx = with(LocalDensity.current) { maxWidth.toPx() }
        Box(Modifier.fillMaxSize().graphicsLayer { translationX = shake.value }) {
            if (!done) {
                CameraPreview(
                    source = poseSource,
                    modifier = Modifier.fillMaxSize(),
                    attempt = cameraAttempt,
                    onCameraError = { cameraFailed = it },
                )
                // A dark wash at the top and foot, so the HUD reads over any room.
                Box(
                    Modifier.fillMaxSize().background(
                        Brush.verticalGradient(
                            0f to Color.Black.copy(alpha = 0.65f), 0.35f to Color.Transparent,
                            0.75f to Color.Transparent, 1f to Color.Black.copy(alpha = 0.6f),
                        ),
                    ),
                )
                SkeletonOverlay(
                    skeleton = skeleton,
                    depth = depth,
                    countEnter = vm.countLine,
                    deepEnter = vm.deepLine,
                    flare = flash.value,
                    modifier = Modifier.fillMaxSize(),
                )
                if (state.phase == WorkoutPhase.READY && state.sets.isEmpty()) FramingGuide(ExerciseType.PUSHUP)
            }

            Column(Modifier.fillMaxSize().safeDrawingPadding().padding(16.dp)) {
                if (!done) {
                    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            text = when (vm.mode) {
                                WorkoutMode.MAX -> stringResource(R.string.mode_max)
                                WorkoutMode.TEN_SETS -> stringResource(R.string.set_of, state.setNumber, vm.mode.sets)
                            },
                            style = game(20.sp, AppColors.Text),
                            modifier = Modifier.weight(1f),
                        )
                        OutlinedButton(onClick = vm::finish) { Text(stringResource(R.string.finish), color = AppColors.Text) }
                    }
                    Text(
                        text = state.current.toString(),
                        style = game(128.sp, lerp(AppColors.Text, AppColors.Hype, flash.value)),
                        textAlign = TextAlign.Center,
                        modifier = Modifier
                            .fillMaxWidth()
                            .onGloballyPositioned { countCentre = it.boundsInRoot().center }
                            .graphicsLayer { scaleX = punch.value; scaleY = punch.value },
                    )
                    if (vm.mode == WorkoutMode.TEN_SETS && state.sets.isNotEmpty()) {
                        Text(
                            text = stringResource(R.string.total_so_far, state.total),
                            style = game(18.sp, AppColors.TextDim),
                            textAlign = TextAlign.Center,
                            modifier = Modifier.fillMaxWidth(),
                        )
                    }
                    nextUp?.let { rival ->
                        val score = if (vm.mode == WorkoutMode.MAX) state.current else state.total
                        Text(
                            text = stringResource(R.string.chase, rival.nickname, rival.score - score + 1),
                            style = game(18.sp, AppColors.Hot),
                            textAlign = TextAlign.Center,
                            modifier = Modifier.fillMaxWidth().padding(top = 6.dp),
                        )
                    }
                    state.endsInMs?.let { left ->
                        Text(
                            text = stringResource(R.string.set_ends_in, ceil(left / 1000.0).toInt()),
                            style = game(18.sp, AppColors.Hype),
                            textAlign = TextAlign.Center,
                            modifier = Modifier.fillMaxWidth().padding(top = 8.dp),
                        )
                    }
                    Spacer(Modifier.weight(1f))
                    when {
                        cameraFailed -> Notice(stringResource(R.string.error_camera), stringResource(R.string.retry)) {
                            cameraAttempt++
                        }
                        stalled -> Notice(stringResource(R.string.error_model), stringResource(R.string.retry)) {
                            poseSource.retry()
                        }
                        state.phase == WorkoutPhase.READY || state.phase == WorkoutPhase.SET -> PlacementBanner(
                            placement = placement,
                            exercise = ExerciseType.PUSHUP,
                            preparing = !poseReady,
                            modifier = Modifier.align(Alignment.CenterHorizontally),
                        )
                        else -> Unit
                    }
                }
            }

            // The shout, slammed in over everything.
            shout?.let {
                Text(
                    text = it,
                    style = game(54.sp, AppColors.Hype),
                    textAlign = TextAlign.Center,
                    modifier = Modifier
                        .align(Alignment.Center)
                        .graphicsLayer { scaleX = shoutScale.value; scaleY = shoutScale.value; rotationZ = -6f },
                )
            }
        }

        // A hot edge on a shout.
        if (edge.value > 0f) {
            Box(Modifier.fillMaxSize().border(14.dp, AppColors.Hot.copy(alpha = edge.value)))
        }

        AnimatedVisibility(
            visible = banner != null,
            enter = slideInVertically { -it } + fadeIn(),
            exit = slideOutVertically { -it } + fadeOut(),
            // Under the count and the chase line, so it never hides the number.
            modifier = Modifier.align(Alignment.TopCenter).safeDrawingPadding().padding(top = 290.dp),
        ) {
            var last by remember { mutableStateOf("") }
            banner?.let { last = it }
            Text(
                text = last,
                style = game(24.sp, AppColors.OnAccent),
                modifier = Modifier
                    .background(AppColors.Hype, RoundedCornerShape(10.dp))
                    .padding(horizontal = 20.dp, vertical = 10.dp),
            )
        }

        if (state.phase == WorkoutPhase.REST) {
            Card(Modifier.align(Alignment.Center)) {
                Text(stringResource(R.string.rest), style = game(20.sp, AppColors.TextDim))
                Text(text = formatClock(state.restLeftMs), style = game(72.sp, AppColors.Text))
                Text(
                    text = stringResource(R.string.rest_next, state.setNumber, state.total),
                    color = AppColors.TextDim,
                    fontSize = 16.sp,
                    textAlign = TextAlign.Center,
                )
                Spacer(Modifier.height(20.dp))
                BigButton(stringResource(R.string.skip_rest), onClick = vm::skipRest)
            }
        }

        if (done) ResultCard(vm, state.sets, state.total, result, widthPx, field, onRanking, onHome, Modifier.align(Alignment.Center))

        FxLayer(field, Modifier.fillMaxSize())
    }
}

@Composable
private fun ResultCard(
    vm: WorkoutViewModel,
    sets: List<Int>,
    total: Int,
    result: WorkoutResult?,
    widthPx: Float,
    field: com.pushuprpg.app.ui.components.FxField,
    onRanking: () -> Unit,
    onHome: () -> Unit,
    modifier: Modifier,
) {
    val score = result?.score ?: total
    // The number counts up, then the rank is stamped on.
    val shown = remember { Animatable(0f) }
    LaunchedEffect(score) { shown.animateTo(score.toFloat(), tween((400 + score * 25).coerceAtMost(1600))) }
    val stamp = remember { Animatable(0f) }
    val rank = result?.rank
    LaunchedEffect(rank) { if (rank != null) { stamp.snapTo(2.6f); stamp.animateTo(1f, spring(Spring.DampingRatioMediumBouncy)) } }
    LaunchedEffect(result?.newBest, rank) {
        if (result?.newBest == true || rank == 1) field.confetti(widthPx)
    }

    Card(modifier) {
        Text(
            text = stringResource(if (vm.mode == WorkoutMode.MAX) R.string.result_max else R.string.result_ten),
            style = game(20.sp, AppColors.TextDim),
        )
        Text(stringResource(R.string.reps_count, shown.value.toInt()), style = game(72.sp, AppColors.Hype))
        if (vm.mode == WorkoutMode.TEN_SETS && sets.isNotEmpty()) {
            Text(sets.joinToString(" · "), color = AppColors.TextDim, fontSize = 15.sp, textAlign = TextAlign.Center)
        }
        if (result?.newBest == true) Text(stringResource(R.string.new_best), style = game(20.sp, AppColors.Hot))
        Spacer(Modifier.height(10.dp))
        when {
            result == null -> Text(stringResource(R.string.saving), color = AppColors.TextDim)
            result.score <= 0 -> Text(stringResource(R.string.result_none), color = AppColors.TextDim)
            !result.rankingConfigured -> Text(stringResource(R.string.ranking_off), color = AppColors.TextDim, textAlign = TextAlign.Center)
            rank == null -> Text(stringResource(R.string.ranking_unreachable), color = AppColors.TextDim, textAlign = TextAlign.Center)
            else -> {
                Text(
                    text = stringResource(R.string.result_rank, rank),
                    style = game(40.sp, if (rank == 1) AppColors.Gold else AppColors.Accent),
                    modifier = Modifier.graphicsLayer { scaleX = stamp.value; scaleY = stamp.value; rotationZ = -4f },
                )
                if (result.climbed > 0) Text(stringResource(R.string.result_climbed, result.climbed), style = game(18.sp, AppColors.Hype))
                Text(
                    text = result.nextUp?.let { stringResource(R.string.result_next, it.nickname, it.score - result.score + 1) }
                        ?: stringResource(R.string.result_top),
                    color = AppColors.Hot,
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Bold,
                    textAlign = TextAlign.Center,
                )
            }
        }
        Spacer(Modifier.height(22.dp))
        BigButton(stringResource(R.string.see_ranking), onClick = onRanking)
        Spacer(Modifier.height(8.dp))
        OutlinedButton(onClick = onHome, modifier = Modifier.fillMaxWidth().height(52.dp)) {
            Text(stringResource(R.string.home), color = AppColors.Text, fontSize = 17.sp)
        }
    }
}

/** What the screen shouts at each [Hype]. */
private val Hype.line: Int
    get() = when (this) {
        Hype.GOOD -> R.string.hype_good
        Hype.FIRE -> R.string.hype_fire
        Hype.CRAZY -> R.string.hype_crazy
        Hype.MONSTER -> R.string.hype_monster
        Hype.LEGEND -> R.string.hype_legend
        Hype.HUMAN -> R.string.hype_human
    }

@Composable
private fun Card(modifier: Modifier = Modifier, content: @Composable () -> Unit) {
    Column(
        modifier = modifier
            .padding(24.dp)
            .fillMaxWidth()
            .background(AppColors.Surface.copy(alpha = 0.96f), RoundedCornerShape(24.dp))
            .border(2.dp, AppColors.Hype.copy(alpha = 0.5f), RoundedCornerShape(24.dp))
            .padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(4.dp),
    ) { content() }
}

@Composable
private fun Notice(text: String, action: String, onAction: () -> Unit) {
    Column(
        Modifier.fillMaxWidth().background(AppColors.Scrim, RoundedCornerShape(18.dp)).padding(16.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text(text, color = AppColors.Text, textAlign = TextAlign.Center)
        Spacer(Modifier.height(8.dp))
        OutlinedButton(onClick = onAction) { Text(action, color = AppColors.Text) }
    }
}

@Composable
fun BigButton(text: String, modifier: Modifier = Modifier, onClick: () -> Unit) {
    Button(
        onClick = onClick,
        modifier = modifier.fillMaxWidth().height(60.dp),
        shape = RoundedCornerShape(16.dp),
        colors = ButtonDefaults.buttonColors(containerColor = AppColors.Accent, contentColor = AppColors.OnAccent),
    ) {
        Text(text, fontFamily = GameFont, fontSize = 20.sp)
    }
}

private fun formatClock(ms: Long): String {
    val s = ceil(ms / 1000.0).toInt()
    return "%d:%02d".format(s / 60, s % 60)
}
