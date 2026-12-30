package com.pibardoslabs.circlerush.domain.scoring

import com.pibardoslabs.circlerush.domain.model.DrawingPoint
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.atan2
import kotlin.math.hypot
import kotlin.math.max
import kotlin.math.round
import kotlin.math.sqrt

/**
 * Scores a single-stroke drawing of a circle.
 *
 * All coordinates are expected to be normalized to the drawing surface
 * (e.g. divided by the shortest side of the drawing area), so the result is
 * independent of screen size, density and resolution.
 */
class CircleAnalyzer(
    private val config: CircleAnalyzerConfig = CircleAnalyzerConfig()
) {

    fun analyze(points: List<DrawingPoint>): CircleAnalysisResult {
        if (points.any { !it.x.isFinite() || !it.y.isFinite() }) {
            return invalid(AnalysisError.INVALID_POINTS)
        }
        if (points.size < config.minPoints) {
            return invalid(AnalysisError.TOO_FEW_POINTS)
        }
        if (points.size > config.maxPoints) {
            return invalid(AnalysisError.TOO_MANY_POINTS)
        }

        val cleaned = removeConsecutiveDuplicates(points)
        if (cleaned.size < config.minPoints) {
            return invalid(AnalysisError.TOO_FEW_POINTS)
        }

        var minX = Double.POSITIVE_INFINITY
        var maxX = Double.NEGATIVE_INFINITY
        var minY = Double.POSITIVE_INFINITY
        var maxY = Double.NEGATIVE_INFINITY
        for (point in cleaned) {
            val x = point.x.toDouble()
            val y = point.y.toDouble()
            if (x < minX) minX = x
            if (x > maxX) maxX = x
            if (y < minY) minY = y
            if (y > maxY) maxY = y
        }

        val width = maxX - minX
        val height = maxY - minY
        val diameter = max(width, height)

        if (diameter < config.minDiameter) {
            return invalid(AnalysisError.TOO_SMALL)
        }
        if (diameter > config.maxDiameter) {
            return invalid(AnalysisError.TOO_LARGE)
        }

        val fit = fitCircle(cleaned) ?: return invalid(AnalysisError.NOT_A_CIRCLE)
        if (!fit.radius.isFinite() || fit.radius <= 0.0) {
            return invalid(AnalysisError.NOT_A_CIRCLE)
        }

        val count = cleaned.size
        var radialErrorSum = 0.0
        var segmentLengthSum = 0.0
        var minRadius = Double.POSITIVE_INFINITY
        var maxRadius = 0.0
        val angles = DoubleArray(count)

        for (index in 0 until count) {
            val point = cleaned[index]
            val x = point.x.toDouble()
            val y = point.y.toDouble()
            val dx = x - fit.centerX
            val dy = y - fit.centerY
            val distance = hypot(dx, dy)
            radialErrorSum += abs(distance - fit.radius)
            if (distance < minRadius) minRadius = distance
            if (distance > maxRadius) maxRadius = distance
            angles[index] = atan2(dy, dx)

            if (index > 0) {
                val previous = cleaned[index - 1]
                segmentLengthSum += hypot(
                    x - previous.x.toDouble(),
                    y - previous.y.toDouble()
                )
            }
        }

        val averageSegmentLength = segmentLengthSum / (count - 1)
        val radialErrorRatio = radialErrorSum / count / fit.radius
        val radialScore = (1.0 - radialErrorRatio / config.radialTolerance).coerceIn(0.0, 1.0)

        var totalSweep = 0.0
        for (index in 1 until count) {
            totalSweep += wrapAngle(angles[index] - angles[index - 1])
        }
        val coverageTurns = abs(totalSweep) / (2.0 * PI)
        val coverageScore = (coverageTurns / config.fullCoverageTurns).coerceIn(0.0, 1.0)

        val start = cleaned.first()
        val end = cleaned.last()
        val closingDistance = hypot(
            end.x.toDouble() - start.x.toDouble(),
            end.y.toDouble() - start.y.toDouble()
        )
        // A gap of one normal sample step is expected when the last sample
        // stops just before the starting point, so it should not be penalized.
        val closureExcess = max(0.0, closingDistance - averageSegmentLength)
        val closureErrorRatio = closureExcess / fit.radius
        val closureScore = (1.0 - closureErrorRatio / config.closureTolerance).coerceIn(0.0, 1.0)

        // Roundness measures how uniform the distance to the fitted center is.
        // Unlike bounding-box aspect ratio, it is rotation invariant and a
        // square-like shape does not score as a circle.
        val roundness = if (maxRadius > 0.0) minRadius / maxRadius else 0.0
        val roundnessScore = (
            (roundness - config.minRoundness) /
                (config.roundnessTolerance - config.minRoundness)
            ).coerceIn(0.0, 1.0)

        val smoothnessScore = calculateSmoothness(cleaned, totalSweep)

        val metrics = CircleAnalysisMetrics(
            centerX = fit.centerX,
            centerY = fit.centerY,
            radius = fit.radius,
            radialErrorRatio = radialErrorRatio,
            closureErrorRatio = closureErrorRatio,
            coverageTurns = coverageTurns,
            roundness = roundness,
            smoothness = smoothnessScore,
            radialScore = radialScore,
            closureScore = closureScore,
            coverageScore = coverageScore,
            roundnessScore = roundnessScore,
            smoothnessScore = smoothnessScore
        )

        if (radialErrorRatio > config.maxRadialErrorRatio || roundness < config.minRoundness) {
            return invalid(AnalysisError.NOT_A_CIRCLE, metrics)
        }
        if (smoothnessScore < config.minSmoothness) {
            return invalid(AnalysisError.UNSTABLE_DRAWING, metrics)
        }
        if (coverageTurns > config.maxLoops) {
            return invalid(AnalysisError.MULTIPLE_LOOPS, metrics)
        }
        if (closureErrorRatio > config.closureTolerance) {
            return invalid(AnalysisError.NOT_CLOSED, metrics)
        }
        if (coverageTurns < config.minCoverageTurns) {
            return invalid(AnalysisError.INCOMPLETE_CIRCLE, metrics)
        }

        val rawScore = (
            radialScore * WEIGHT_RADIAL +
                closureScore * WEIGHT_CLOSURE +
                coverageScore * WEIGHT_COVERAGE +
                smoothnessScore * WEIGHT_SMOOTHNESS +
                roundnessScore * WEIGHT_ROUNDNESS
            ) * 100.0

        val score = (round(rawScore.coerceIn(0.0, 100.0) * 100.0) / 100.0).coerceIn(0.0, 100.0)

        return CircleAnalysisResult(
            score = score,
            isValid = true,
            error = null,
            metrics = metrics
        )
    }

    private fun calculateSmoothness(points: List<DrawingPoint>, totalSweep: Double): Double {
        val orientation = if (totalSweep >= 0.0) 1.0 else -1.0
        var previousDirection: Double? = null
        var penaltySum = 0.0
        var turnCount = 0

        for (index in 1 until points.size) {
            val previous = points[index - 1]
            val current = points[index]
            val dx = current.x.toDouble() - previous.x.toDouble()
            val dy = current.y.toDouble() - previous.y.toDouble()
            if (dx == 0.0 && dy == 0.0) continue

            val direction = atan2(dy, dx)
            val previousDir = previousDirection
            if (previousDir != null) {
                val turn = wrapAngle(direction - previousDir) * orientation
                penaltySum += if (turn < 0.0) -turn else max(0.0, turn - PI / 2.0)
                turnCount++
            }
            previousDirection = direction
        }

        if (turnCount == 0) return 0.0
        val averagePenalty = penaltySum / turnCount
        return (1.0 - averagePenalty / SMOOTHNESS_TOLERANCE).coerceIn(0.0, 1.0)
    }

    private fun fitCircle(points: List<DrawingPoint>): CircleFit? {
        val count = points.size
        if (count < 3) return null

        var meanX = 0.0
        var meanY = 0.0
        for (point in points) {
            meanX += point.x.toDouble()
            meanY += point.y.toDouble()
        }
        meanX /= count
        meanY /= count

        var suu = 0.0
        var suv = 0.0
        var svv = 0.0
        var suuu = 0.0
        var svvv = 0.0
        var suvv = 0.0
        var svuu = 0.0

        for (point in points) {
            val u = point.x.toDouble() - meanX
            val v = point.y.toDouble() - meanY
            val uu = u * u
            val vv = v * v
            suu += uu
            suv += u * v
            svv += vv
            suuu += uu * u
            svvv += vv * v
            suvv += u * vv
            svuu += v * uu
        }

        val determinant = suu * svv - suv * suv
        val scale = max(1.0, suu * svv)
        if (!determinant.isFinite() || abs(determinant) <= 1e-12 * scale) return null

        val rhsU = 0.5 * (suuu + suvv)
        val rhsV = 0.5 * (svvv + svuu)
        val centerU = (rhsU * svv - rhsV * suv) / determinant
        val centerV = (suu * rhsV - suv * rhsU) / determinant
        val radiusSquared = centerU * centerU + centerV * centerV + (suu + svv) / count
        if (!radiusSquared.isFinite() || radiusSquared <= 0.0) return null

        return CircleFit(
            centerX = meanX + centerU,
            centerY = meanY + centerV,
            radius = sqrt(radiusSquared)
        )
    }

    private fun removeConsecutiveDuplicates(points: List<DrawingPoint>): List<DrawingPoint> {
        val result = ArrayList<DrawingPoint>(points.size)
        for (point in points) {
            val last = result.lastOrNull()
            if (last == null) {
                result.add(point)
            } else {
                val dx = point.x.toDouble() - last.x.toDouble()
                val dy = point.y.toDouble() - last.y.toDouble()
                if (dx * dx + dy * dy > DUPLICATE_EPSILON_SQUARED) {
                    result.add(point)
                }
            }
        }
        return result
    }

    private fun wrapAngle(angle: Double): Double {
        var wrapped = angle
        while (wrapped > PI) wrapped -= 2.0 * PI
        while (wrapped < -PI) wrapped += 2.0 * PI
        return wrapped
    }

    private fun invalid(
        error: AnalysisError,
        metrics: CircleAnalysisMetrics? = null
    ) = CircleAnalysisResult(
        score = 0.0,
        isValid = false,
        error = error,
        metrics = metrics
    )

    private data class CircleFit(
        val centerX: Double,
        val centerY: Double,
        val radius: Double
    )

    companion object {
        const val WEIGHT_RADIAL = 0.40
        const val WEIGHT_CLOSURE = 0.20
        const val WEIGHT_COVERAGE = 0.15
        const val WEIGHT_SMOOTHNESS = 0.10
        const val WEIGHT_ROUNDNESS = 0.15

        private const val SMOOTHNESS_TOLERANCE = 0.35
        private const val DUPLICATE_EPSILON_SQUARED = 1e-12
    }
}

data class CircleAnalyzerConfig(
    val minPoints: Int = 16,
    val maxPoints: Int = 10_000,
    val minDiameter: Double = 0.15,
    val maxDiameter: Double = 2.0,
    val radialTolerance: Double = 0.12,
    val maxRadialErrorRatio: Double = 0.15,
    val roundnessTolerance: Double = 0.97,
    val minRoundness: Double = 0.5,
    val closureTolerance: Double = 0.45,
    val minCoverageTurns: Double = 0.85,
    val fullCoverageTurns: Double = 0.92,
    val maxLoops: Double = 1.25,
    val minSmoothness: Double = 0.30
)
