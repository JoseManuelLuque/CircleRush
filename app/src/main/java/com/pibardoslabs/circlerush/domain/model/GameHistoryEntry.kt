package com.pibardoslabs.circlerush.domain.model

data class GameHistoryEntry(
    val score: Double,
    val mode: GameMode,
    val timestamp: Long
) {
    fun grade(): String = gradeForScore(score)
}

fun gradeForScore(score: Double): String = when {
    score >= 99.0 -> "S"
    score >= 95.0 -> "A"
    score >= 85.0 -> "B"
    score >= 70.0 -> "C"
    else -> "D"
}

fun averageScore(entries: List<GameHistoryEntry>): Double? {
    if (entries.isEmpty()) return null
    return entries.sumOf { it.score } / entries.size
}

/** Longest run of consecutive games scoring at least [threshold], in chronological order. */
fun bestStreak(entries: List<GameHistoryEntry>, threshold: Double = 90.0): Int {
    var current = 0
    var best = 0
    for (entry in entries.sortedBy { it.timestamp }) {
        if (entry.score >= threshold) {
            current++
            if (current > best) best = current
        } else {
            current = 0
        }
    }
    return best
}
