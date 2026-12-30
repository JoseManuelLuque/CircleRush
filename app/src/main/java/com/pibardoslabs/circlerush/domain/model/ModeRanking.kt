package com.pibardoslabs.circlerush.domain.model

data class ModeRanking(
    val mode: GameMode,
    val bestScore: Double = 0.0,
    val globalRank: Int? = null,
    val weeklyBest: Double = 0.0,
    val weeklyRank: Int? = null
)
