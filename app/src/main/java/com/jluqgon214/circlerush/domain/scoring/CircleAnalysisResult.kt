package com.jluqgon214.circlerush.domain.scoring

data class CircleAnalysisMetrics(
    val centerX: Double,
    val centerY: Double,
    val radius: Double,
    val radialErrorRatio: Double,
    val closureErrorRatio: Double,
    val coverageTurns: Double,
    val roundness: Double,
    val smoothness: Double
)

data class CircleAnalysisResult(
    val score: Double,
    val isValid: Boolean,
    val error: AnalysisError? = null,
    val metrics: CircleAnalysisMetrics? = null
)
