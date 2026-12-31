package com.pibardoslabs.circlerush.domain.model

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class AchievementTest {

    @Test
    fun firstNearPerfectAndTop100UnlockTogether() {
        val unlocked = evaluateAchievements(
            bestScore = 99.6,
            gamesPlayed = 1,
            globalRank = 2,
            history = listOf(GameHistoryEntry(99.6, GameMode.NORMAL, 1L))
        )
        assertTrue(Achievement.FIRST_CIRCLE in unlocked)
        assertTrue(Achievement.ALMOST_PERFECT in unlocked)
        assertTrue(Achievement.TOP_100 in unlocked)
        assertFalse(Achievement.PERFECT_CIRCLE in unlocked)
        assertFalse(Achievement.TEN_GAMES in unlocked)
    }

    @Test
    fun modeAndSocialAchievementsRequireTheirEvents() {
        val unlocked = evaluateAchievements(
            bestScore = 50.0,
            gamesPlayed = 2,
            globalRank = null,
            history = listOf(
                GameHistoryEntry(50.0, GameMode.NO_GUIDE, 1L),
                GameHistoryEntry(40.0, GameMode.SPEED, 2L)
            ),
            friendCount = 1
        )
        assertTrue(Achievement.NO_GUIDE in unlocked)
        assertTrue(Achievement.SPEED in unlocked)
        assertTrue(Achievement.SOCIAL in unlocked)
        assertFalse(Achievement.ALMOST_PERFECT in unlocked)
    }
}
