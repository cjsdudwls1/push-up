package com.pushuprpg.app.ui

import android.content.Context
import android.media.AudioAttributes
import android.media.SoundPool
import com.pushuprpg.app.R

/** The run's sounds: a ding for a counted rep, a rising one for a shout. Loaded once. */
class RepSound(context: Context) {
    private val pool = SoundPool.Builder()
        .setMaxStreams(4)
        .setAudioAttributes(
            AudioAttributes.Builder()
                .setUsage(AudioAttributes.USAGE_GAME)
                .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                .build(),
        )
        .build()
    private val rep = pool.load(context, R.raw.sfx_rep_accept, 1)
    private val hype = pool.load(context, R.raw.sfx_combo_up, 1)
    private val go = pool.load(context, R.raw.sfx_go, 1)

    /** A rep, a touch higher the longer the set goes, so a long set climbs. */
    fun rep(count: Int) {
        pool.play(rep, 1f, 1f, 1, 0, (1f + 0.01f * count).coerceAtMost(1.4f))
    }

    fun hype() {
        pool.play(hype, 1f, 1f, 2, 0, 1f)
    }

    /** Passing someone, and the ending. */
    fun fanfare() {
        pool.play(go, 1f, 1f, 2, 0, 1f)
    }
}
