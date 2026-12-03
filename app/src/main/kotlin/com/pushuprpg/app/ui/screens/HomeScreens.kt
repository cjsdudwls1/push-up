package com.pushuprpg.app.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.pushuprpg.app.R
import com.pushuprpg.app.data.Profile
import com.pushuprpg.app.data.ProfileStore
import com.pushuprpg.app.ui.theme.AppColors
import com.pushuprpg.app.ui.theme.GameFont
import com.pushuprpg.core.workout.WorkoutMode

/** The first screen, and the one the home's name opens: a nickname for the ranking. */
@Composable
fun NicknameScreen(current: String, onDone: (String) -> Unit) {
    var name by rememberSaveable { mutableStateOf(current) }
    val ok = name.isNotBlank()
    Column(
        Modifier.fillMaxSize().background(AppColors.Background).safeDrawingPadding().padding(24.dp),
        verticalArrangement = Arrangement.Center,
    ) {
        Text(stringResource(R.string.nickname_title), color = AppColors.Text, fontSize = 28.sp, fontWeight = FontWeight.Bold)
        Spacer(Modifier.height(8.dp))
        Text(stringResource(R.string.nickname_body), color = AppColors.TextDim, fontSize = 16.sp)
        Spacer(Modifier.height(24.dp))
        OutlinedTextField(
            value = name,
            onValueChange = { name = it.replace("\n", "").take(ProfileStore.NICKNAME_MAX) },
            singleLine = true,
            placeholder = { Text(stringResource(R.string.nickname_hint)) },
            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
            keyboardActions = KeyboardActions(onDone = { if (ok) onDone(name.trim()) }),
            modifier = Modifier.fillMaxWidth(),
        )
        Spacer(Modifier.height(24.dp))
        BigButton(stringResource(R.string.nickname_done), onClick = { if (ok) onDone(name.trim()) })
    }
}

@Composable
fun HomeScreen(
    profile: Profile,
    onStart: (WorkoutMode) -> Unit,
    onRanking: () -> Unit,
    onEditNickname: () -> Unit,
) {
    Column(
        Modifier.fillMaxSize().background(AppColors.Background).safeDrawingPadding().padding(24.dp),
    ) {
        Text(
            text = stringResource(R.string.hello, profile.nickname),
            color = AppColors.TextDim,
            fontSize = 16.sp,
            modifier = Modifier.clickable(onClick = onEditNickname).padding(vertical = 8.dp),
        )
        Text(stringResource(R.string.app_name), color = AppColors.Hype, fontSize = 40.sp, fontFamily = GameFont)
        Text(stringResource(R.string.lifetime, profile.lifetimeReps), color = AppColors.Accent, fontSize = 18.sp, fontWeight = FontWeight.Bold)
        Spacer(Modifier.weight(1f))
        ModeButton(stringResource(R.string.mode_max), stringResource(R.string.my_best, profile.bestSet)) {
            onStart(WorkoutMode.MAX)
        }
        Spacer(Modifier.height(16.dp))
        ModeButton(stringResource(R.string.mode_ten), stringResource(R.string.my_best, profile.bestTenSets)) {
            onStart(WorkoutMode.TEN_SETS)
        }
        Spacer(Modifier.weight(1f))
        OutlinedButton(onClick = onRanking, modifier = Modifier.fillMaxWidth().height(60.dp), shape = RoundedCornerShape(16.dp)) {
            Text(stringResource(R.string.ranking), color = AppColors.Text, fontSize = 19.sp, fontWeight = FontWeight.Bold)
        }
    }
}

@Composable
private fun ModeButton(title: String, sub: String, onClick: () -> Unit) {
    Column(
        Modifier
            .fillMaxWidth()
            .background(AppColors.Accent, RoundedCornerShape(24.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 24.dp, vertical = 28.dp),
        horizontalAlignment = Alignment.Start,
    ) {
        Text(title, color = AppColors.OnAccent, fontSize = 30.sp, fontFamily = GameFont)
        Text(sub, color = AppColors.OnAccent.copy(alpha = 0.7f), fontSize = 16.sp)
    }
}

/** Shown instead of the workout until the camera is allowed. */
@Composable
fun PermissionScreen(denied: Boolean, onRequest: () -> Unit, onOpenSettings: () -> Unit, onBack: () -> Unit) {
    Column(
        Modifier.fillMaxSize().background(AppColors.Background).safeDrawingPadding().padding(24.dp),
        verticalArrangement = Arrangement.Center,
    ) {
        Text(stringResource(R.string.permission_title), color = AppColors.Text, fontSize = 26.sp, fontWeight = FontWeight.Bold)
        Spacer(Modifier.height(8.dp))
        Text(stringResource(R.string.permission_body), color = AppColors.TextDim, fontSize = 16.sp)
        Spacer(Modifier.height(24.dp))
        if (denied) BigButton(stringResource(R.string.permission_settings), onClick = onOpenSettings)
        else BigButton(stringResource(R.string.permission_allow), onClick = onRequest)
        Spacer(Modifier.height(8.dp))
        OutlinedButton(onClick = onBack, modifier = Modifier.fillMaxWidth().height(52.dp)) {
            Text(stringResource(R.string.home), color = AppColors.Text)
        }
    }
}
