package com.pushuprpg.app.data

import android.content.Context
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.pushuprpg.core.workout.WorkoutMode
import java.util.UUID
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map

/** Everything the app keeps on the phone. */
data class Profile(
    /** Who this phone is on the ranking. Made on first launch; never shown. */
    val deviceId: String = "",
    /** Blank until the first screen has been passed. */
    val nickname: String = "",
    /** The best one set, from either mode. */
    val bestSet: Int = 0,
    /** The best ten-set total. */
    val bestTenSets: Int = 0,
    /** Every pushup counted on this phone, both modes. */
    val lifetimeReps: Int = 0,
    /** This phone's public id on the board, once the board has answered; blank before. */
    val playerId: String = "",
) {
    fun best(mode: WorkoutMode): Int = when (mode) {
        WorkoutMode.MAX -> bestSet
        WorkoutMode.TEN_SETS -> bestTenSets
    }
}

private val Context.store by preferencesDataStore(name = "profile")

class ProfileStore(private val context: Context) {

    private val deviceKey = stringPreferencesKey("device_id")
    private val nicknameKey = stringPreferencesKey("nickname")
    private val bestSetKey = intPreferencesKey("best_set")
    private val bestTenKey = intPreferencesKey("best_ten_sets")
    private val lifetimeKey = intPreferencesKey("lifetime_reps")
    private val playerKey = stringPreferencesKey("player_id")

    val profile: Flow<Profile> = context.store.data.map { p ->
        Profile(
            deviceId = p[deviceKey].orEmpty(),
            nickname = p[nicknameKey].orEmpty(),
            bestSet = p[bestSetKey] ?: 0,
            bestTenSets = p[bestTenKey] ?: 0,
            lifetimeReps = p[lifetimeKey] ?: 0,
            playerId = p[playerKey].orEmpty(),
        )
    }

    /** The profile, with a device id made for it if it had none. */
    suspend fun current(): Profile {
        val now = profile.first()
        if (now.deviceId.isNotEmpty()) return now
        context.store.edit { if (it[deviceKey].isNullOrEmpty()) it[deviceKey] = UUID.randomUUID().toString() }
        return profile.first()
    }

    suspend fun setNickname(name: String) {
        context.store.edit { it[nicknameKey] = name.trim().take(NICKNAME_MAX) }
    }

    /**
     * Banks a finished session: [reps] onto the lifetime count, and what beats the stored bests.
     * Returns the profile as it stands after.
     */
    suspend fun recordSession(reps: Int, bestSet: Int, tenSets: Int?): Profile {
        context.store.edit { p ->
            p[lifetimeKey] = (p[lifetimeKey] ?: 0) + reps
            if (bestSet > (p[bestSetKey] ?: 0)) p[bestSetKey] = bestSet
            if (tenSets != null && tenSets > (p[bestTenKey] ?: 0)) p[bestTenKey] = tenSets
        }
        return current()
    }

    suspend fun setPlayerId(id: String) {
        context.store.edit { it[playerKey] = id }
    }

    companion object {
        const val NICKNAME_MAX = 12
    }
}
