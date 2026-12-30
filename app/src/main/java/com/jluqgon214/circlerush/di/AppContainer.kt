package com.jluqgon214.circlerush.di

import android.content.Context
import com.jluqgon214.circlerush.data.local.GameHistoryStore
import com.jluqgon214.circlerush.data.local.PendingSubmissionStore
import com.jluqgon214.circlerush.data.remote.SupabaseApi
import com.jluqgon214.circlerush.data.repository.SharedPreferencesBestScoreRepository
import com.jluqgon214.circlerush.data.repository.SupabaseCircleRushRepository
import com.jluqgon214.circlerush.domain.repository.BestScoreRepository
import com.jluqgon214.circlerush.domain.repository.CircleRushRepository
import com.jluqgon214.circlerush.domain.repository.GameHistoryRepository

class AppContainer(context: Context) {
    private val appContext = context.applicationContext

    val bestScoreRepository: BestScoreRepository =
        SharedPreferencesBestScoreRepository(appContext)

    val gameHistoryRepository: GameHistoryRepository =
        GameHistoryStore(appContext)

    private val pendingSubmissionStore = PendingSubmissionStore(appContext)

    private val supabaseApi: SupabaseApi = SupabaseApi(context = appContext)

    val circleRushRepository: CircleRushRepository =
        SupabaseCircleRushRepository(supabaseApi, pendingSubmissionStore)
}
