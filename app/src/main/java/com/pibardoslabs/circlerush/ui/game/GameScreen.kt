package com.pibardoslabs.circlerush.ui.game

import android.content.Intent
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.lifecycle.viewmodel.compose.viewModel
import com.pibardoslabs.circlerush.CircleRushApplication
import com.pibardoslabs.circlerush.R
import com.pibardoslabs.circlerush.domain.model.Achievement
import com.pibardoslabs.circlerush.domain.model.DrawingPoint
import com.pibardoslabs.circlerush.domain.model.GameMode
import com.pibardoslabs.circlerush.domain.model.gradeForScore
import com.pibardoslabs.circlerush.domain.scoring.AnalysisError
import com.pibardoslabs.circlerush.domain.scoring.CircleAnalysisMetrics
import com.pibardoslabs.circlerush.ui.components.AdBanner
import com.pibardoslabs.circlerush.ui.components.BrandBackdrop
import com.pibardoslabs.circlerush.ui.components.BrandHeader
import com.pibardoslabs.circlerush.ui.components.BrandTag
import com.pibardoslabs.circlerush.ui.components.SoundCue
import com.pibardoslabs.circlerush.ui.components.achievementDescriptionRes
import com.pibardoslabs.circlerush.ui.components.achievementTitleRes
import com.pibardoslabs.circlerush.ui.components.playSound
import com.pibardoslabs.circlerush.ui.components.remoteErrorText
import com.pibardoslabs.circlerush.ui.theme.CircleRushTheme
import com.pibardoslabs.circlerush.ui.theme.PibardosColors
import kotlinx.coroutines.delay
import java.util.Locale
import kotlin.math.roundToInt
import kotlin.random.Random

private const val SPEED_MODE_LIMIT_MS = 1_000L

@Composable
fun GameScreen() {
    val app = LocalContext.current.applicationContext as CircleRushApplication
    val factory = remember(app) {
        GameViewModel.Factory(
            bestScoreRepository = app.container.bestScoreRepository,
            remoteRepository = app.container.circleRushRepository,
            historyRepository = app.container.gameHistoryRepository,
            achievementRepository = app.container.achievementRepository
        )
    }
    val viewModel: GameViewModel = viewModel(factory = factory)
    val uiState by viewModel.uiState.collectAsState()

    LaunchedEffect(Unit) {
        viewModel.syncWithLocalState()
    }

    GameScreenContent(
        uiState = uiState,
        onDrawStarted = viewModel::onDrawStarted,
        onDrawCompleted = viewModel::onDrawCompleted,
        onDrawCancelled = viewModel::onDrawCancelled,
        onDrawTimedOut = viewModel::onDrawTimedOut,
        onModeSelected = viewModel::selectMode
    )
}

@Composable
internal fun GameScreenContent(
    uiState: GameUiState,
    onDrawStarted: () -> Unit,
    onDrawCompleted: (List<DrawingPoint>) -> Unit,
    onDrawCancelled: () -> Unit,
    onDrawTimedOut: () -> Unit,
    onModeSelected: (GameMode) -> Unit
) {
    val context = LocalContext.current
    val shareNoRankText = stringResource(R.string.share_no_rank)
    val drawingViewHolder = remember { DrawingViewHolder() }
    val currentOnDrawStarted = rememberUpdatedState(onDrawStarted)
    val currentOnDrawCompleted = rememberUpdatedState(onDrawCompleted)
    val currentOnDrawCancelled = rememberUpdatedState(onDrawCancelled)
    val currentOnDrawTimedOut = rememberUpdatedState(onDrawTimedOut)
    val haptics = LocalHapticFeedback.current
    val animatedScore = remember { Animatable(0f) }
    var currentAchievement by remember { mutableStateOf<Achievement?>(null) }

    LaunchedEffect(uiState.achievementEventId, uiState.score) {
        val unlocked = uiState.newAchievements
        if (uiState.score == null || unlocked.isEmpty()) {
            currentAchievement = null
            return@LaunchedEffect
        }
        for (achievement in unlocked) {
            currentAchievement = achievement
            playSound(context, SoundCue.ACHIEVEMENT)
            delay(2600L)
        }
        currentAchievement = null
    }

    LaunchedEffect(uiState.score) {
        val target = uiState.score
        if (target != null) {
            animatedScore.snapTo(0f)
            animatedScore.animateTo(
                targetValue = target.toFloat(),
                animationSpec = tween(durationMillis = 650, easing = FastOutSlowInEasing)
            )
        }
    }

    LaunchedEffect(uiState.score, uiState.isNewBest) {
        if (uiState.score != null) {
            haptics.performHapticFeedback(
                if (uiState.isNewBest) HapticFeedbackType.LongPress else HapticFeedbackType.TextHandleMove
            )
        }
    }

    LaunchedEffect(uiState.score, uiState.error, uiState.isNewBest) {
        when {
            uiState.error != null -> playSound(context, SoundCue.ERROR)
            uiState.score != null -> playSound(
                context,
                if (uiState.isNewBest) SoundCue.NEW_BEST else SoundCue.SUCCESS
            )
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 20.dp, vertical = 10.dp)
    ) {
        Column(
            modifier = Modifier.fillMaxSize(),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            BrandHeader(
                titleFirst = stringResource(R.string.game_title_circle),
                titleAccent = stringResource(R.string.game_title_rush),
                subtitle = stringResource(R.string.game_hint)
            )

            ModeSelector(
                selected = uiState.mode,
                onSelect = { mode ->
                    if (mode != uiState.mode) {
                        drawingViewHolder.view?.clearDrawing()
                        onModeSelected(mode)
                    }
                }
            )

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
                    mode = uiState.mode,
                    drawingViewHolder = drawingViewHolder,
                    onDrawStarted = { currentOnDrawStarted.value() },
                    onDrawCompleted = { currentOnDrawCompleted.value(it) },
                    onDrawCancelled = { currentOnDrawCancelled.value() },
                    onDrawTimedOut = { currentOnDrawTimedOut.value() }
                )
            }

            ScoreRow(
                score = uiState.score,
                animatedScore = animatedScore.value.toDouble(),
                bestScore = uiState.bestScore
            )

            ResultArea(
                uiState = uiState,
                onShare = {
                    val score = uiState.score ?: return@ResultArea
                    val rankText = uiState.globalRank?.let { "#$it" } ?: shareNoRankText
                    val message = context.getString(
                        R.string.share_result_text,
                        formatScore(score),
                        formatScore(uiState.bestScore),
                        rankText
                    )
                    val intent = Intent(Intent.ACTION_SEND).apply {
                        type = "text/plain"
                        putExtra(Intent.EXTRA_TEXT, message)
                    }
                    context.startActivity(
                        Intent.createChooser(intent, context.getString(R.string.share_result_title))
                    )
                }
            )

            AdBanner()
        }

        CelebrationConfetti(
            visible = uiState.isNewBest && uiState.score != null,
            modifier = Modifier.matchParentSize()
        )

        currentAchievement?.let { achievement ->
            AchievementToast(
                achievement = achievement,
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .padding(top = 68.dp)
            )
        }
    }
}

@Composable
private fun AchievementToast(
    achievement: Achievement,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(18.dp))
            .background(PibardosColors.Surface2.copy(alpha = 0.98f))
            .border(1.5.dp, PibardosColors.Amber, RoundedCornerShape(18.dp))
            .padding(horizontal = 14.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Box(
            modifier = Modifier
                .size(40.dp)
                .clip(RoundedCornerShape(12.dp))
                .background(PibardosColors.Amber.copy(alpha = 0.16f))
                .border(1.dp, PibardosColors.Amber.copy(alpha = 0.6f), RoundedCornerShape(12.dp)),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = "★",
                color = PibardosColors.Amber,
                fontSize = 20.sp,
                fontWeight = FontWeight.Bold
            )
        }
        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            Text(
                text = stringResource(R.string.achievement_unlocked_label).uppercase(Locale.US),
                style = MaterialTheme.typography.labelSmall,
                color = PibardosColors.Amber
            )
            Text(
                text = stringResource(achievementTitleRes(achievement)),
                style = MaterialTheme.typography.titleLarge.copy(fontSize = 18.sp),
                color = PibardosColors.Cream
            )
            Text(
                text = stringResource(achievementDescriptionRes(achievement)),
                style = MaterialTheme.typography.bodySmall,
                color = PibardosColors.MutedDark
            )
        }
    }
}

@Composable
private fun ModeSelector(
    selected: GameMode,
    onSelect: (GameMode) -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        GameMode.entries.forEach { mode ->
            val isSelected = mode == selected
            val shape = RoundedCornerShape(999.dp)
            val label = when (mode) {
                GameMode.NORMAL -> R.string.mode_normal
                GameMode.NO_GUIDE -> R.string.mode_no_guide
                GameMode.SPEED -> R.string.mode_speed
            }
            Box(
                modifier = Modifier
                    .weight(1f)
                    .height(34.dp)
                    .clip(shape)
                    .background(
                        if (isSelected) PibardosColors.Orange
                        else PibardosColors.Surface.copy(alpha = 0.85f)
                    )
                    .border(
                        1.dp,
                        if (isSelected) PibardosColors.OrangeBright else PibardosColors.LineDark,
                        shape
                    )
                    .clickable { onSelect(mode) },
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = stringResource(label).uppercase(Locale.US),
                    style = MaterialTheme.typography.labelSmall,
                    color = if (isSelected) PibardosColors.Ink else PibardosColors.MutedDark,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

@Composable
private fun DrawingCard(
    size: Dp,
    mode: GameMode,
    drawingViewHolder: DrawingViewHolder,
    onDrawStarted: () -> Unit,
    onDrawCompleted: (List<DrawingPoint>) -> Unit,
    onDrawCancelled: () -> Unit,
    onDrawTimedOut: () -> Unit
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

                                override fun onDrawingTimedOut() {
                                    onDrawTimedOut()
                                }
                            })
                            drawingViewHolder.view = this
                        }
                    },
                    update = { view ->
                        view.setShowGuide(mode != GameMode.NO_GUIDE)
                        view.setMaxDurationMs(if (mode == GameMode.SPEED) SPEED_MODE_LIMIT_MS else 0L)
                    },
                    modifier = Modifier.fillMaxSize()
                )
            }
        }
    }
}

@Composable
private fun ScoreRow(score: Double?, animatedScore: Double, bestScore: Double) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        ScoreCard(
            modifier = Modifier.weight(1f),
            label = stringResource(R.string.current_score),
            value = if (score != null) formatScore(animatedScore) else stringResource(R.string.empty_score),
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
            .padding(horizontal = 14.dp, vertical = 8.dp),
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
                fontSize = 25.sp,
                lineHeight = 27.sp
            ),
            color = valueColor
        )
    }
}

@Composable
private fun ResultArea(
    uiState: GameUiState,
    onShare: () -> Unit
) {
    val shape = RoundedCornerShape(18.dp)

    Box(modifier = Modifier.fillMaxWidth().heightIn(min = 104.dp)) {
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
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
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
                        GradeBadge(grade = gradeForScore(uiState.score))
                        if (uiState.isNewBest) {
                            BrandTag(
                                text = stringResource(R.string.new_personal_best),
                                accent = PibardosColors.Amber
                            )
                        }
                    }

                    uiState.metrics?.let { MetricsRow(metrics = it) }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        val status = when {
                            uiState.isSyncing -> stringResource(R.string.sync_in_progress)
                            uiState.syncError != null -> remoteErrorText(uiState.syncError)
                            uiState.globalRank != null -> stringResource(
                                R.string.global_rank_format,
                                uiState.globalRank
                            )

                            else -> ""
                        }
                        Text(
                            text = status,
                            style = MaterialTheme.typography.labelSmall,
                            color = when {
                                uiState.syncError != null -> PibardosColors.Error
                                uiState.globalRank != null -> PibardosColors.Amber
                                else -> PibardosColors.MutedDark
                            },
                            maxLines = 2,
                            modifier = Modifier.weight(1f)
                        )
                        SharePillButton(onClick = onShare)
                    }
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
private fun GradeBadge(grade: String) {
    val accent = when (grade) {
        "S" -> PibardosColors.Amber
        "A" -> PibardosColors.OrangeBright
        "B" -> PibardosColors.OrangeSoft
        "C" -> PibardosColors.CreamDim
        else -> PibardosColors.Error
    }
    Box(
        modifier = Modifier
            .size(30.dp)
            .clip(RoundedCornerShape(10.dp))
            .background(accent.copy(alpha = 0.15f))
            .border(1.dp, accent.copy(alpha = 0.65f), RoundedCornerShape(10.dp)),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = grade,
            style = MaterialTheme.typography.titleLarge.copy(fontSize = 16.sp),
            color = accent
        )
    }
}

@Composable
private fun SharePillButton(onClick: () -> Unit) {
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(999.dp))
            .background(PibardosColors.Surface2.copy(alpha = 0.9f))
            .border(1.dp, PibardosColors.Orange.copy(alpha = 0.55f), RoundedCornerShape(999.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 6.dp)
    ) {
        Text(
            text = stringResource(R.string.share_result_button),
            style = MaterialTheme.typography.labelSmall,
            color = PibardosColors.OrangeBright
        )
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
            .padding(horizontal = 8.dp, vertical = 6.dp),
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
            style = MaterialTheme.typography.titleLarge.copy(fontSize = 14.sp),
            color = accent
        )
    }
}

private data class ConfettiParticle(
    val x: Float,
    val y: Float,
    val speed: Float,
    val radius: Float,
    val phase: Float,
    val color: Color
)

@Composable
private fun CelebrationConfetti(
    visible: Boolean,
    modifier: Modifier = Modifier
) {
    val progress = remember { Animatable(0f) }
    val particles = remember {
        val palette = listOf(
            PibardosColors.Orange,
            PibardosColors.OrangeBright,
            PibardosColors.Amber,
            PibardosColors.OrangeSoft,
            PibardosColors.Cream
        )
        val random = Random(42)
        List(28) { index ->
            ConfettiParticle(
                x = random.nextFloat(),
                y = -0.1f + random.nextFloat() * 0.2f,
                speed = 0.7f + random.nextFloat() * 0.8f,
                radius = 4f + random.nextFloat() * 5f,
                phase = random.nextFloat() * 6.28f,
                color = palette[index % palette.size]
            )
        }
    }

    LaunchedEffect(visible) {
        if (visible) {
            progress.snapTo(0f)
            progress.animateTo(1f, tween(durationMillis = 1500, easing = LinearEasing))
        } else {
            progress.snapTo(0f)
        }
    }

    Canvas(modifier = modifier) {
        val p = progress.value
        if (p <= 0f || p >= 1f) return@Canvas
        val alpha = (1f - p).coerceIn(0f, 1f)
        particles.forEach { particle ->
            val x = (particle.x + kotlin.math.sin(p * 5f + particle.phase) * 0.05f) * size.width
            val y = (particle.y + p * particle.speed) * size.height
            if (y in -20f..(size.height + 20f)) {
                drawCircle(
                    color = particle.color,
                    radius = particle.radius,
                    center = Offset(x, y),
                    alpha = alpha
                )
            }
        }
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
            AnalysisError.TOO_SLOW -> R.string.error_too_slow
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
        Box(modifier = Modifier.fillMaxSize().background(PibardosColors.Ink)) {
            BrandBackdrop(modifier = Modifier.matchParentSize())
            GameScreenContent(
                uiState = GameUiState(
                    score = 97.42,
                    bestScore = 98.10,
                    globalRank = 842,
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
                onDrawTimedOut = {},
                onModeSelected = {}
            )
        }
    }
}
