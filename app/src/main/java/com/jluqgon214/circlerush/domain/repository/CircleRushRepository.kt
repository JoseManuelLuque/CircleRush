package com.jluqgon214.circlerush.domain.repository

import com.jluqgon214.circlerush.domain.model.DrawingPoint
import com.jluqgon214.circlerush.domain.model.GameMode
import com.jluqgon214.circlerush.domain.model.LeaderboardEntry
import com.jluqgon214.circlerush.domain.model.PlayerProfile
import com.jluqgon214.circlerush.domain.model.SubmitDrawingOutcome

interface CircleRushRepository {
    suspend fun getProfile(): PlayerProfile
    suspend fun updateUsername(username: String): PlayerProfile
    suspend fun getGlobalLeaderboard(limit: Int = 50): List<LeaderboardEntry>
    suspend fun getWeeklyLeaderboard(limit: Int = 50): List<LeaderboardEntry>
    suspend fun getFriendsLeaderboard(): List<LeaderboardEntry>
    suspend fun addFriendByCode(code: String): String
    suspend fun removeFriendByUsername(username: String): Boolean
    suspend fun submitDrawing(
        points: List<DrawingPoint>,
        mode: GameMode = GameMode.NORMAL
    ): SubmitDrawingOutcome
    suspend fun retryPendingSubmissions(): Int
}
