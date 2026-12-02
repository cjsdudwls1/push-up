package com.pushuprpg.app

import android.content.Context
import com.pushuprpg.app.data.ProfileStore
import com.pushuprpg.app.data.RankingApi
import com.pushuprpg.app.ui.RepSound

/** The app's few long-lived objects, made once at startup. */
class AppContainer(context: Context) {
    private val appContext = context.applicationContext

    val profile = ProfileStore(appContext)
    val ranking = RankingApi(BuildConfig.SUPABASE_URL, BuildConfig.SUPABASE_KEY)
    val sound: RepSound by lazy { RepSound(appContext) }
}
