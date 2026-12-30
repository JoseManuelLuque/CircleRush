package com.pibardoslabs.circlerush.ui.game

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.pibardoslabs.circlerush.domain.model.DrawingPoint
import com.pibardoslabs.circlerush.domain.model.GameHistoryEntry
import com.pibardoslabs.circlerush.domain.model.GameMode
import com.pibardoslabs.circlerush.domain.model.SubmitDrawingOutcome
import com.pibardoslabs.circlerush.domain.repository.BestScoreRepository
import com.pibardoslabs.circlerush.domain.repository.CircleRushRepository
import com.pibardoslabs.circlerush.domain.repository.GameHistoryRepository
import com.pibardoslabs.circlerush.domain.scoring.AnalysisError
import com.pibardoslabs.circlerush.domain.scoring.CircleAnalysisMetrics
import com.pibardoslabs.circlerush.domain.scoring.CircleAnalyzer
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlin.math.max

data class GameUiState(
    val isDrawing: Boolean = false,
    val score: Double? = null,
    val bestScore: Double = 0.0,
    val isNewBest: Boolean = false,
    val error: AnalysisError? = null,
    val metrics: CircleAnalysisMetrics? = null,
    val isSyncing: Boolean = false,
    val syncError: String? = null,
    val globalRank: Int? = null,
    val mode: GameMode = GameMode.NORMAL
)

class GameViewModel(
    private val bestScoreRepository: BestScoreRepository,
    private val remoteRepository: CircleRushRepository? = null,
    private val analyzer: CircleAnalyzer = CircleAnalyzer(),
    private val historyRepository: GameHistoryRepository? = null
) : ViewModel() {

    private val _uiState = MutableStateFlow(
        GameUiState(bestScore = bestScoreRepository.getBestScore())
    )
    val uiState: StateFlow<GameUiState> = _uiState.asStateFlow()
    private var submitJob: Job? = null

    fun selectMode(mode: GameMode) {
        submitJob?.cancel()
        submitJob = null
        _uiState.update {
            it.copy(
                mode = mode,
                isDrawing = false,
                score = null,
                isNewBest = false,
                error = null,
                metrics = null,
                isSyncing = false,
                syncError = null,
                globalRank = null
            )
        }
    }

    fun onDrawStarted() {
        submitJob?.cancel()
        submitJob = null
        _uiState.update {
            it.copy(
                isDrawing = true,
                score = null,
                isNewBest = false,
                error = null,
                metrics = null,
                isSyncing = false,
                syncError = null,
                globalRank = null
            )
        }
    }

    fun onDrawCompleted(points: List<DrawingPoint>) {
        val mode = _uiState.value.mode
        val result = analyzer.analyze(points)
        if (!result.isValid) {
            _uiState.update {
                it.copy(
                    isDrawing = false,
                    score = null,
                    isNewBest = false,
                    error = result.error ?: AnalysisError.NOT_A_CIRCLE,
                    metrics = null,
                    isSyncing = false,
                    syncError = null,
                    globalRank = null
                )
            }
            return
        }

        historyRepository?.add(
            GameHistoryEntry(
                score = result.score,
                mode = mode,
                timestamp = System.currentTimeMillis()
            )
        )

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
                metrics = result.metrics,
                isSyncing = remoteRepository != null,
                syncError = null,
                globalRank = null
            )
        }

        val remote = remoteRepository ?: return
        submitJob?.cancel()
        submitJob = viewModelScope.launch {
            val outcome = remote.submitDrawing(points, mode)
            _uiState.update { state ->
                when (outcome) {
                    is SubmitDrawingOutcome.Saved -> {
                        if (outcome.bestScore > state.bestScore) {
                            bestScoreRepository.saveBestScore(outcome.bestScore)
                        }
                        state.copy(
                            isSyncing = false,
                            syncError = null,
                            bestScore = max(state.bestScore, outcome.bestScore),
                            globalRank = outcome.globalRank
                        )
                    }

                    is SubmitDrawingOutcome.Invalid -> state.copy(
                        isSyncing = false,
                        syncError = outcome.error?.name ?: "INVALID_POINTS"
                    )

                    is SubmitDrawingOutcome.Failed -> state.copy(
                        isSyncing = false,
                        syncError = outcome.code
                    )
                }
            }
        }
    }

    fun onDrawTimedOut() {
        submitJob?.cancel()
        submitJob = null
        _uiState.update {
            it.copy(
                isDrawing = false,
                score = null,
                isNewBest = false,
                error = AnalysisError.TOO_SLOW,
                metrics = null,
                isSyncing = false,
                syncError = null,
                globalRank = null
            )
        }
    }

    fun onDrawCancelled() {
        _uiState.update {
            if (it.isDrawing) it.copy(isDrawing = false) else it
        }
    }

    fun reset() {
        submitJob?.cancel()
        submitJob = null
        _uiState.update {
            GameUiState(bestScore = it.bestScore, mode = it.mode)
        }
    }

    class Factory(
        private val bestScoreRepository: BestScoreRepository,
        private val remoteRepository: CircleRushRepository? = null,
        private val historyRepository: GameHistoryRepository? = null
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            if (modelClass.isAssignableFrom(GameViewModel::class.java)) {
                return GameViewModel(
                    bestScoreRepository,
                    remoteRepository,
                    historyRepository = historyRepository
                ) as T
            }
            throw IllegalArgumentException("Unknown ViewModel class: ${modelClass.name}")
        }
    }
}
