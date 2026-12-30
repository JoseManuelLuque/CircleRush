package com.jluqgon214.circlerush.domain.repository

import com.jluqgon214.circlerush.domain.model.GameHistoryEntry

interface GameHistoryRepository {
    fun add(entry: GameHistoryEntry)
    fun getAll(): List<GameHistoryEntry>
}
