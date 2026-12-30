package com.jluqgon214.circlerush.ui.game

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import com.jluqgon214.circlerush.domain.model.DrawingPoint
import com.jluqgon214.circlerush.domain.repository.BestScoreRepository
import com.jluqgon214.circlerush.domain.scoring.AnalysisError
import com.jluqgon214.circlerush.domain.scoring.CircleAnalysisMetrics
import com.jluqgon214.circlerush.domain.scoring.CircleAnalyzer
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlin.math.max

data class GameUiState(
    val isDrawing: Boolean = false,
    val score: Double? = null,
    val bestScore: Double = 0.0,
    val isNewBest: Boolean = false,
    val error: AnalysisError? = null,
    val metrics: CircleAnalysisMetrics? = null
)

class GameViewModel(
    private val bestScoreRepository: BestScoreRepository,
    private val analyzer: CircleAnalyzer = CircleAnalyzer()
) : ViewModel() {

    private val _uiState = MutableStateFlow(
        GameUiState(bestScore = bestScoreRepository.getBestScore())
    )
    val uiState: StateFlow<GameUiState> = _uiState.asStateFlow()

    fun onDrawStarted() {
        _uiState.update {
            it.copy(
                isDrawing = true,
                score = null,
                isNewBest = false,
                error = null,
                metrics = null
            )
        }
    }

    fun onDrawCompleted(points: List<DrawingPoint>) {
        val result = analyzer.analyze(points)
        if (!result.isValid) {
            _uiState.update {
                it.copy(
                    isDrawing = false,
                    score = null,
                    isNewBest = false,
                    error = result.error ?: AnalysisError.NOT_A_CIRCLE,
                    metrics = null
                )
            }
            return
        }

        val current = _uiState.value
        val isNewBest = result.score > current.bestScore
        val nextBest = max(current.bestScore, result.score)
        if (isNewBest) {
            bestScoreRepository.saveBestScore(nextBest)
        }

        _uiState.update {
            it.copy(
                isDrawing = false,
                score = result.score,
                bestScore = max(it.bestScore, result.score),
                isNewBest = isNewBest,
                error = null,
                metrics = result.metrics
            )
        }
    }

    fun onDrawCancelled() {
        _uiState.update {
            if (it.isDrawing) it.copy(isDrawing = false) else it
        }
    }

    fun reset() {
        _uiState.update {
            GameUiState(bestScore = it.bestScore)
        }
    }

    class Factory(
        private val bestScoreRepository: BestScoreRepository
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            if (modelClass.isAssignableFrom(GameViewModel::class.java)) {
                return GameViewModel(bestScoreRepository) as T
            }
            throw IllegalArgumentException("Unknown ViewModel class: ${modelClass.name}")
        }
    }
}
