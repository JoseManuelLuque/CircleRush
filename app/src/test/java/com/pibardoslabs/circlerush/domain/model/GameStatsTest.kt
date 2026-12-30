package com.pibardoslabs.circlerush.domain.model

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class GameStatsTest {

    @Test
    fun averageIsNullWithoutHistory() {
        assertNull(averageScore(emptyList()))
    }

    @Test
    fun averageUsesAllEntries() {
        val entries = listOf(
            GameHistoryEntry(90.0, GameMode.NORMAL, 1000L),
            GameHistoryEntry(70.0, GameMode.SPEED, 2000L)
        )
        assertEquals(80.0, averageScore(entries)!!, 0.001)
    }

    @Test
    fun bestStreakCountsConsecutive90PlusInChronologicalOrder() {
        val entries = listOf(
            GameHistoryEntry(92.0, GameMode.NORMAL, 3000L),
            GameHistoryEntry(95.0, GameMode.NORMAL, 2000L),
            GameHistoryEntry(60.0, GameMode.NORMAL, 1000L),
            GameHistoryEntry(99.0, GameMode.NORMAL, 500L)
        )
        assertEquals(2, bestStreak(entries))
    }

    @Test
    fun bestStreakFindsLongestRun() {
        val entries = listOf(
            GameHistoryEntry(91.0, GameMode.NORMAL, 1L),
            GameHistoryEntry(92.0, GameMode.NORMAL, 2L),
            GameHistoryEntry(50.0, GameMode.NORMAL, 3L),
            GameHistoryEntry(93.0, GameMode.NORMAL, 4L)
        )
        assertEquals(2, bestStreak(entries))
    }

    @Test
    fun gradesFollowScoreThresholds() {
        assertEquals("S", gradeForScore(99.0))
        assertEquals("A", gradeForScore(95.0))
        assertEquals("B", gradeForScore(85.0))
        assertEquals("C", gradeForScore(70.0))
        assertEquals("D", gradeForScore(69.99))
    }
}
