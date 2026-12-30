package com.jluqgon214.circlerush.domain.model

data class LeaderboardEntry(
    val rank: Int,
    val username: String,
    val bestScore: Double,
    val isMe: Boolean
)
