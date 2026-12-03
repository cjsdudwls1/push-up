package com.pushuprpg.app.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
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
import com.pushuprpg.app.AppContainer
import com.pushuprpg.app.R
import com.pushuprpg.app.data.Board
import com.pushuprpg.app.data.Player
import com.pushuprpg.app.ui.components.Trophy
import com.pushuprpg.app.ui.theme.AppColors
import com.pushuprpg.app.ui.theme.GameFont
import com.pushuprpg.core.ranking.TrophyTier

private sealed interface PlayerState {
    data object Loading : PlayerState
    data object Missing : PlayerState
    data class Shown(val player: Player) : PlayerState
}

/** One player's page: their name, their trophy turning, and where they stand on each ranking. */
@Composable
fun PlayerScreen(container: AppContainer, playerId: String, onBack: () -> Unit) {
    BackHandler(onBack = onBack)
    var reload by remember { mutableIntStateOf(0) }
    var state by remember { mutableStateOf<PlayerState>(PlayerState.Loading) }
    LaunchedEffect(playerId, reload) {
        state = PlayerState.Loading
        state = runCatching { container.ranking.player(playerId) }
            .map { if (it == null) PlayerState.Missing else PlayerState.Shown(it) }
            .getOrElse { PlayerState.Missing }
    }

    Column(Modifier.fillMaxSize().background(AppColors.Background).safeDrawingPadding()) {
        TextButton(onClick = onBack, modifier = Modifier.padding(8.dp)) {
            Text(stringResource(R.string.back), color = AppColors.TextDim)
        }
        when (val s = state) {
            PlayerState.Loading -> Box(Modifier.fillMaxSize()) {
                CircularProgressIndicator(Modifier.align(Alignment.Center), color = AppColors.Accent)
            }
            PlayerState.Missing -> Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
                Message(stringResource(R.string.ranking_unreachable))
                TextButton(onClick = { reload++ }) { Text(stringResource(R.string.retry), color = AppColors.Accent) }
            }
            is PlayerState.Shown -> PlayerPage(s.player)
        }
    }
}

@Composable
private fun PlayerPage(player: Player) {
    val ranks = Board.entries.map { player.rank(it) }
    val tier = TrophyTier.of(ranks)
    val best = ranks.filterNotNull().minOrNull()
    Column(
        Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = 24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text(player.nickname, color = AppColors.Text, fontSize = 34.sp, fontFamily = GameFont, textAlign = TextAlign.Center)
        Text(
            text = when (tier) {
                TrophyTier.GOLD -> stringResource(R.string.title_gold)
                TrophyTier.SILVER -> stringResource(R.string.title_silver)
                TrophyTier.BRONZE -> stringResource(R.string.title_bronze)
                TrophyTier.TOP10 -> stringResource(R.string.title_top10)
                TrophyTier.PLAIN -> if (best != null) stringResource(R.string.title_rank, best) else ""
            },
            color = when (tier) {
                TrophyTier.GOLD -> AppColors.Gold
                TrophyTier.SILVER -> AppColors.Silver
                TrophyTier.BRONZE -> AppColors.Bronze
                else -> AppColors.TextDim
            },
            fontSize = 17.sp,
            fontWeight = FontWeight.Bold,
        )
        Trophy(
            tier = tier,
            seed = player.playerId.hashCode(),
            modifier = Modifier.fillMaxWidth().aspectRatio(1f).padding(8.dp),
        )
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Board.entries.forEach { board ->
                StatRow(stringResource(board.label), player.score(board), player.rank(board))
            }
        }
        Spacer(Modifier.height(24.dp))
    }
}

@Composable
private fun StatRow(label: String, score: Int, rank: Int?) {
    Row(
        Modifier
            .fillMaxWidth()
            .background(AppColors.Surface, RoundedCornerShape(14.dp))
            .padding(horizontal = 18.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(label, color = AppColors.TextDim, fontSize = 16.sp, modifier = Modifier.weight(1f))
        Text(stringResource(R.string.reps_count, score), color = AppColors.Text, fontSize = 18.sp, fontWeight = FontWeight.Bold)
        Text(
            text = rank?.let { stringResource(R.string.rank_short, it) } ?: "-",
            color = if (rank == 1) AppColors.Gold else AppColors.Accent,
            fontSize = 16.sp,
            fontWeight = FontWeight.Bold,
            textAlign = TextAlign.End,
            modifier = Modifier.padding(start = 14.dp),
        )
    }
}
