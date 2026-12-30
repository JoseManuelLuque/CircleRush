package com.pibardoslabs.circlerush.domain.repository

interface BestScoreRepository {
    fun getBestScore(): Double
    fun saveBestScore(score: Double)
}
