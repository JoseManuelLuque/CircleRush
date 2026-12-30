package com.pibardoslabs.circlerush.ui.game

import com.pibardoslabs.circlerush.domain.model.DrawingPoint
import com.pibardoslabs.circlerush.domain.repository.BestScoreRepository
import com.pibardoslabs.circlerush.domain.scoring.AnalysisError
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

class GameViewModelTest {

    @Test
    fun loadsPersistedBestScoreOnCreation() {
        val repository = FakeBestScoreRepository(initialBest = 96.5)
        val viewModel = GameViewModel(repository)

        assertEquals(96.5, viewModel.uiState.value.bestScore, 0.0)
    }

    @Test
    fun validDrawingUpdatesScoreAndPersistsNewBest() {
        val repository = FakeBestScoreRepository()
        val viewModel = GameViewModel(repository)

        viewModel.onDrawStarted()
        assertTrue(viewModel.uiState.value.isDrawing)

        viewModel.onDrawCompleted(circlePoints())

        val state = viewModel.uiState.value
        assertFalse(state.isDrawing)
        assertNull(state.error)
        assertEquals(100.0, state.score!!, 0.01)
        assertEquals(100.0, state.bestScore, 0.01)
        assertTrue(state.isNewBest)
        assertTrue(state.metrics != null)
        assertEquals(100.0, repository.storedBest, 0.01)
        assertEquals(1, repository.saveCount)
    }

    @Test
    fun lowerScoreDoesNotOverwriteBest() {
        val repository = FakeBestScoreRepository(initialBest = 99.0)
        val viewModel = GameViewModel(repository)

        val ellipse = (0 until 64).map { index ->
            val angle = index * 2.0 * PI / 64.0
            DrawingPoint(
                (0.5 + cos(angle) * 0.28).toFloat(),
                (0.5 + sin(angle) * 0.22).toFloat()
            )
        }
        viewModel.onDrawCompleted(ellipse)

        val state = viewModel.uiState.value
        assertTrue(state.score!! < 99.0)
        assertEquals(99.0, state.bestScore, 0.0)
        assertFalse(state.isNewBest)
        assertEquals(99.0, repository.storedBest, 0.0)
        assertEquals(0, repository.saveCount)
    }

    @Test
    fun invalidDrawingShowsErrorAndPreservesBest() {
        val repository = FakeBestScoreRepository(initialBest = 91.25)
        val viewModel = GameViewModel(repository)

        viewModel.onDrawCompleted(circlePoints().dropLast(16))

        val state = viewModel.uiState.value
        assertNull(state.score)
        assertFalse(state.isNewBest)
        assertEquals(AnalysisError.NOT_CLOSED, state.error)
        assertEquals(91.25, state.bestScore, 0.0)
        assertEquals(0, repository.saveCount)
    }

    @Test
    fun resetKeepsBestScoreAndClearsResult() {
        val repository = FakeBestScoreRepository()
        val viewModel = GameViewModel(repository)
        viewModel.onDrawCompleted(circlePoints())

        viewModel.reset()

        val state = viewModel.uiState.value
        assertNull(state.score)
        assertNull(state.error)
        assertNull(state.metrics)
        assertFalse(state.isNewBest)
        assertEquals(100.0, state.bestScore, 0.01)
    }

    @Test
    fun startingNewDrawingClearsPreviousResult() {
        val repository = FakeBestScoreRepository()
        val viewModel = GameViewModel(repository)
        viewModel.onDrawCompleted(circlePoints())

        viewModel.onDrawStarted()

        val state = viewModel.uiState.value
        assertNull(state.score)
        assertNull(state.error)
        assertFalse(state.isNewBest)
        assertTrue(state.isDrawing)
    }

    private fun circlePoints(steps: Int = 64): List<DrawingPoint> {
        return (0 until steps).map { index ->
            val angle = index * 2.0 * PI / steps
            DrawingPoint(
                (0.5 + cos(angle) * 0.25).toFloat(),
                (0.5 + sin(angle) * 0.25).toFloat()
            )
        }
    }

    private class FakeBestScoreRepository(initialBest: Double = 0.0) : BestScoreRepository {
        var storedBest: Double = initialBest
        var saveCount: Int = 0

        override fun getBestScore(): Double = storedBest

        override fun saveBestScore(score: Double) {
            storedBest = score
            saveCount++
        }
    }
}
