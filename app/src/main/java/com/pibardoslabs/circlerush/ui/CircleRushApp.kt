package com.pibardoslabs.circlerush.ui

import android.content.Context
import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.pibardoslabs.circlerush.CircleRushApplication
import com.pibardoslabs.circlerush.R
import com.pibardoslabs.circlerush.ui.components.BrandBackdrop
import com.pibardoslabs.circlerush.ui.game.GameScreen
import com.pibardoslabs.circlerush.ui.profile.ProfileScreen
import com.pibardoslabs.circlerush.ui.ranking.RankingScreen
import com.pibardoslabs.circlerush.ui.theme.CircleRushTheme
import com.pibardoslabs.circlerush.ui.theme.PibardosColors
import java.util.Locale

private enum class AppTab(
    @StringRes val labelRes: Int,
    @DrawableRes val iconRes: Int
) {
    PLAY(R.string.tab_play, R.drawable.ic_play_circle),
    RANKING(R.string.tab_ranking, R.drawable.ic_ranking),
    PROFILE(R.string.tab_profile, R.drawable.ic_person)
}

@Composable
fun CircleRushApp() {
    val context = LocalContext.current
    val app = context.applicationContext as CircleRushApplication
    val onboarding = remember {
        context.getSharedPreferences("circlerush_onboarding", Context.MODE_PRIVATE)
    }
    var selectedTabName by rememberSaveable { mutableStateOf(AppTab.PLAY.name) }
    var showTutorial by remember { mutableStateOf(!onboarding.getBoolean("tutorial_seen", false)) }
    val selectedTab = AppTab.valueOf(selectedTabName)

    LaunchedEffect(Unit) {
        app.container.circleRushRepository.retryPendingSubmissions()
    }

    Box(modifier = Modifier.fillMaxSize().background(PibardosColors.Ink)) {
        BrandBackdrop(modifier = Modifier.matchParentSize())
        Box(modifier = Modifier.fillMaxSize().systemBarsPadding()) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(bottom = 74.dp)
            ) {
                when (selectedTab) {
                    AppTab.PLAY -> GameScreen()
                    AppTab.RANKING -> RankingScreen()
                    AppTab.PROFILE -> ProfileScreen()
                }
            }
            BrandBottomBar(
                selectedTab = selectedTab,
                onSelect = { selectedTabName = it.name },
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .padding(horizontal = 20.dp)
                    .padding(bottom = 8.dp)
            )
        }

        if (showTutorial) {
            TutorialOverlay(
                onDismiss = {
                    onboarding.edit().putBoolean("tutorial_seen", true).apply()
                    showTutorial = false
                }
            )
        }
    }
}

@Composable
private fun TutorialOverlay(onDismiss: () -> Unit) {
    val interactionSource = remember { MutableInteractionSource() }
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(PibardosColors.Ink.copy(alpha = 0.90f))
            .clickable(
                interactionSource = interactionSource,
                indication = null,
                onClick = {}
            )
            .systemBarsPadding()
            .padding(24.dp),
        contentAlignment = Alignment.Center
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(24.dp))
                .background(PibardosColors.Surface)
                .border(1.dp, PibardosColors.Orange.copy(alpha = 0.55f), RoundedCornerShape(24.dp))
                .padding(22.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Text(
                text = stringResource(R.string.tutorial_title).uppercase(Locale.US),
                style = MaterialTheme.typography.headlineMedium,
                color = PibardosColors.Cream
            )
            TutorialStep(1, stringResource(R.string.tutorial_step1))
            TutorialStep(2, stringResource(R.string.tutorial_step2))
            TutorialStep(3, stringResource(R.string.tutorial_step3))
            Button(
                onClick = onDismiss,
                modifier = Modifier.fillMaxWidth().height(50.dp),
                shape = RoundedCornerShape(999.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = PibardosColors.Orange,
                    contentColor = PibardosColors.Ink
                )
            ) {
                Text(
                    text = stringResource(R.string.tutorial_button),
                    fontWeight = FontWeight.Bold,
                    fontSize = 15.sp
                )
            }
        }
    }
}

@Composable
private fun TutorialStep(number: Int, text: String) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.Top,
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Box(
            modifier = Modifier
                .size(24.dp)
                .clip(CircleShape)
                .background(PibardosColors.Orange.copy(alpha = 0.18f)),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = number.toString(),
                style = MaterialTheme.typography.labelMedium,
                color = PibardosColors.OrangeBright
            )
        }
        Spacer(modifier = Modifier.width(2.dp))
        Text(
            text = text,
            style = MaterialTheme.typography.bodyMedium,
            color = PibardosColors.CreamDim,
            modifier = Modifier.weight(1f)
        )
    }
}

@Composable
private fun BrandBottomBar(
    selectedTab: AppTab,
    onSelect: (AppTab) -> Unit,
    modifier: Modifier = Modifier
) {
    val barShape = RoundedCornerShape(22.dp)
    Row(
        modifier = modifier
            .fillMaxWidth()
            .height(58.dp)
            .clip(barShape)
            .background(PibardosColors.Surface.copy(alpha = 0.96f))
            .border(1.dp, PibardosColors.LineDark, barShape)
            .padding(6.dp),
        horizontalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        AppTab.entries.forEach { tab ->
            val selected = tab == selectedTab
            val itemShape = RoundedCornerShape(16.dp)
            Row(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxSize()
                    .clip(itemShape)
                    .background(
                        if (selected) PibardosColors.Orange.copy(alpha = 0.16f)
                        else Color.Transparent
                    )
                    .border(
                        1.dp,
                        if (selected) PibardosColors.Orange.copy(alpha = 0.55f)
                        else Color.Transparent,
                        itemShape
                    )
                    .clickable { onSelect(tab) },
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.Center
            ) {
                Icon(
                    painter = painterResource(tab.iconRes),
                    contentDescription = null,
                    tint = if (selected) PibardosColors.OrangeBright else PibardosColors.MutedDark,
                    modifier = Modifier.size(18.dp)
                )
                Text(
                    text = stringResource(tab.labelRes).uppercase(Locale.US),
                    style = MaterialTheme.typography.labelSmall,
                    color = if (selected) PibardosColors.OrangeBright else PibardosColors.MutedDark,
                    modifier = Modifier.padding(start = 6.dp)
                )
            }
        }
    }
}

@Preview(showBackground = true)
@Composable
private fun CircleRushAppPreview() {
    CircleRushTheme {
        Box(modifier = Modifier.fillMaxSize().background(PibardosColors.Ink)) {
            BrandBackdrop(modifier = Modifier.matchParentSize())
            Text(text = "CircleRush", color = PibardosColors.Cream)
        }
    }
}
