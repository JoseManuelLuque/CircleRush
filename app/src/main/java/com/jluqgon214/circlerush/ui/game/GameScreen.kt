package com.jluqgon214.circlerush.ui.game

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.lifecycle.viewmodel.compose.viewModel
import com.jluqgon214.circlerush.R
import com.jluqgon214.circlerush.data.repository.SharedPreferencesBestScoreRepository
import com.jluqgon214.circlerush.domain.model.DrawingPoint
import com.jluqgon214.circlerush.domain.scoring.AnalysisError
import com.jluqgon214.circlerush.ui.theme.CircleRushTheme
import java.util.Locale

@Composable
fun GameScreen() {
    val context = LocalContext.current.applicationContext
    val factory = remember(context) {
        GameViewModel.Factory(SharedPreferencesBestScoreRepository(context))
    }
    val viewModel: GameViewModel = viewModel(factory = factory)
    val uiState by viewModel.uiState.collectAsState()

    GameScreenContent(
        uiState = uiState,
        onDrawStarted = viewModel::onDrawStarted,
        onDrawCompleted = viewModel::onDrawCompleted,
        onDrawCancelled = viewModel::onDrawCancelled,
        onTryAgain = viewModel::reset
    )
}

@Composable
internal fun GameScreenContent(
    uiState: GameUiState,
    onDrawStarted: () -> Unit,
    onDrawCompleted: (List<DrawingPoint>) -> Unit,
    onDrawCancelled: () -> Unit,
    onTryAgain: () -> Unit
) {
    val drawingViewHolder = remember { DrawingViewHolder() }
    val currentOnDrawStarted = rememberUpdatedState(onDrawStarted)
    val currentOnDrawCompleted = rememberUpdatedState(onDrawCompleted)
    val currentOnDrawCancelled = rememberUpdatedState(onDrawCancelled)

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black)
            .systemBarsPadding()
            .padding(horizontal = 20.dp, vertical = 12.dp)
    ) {
        Column(
            modifier = Modifier.fillMaxSize(),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = stringResource(R.string.game_title),
                    style = MaterialTheme.typography.headlineLarge.copy(
                        fontSize = 32.sp,
                        fontWeight = FontWeight.Bold
                    ),
                    color = Color.White
                )
                Text(
                    text = stringResource(R.string.game_hint),
                    style = MaterialTheme.typography.bodyMedium,
                    color = Color(0xFFB0B0B0)
                )
            }

            BoxWithConstraints(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f),
                contentAlignment = Alignment.Center
            ) {
                val availableSide = minOf(maxWidth.value, maxHeight.value)
                val canvasSide = if (availableSide.isFinite() && availableSide > 0f) {
                    availableSide.dp
                } else {
                    maxWidth
                }

                Card(
                    modifier = Modifier.size(canvasSide),
                    shape = RoundedCornerShape(24.dp),
                    colors = CardDefaults.cardColors(containerColor = Color(0xFF111111)),
                    elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(14.dp)
                            .clip(RoundedCornerShape(18.dp))
                            .background(Color(0xFF050505))
                            .border(1.dp, Color(0xFF2A2A2A), RoundedCornerShape(18.dp))
                    ) {
                        AndroidView(
                            factory = { context ->
                                CircleDrawingView(context).apply {
                                    setOnDrawingCompleteListener(object : CircleDrawingView.OnDrawingCompleteListener {
                                        override fun onDrawStarted() {
                                            currentOnDrawStarted.value()
                                        }

                                        override fun onDrawingCompleted(points: List<DrawingPoint>) {
                                            currentOnDrawCompleted.value(points)
                                        }

                                        override fun onDrawingCancelled() {
                                            currentOnDrawCancelled.value()
                                        }
                                    })
                                    drawingViewHolder.view = this
                                }
                            },
                            modifier = Modifier.fillMaxSize()
                        )
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                ScoreColumn(
                    label = stringResource(R.string.current_score),
                    value = uiState.score?.let { formatScore(it) } ?: stringResource(R.string.empty_score),
                    valueColor = Color.White
                )
                ScoreColumn(
                    label = stringResource(R.string.best_score),
                    value = formatScore(uiState.bestScore),
                    valueColor = Color(0xFF4ADE80),
                    horizontalAlignment = Alignment.End
                )
            }

            when {
                uiState.error != null -> {
                    Text(
                        text = errorMessage(uiState.error),
                        color = Color(0xFFF87171),
                        style = MaterialTheme.typography.bodyLarge
                    )
                }

                uiState.score != null -> {
                    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        if (uiState.isNewBest) {
                            Text(
                                text = stringResource(R.string.new_personal_best),
                                color = Color(0xFFFACC15),
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.Bold
                            )
                        }
                        Text(
                            text = stringResource(scoreFeedbackRes(uiState.score)),
                            color = Color(0xFF4ADE80),
                            style = MaterialTheme.typography.bodyLarge
                        )
                    }
                }

                else -> {
                    Text(
                        text = stringResource(R.string.draw_a_circle_hint),
                        color = Color(0xFF8C8C8C),
                        style = MaterialTheme.typography.bodyMedium
                    )
                }
            }

            Button(
                onClick = {
                    drawingViewHolder.view?.clearDrawing()
                    onTryAgain()
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp),
                shape = RoundedCornerShape(16.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = Color(0xFFD8B4FE),
                    contentColor = Color.Black
                )
            ) {
                Text(
                    text = stringResource(R.string.try_again),
                    fontWeight = FontWeight.Bold,
                    fontSize = 16.sp
                )
            }
        }
    }
}

@Composable
private fun ScoreColumn(
    label: String,
    value: String,
    valueColor: Color,
    horizontalAlignment: Alignment.Horizontal = Alignment.Start
) {
    Column(horizontalAlignment = horizontalAlignment) {
        Text(
            text = label,
            color = Color(0xFF8C8C8C),
            style = MaterialTheme.typography.labelMedium
        )
        Text(
            text = value,
            color = valueColor,
            style = MaterialTheme.typography.headlineMedium,
            fontWeight = FontWeight.Bold
        )
    }
}

@Composable
private fun errorMessage(error: AnalysisError): String {
    return stringResource(
        when (error) {
            AnalysisError.INVALID_POINTS -> R.string.error_invalid_points
            AnalysisError.TOO_FEW_POINTS -> R.string.error_too_few_points
            AnalysisError.TOO_MANY_POINTS -> R.string.error_too_many_points
            AnalysisError.TOO_SMALL -> R.string.error_too_small
            AnalysisError.TOO_LARGE -> R.string.error_too_large
            AnalysisError.NOT_A_CIRCLE -> R.string.error_not_a_circle
            AnalysisError.NOT_CLOSED -> R.string.error_not_closed
            AnalysisError.INCOMPLETE_CIRCLE -> R.string.error_incomplete_circle
            AnalysisError.MULTIPLE_LOOPS -> R.string.error_multiple_loops
            AnalysisError.UNSTABLE_DRAWING -> R.string.error_unstable_drawing
        }
    )
}

private fun scoreFeedbackRes(score: Double): Int {
    return when {
        score >= 99.0 -> R.string.feedback_perfect
        score >= 95.0 -> R.string.feedback_excellent
        score >= 85.0 -> R.string.feedback_great
        score >= 70.0 -> R.string.feedback_good
        else -> R.string.feedback_keep_going
    }
}

private fun formatScore(score: Double): String {
    return String.format(Locale.US, "%.2f%%", score)
}

private class DrawingViewHolder {
    var view: CircleDrawingView? = null
}

@Preview(showBackground = true)
@Composable
private fun GameScreenPreview() {
    CircleRushTheme {
        GameScreenContent(
            uiState = GameUiState(score = 97.42, bestScore = 98.10),
            onDrawStarted = {},
            onDrawCompleted = {},
            onDrawCancelled = {},
            onTryAgain = {}
        )
    }
}
