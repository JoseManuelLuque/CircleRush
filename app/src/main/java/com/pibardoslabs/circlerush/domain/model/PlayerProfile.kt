package com.pibardoslabs.circlerush.domain.model

data class PlayerProfile(
    val id: String = "",
    val username: String = "",
    val friendCode: String = "",
    val bestScore: Double = 0.0,
    val gamesPlayed: Int = 0,
    val globalRank: Int? = null,
    val weeklyBest: Double = 0.0,
    val weeklyRank: Int? = null
)
