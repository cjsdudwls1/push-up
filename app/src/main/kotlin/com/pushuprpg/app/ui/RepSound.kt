package com.pushuprpg.app.ui

import android.content.Context
import android.media.AudioAttributes
import android.media.SoundPool
import com.pushuprpg.app.R

/** The ding a counted rep makes. Loaded once, so the first rep is not silent. */
class RepSound(context: Context) {
    private val pool = SoundPool.Builder()
        .setMaxStreams(2)
        .setAudioAttributes(
            AudioAttributes.Builder()
                .setUsage(AudioAttributes.USAGE_GAME)
                .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                .build(),
        )
        .build()
    private val rep = pool.load(context, R.raw.sfx_rep_accept, 1)

    fun play() {
        pool.play(rep, 1f, 1f, 1, 0, 1f)
    }
}
