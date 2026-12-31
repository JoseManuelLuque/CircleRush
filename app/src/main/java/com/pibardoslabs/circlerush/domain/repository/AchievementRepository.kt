package com.pibardoslabs.circlerush.domain.repository

import com.pibardoslabs.circlerush.domain.model.Achievement

interface AchievementRepository {
    fun getUnlocked(): Set<Achievement>

    /** Stores the new unlocked achievements and returns only the newly unlocked ones. */
    fun unlockNew(achievements: Collection<Achievement>): List<Achievement>
}
