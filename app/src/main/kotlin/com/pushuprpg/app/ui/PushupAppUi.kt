package com.pushuprpg.app.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import com.pushuprpg.app.AppContainer
import com.pushuprpg.app.data.Board
import com.pushuprpg.app.pose.PoseFrameSink
import com.pushuprpg.app.pose.PoseLandmarkerSource
import com.pushuprpg.app.ui.screens.HomeScreen
import com.pushuprpg.app.ui.screens.NicknameScreen
import com.pushuprpg.app.ui.screens.PlayerScreen
import com.pushuprpg.app.ui.screens.board
import com.pushuprpg.app.ui.screens.PermissionScreen
import com.pushuprpg.app.ui.screens.RankingScreen
import com.pushuprpg.app.ui.screens.WorkoutScreen
import com.pushuprpg.app.ui.screens.WorkoutViewModel
import com.pushuprpg.app.ui.theme.AppColors
import com.pushuprpg.app.ui.theme.PushupTheme
import com.pushuprpg.core.pose.PoseFrame
import com.pushuprpg.core.workout.WorkoutMode
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/** 닉네임 → 홈 → 운동 → 랭킹. That is the whole app. */
@Composable
fun PushupAppUi(
    container: AppContainer,
    cameraGranted: StateFlow<Boolean>,
    cameraDenied: StateFlow<Boolean>,
    onRequestCamera: () -> Unit,
    onOpenSettings: () -> Unit,
) {
    PushupTheme {
        val context = LocalContext.current
        val scope = rememberCoroutineScope()
        val profile by container.profile.profile.collectAsState(initial = null)
        val granted by cameraGranted.collectAsState()
        val denied by cameraDenied.collectAsState()

        // The pose model is loaded once, for the whole app, as soon as the camera is allowed.
        val sink = remember { PoseFrameSink() }
        val poseSource = remember { PoseLandmarkerSource(context, onFrame = sink::emit, onError = {}) }
        LaunchedEffect(granted) { if (granted) withContext(Dispatchers.Default) { poseSource.setup() } }
        DisposableEffect(Unit) { onDispose { poseSource.close() } }
        LaunchedEffect(Unit) { container.profile.current() }

        Box(Modifier.fillMaxSize().background(AppColors.Background)) {
            val p = profile ?: return@Box
            val nav = rememberNavController()
            NavHost(nav, startDestination = if (p.nickname.isBlank()) NICKNAME else HOME) {
                composable(NICKNAME) {
                    NicknameScreen(current = p.nickname) { name ->
                        scope.launch {
                            container.profile.setNickname(name)
                            nav.navigate(HOME) { popUpTo(0) }
                        }
                    }
                }
                composable(HOME) {
                    HomeScreen(
                        profile = p,
                        onStart = { mode -> nav.navigate("$WORKOUT/${mode.name}") },
                        onRanking = { nav.navigate("$RANKING/${Board.SET.name}") },
                        onEditNickname = { nav.navigate(NICKNAME) },
                    )
                }
                composable("$WORKOUT/{mode}") { entry ->
                    val mode = WorkoutMode.valueOf(entry.arguments?.getString("mode") ?: WorkoutMode.MAX.name)
                    if (!granted) {
                        PermissionScreen(denied, onRequestCamera, onOpenSettings, onBack = { nav.popBackStack() })
                    } else {
                        val vm: WorkoutViewModel = viewModel(factory = WorkoutViewModel.factory(container, mode))
                        DisposableEffect(vm) {
                            val consumer: (PoseFrame) -> Unit = vm::onPoseFrame
                            sink.attach(consumer)
                            onDispose { sink.detach(consumer) }
                        }
                        WorkoutScreen(
                            vm = vm,
                            poseSource = poseSource,
                            onHome = { nav.home() },
                            onRanking = { nav.navigate("$RANKING/${mode.board.name}") { popUpTo(HOME) } },
                        )
                    }
                }
                composable("$RANKING/{board}") { entry ->
                    val board = Board.valueOf(entry.arguments?.getString("board") ?: Board.SET.name)
                    RankingScreen(
                        container = container,
                        startBoard = board,
                        onPlayer = { id -> nav.navigate("$PLAYER/$id") },
                        onBack = { nav.home() },
                    )
                }
                composable("$PLAYER/{id}") { entry ->
                    PlayerScreen(container, entry.arguments?.getString("id").orEmpty(), onBack = { nav.popBackStack() })
                }
            }
        }
    }
}

private fun NavHostController.home() {
    if (!popBackStack(HOME, inclusive = false)) navigate(HOME) { popUpTo(0) }
}

private const val NICKNAME = "nickname"
private const val HOME = "home"
private const val WORKOUT = "workout"
private const val RANKING = "ranking"
private const val PLAYER = "player"
