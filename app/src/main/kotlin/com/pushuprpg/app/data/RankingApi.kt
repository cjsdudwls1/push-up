package com.pushuprpg.app.data

import java.io.IOException
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put

/** The three rankings. */
enum class Board(
    /** The view's column holding the number. */
    val column: String,
) {
    /** 한 번에: the best one set. */
    SET("best_set"),

    /** 10세트: the best ten-set total. */
    TEN("best_ten"),

    /** 누적: every pushup ever counted. */
    TOTAL("total"),
}

/** One player as the board has them: their numbers and their place on each ranking. */
@Serializable
data class Player(
    @SerialName("player_id") val playerId: String,
    val nickname: String,
    @SerialName("best_set") val bestSet: Int = 0,
    @SerialName("rank_set") val rankSet: Int = 0,
    @SerialName("best_ten") val bestTen: Int = 0,
    @SerialName("rank_ten") val rankTen: Int = 0,
    val total: Int = 0,
    @SerialName("rank_total") val rankTotal: Int = 0,
) {
    fun score(board: Board): Int = when (board) {
        Board.SET -> bestSet
        Board.TEN -> bestTen
        Board.TOTAL -> total
    }

    /** The place on [board], or null when there is nothing on it yet. */
    fun rank(board: Board): Int? = when (board) {
        Board.SET -> rankSet
        Board.TEN -> rankTen
        Board.TOTAL -> rankTotal
    }.takeIf { score(board) > 0 }
}

/**
 * The shared ranking, straight to Supabase's REST API: no server of our own.
 *
 * The table is closed to the app; it reads the `leaderboard` view and writes through the
 * `submit_scores` function (`supabase/schema.sql`). With no URL or key in the build, [configured] is
 * false and the app works on its own.
 */
class RankingApi(baseUrl: String, private val key: String) {

    private val base = baseUrl.trimEnd('/')
    val configured: Boolean = base.isNotBlank() && key.isNotBlank()

    private val json = Json { ignoreUnknownKeys = true }

    /** Sends what this phone holds (the board keeps only what is higher) and returns its row. */
    suspend fun submit(profile: Profile): Player {
        val body = buildJsonObject {
            put("p_device", profile.deviceId)
            put("p_nickname", profile.nickname)
            put("p_best_set", profile.bestSet)
            put("p_best_ten", profile.bestTenSets)
            put("p_total", profile.lifetimeReps)
        }.toString()
        return json.decodeFromString<List<Player>>(request("POST", "$base/rest/v1/rpc/submit_scores", body)).first()
    }

    /** The top [limit] on [board], best first; only players with something on it. */
    suspend fun top(board: Board, limit: Int = 100): List<Player> {
        val c = board.column
        return json.decodeFromString(
            request("GET", "$base/rest/v1/leaderboard?select=*&$c=gt.0&order=$c.desc,${c}_at.asc&limit=$limit"),
        )
    }

    suspend fun player(playerId: String): Player? {
        val id = URLEncoder.encode(playerId, "UTF-8")
        return json.decodeFromString<List<Player>>(request("GET", "$base/rest/v1/leaderboard?select=*&player_id=eq.$id"))
            .firstOrNull()
    }

    private suspend fun request(method: String, url: String, body: String? = null): String =
        withContext(Dispatchers.IO) {
            check(configured) { "ranking not configured" }
            val c = URL(url).openConnection() as HttpURLConnection
            try {
                c.requestMethod = method
                c.connectTimeout = 8_000
                c.readTimeout = 8_000
                c.setRequestProperty("apikey", key)
                // A legacy anon key is a JWT and goes in Authorization as well; a publishable key
                // (sb_publishable_...) is not one and goes only in apikey.
                if (key.startsWith("eyJ")) c.setRequestProperty("Authorization", "Bearer $key")
                c.setRequestProperty("Accept", "application/json")
                if (body != null) {
                    c.doOutput = true
                    c.setRequestProperty("Content-Type", "application/json")
                    c.outputStream.use { it.write(body.toByteArray()) }
                }
                val code = c.responseCode
                val stream = if (code in 200..299) c.inputStream else c.errorStream
                val text = stream?.bufferedReader()?.use { it.readText() }.orEmpty()
                if (code !in 200..299) throw IOException("HTTP $code: $text")
                text
            } finally {
                c.disconnect()
            }
        }
}
