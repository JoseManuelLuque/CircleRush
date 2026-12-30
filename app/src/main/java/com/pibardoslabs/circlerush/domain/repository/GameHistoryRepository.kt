package com.pibardoslabs.circlerush.domain.repository

import com.pibardoslabs.circlerush.domain.model.GameHistoryEntry

interface GameHistoryRepository {
    fun add(entry: GameHistoryEntry)
    fun getAll(): List<GameHistoryEntry>
}
