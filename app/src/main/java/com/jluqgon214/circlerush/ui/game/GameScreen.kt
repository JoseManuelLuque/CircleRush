package com.jluqgon214.circlerush.ui.game

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.lifecycle.viewmodel.compose.viewModel
import com.jluqgon214.circlerush.R
import com.jluqgon214.circlerush.data.repository.SharedPreferencesBestScoreRepository
import com.jluqgon214.circlerush.domain.model.DrawingPoint
import com.jluqgon214.circlerush.domain.scoring.AnalysisError
import com.jluqgon214.circlerush.domain.scoring.CircleAnalysisMetrics
import com.jluqgon214.circlerush.ui.theme.CircleRushTheme
import com.jluqgon214.circlerush.ui.theme.PibardosColors
import java.util.Locale
import kotlin.math.roundToInt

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
    val haptics = LocalHapticFeedback.current

    LaunchedEffect(uiState.score, uiState.isNewBest) {
        if (uiState.score != null) {
            haptics.performHapticFeedback(
                if (uiState.isNewBest) HapticFeedbackType.LongPress else HapticFeedbackType.TextHandleMove
            )
        }
    }

    Box(modifier = Modifier.fillMaxSize().background(PibardosColors.Ink)) {
        BrandBackdrop(modifier = Modifier.matchParentSize())

        Box(
            modifier = Modifier
                .fillMaxSize()
                .systemBarsPadding()
                .padding(horizontal = 20.dp, vertical = 12.dp)
        ) {
            Column(
                modifier = Modifier.fillMaxSize(),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                BrandHeader()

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

                    DrawingCard(
                        size = canvasSide,
                        drawingViewHolder = drawingViewHolder,
                        onDrawStarted = { currentOnDrawStarted.value() },
                        onDrawCompleted = { currentOnDrawCompleted.value(it) },
                        onDrawCancelled = { currentOnDrawCancelled.value() }
                    )
                }

                ScoreRow(
                    score = uiState.score,
                    bestScore = uiState.bestScore
                )

                ResultArea(
                    uiState = uiState
                )

                Button(
                    onClick = {
                        drawingViewHolder.view?.clearDrawing()
                        onTryAgain()
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(54.dp),
                    shape = RoundedCornerShape(999.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = PibardosColors.Orange,
                        contentColor = PibardosColors.Ink
                    ),
                    contentPadding = PaddingValues(horizontal = 24.dp),
                    elevation = ButtonDefaults.buttonElevation(
                        defaultElevation = 0.dp,
                        pressedElevation = 0.dp,
                        disabledElevation = 0.dp,
                        hoveredElevation = 0.dp,
                        focusedElevation = 0.dp
                    )
                ) {
                    Text(
                        text = stringResource(R.string.try_again),
                        fontFamily = MaterialTheme.typography.labelLarge.fontFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = 16.sp
                    )
                }
            }
        }
    }
}

@Composable
private fun BrandBackdrop(modifier: Modifier = Modifier) {
    Canvas(modifier = modifier) {
        drawRect(color = PibardosColors.Ink)
        drawRect(
            brush = Brush.radialGradient(
                colors = listOf(PibardosColors.Orange.copy(alpha = 0.22f), Color.Transparent),
                center = Offset(size.width * 0.9f, size.height * 0.12f),
                radius = size.width * 0.85f
            )
        )
        drawRect(
            brush = Brush.radialGradient(
                colors = listOf(PibardosColors.Amber.copy(alpha = 0.10f), Color.Transparent),
                center = Offset(size.width * 0.05f, size.height * 0.95f),
                radius = size.width * 0.8f
            )
        )

        val step = 56.dp.toPx()
        val lineColor = PibardosColors.Cream.copy(alpha = 0.05f)
        var x = 0f
        while (x < size.width) {
            drawLine(lineColor, Offset(x, 0f), Offset(x, size.height), strokeWidth = 1f)
            x += step
        }
        var y = 0f
        while (y < size.height) {
            drawLine(lineColor, Offset(0f, y), Offset(size.width, y), strokeWidth = 1f)
            y += step
        }
    }
}

@Composable
private fun BrandHeader() {
    val brandText = stringResource(R.string.brand_name).uppercase(Locale.US)
    val labsStart = brandText.indexOf("LABS").coerceAtLeast(0)
    val styledBrand = buildAnnotatedString {
        append(brandText.substring(0, labsStart))
        withStyle(SpanStyle(color = PibardosColors.OrangeBright)) {
            append(brandText.substring(labsStart))
        }
    }

    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.Top
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Box(
                    modifier = Modifier
                        .width(26.dp)
                        .height(3.dp)
                        .clip(RoundedCornerShape(2.dp))
                        .background(PibardosColors.Orange)
                )
                Text(
                    text = styledBrand,
                    style = MaterialTheme.typography.labelSmall,
                    color = PibardosColors.CreamDim
                )
            }

            Row(verticalAlignment = Alignment.Bottom) {
                Text(
                    text = stringResource(R.string.game_title_circle).uppercase(Locale.US),
                    style = MaterialTheme.typography.headlineLarge.copy(
                        fontSize = 32.sp,
                        lineHeight = 32.sp,
                        letterSpacing = (-0.7).sp
                    ),
                    color = PibardosColors.Cream
                )
                Spacer(modifier = Modifier.width(7.dp))
                Text(
                    text = stringResource(R.string.game_title_rush).uppercase(Locale.US),
                    style = MaterialTheme.typography.headlineLarge.copy(
                        fontSize = 32.sp,
                        lineHeight = 32.sp,
                        letterSpacing = (-0.7).sp
                    ),
                    color = PibardosColors.Orange
                )
            }

            Text(
                text = stringResource(R.string.game_hint),
                style = MaterialTheme.typography.bodyMedium,
                color = PibardosColors.MutedDark
            )
        }

        Box(
            modifier = Modifier
                .padding(top = 2.dp)
                .clip(RoundedCornerShape(999.dp))
                .background(PibardosColors.Surface.copy(alpha = 0.85f))
                .border(1.dp, PibardosColors.LineDark, RoundedCornerShape(999.dp))
                .padding(horizontal = 10.dp, vertical = 6.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(6.dp)
                        .clip(CircleShape)
                        .background(PibardosColors.Orange)
                )
                Text(
                    text = stringResource(R.string.brand_badge),
                    style = MaterialTheme.typography.labelSmall,
                    color = PibardosColors.MutedDark
                )
            }
        }
    }
}

@Composable
private fun DrawingCard(
    size: androidx.compose.ui.unit.Dp,
    drawingViewHolder: DrawingViewHolder,
    onDrawStarted: () -> Unit,
    onDrawCompleted: (List<DrawingPoint>) -> Unit,
    onDrawCancelled: () -> Unit
) {
    val shape = RoundedCornerShape(24.dp)
    Box(modifier = Modifier.size(size)) {
        Box(
            modifier = Modifier
                .matchParentSize()
                .padding(start = 6.dp, top = 6.dp)
                .clip(shape)
                .background(PibardosColors.Orange.copy(alpha = 0.88f))
        )
        Card(
            modifier = Modifier
                .matchParentSize()
                .padding(end = 6.dp, bottom = 6.dp),
            shape = shape,
            colors = CardDefaults.cardColors(containerColor = PibardosColors.Surface),
            elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
            border = BorderStroke(1.dp, PibardosColors.Cream.copy(alpha = 0.14f))
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(11.dp)
                    .clip(RoundedCornerShape(17.dp))
                    .background(PibardosColors.Ink2)
                    .border(1.dp, PibardosColors.LineDark, RoundedCornerShape(17.dp))
            ) {
                AndroidView(
                    factory = { context ->
                        CircleDrawingView(context).apply {
                            setOnDrawingCompleteListener(object : CircleDrawingView.OnDrawingCompleteListener {
                                override fun onDrawStarted() {
                                    onDrawStarted()
                                }

                                override fun onDrawingCompleted(points: List<DrawingPoint>) {
                                    onDrawCompleted(points)
                                }

                                override fun onDrawingCancelled() {
                                    onDrawCancelled()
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
}

@Composable
private fun ScoreRow(score: Double?, bestScore: Double) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        ScoreCard(
            modifier = Modifier.weight(1f),
            label = stringResource(R.string.current_score),
            value = score?.let { formatScore(it) } ?: stringResource(R.string.empty_score),
            valueColor = if (score != null) PibardosColors.OrangeBright else PibardosColors.MutedDark
        )
        ScoreCard(
            modifier = Modifier.weight(1f),
            label = stringResource(R.string.best_score),
            value = formatScore(bestScore),
            valueColor = if (bestScore > 0.0) PibardosColors.Amber else PibardosColors.CreamDim
        )
    }
}

@Composable
private fun ScoreCard(
    label: String,
    value: String,
    valueColor: Color,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(18.dp))
            .background(PibardosColors.Surface.copy(alpha = 0.92f))
            .border(1.dp, PibardosColors.LineDark, RoundedCornerShape(18.dp))
            .padding(horizontal = 14.dp, vertical = 10.dp),
        verticalArrangement = Arrangement.spacedBy(2.dp)
    ) {
        Text(
            text = label.uppercase(Locale.US),
            style = MaterialTheme.typography.labelSmall,
            color = PibardosColors.MutedDark
        )
        Text(
            text = value,
            style = MaterialTheme.typography.headlineMedium.copy(
                fontSize = 26.sp,
                lineHeight = 28.sp
            ),
            color = valueColor
        )
    }
}

@Composable
private fun ResultArea(uiState: GameUiState) {
    val shape = RoundedCornerShape(18.dp)

    Box(modifier = Modifier.fillMaxWidth().heightIn(min = 96.dp)) {
        when {
            uiState.error != null -> {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(shape)
                        .background(PibardosColors.Error.copy(alpha = 0.10f))
                        .border(1.dp, PibardosColors.Error.copy(alpha = 0.45f), shape)
                        .padding(horizontal = 14.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .width(3.dp)
                            .height(34.dp)
                            .clip(RoundedCornerShape(2.dp))
                            .background(PibardosColors.Error)
                    )
                    Spacer(modifier = Modifier.width(12.dp))
                    Text(
                        text = errorMessage(uiState.error),
                        style = MaterialTheme.typography.bodyLarge,
                        color = PibardosColors.Cream
                    )
                }
            }

            uiState.score != null -> {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = stringResource(scoreFeedbackRes(uiState.score)),
                            style = MaterialTheme.typography.bodyLarge,
                            fontWeight = FontWeight.Bold,
                            color = PibardosColors.Cream,
                            modifier = Modifier.weight(1f)
                        )
                        if (uiState.isNewBest) {
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(999.dp))
                                    .background(PibardosColors.Amber.copy(alpha = 0.14f))
                                    .border(
                                        1.dp,
                                        PibardosColors.Amber.copy(alpha = 0.55f),
                                        RoundedCornerShape(999.dp)
                                    )
                                    .padding(horizontal = 10.dp, vertical = 5.dp)
                            ) {
                                Text(
                                    text = stringResource(R.string.new_personal_best).uppercase(Locale.US),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = PibardosColors.Amber
                                )
                            }
                        }
                    }

                    uiState.metrics?.let { MetricsRow(metrics = it) }
                }
            }

            else -> {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(shape)
                        .background(PibardosColors.Surface.copy(alpha = 0.7f))
                        .border(1.dp, PibardosColors.LineDark, shape)
                        .padding(horizontal = 14.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .width(3.dp)
                            .height(34.dp)
                            .clip(RoundedCornerShape(2.dp))
                            .background(PibardosColors.Orange)
                    )
                    Spacer(modifier = Modifier.width(12.dp))
                    Text(
                        text = stringResource(R.string.draw_a_circle_hint),
                        style = MaterialTheme.typography.bodyMedium,
                        color = PibardosColors.MutedDark
                    )
                }
            }
        }
    }
}

@Composable
private fun MetricsRow(metrics: CircleAnalysisMetrics) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        MetricChip(
            modifier = Modifier.weight(1f),
            label = stringResource(R.string.metric_trace),
            value = formatMetric(metrics.radialScore),
            accent = PibardosColors.OrangeBright
        )
        MetricChip(
            modifier = Modifier.weight(1f),
            label = stringResource(R.string.metric_closure),
            value = formatMetric(metrics.closureScore),
            accent = PibardosColors.Amber
        )
        MetricChip(
            modifier = Modifier.weight(1f),
            label = stringResource(R.string.metric_shape),
            value = formatMetric(metrics.roundnessScore),
            accent = PibardosColors.OrangeSoft
        )
    }
}

@Composable
private fun MetricChip(
    label: String,
    value: String,
    accent: Color,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier
            .clip(RoundedCornerShape(14.dp))
            .background(PibardosColors.Surface2.copy(alpha = 0.85f))
            .border(1.dp, PibardosColors.LineDark, RoundedCornerShape(14.dp))
            .padding(horizontal = 10.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(
            text = label.uppercase(Locale.US),
            style = MaterialTheme.typography.labelSmall,
            color = PibardosColors.MutedDark
        )
        Text(
            text = value,
            style = MaterialTheme.typography.titleLarge.copy(fontSize = 15.sp),
            color = accent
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

private fun formatMetric(value: Double): String {
    return "${(value.coerceIn(0.0, 1.0) * 100).roundToInt()}%"
}

private class DrawingViewHolder {
    var view: CircleDrawingView? = null
}

@Preview(showBackground = true)
@Composable
private fun GameScreenPreview() {
    CircleRushTheme {
        GameScreenContent(
            uiState = GameUiState(
                score = 97.42,
                bestScore = 98.10,
                metrics = CircleAnalysisMetrics(
                    centerX = 0.5,
                    centerY = 0.5,
                    radius = 0.25,
                    radialErrorRatio = 0.01,
                    closureErrorRatio = 0.01,
                    coverageTurns = 1.0,
                    roundness = 0.99,
                    smoothness = 0.99,
                    radialScore = 0.97,
                    closureScore = 0.98,
                    coverageScore = 1.0,
                    roundnessScore = 0.99,
                    smoothnessScore = 1.0
                )
            ),
            onDrawStarted = {},
            onDrawCompleted = {},
            onDrawCancelled = {},
            onTryAgain = {}
        )
    }
}
