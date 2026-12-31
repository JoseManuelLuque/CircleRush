package com.pibardoslabs.circlerush.data.local

import android.content.Context
import com.pibardoslabs.circlerush.domain.model.Achievement
import com.pibardoslabs.circlerush.domain.repository.AchievementRepository

class AchievementStore(context: Context) : AchievementRepository {
    private val preferences = context.applicationContext.getSharedPreferences(
        PREFERENCES_NAME,
        Context.MODE_PRIVATE
    )

    @Synchronized
    override fun getUnlocked(): Set<Achievement> {
        val stored = preferences.getStringSet(KEY_UNLOCKED, emptySet()).orEmpty()
        return stored.mapNotNull { Achievement.fromId(it) }.toSet()
    }

    @Synchronized
    override fun unlockNew(achievements: Collection<Achievement>): List<Achievement> {
        val current = getUnlocked().toMutableSet()
        val newlyUnlocked = achievements.filter { it !in current }
        if (newlyUnlocked.isEmpty()) return emptyList()
        current.addAll(newlyUnlocked)
        preferences.edit()
            .putStringSet(KEY_UNLOCKED, current.map { it.id }.toSet())
            .apply()
        return newlyUnlocked
    }

    private companion object {
        const val PREFERENCES_NAME = "circlerush_achievements"
        const val KEY_UNLOCKED = "unlocked"
    }
}
