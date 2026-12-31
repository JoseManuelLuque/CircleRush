package com.pibardoslabs.circlerush.domain.model

enum class Achievement(val id: String) {
    FIRST_CIRCLE("first"),
    ALMOST_PERFECT("99"),
    PERFECT_CIRCLE("100"),
    TEN_GAMES("ten"),
    FIFTY_GAMES("fifty"),
    NO_GUIDE("noguide"),
    SPEED("speed"),
    SOCIAL("social"),
    TOP_100("top100");

    companion object {
        fun fromId(id: String): Achievement? = entries.firstOrNull { it.id == id }
    }
}

fun evaluateAchievements(
    bestScore: Double,
    gamesPlayed: Int,
    globalRank: Int?,
    history: List<GameHistoryEntry>,
    friendCount: Int = 0
): Set<Achievement> {
    val games = maxOf(gamesPlayed, history.size)
    val unlocked = linkedSetOf<Achievement>()
    if (games >= 1) unlocked.add(Achievement.FIRST_CIRCLE)
    if (bestScore >= 99.0) unlocked.add(Achievement.ALMOST_PERFECT)
    if (bestScore >= 100.0) unlocked.add(Achievement.PERFECT_CIRCLE)
    if (games >= 10) unlocked.add(Achievement.TEN_GAMES)
    if (games >= 50) unlocked.add(Achievement.FIFTY_GAMES)
    if (history.any { it.mode == GameMode.NO_GUIDE }) unlocked.add(Achievement.NO_GUIDE)
    if (history.any { it.mode == GameMode.SPEED }) unlocked.add(Achievement.SPEED)
    if (friendCount >= 1) unlocked.add(Achievement.SOCIAL)
    if (globalRank != null && globalRank <= 100) unlocked.add(Achievement.TOP_100)
    return unlocked
}
