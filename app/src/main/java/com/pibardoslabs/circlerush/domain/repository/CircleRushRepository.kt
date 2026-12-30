package com.pibardoslabs.circlerush.domain.repository

import com.pibardoslabs.circlerush.domain.model.DrawingPoint
import com.pibardoslabs.circlerush.domain.model.GameMode
import com.pibardoslabs.circlerush.domain.model.LeaderboardEntry
import com.pibardoslabs.circlerush.domain.model.ModeRanking
import com.pibardoslabs.circlerush.domain.model.PlayerProfile
import com.pibardoslabs.circlerush.domain.model.SubmitDrawingOutcome

interface CircleRushRepository {
    suspend fun getProfile(): PlayerProfile
    suspend fun updateUsername(username: String): PlayerProfile
    suspend fun getGlobalLeaderboard(
        limit: Int = 50,
        mode: GameMode = GameMode.NORMAL
    ): List<LeaderboardEntry>

    suspend fun getWeeklyLeaderboard(
        limit: Int = 50,
        mode: GameMode = GameMode.NORMAL
    ): List<LeaderboardEntry>

    suspend fun getFriendsLeaderboard(mode: GameMode = GameMode.NORMAL): List<LeaderboardEntry>
    suspend fun addFriendByCode(code: String): String
    suspend fun removeFriendByUsername(username: String): Boolean
    suspend fun submitDrawing(
        points: List<DrawingPoint>,
        mode: GameMode = GameMode.NORMAL
    ): SubmitDrawingOutcome

    suspend fun retryPendingSubmissions(): Int
    suspend fun getMyModeRankings(): Map<GameMode, ModeRanking>
    suspend fun deleteAccount()
}
