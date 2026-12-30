package com.pibardoslabs.circlerush.domain.model

import com.pibardoslabs.circlerush.domain.scoring.AnalysisError

sealed interface SubmitDrawingOutcome {
    data class Saved(
        val score: Double,
        val bestScore: Double,
        val gamesPlayed: Int,
        val isNewBest: Boolean,
        val globalRank: Int?
    ) : SubmitDrawingOutcome

    data class Invalid(val error: AnalysisError?) : SubmitDrawingOutcome
    data class Failed(val code: String) : SubmitDrawingOutcome
}
