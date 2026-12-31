package com.pibardoslabs.circlerush.ui.profile

import android.app.Activity
import android.widget.Toast
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.pibardoslabs.circlerush.CircleRushApplication
import com.pibardoslabs.circlerush.R
import com.pibardoslabs.circlerush.domain.model.GameHistoryEntry
import com.pibardoslabs.circlerush.domain.model.GameMode
import com.pibardoslabs.circlerush.domain.model.PlayerProfile
import com.pibardoslabs.circlerush.domain.model.gradeForScore
import com.pibardoslabs.circlerush.ui.components.AdsConsentManager
import com.pibardoslabs.circlerush.ui.components.BrandHeader
import com.pibardoslabs.circlerush.ui.components.BrandTag
import com.pibardoslabs.circlerush.ui.components.SoundSettings
import com.pibardoslabs.circlerush.ui.components.remoteErrorText
import com.pibardoslabs.circlerush.ui.ranking.brandTextFieldColors
import com.pibardoslabs.circlerush.ui.theme.PibardosColors
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale

@Composable
fun ProfileScreen() {
    val app = LocalContext.current.applicationContext as CircleRushApplication
    val factory = remember(app) {
        ProfileViewModel.Factory(
            app.container.circleRushRepository,
            app.container.gameHistoryRepository,
            clearLocalData = { app.container.clearLocalData() }
        )
    }
    val viewModel: ProfileViewModel = viewModel(factory = factory)
    val state by viewModel.uiState.collectAsState()
    val context = LocalContext.current
    val clipboard = LocalClipboardManager.current
    var usernameInput by rememberSaveable { mutableStateOf("") }
    var soundEnabled by remember { mutableStateOf(SoundSettings.isEnabled(context)) }

    LaunchedEffect(Unit) {
        viewModel.refresh()
    }

    LaunchedEffect(state.profile?.username) {
        state.profile?.username?.let { usernameInput = it }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 20.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        BrandHeader(
            titleFirst = stringResource(R.string.profile_title_first),
            titleAccent = stringResource(R.string.profile_title_accent),
            subtitle = stringResource(R.string.profile_subtitle)
        )

        val profile = state.profile
        when {
            state.accountDeleted -> {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f)
                        .clip(RoundedCornerShape(18.dp))
                        .background(PibardosColors.Surface.copy(alpha = 0.92f))
                        .border(1.dp, PibardosColors.Orange.copy(alpha = 0.45f), RoundedCornerShape(18.dp))
                        .padding(20.dp),
                    verticalArrangement = Arrangement.Center,
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(
                        text = stringResource(R.string.profile_deleted_title),
                        style = MaterialTheme.typography.titleLarge,
                        color = PibardosColors.Cream
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = stringResource(R.string.profile_deleted_desc),
                        style = MaterialTheme.typography.bodyMedium,
                        color = PibardosColors.MutedDark
                    )
                    Spacer(modifier = Modifier.height(14.dp))
                    Button(
                        onClick = {
                            viewModel.refresh()
                        },
                        shape = RoundedCornerShape(999.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = PibardosColors.Orange,
                            contentColor = PibardosColors.Ink
                        )
                    ) {
                        Text(
                            text = stringResource(R.string.profile_new_player),
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }

            profile == null && state.isLoading -> {
                Box(
                    modifier = Modifier.fillMaxWidth().weight(1f),
                    contentAlignment = Alignment.Center
                ) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(34.dp),
                        color = PibardosColors.Orange,
                        strokeWidth = 3.dp
                    )
                }
            }

            profile == null && state.errorCode != null -> {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f)
                        .clip(RoundedCornerShape(18.dp))
                        .background(PibardosColors.Error.copy(alpha = 0.10f))
                        .border(1.dp, PibardosColors.Error.copy(alpha = 0.45f), RoundedCornerShape(18.dp))
                        .padding(18.dp),
                    verticalArrangement = Arrangement.Center,
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(
                        text = remoteErrorText(state.errorCode),
                        style = MaterialTheme.typography.bodyMedium,
                        color = PibardosColors.Cream
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    Button(
                        onClick = viewModel::refresh,
                        shape = RoundedCornerShape(999.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = PibardosColors.Orange,
                            contentColor = PibardosColors.Ink
                        )
                    ) {
                        Text(
                            text = stringResource(R.string.profile_retry),
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }

            profile != null -> {
                ProfileContent(
                    profile = profile,
                    usernameInput = usernameInput,
                    onUsernameChange = { value ->
                        usernameInput = value.take(20)
                        viewModel.clearSaveStatus()
                    },
                    isSaving = state.isSaving,
                    saveErrorCode = state.saveErrorCode,
                    saveSuccess = state.saveSuccess,
                    history = state.history,
                    averageScore = state.averageScore,
                    bestStreak = state.bestStreak,
                    friendCount = state.friendCount,
                    soundEnabled = soundEnabled,
                    onToggleSound = { enabled ->
                        SoundSettings.setEnabled(context, enabled)
                        soundEnabled = enabled
                    },
                    isDeletingAccount = state.isDeletingAccount,
                    deleteAccountError = state.deleteAccountError,
                    onDeleteAccount = viewModel::deleteAccount,
                    onShowPrivacyOptions = {
                        (context as? Activity)?.let { activity ->
                            AdsConsentManager.showPrivacyOptionsForm(activity)
                        }
                    },
                    onSaveUsername = { viewModel.updateUsername(usernameInput) },
                    onCopyCode = {
                        clipboard.setText(AnnotatedString(profile.friendCode))
                        Toast.makeText(context, R.string.friend_code_copied, Toast.LENGTH_SHORT).show()
                    },
                    modifier = Modifier.weight(1f)
                )
            }

            else -> {
                Text(
                    text = stringResource(R.string.error_network),
                    style = MaterialTheme.typography.bodyMedium,
                    color = PibardosColors.MutedDark
                )
            }
        }
    }
}

@Composable
private fun ProfileContent(
    profile: PlayerProfile,
    usernameInput: String,
    onUsernameChange: (String) -> Unit,
    isSaving: Boolean,
    saveErrorCode: String?,
    saveSuccess: Boolean,
    history: List<GameHistoryEntry>,
    averageScore: Double?,
    bestStreak: Int,
    friendCount: Int,
    soundEnabled: Boolean,
    onToggleSound: (Boolean) -> Unit,
    isDeletingAccount: Boolean,
    deleteAccountError: String?,
    onDeleteAccount: () -> Unit,
    onShowPrivacyOptions: () -> Unit,
    onSaveUsername: () -> Unit,
    onCopyCode: () -> Unit,
    modifier: Modifier = Modifier
) {
    val achievements = remember(profile, history, friendCount) {
        buildAchievements(profile, history, friendCount)
    }
    var showDeleteDialog by remember { mutableStateOf(false) }
    val context = LocalContext.current
    val privacyOptionsRequired = remember { AdsConsentManager.isPrivacyOptionsRequired(context) }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        CardBox {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(58.dp)
                        .clip(CircleShape)
                        .background(
                            Brush.linearGradient(
                                listOf(PibardosColors.Orange, PibardosColors.OrangeBright)
                            )
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = profile.username.take(1).uppercase(Locale.US).ifBlank { "?" },
                        style = MaterialTheme.typography.headlineMedium,
                        color = PibardosColors.Ink
                    )
                }
                Spacer(modifier = Modifier.width(14.dp))
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        text = profile.username,
                        style = MaterialTheme.typography.titleLarge.copy(fontSize = 22.sp),
                        color = PibardosColors.Cream,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    BrandTag(
                        text = stringResource(R.string.profile_anonymous_tag),
                        accent = PibardosColors.MutedDark
                    )
                }
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            StatCard(
                modifier = Modifier.weight(1f),
                label = stringResource(R.string.profile_stat_best),
                value = String.format(Locale.US, "%.2f%%", profile.bestScore),
                accent = PibardosColors.Amber
            )
            StatCard(
                modifier = Modifier.weight(1f),
                label = stringResource(R.string.profile_stat_games),
                value = profile.gamesPlayed.toString(),
                accent = PibardosColors.Cream
            )
            StatCard(
                modifier = Modifier.weight(1f),
                label = stringResource(R.string.profile_stat_rank),
                value = profile.globalRank?.let { "#$it" } ?: stringResource(R.string.profile_no_rank),
                accent = PibardosColors.OrangeBright
            )
        }

        CardBox {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = stringResource(R.string.profile_history_title).uppercase(Locale.US),
                    style = MaterialTheme.typography.labelSmall,
                    color = PibardosColors.MutedDark
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    MiniStat(
                        modifier = Modifier.weight(1f),
                        label = stringResource(R.string.profile_stat_average),
                        value = averageScore?.let { String.format(Locale.US, "%.1f%%", it) }
                            ?: stringResource(R.string.profile_no_rank)
                    )
                    MiniStat(
                        modifier = Modifier.weight(1f),
                        label = stringResource(R.string.profile_stat_streak),
                        value = bestStreak.toString()
                    )
                    MiniStat(
                        modifier = Modifier.weight(1f),
                        label = stringResource(R.string.profile_stat_friends),
                        value = friendCount.toString()
                    )
                }

                if (history.isEmpty()) {
                    Text(
                        text = stringResource(R.string.profile_history_empty),
                        style = MaterialTheme.typography.bodySmall,
                        color = PibardosColors.MutedDark
                    )
                } else {
                    val recent = history.take(10)
                    HistoryChart(entries = recent.reversed())
                    val formatter = remember {
                        DateTimeFormatter.ofPattern("dd MMM · HH:mm", Locale.getDefault())
                    }
                    recent.forEach { entry ->
                        HistoryRow(entry = entry, formatter = formatter)
                    }
                }
            }
        }

        CardBox {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = stringResource(R.string.profile_achievements_title).uppercase(Locale.US),
                    style = MaterialTheme.typography.labelSmall,
                    color = PibardosColors.MutedDark
                )
                achievements.forEach { item ->
                    AchievementRow(item = item)
                }
            }
        }

        CardBox {
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(
                    text = stringResource(R.string.friend_code_share_title).uppercase(Locale.US),
                    style = MaterialTheme.typography.labelSmall,
                    color = PibardosColors.MutedDark
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = profile.friendCode,
                        style = MaterialTheme.typography.titleLarge.copy(
                            fontSize = 26.sp,
                            letterSpacing = 3.5.sp
                        ),
                        color = PibardosColors.OrangeBright
                    )
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(999.dp))
                            .background(PibardosColors.Orange.copy(alpha = 0.16f))
                            .border(1.dp, PibardosColors.Orange.copy(alpha = 0.55f), RoundedCornerShape(999.dp))
                            .clickable(onClick = onCopyCode)
                            .padding(horizontal = 14.dp, vertical = 7.dp)
                    ) {
                        Text(
                            text = stringResource(R.string.friend_code_copy),
                            style = MaterialTheme.typography.labelLarge,
                            color = PibardosColors.OrangeBright
                        )
                    }
                }
                Text(
                    text = stringResource(R.string.friend_code_share_hint),
                    style = MaterialTheme.typography.bodySmall,
                    color = PibardosColors.MutedDark
                )
            }
        }

        CardBox {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = stringResource(R.string.profile_edit_title).uppercase(Locale.US),
                    style = MaterialTheme.typography.labelSmall,
                    color = PibardosColors.MutedDark
                )
                Text(
                    text = stringResource(R.string.profile_edit_hint),
                    style = MaterialTheme.typography.bodySmall,
                    color = PibardosColors.MutedDark
                )
                OutlinedTextField(
                    value = usernameInput,
                    onValueChange = onUsernameChange,
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true,
                    textStyle = MaterialTheme.typography.bodyLarge.copy(color = PibardosColors.Cream),
                    keyboardOptions = KeyboardOptions(
                        capitalization = KeyboardCapitalization.None,
                        imeAction = ImeAction.Done
                    ),
                    shape = RoundedCornerShape(14.dp),
                    colors = brandTextFieldColors(),
                    isError = saveErrorCode != null
                )
                when {
                    saveErrorCode != null -> {
                        Text(
                            text = remoteErrorText(saveErrorCode),
                            style = MaterialTheme.typography.bodySmall,
                            color = PibardosColors.Error
                        )
                    }

                    saveSuccess -> {
                        Text(
                            text = stringResource(R.string.profile_saved),
                            style = MaterialTheme.typography.bodySmall,
                            color = PibardosColors.Amber
                        )
                    }
                }
                Button(
                    onClick = onSaveUsername,
                    enabled = !isSaving,
                    modifier = Modifier.fillMaxWidth().height(50.dp),
                    shape = RoundedCornerShape(999.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = PibardosColors.Orange,
                        contentColor = PibardosColors.Ink
                    )
                ) {
                    Text(
                        text = stringResource(R.string.profile_save),
                        fontWeight = FontWeight.Bold,
                        fontSize = 15.sp
                    )
                }
            }
        }

        CardBox {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = stringResource(R.string.sound_title).uppercase(Locale.US),
                        style = MaterialTheme.typography.labelSmall,
                        color = PibardosColors.MutedDark
                    )
                    Text(
                        text = stringResource(R.string.sound_hint),
                        style = MaterialTheme.typography.bodySmall,
                        color = PibardosColors.CreamDim
                    )
                }
                Switch(
                    checked = soundEnabled,
                    onCheckedChange = onToggleSound,
                    colors = SwitchDefaults.colors(
                        checkedThumbColor = PibardosColors.Ink,
                        checkedTrackColor = PibardosColors.Orange,
                        uncheckedThumbColor = PibardosColors.MutedDark,
                        uncheckedTrackColor = PibardosColors.Surface2,
                        uncheckedBorderColor = PibardosColors.LineDark
                    )
                )
            }
        }

        if (privacyOptionsRequired) {
            CardBox {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable(onClick = onShowPrivacyOptions)
                ) {
                    Text(
                        text = stringResource(R.string.privacy_options).uppercase(Locale.US),
                        style = MaterialTheme.typography.labelSmall,
                        color = PibardosColors.OrangeBright
                    )
                }
            }
        }

        CardBox {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = stringResource(R.string.profile_delete_title).uppercase(Locale.US),
                    style = MaterialTheme.typography.labelSmall,
                    color = PibardosColors.Error
                )
                Text(
                    text = stringResource(R.string.profile_delete_desc),
                    style = MaterialTheme.typography.bodySmall,
                    color = PibardosColors.MutedDark
                )
                if (deleteAccountError != null) {
                    Text(
                        text = remoteErrorText(deleteAccountError),
                        style = MaterialTheme.typography.bodySmall,
                        color = PibardosColors.Error
                    )
                }
                Button(
                    onClick = { showDeleteDialog = true },
                    enabled = !isDeletingAccount,
                    modifier = Modifier.fillMaxWidth().height(48.dp),
                    shape = RoundedCornerShape(999.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = PibardosColors.Error.copy(alpha = 0.16f),
                        contentColor = PibardosColors.Error
                    )
                ) {
                    Text(
                        text = stringResource(R.string.profile_delete_button),
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(6.dp))
    }

    if (showDeleteDialog) {
        AlertDialog(
            onDismissRequest = {
                if (!isDeletingAccount) showDeleteDialog = false
            },
            containerColor = PibardosColors.Surface,
            titleContentColor = PibardosColors.Cream,
            textContentColor = PibardosColors.CreamDim,
            title = {
                Text(
                    text = stringResource(R.string.profile_delete_confirm_title),
                    style = MaterialTheme.typography.titleLarge
                )
            },
            text = {
                Text(
                    text = stringResource(R.string.profile_delete_confirm_text),
                    style = MaterialTheme.typography.bodyMedium
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        showDeleteDialog = false
                        onDeleteAccount()
                    },
                    enabled = !isDeletingAccount
                ) {
                    Text(
                        text = stringResource(R.string.profile_delete_confirm_yes),
                        color = PibardosColors.Error,
                        fontWeight = FontWeight.Bold
                    )
                }
            },
            dismissButton = {
                TextButton(
                    onClick = { showDeleteDialog = false },
                    enabled = !isDeletingAccount
                ) {
                    Text(
                        text = stringResource(R.string.cancel),
                        color = PibardosColors.MutedDark
                    )
                }
            }
        )
    }
}

private data class AchievementItem(
    val id: String,
    val titleRes: Int,
    val descriptionRes: Int,
    val unlocked: Boolean
)

private fun buildAchievements(
    profile: PlayerProfile,
    history: List<GameHistoryEntry>,
    friendCount: Int
): List<AchievementItem> {
    val games = maxOf(profile.gamesPlayed, history.size)
    return listOf(
        AchievementItem(
            "first",
            R.string.achievement_first_title,
            R.string.achievement_first_desc,
            games >= 1
        ),
        AchievementItem(
            "99",
            R.string.achievement_99_title,
            R.string.achievement_99_desc,
            profile.bestScore >= 99.0
        ),
        AchievementItem(
            "100",
            R.string.achievement_100_title,
            R.string.achievement_100_desc,
            profile.bestScore >= 100.0
        ),
        AchievementItem(
            "ten",
            R.string.achievement_ten_title,
            R.string.achievement_ten_desc,
            games >= 10
        ),
        AchievementItem(
            "fifty",
            R.string.achievement_fifty_title,
            R.string.achievement_fifty_desc,
            games >= 50
        ),
        AchievementItem(
            "noguide",
            R.string.achievement_noguide_title,
            R.string.achievement_noguide_desc,
            history.any { it.mode == GameMode.NO_GUIDE }
        ),
        AchievementItem(
            "speed",
            R.string.achievement_speed_title,
            R.string.achievement_speed_desc,
            history.any { it.mode == GameMode.SPEED }
        ),
        AchievementItem(
            "social",
            R.string.achievement_social_title,
            R.string.achievement_social_desc,
            friendCount >= 1
        ),
        AchievementItem(
            "top100",
            R.string.achievement_top100_title,
            R.string.achievement_top100_desc,
            profile.globalRank != null && profile.globalRank <= 100
        )
    )
}

@Composable
private fun AchievementRow(item: AchievementItem) {
    val accent = if (item.unlocked) PibardosColors.Amber else PibardosColors.MutedDark
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Box(
            modifier = Modifier
                .size(28.dp)
                .clip(RoundedCornerShape(9.dp))
                .background(accent.copy(alpha = 0.14f))
                .border(1.dp, accent.copy(alpha = if (item.unlocked) 0.6f else 0.25f), RoundedCornerShape(9.dp)),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = if (item.unlocked) "★" else "·",
                color = accent,
                fontWeight = FontWeight.Bold,
                fontSize = 15.sp
            )
        }
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = stringResource(item.titleRes),
                style = MaterialTheme.typography.titleSmall.copy(fontSize = 14.sp),
                color = if (item.unlocked) PibardosColors.Cream else PibardosColors.MutedDark
            )
            Text(
                text = stringResource(item.descriptionRes),
                style = MaterialTheme.typography.bodySmall,
                color = PibardosColors.MutedDark
            )
        }
    }
}

@Composable
private fun MiniStat(
    label: String,
    value: String,
    modifier: Modifier = Modifier
) {
    Column(modifier = modifier, verticalArrangement = Arrangement.spacedBy(2.dp)) {
        Text(
            text = label.uppercase(Locale.US),
            style = MaterialTheme.typography.labelSmall,
            color = PibardosColors.MutedDark,
            maxLines = 2
        )
        Text(
            text = value,
            style = MaterialTheme.typography.titleLarge.copy(fontSize = 18.sp),
            color = PibardosColors.Cream
        )
    }
}

@Composable
private fun HistoryChart(
    entries: List<GameHistoryEntry>,
    modifier: Modifier = Modifier
) {
    Canvas(
        modifier = modifier
            .fillMaxWidth()
            .height(68.dp)
    ) {
        if (entries.isEmpty()) return@Canvas
        val gap = 6.dp.toPx()
        val fullWidthBar = ((size.width - gap * (entries.size - 1).coerceAtLeast(0)) / entries.size)
            .coerceAtLeast(1f)
        val barWidth = minOf(fullWidthBar, 44.dp.toPx())
        entries.forEachIndexed { index, entry ->
            val height = (entry.score.coerceIn(0.0, 100.0) / 100.0).toFloat() * (size.height - 2.dp.toPx())
            val color = when {
                entry.score >= 99.0 -> PibardosColors.Amber
                entry.score >= 90.0 -> PibardosColors.OrangeBright
                entry.score >= 70.0 -> PibardosColors.Orange
                else -> PibardosColors.MutedDark
            }
            drawRoundRect(
                color = color,
                topLeft = Offset(index * (barWidth + gap), size.height - height),
                size = Size(barWidth, height),
                cornerRadius = CornerRadius(3.dp.toPx(), 3.dp.toPx())
            )
        }
    }
}

@Composable
private fun HistoryRow(
    entry: GameHistoryEntry,
    formatter: DateTimeFormatter
) {
    val dateText = remember(entry.timestamp) {
        Instant.ofEpochMilli(entry.timestamp)
            .atZone(ZoneId.systemDefault())
            .format(formatter)
    }
    val modeLabel = stringResource(
        when (entry.mode) {
            GameMode.NORMAL -> R.string.mode_normal
            GameMode.NO_GUIDE -> R.string.mode_no_guide
            GameMode.SPEED -> R.string.mode_speed
        }
    )
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Text(
            text = formatScoreColor(entry.score),
            style = MaterialTheme.typography.titleSmall.copy(fontSize = 14.sp),
            color = if (entry.score >= 90.0) PibardosColors.OrangeBright else PibardosColors.Cream
        )
        Text(
            text = "${gradeForScore(entry.score)} · ${modeLabel.uppercase(Locale.US)}",
            style = MaterialTheme.typography.labelSmall,
            color = PibardosColors.MutedDark,
            modifier = Modifier.weight(1f),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        Text(
            text = dateText,
            style = MaterialTheme.typography.labelSmall,
            color = PibardosColors.MutedDark
        )
    }
}

private fun formatScoreColor(score: Double): String =
    String.format(Locale.US, "%.2f%%", score)

@Composable
private fun CardBox(
    content: @Composable () -> Unit
) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(18.dp))
            .background(PibardosColors.Surface.copy(alpha = 0.92f))
            .border(1.dp, PibardosColors.LineDark, RoundedCornerShape(18.dp))
            .padding(14.dp)
    ) {
        content()
    }
}

@Composable
private fun StatCard(
    label: String,
    value: String,
    accent: Color,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(16.dp))
            .background(PibardosColors.Surface.copy(alpha = 0.92f))
            .border(1.dp, PibardosColors.LineDark, RoundedCornerShape(16.dp))
            .padding(horizontal = 10.dp, vertical = 10.dp),
        verticalArrangement = Arrangement.spacedBy(3.dp)
    ) {
        Text(
            text = label.uppercase(Locale.US),
            style = MaterialTheme.typography.labelSmall,
            color = PibardosColors.MutedDark,
            maxLines = 2
        )
        Text(
            text = value,
            style = MaterialTheme.typography.titleLarge.copy(fontSize = 18.sp),
            color = accent,
            maxLines = 1
        )
    }
}
