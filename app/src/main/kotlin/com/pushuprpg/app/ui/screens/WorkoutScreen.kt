package com.pushuprpg.app.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.pushuprpg.app.R
import com.pushuprpg.app.pose.CameraPreview
import com.pushuprpg.app.pose.PoseLandmarkerSource
import com.pushuprpg.app.ui.components.FramingGuide
import com.pushuprpg.app.ui.components.PlacementBanner
import com.pushuprpg.app.ui.components.SkeletonOverlay
import com.pushuprpg.app.ui.theme.AppColors
import com.pushuprpg.core.detect.ExerciseType
import com.pushuprpg.core.workout.WorkoutMode
import com.pushuprpg.core.workout.WorkoutPhase
import kotlin.math.ceil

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
    val poseReady by poseSource.ready.collectAsState()
    val stalled by poseSource.stalled.collectAsState()
    var cameraFailed by remember { mutableStateOf(false) }
    var cameraAttempt by remember { mutableIntStateOf(0) }
    val done = state.phase == WorkoutPhase.DONE

    BackHandler { if (done) onHome() else vm.finish() }
    KeepScreenOn()
    FollowPhoneRotation()

    Box(Modifier.fillMaxSize().background(AppColors.Background)) {
        if (!done) {
            CameraPreview(
                source = poseSource,
                modifier = Modifier.fillMaxSize(),
                attempt = cameraAttempt,
                onCameraError = { cameraFailed = it },
            )
            SkeletonOverlay(
                skeleton = skeleton,
                depth = depth,
                countEnter = vm.countLine,
                deepEnter = vm.deepLine,
                flare = 0f,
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
                        color = AppColors.Text,
                        fontSize = 18.sp,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.weight(1f),
                    )
                    OutlinedButton(onClick = vm::finish) { Text(stringResource(R.string.finish), color = AppColors.Text) }
                }
                Text(
                    text = state.current.toString(),
                    color = AppColors.Text,
                    fontSize = 120.sp,
                    fontWeight = FontWeight.Black,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.fillMaxWidth(),
                )
                if (vm.mode == WorkoutMode.TEN_SETS && state.sets.isNotEmpty()) {
                    Text(
                        text = stringResource(R.string.total_so_far, state.total),
                        color = AppColors.TextDim,
                        fontSize = 16.sp,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
                state.endsInMs?.let { left ->
                    Text(
                        text = stringResource(R.string.set_ends_in, ceil(left / 1000.0).toInt()),
                        color = AppColors.Gold,
                        fontSize = 18.sp,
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
            } else {
                Spacer(Modifier.weight(1f))
            }
        }

        if (state.phase == WorkoutPhase.REST) {
            Card(Modifier.align(Alignment.Center)) {
                Text(stringResource(R.string.rest), color = AppColors.TextDim, fontSize = 18.sp)
                Text(
                    text = formatClock(state.restLeftMs),
                    color = AppColors.Text,
                    fontSize = 72.sp,
                    fontWeight = FontWeight.Black,
                )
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

        if (done) {
            Card(Modifier.align(Alignment.Center)) {
                Text(
                    text = stringResource(if (vm.mode == WorkoutMode.MAX) R.string.result_max else R.string.result_ten),
                    color = AppColors.TextDim,
                    fontSize = 18.sp,
                )
                Text(
                    text = stringResource(R.string.reps_count, result?.score ?: state.total),
                    color = AppColors.Text,
                    fontSize = 64.sp,
                    fontWeight = FontWeight.Black,
                )
                if (vm.mode == WorkoutMode.TEN_SETS && state.sets.isNotEmpty()) {
                    Text(
                        text = state.sets.joinToString(" · "),
                        color = AppColors.TextDim,
                        fontSize = 15.sp,
                        textAlign = TextAlign.Center,
                    )
                }
                Spacer(Modifier.height(12.dp))
                val r = result
                Text(
                    text = when {
                        r == null -> stringResource(R.string.saving)
                        r.score <= 0 -> stringResource(R.string.result_none)
                        !r.rankingConfigured -> stringResource(R.string.ranking_off)
                        r.rank != null -> stringResource(R.string.result_rank, r.rank)
                        else -> stringResource(R.string.ranking_unreachable)
                    },
                    color = AppColors.Accent,
                    fontSize = 20.sp,
                    fontWeight = FontWeight.Bold,
                    textAlign = TextAlign.Center,
                )
                if (r?.newBest == true) {
                    Text(stringResource(R.string.new_best), color = AppColors.Gold, fontSize = 16.sp)
                }
                Spacer(Modifier.height(24.dp))
                BigButton(stringResource(R.string.see_ranking), onClick = onRanking)
                Spacer(Modifier.height(8.dp))
                OutlinedButton(onClick = onHome, modifier = Modifier.fillMaxWidth().height(52.dp)) {
                    Text(stringResource(R.string.home), color = AppColors.Text, fontSize = 17.sp)
                }
            }
        }
    }
}

@Composable
private fun Card(modifier: Modifier = Modifier, content: @Composable () -> Unit) {
    Column(
        modifier = modifier
            .padding(24.dp)
            .fillMaxWidth()
            .background(AppColors.Surface, RoundedCornerShape(24.dp))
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
        Text(text, fontSize = 19.sp, fontWeight = FontWeight.Bold)
    }
}

private fun formatClock(ms: Long): String {
    val s = ceil(ms / 1000.0).toInt()
    return "%d:%02d".format(s / 60, s % 60)
}
