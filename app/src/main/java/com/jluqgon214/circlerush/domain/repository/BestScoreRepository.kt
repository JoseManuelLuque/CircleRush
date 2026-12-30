package com.jluqgon214.circlerush.domain.repository

interface BestScoreRepository {
    fun getBestScore(): Double
    fun saveBestScore(score: Double)
}
