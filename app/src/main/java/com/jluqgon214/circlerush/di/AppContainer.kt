package com.jluqgon214.circlerush.di

import android.content.Context
import com.jluqgon214.circlerush.data.remote.SupabaseApi
import com.jluqgon214.circlerush.data.repository.SharedPreferencesBestScoreRepository
import com.jluqgon214.circlerush.data.repository.SupabaseCircleRushRepository
import com.jluqgon214.circlerush.domain.repository.BestScoreRepository
import com.jluqgon214.circlerush.domain.repository.CircleRushRepository

class AppContainer(context: Context) {
    private val appContext = context.applicationContext

    val bestScoreRepository: BestScoreRepository =
        SharedPreferencesBestScoreRepository(appContext)

    private val supabaseApi: SupabaseApi = SupabaseApi(context = appContext)

    val circleRushRepository: CircleRushRepository =
        SupabaseCircleRushRepository(supabaseApi)
}
