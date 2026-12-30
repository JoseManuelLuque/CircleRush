package com.pibardoslabs.circlerush.data.repository

import android.content.Context
import com.pibardoslabs.circlerush.domain.repository.BestScoreRepository

class SharedPreferencesBestScoreRepository(
    context: Context
) : BestScoreRepository {

    private val preferences = context.applicationContext.getSharedPreferences(
        PREFERENCES_NAME,
        Context.MODE_PRIVATE
    )

    override fun getBestScore(): Double {
        val rawBits = preferences.getLong(KEY_BEST_SCORE, NO_SCORE_BITS)
        if (rawBits == NO_SCORE_BITS) return 0.0

        val stored = Double.fromBits(rawBits)
        return if (stored.isFinite()) stored.coerceIn(0.0, MAX_SCORE) else 0.0
    }

    override fun saveBestScore(score: Double) {
        if (!score.isFinite()) return
        val sanitized = score.coerceIn(0.0, MAX_SCORE)
        preferences.edit()
            .putLong(KEY_BEST_SCORE, sanitized.toRawBits())
            .apply()
    }

    private companion object {
        const val PREFERENCES_NAME = "circlerush_scores"
        const val KEY_BEST_SCORE = "best_score"
        const val NO_SCORE_BITS = Long.MIN_VALUE
        const val MAX_SCORE = 100.0
    }
}
