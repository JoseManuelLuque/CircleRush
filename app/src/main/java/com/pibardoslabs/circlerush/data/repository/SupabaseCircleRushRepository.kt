package com.pibardoslabs.circlerush.data.repository

import com.pibardoslabs.circlerush.data.local.PendingSubmission
import com.pibardoslabs.circlerush.data.local.PendingSubmissionStore
import com.pibardoslabs.circlerush.data.remote.SupabaseApi
import com.pibardoslabs.circlerush.domain.model.DrawingPoint
import com.pibardoslabs.circlerush.domain.model.GameMode
import com.pibardoslabs.circlerush.domain.model.LeaderboardEntry
import com.pibardoslabs.circlerush.domain.model.ModeRanking
import com.pibardoslabs.circlerush.domain.model.PlayerProfile
import com.pibardoslabs.circlerush.domain.model.SubmitDrawingOutcome
import com.pibardoslabs.circlerush.domain.repository.CircleRushRepository
import java.util.UUID

class SupabaseCircleRushRepository(
    private val api: SupabaseApi,
    private val pendingStore: PendingSubmissionStore
) : CircleRushRepository {

    override suspend fun getProfile(): PlayerProfile = api.getProfile()

    override suspend fun updateUsername(username: String): PlayerProfile = api.updateUsername(username)

    override suspend fun getGlobalLeaderboard(limit: Int, mode: GameMode): List<LeaderboardEntry> =
        api.getGlobalLeaderboard(limit, mode)

    override suspend fun getWeeklyLeaderboard(limit: Int, mode: GameMode): List<LeaderboardEntry> =
        api.getWeeklyLeaderboard(limit, mode)

    override suspend fun getFriendsLeaderboard(mode: GameMode): List<LeaderboardEntry> =
        api.getFriendsLeaderboard(mode)

    override suspend fun getMyModeRankings(): Map<GameMode, ModeRanking> =
        api.getMyModeRankings()

    override suspend fun addFriendByCode(code: String): String = api.addFriendByCode(code)

    override suspend fun removeFriendByUsername(username: String): Boolean =
        api.removeFriendByUsername(username)

    override suspend fun submitDrawing(
        points: List<DrawingPoint>,
        mode: GameMode
    ): SubmitDrawingOutcome {
        val clientId = UUID.randomUUID().toString()
        val outcome = api.submitDrawing(points, mode, clientId)
        if (outcome is SubmitDrawingOutcome.Failed && shouldQueue(outcome.code)) {
            pendingStore.add(
                PendingSubmission(
                    clientId = clientId,
                    mode = mode,
                    points = points.takeLast(MAX_POINTS_TO_QUEUE)
                )
            )
            return SubmitDrawingOutcome.Failed("queued_offline")
        }
        return outcome
    }

    override suspend fun retryPendingSubmissions(): Int {
        val pending = pendingStore.getAll()
        if (pending.isEmpty()) return 0

        var sent = 0
        for (item in pending) {
            when (val outcome = api.submitDrawing(item.points, item.mode, item.clientId)) {
                is SubmitDrawingOutcome.Saved -> {
                    pendingStore.remove(item.clientId)
                    sent++
                }

                is SubmitDrawingOutcome.Invalid -> {
                    pendingStore.remove(item.clientId)
                }

                is SubmitDrawingOutcome.Failed -> {
                    if (!shouldQueue(outcome.code)) {
                        pendingStore.remove(item.clientId)
                    }
                }
            }
        }
        return sent
    }

    override suspend fun deleteAccount() {
        api.deleteAccount()
        pendingStore.getAll().forEach { pendingStore.remove(it.clientId) }
    }

    private fun shouldQueue(code: String): Boolean =
        code in setOf(
            "network_error",
            "server_error",
            "auth_error",
            "not_authenticated",
            "queued_offline"
        )

    private companion object {
        const val MAX_POINTS_TO_QUEUE = 5_000
    }
}
