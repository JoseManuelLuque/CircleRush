package com.jluqgon214.circlerush.data.repository

import com.jluqgon214.circlerush.data.remote.SupabaseApi
import com.jluqgon214.circlerush.domain.model.DrawingPoint
import com.jluqgon214.circlerush.domain.model.LeaderboardEntry
import com.jluqgon214.circlerush.domain.model.PlayerProfile
import com.jluqgon214.circlerush.domain.model.SubmitDrawingOutcome
import com.jluqgon214.circlerush.domain.repository.CircleRushRepository

class SupabaseCircleRushRepository(
    private val api: SupabaseApi
) : CircleRushRepository {

    override suspend fun getProfile(): PlayerProfile = api.getProfile()

    override suspend fun updateUsername(username: String): PlayerProfile = api.updateUsername(username)

    override suspend fun getGlobalLeaderboard(limit: Int): List<LeaderboardEntry> =
        api.getGlobalLeaderboard(limit)

    override suspend fun getFriendsLeaderboard(): List<LeaderboardEntry> =
        api.getFriendsLeaderboard()

    override suspend fun addFriendByCode(code: String): String = api.addFriendByCode(code)

    override suspend fun removeFriendByUsername(username: String): Boolean =
        api.removeFriendByUsername(username)

    override suspend fun submitDrawing(points: List<DrawingPoint>): SubmitDrawingOutcome =
        api.submitDrawing(points)
}
