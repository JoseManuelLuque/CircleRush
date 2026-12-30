package com.pibardoslabs.circlerush.domain.scoring

import com.pibardoslabs.circlerush.domain.model.DrawingPoint
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.Random
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

class CircleAnalyzerTest {
    private val analyzer = CircleAnalyzer()

    @Test
    fun perfectCircleGetsMaximumScore() {
        val points = buildCirclePoints(steps = 64)

        val result = analyzer.analyze(points)

        assertTrue(result.isValid)
        assertEquals(100.0, result.score, 0.01)
        val metrics = result.metrics!!
        assertEquals(1.0, metrics.radialScore, 0.001)
        assertEquals(1.0, metrics.closureScore, 0.001)
        assertEquals(1.0, metrics.coverageScore, 0.001)
        assertEquals(1.0, metrics.roundnessScore, 0.001)
        assertEquals(1.0, metrics.smoothnessScore, 0.001)
    }

    @Test
    fun slightlyIrregularCircleScoresVeryHigh() {
        val points = (0 until 64).map { index ->
            val angle = index * 2.0 * PI / 64.0
            val radius = 0.25 + 0.005 * sin(5.0 * angle)
            DrawingPoint(
                (0.5 + cos(angle) * radius).toFloat(),
                (0.5 + sin(angle) * radius).toFloat()
            )
        }

        val result = analyzer.analyze(points)

        assertTrue(result.isValid)
        assertTrue(result.score > 85.0)
        assertTrue(result.score < 100.0)
    }

    @Test
    fun ellipseIsValidButScoresLowerThanCircle() {
        val circle = analyzer.analyze(buildCirclePoints(steps = 64))
        val ellipse = analyzer.analyze(
            (0 until 64).map { index ->
                val angle = index * 2.0 * PI / 64.0
                DrawingPoint(
                    (0.5 + cos(angle) * 0.28).toFloat(),
                    (0.5 + sin(angle) * 0.22).toFloat()
                )
            }
        )

        assertTrue(ellipse.isValid)
        assertTrue(ellipse.score < circle.score)
        assertTrue(ellipse.score < 85.0)
    }

    @Test
    fun openCircleIsRejected() {
        val points = buildCirclePoints(steps = 64).dropLast(16)

        val result = analyzer.analyze(points)

        assertFalse(result.isValid)
        assertEquals(0.0, result.score, 0.0)
        assertEquals(AnalysisError.NOT_CLOSED, result.error)
    }

    @Test
    fun halfCircleIsRejectedAsIncomplete() {
        val points = buildCirclePoints(steps = 48).take(24)

        val result = analyzer.analyze(points)

        assertFalse(result.isValid)
        assertEquals(AnalysisError.NOT_CLOSED, result.error)
    }

    @Test
    fun verySmallDrawingIsRejected() {
        val points = buildCirclePoints(radius = 0.05, steps = 32)

        val result = analyzer.analyze(points)

        assertFalse(result.isValid)
        assertEquals(AnalysisError.TOO_SMALL, result.error)
    }

    @Test
    fun veryLargeDrawingIsRejected() {
        val points = buildCirclePoints(radius = 1.1, centerX = 1.1, centerY = 1.1, steps = 32)

        val result = analyzer.analyze(points)

        assertFalse(result.isValid)
        assertEquals(AnalysisError.TOO_LARGE, result.error)
    }

    @Test
    fun randomScribbleIsRejected() {
        val random = Random(42L)
        val points = (0 until 200).map {
            DrawingPoint(
                (0.2 + random.nextDouble() * 0.6).toFloat(),
                (0.2 + random.nextDouble() * 0.6).toFloat()
            )
        }

        val result = analyzer.analyze(points)

        assertFalse(result.isValid)
        assertEquals(0.0, result.score, 0.0)
    }

    @Test
    fun insufficientPointsAreRejected() {
        val points = buildCirclePoints(steps = 10)

        val result = analyzer.analyze(points)

        assertFalse(result.isValid)
        assertEquals(AnalysisError.TOO_FEW_POINTS, result.error)
    }

    @Test
    fun invalidCoordinatesAreRejected() {
        val points = buildCirclePoints(steps = 32).toMutableList()
        points[10] = DrawingPoint(Float.NaN, points[10].y)

        val result = analyzer.analyze(points)

        assertFalse(result.isValid)
        assertEquals(AnalysisError.INVALID_POINTS, result.error)
    }

    @Test
    fun infiniteCoordinatesAreRejected() {
        val points = buildCirclePoints(steps = 32).toMutableList()
        points[5] = DrawingPoint(Float.POSITIVE_INFINITY, points[5].y)

        val result = analyzer.analyze(points)

        assertFalse(result.isValid)
        assertEquals(AnalysisError.INVALID_POINTS, result.error)
    }

    @Test
    fun doubleLoopIsRejected() {
        val points = (0 until 128).map { index ->
            val angle = index * 4.0 * PI / 128.0
            DrawingPoint(
                (0.5 + cos(angle) * 0.25).toFloat(),
                (0.5 + sin(angle) * 0.25).toFloat()
            )
        }

        val result = analyzer.analyze(points)

        assertFalse(result.isValid)
        assertEquals(AnalysisError.MULTIPLE_LOOPS, result.error)
    }

    @Test
    fun straightLineIsRejected() {
        val points = (0 until 32).map { index ->
            DrawingPoint(0.2f + index * 0.02f, 0.5f)
        }

        val result = analyzer.analyze(points)

        assertFalse(result.isValid)
    }

    @Test
    fun squareLikeDrawingDoesNotGetPerfectRoundness() {
        val points = buildSquarePoints(halfSide = 0.25, stepsPerSide = 24)

        val result = analyzer.analyze(points)

        val metrics = result.metrics!!
        assertEquals(0.7071, metrics.roundness, 0.01)
        assertTrue(metrics.roundnessScore < 0.5)
    }

    @Test
    fun rotatedEllipseIsPenalizedByRoundness() {
        val angleOffset = PI / 4.0
        val points = (0 until 64).map { index ->
            val angle = index * 2.0 * PI / 64.0
            val x = cos(angle) * 0.28
            val y = sin(angle) * 0.22
            DrawingPoint(
                (0.5 + x * cos(angleOffset) - y * sin(angleOffset)).toFloat(),
                (0.5 + x * sin(angleOffset) + y * cos(angleOffset)).toFloat()
            )
        }

        val result = analyzer.analyze(points)

        assertTrue(result.isValid)
        val metrics = result.metrics!!
        assertTrue(metrics.roundnessScore < 0.75)
    }

    @Test
    fun scoringIsDeterministic() {
        val points = buildCirclePoints(steps = 64)
        val first = analyzer.analyze(points)
        val second = analyzer.analyze(points)

        assertEquals(first, second)
    }

    @Test
    fun scoreIsAlwaysWithinBounds() {
        val points = (0 until 64).map { index ->
            val angle = index * 2.0 * PI / 64.0
            val radius = 0.24 + 0.01 * sin(3.0 * angle)
            DrawingPoint(
                (0.5 + cos(angle) * radius).toFloat(),
                (0.5 + sin(angle) * radius).toFloat()
            )
        }

        val result = analyzer.analyze(points)

        assertTrue(result.score in 0.0..100.0)
    }

    private fun buildCirclePoints(
        radius: Double = 0.25,
        centerX: Double = 0.5,
        centerY: Double = 0.5,
        steps: Int = 64
    ): List<DrawingPoint> {
        return (0 until steps).map { index ->
            val angle = index * 2.0 * PI / steps
            DrawingPoint(
                (centerX + cos(angle) * radius).toFloat(),
                (centerY + sin(angle) * radius).toFloat()
            )
        }
    }

    private fun buildSquarePoints(
        halfSide: Double,
        stepsPerSide: Int,
        centerX: Double = 0.5,
        centerY: Double = 0.5
    ): List<DrawingPoint> {
        val points = mutableListOf<DrawingPoint>()
        for (i in 0 until stepsPerSide) {
            val t = i.toDouble() / stepsPerSide
            points += DrawingPoint(
                (centerX - halfSide + 2.0 * halfSide * t).toFloat(),
                (centerY - halfSide).toFloat()
            )
        }
        for (i in 0 until stepsPerSide) {
            val t = i.toDouble() / stepsPerSide
            points += DrawingPoint(
                (centerX + halfSide).toFloat(),
                (centerY - halfSide + 2.0 * halfSide * t).toFloat()
            )
        }
        for (i in 0 until stepsPerSide) {
            val t = i.toDouble() / stepsPerSide
            points += DrawingPoint(
                (centerX + halfSide - 2.0 * halfSide * t).toFloat(),
                (centerY + halfSide).toFloat()
            )
        }
        for (i in 0 until stepsPerSide) {
            val t = i.toDouble() / stepsPerSide
            points += DrawingPoint(
                (centerX - halfSide).toFloat(),
                (centerY + halfSide - 2.0 * halfSide * t).toFloat()
            )
        }
        return points
    }
}
