package com.pibardoslabs.circlerush.di

import android.content.Context
import com.pibardoslabs.circlerush.data.local.AchievementStore
import com.pibardoslabs.circlerush.data.local.GameHistoryStore
import com.pibardoslabs.circlerush.data.local.PendingSubmissionStore
import com.pibardoslabs.circlerush.data.remote.SupabaseApi
import com.pibardoslabs.circlerush.data.repository.SharedPreferencesBestScoreRepository
import com.pibardoslabs.circlerush.data.repository.SupabaseCircleRushRepository
import com.pibardoslabs.circlerush.domain.repository.AchievementRepository
import com.pibardoslabs.circlerush.domain.repository.BestScoreRepository
import com.pibardoslabs.circlerush.domain.repository.CircleRushRepository
import com.pibardoslabs.circlerush.domain.repository.GameHistoryRepository

class AppContainer(context: Context) {
    private val appContext = context.applicationContext

    val bestScoreRepository: BestScoreRepository =
        SharedPreferencesBestScoreRepository(appContext)

    val gameHistoryRepository: GameHistoryRepository =
        GameHistoryStore(appContext)

    val achievementRepository: AchievementRepository =
        AchievementStore(appContext)

    private val pendingSubmissionStore = PendingSubmissionStore(appContext)

    private val supabaseApi: SupabaseApi = SupabaseApi(context = appContext)

    val circleRushRepository: CircleRushRepository =
        SupabaseCircleRushRepository(supabaseApi, pendingSubmissionStore)

    fun clearLocalData() {
        val preferenceFiles = listOf(
            "circlerush_history",
            "circlerush_pending",
            "circlerush_scores",
            "circlerush_settings",
            "circlerush_achievements",
            "circlerush_onboarding",
            "circlerush_session"
        )
        for (name in preferenceFiles) {
            appContext.getSharedPreferences(name, Context.MODE_PRIVATE)
                .edit()
                .clear()
                .apply()
        }
    }
}
