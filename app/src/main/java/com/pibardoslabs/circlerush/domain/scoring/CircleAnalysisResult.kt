package com.pibardoslabs.circlerush.domain.scoring

data class CircleAnalysisMetrics(
    val centerX: Double,
    val centerY: Double,
    val radius: Double,
    val radialErrorRatio: Double,
    val closureErrorRatio: Double,
    val coverageTurns: Double,
    val roundness: Double,
    val smoothness: Double,
    val radialScore: Double = 0.0,
    val closureScore: Double = 0.0,
    val coverageScore: Double = 0.0,
    val roundnessScore: Double = 0.0,
    val smoothnessScore: Double = 0.0
)

data class CircleAnalysisResult(
    val score: Double,
    val isValid: Boolean,
    val error: AnalysisError? = null,
    val metrics: CircleAnalysisMetrics? = null
)
