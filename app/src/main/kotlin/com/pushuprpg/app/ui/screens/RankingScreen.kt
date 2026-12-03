package com.pushuprpg.app.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.PrimaryTabRow
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.pushuprpg.app.AppContainer
import com.pushuprpg.app.R
import com.pushuprpg.app.data.Board
import com.pushuprpg.app.data.Player
import com.pushuprpg.app.ui.theme.AppColors
import com.pushuprpg.app.ui.theme.GameFont

private sealed interface BoardState {
    data object Loading : BoardState
    data object Off : BoardState
    data object Unreachable : BoardState
    data class Shown(val top: List<Player>, val me: Player?) : BoardState
}

@Composable
fun RankingScreen(
    container: AppContainer,
    startBoard: Board,
    onPlayer: (String) -> Unit,
    onBack: () -> Unit,
) {
    BackHandler(onBack = onBack)
    var tab by rememberSaveable { mutableIntStateOf(startBoard.ordinal) }
    var reload by remember { mutableIntStateOf(0) }
    val board = Board.entries[tab]
    var state by remember { mutableStateOf<BoardState>(BoardState.Loading) }

    LaunchedEffect(board, reload) {
        val api = container.ranking
        if (!api.configured) {
            state = BoardState.Off
            return@LaunchedEffect
        }
        state = BoardState.Loading
        val profile = container.profile.current()
        state = runCatching {
            // Sending what the phone holds again is harmless (the board keeps the higher numbers),
            // puts back what was done offline, and answers with this phone's places.
            val me = if (profile.lifetimeReps > 0) {
                api.submit(profile).also { container.profile.setPlayerId(it.playerId) }
            } else null
            BoardState.Shown(api.top(board), me)
        }.getOrElse { BoardState.Unreachable }
    }

    Column(Modifier.fillMaxSize().background(AppColors.Background).safeDrawingPadding()) {
        Row(Modifier.fillMaxWidth().padding(8.dp), verticalAlignment = Alignment.CenterVertically) {
            TextButton(onClick = onBack) { Text(stringResource(R.string.back), color = AppColors.TextDim) }
            Text(stringResource(R.string.ranking), color = AppColors.Text, fontSize = 22.sp, fontWeight = FontWeight.Bold)
        }
        PrimaryTabRow(selectedTabIndex = tab, containerColor = AppColors.Background, contentColor = AppColors.Text) {
            Board.entries.forEachIndexed { i, b ->
                Tab(selected = tab == i, onClick = { tab = i }, text = { Text(stringResource(b.label), fontSize = 16.sp) })
            }
        }
        Box(Modifier.weight(1f).fillMaxWidth()) {
            when (val s = state) {
                BoardState.Loading -> CircularProgressIndicator(Modifier.align(Alignment.Center), color = AppColors.Accent)
                BoardState.Off -> Message(stringResource(R.string.ranking_off), Modifier.align(Alignment.Center))
                BoardState.Unreachable -> Column(Modifier.align(Alignment.Center), horizontalAlignment = Alignment.CenterHorizontally) {
                    Message(stringResource(R.string.ranking_unreachable))
                    TextButton(onClick = { reload++ }) { Text(stringResource(R.string.retry), color = AppColors.Accent) }
                }
                is BoardState.Shown ->
                    if (s.top.isEmpty()) Message(stringResource(R.string.ranking_empty), Modifier.align(Alignment.Center))
                    else LazyColumn(Modifier.fillMaxSize().padding(horizontal = 16.dp)) {
                        itemsIndexed(s.top, key = { _, p -> p.playerId }) { i, p ->
                            RankRow(
                                rank = i + 1,
                                nickname = p.nickname,
                                score = p.score(board),
                                mine = p.playerId == s.me?.playerId,
                                onClick = { onPlayer(p.playerId) },
                            )
                        }
                    }
            }
        }
        val me = (state as? BoardState.Shown)?.me
        val myRank = me?.rank(board)
        Text(
            text = when {
                state !is BoardState.Shown -> ""
                me == null || myRank == null -> stringResource(R.string.my_rank_none)
                else -> stringResource(R.string.my_rank, myRank, me.score(board))
            },
            color = AppColors.Accent,
            fontSize = 17.sp,
            fontWeight = FontWeight.Bold,
            textAlign = TextAlign.Center,
            modifier = Modifier
                .fillMaxWidth()
                .clickable(enabled = me != null) { me?.let { onPlayer(it.playerId) } }
                .padding(16.dp),
        )
    }
}

/** What each board's tab says. */
val Board.label: Int
    get() = when (this) {
        Board.SET -> R.string.tab_max
        Board.TEN -> R.string.tab_ten
        Board.TOTAL -> R.string.tab_total
    }

@Composable
private fun RankRow(rank: Int, nickname: String, score: Int, mine: Boolean, onClick: () -> Unit) {
    val medal = when (rank) {
        1 -> AppColors.Gold
        2 -> AppColors.Silver
        3 -> AppColors.Bronze
        else -> AppColors.TextDim
    }
    Row(
        Modifier
            .fillMaxWidth()
            .padding(vertical = 3.dp)
            .background(if (mine) AppColors.SurfaceHigh else AppColors.Surface, RoundedCornerShape(14.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(rank.toString(), color = medal, fontSize = 20.sp, fontFamily = GameFont, modifier = Modifier.width(44.dp))
        Text(
            text = if (mine) stringResource(R.string.me_suffix, nickname) else nickname,
            color = if (mine) AppColors.Accent else AppColors.Text,
            fontSize = 17.sp,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f),
        )
        Text(stringResource(R.string.reps_count, score), color = AppColors.Text, fontSize = 17.sp, fontWeight = FontWeight.Bold)
    }
}

@Composable
fun Message(text: String, modifier: Modifier = Modifier) {
    Text(text, color = AppColors.TextDim, fontSize = 16.sp, textAlign = TextAlign.Center, modifier = modifier.padding(24.dp))
}
