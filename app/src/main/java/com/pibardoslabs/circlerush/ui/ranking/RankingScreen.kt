package com.pibardoslabs.circlerush.ui.ranking

import android.widget.Toast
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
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
import com.pibardoslabs.circlerush.domain.model.GameMode
import com.pibardoslabs.circlerush.domain.model.LeaderboardEntry
import com.pibardoslabs.circlerush.ui.components.BrandHeader
import com.pibardoslabs.circlerush.ui.components.BrandTag
import com.pibardoslabs.circlerush.ui.components.remoteErrorText
import com.pibardoslabs.circlerush.ui.theme.PibardosColors
import java.util.Locale

private enum class BoardTab { GLOBAL, WEEKLY, FRIENDS }

@Composable
fun RankingScreen() {
    val app = LocalContext.current.applicationContext as CircleRushApplication
    val factory = remember(app) { RankingViewModel.Factory(app.container.circleRushRepository) }
    val viewModel: RankingViewModel = viewModel(factory = factory)
    val state by viewModel.uiState.collectAsState()
    val context = LocalContext.current
    val clipboard = LocalClipboardManager.current
    var selectedTab by rememberSaveable { mutableStateOf(BoardTab.GLOBAL.name) }
    var selectedModeName by rememberSaveable { mutableStateOf(GameMode.NORMAL.name) }
    var friendCodeInput by rememberSaveable { mutableStateOf("") }
    val board = BoardTab.valueOf(selectedTab)
    val selectedMode = GameMode.valueOf(selectedModeName)
    val modeRanking = state.modeRankings[selectedMode]

    LaunchedEffect(Unit) {
        viewModel.refreshAll()
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 20.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        BrandHeader(
            titleFirst = stringResource(R.string.ranking_title_first),
            titleAccent = stringResource(R.string.ranking_title_accent),
            subtitle = stringResource(R.string.ranking_subtitle)
        )

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            BoardTabButton(
                modifier = Modifier.weight(1f),
                text = stringResource(R.string.ranking_tab_global),
                selected = board == BoardTab.GLOBAL,
                onClick = {
                    selectedTab = BoardTab.GLOBAL.name
                    viewModel.loadGlobal()
                    viewModel.loadProfile()
                }
            )
            BoardTabButton(
                modifier = Modifier.weight(1f),
                text = stringResource(R.string.ranking_tab_weekly),
                selected = board == BoardTab.WEEKLY,
                onClick = {
                    selectedTab = BoardTab.WEEKLY.name
                    viewModel.loadWeekly()
                    viewModel.loadProfile()
                }
            )
            BoardTabButton(
                modifier = Modifier.weight(1f),
                text = stringResource(R.string.ranking_tab_friends),
                selected = board == BoardTab.FRIENDS,
                onClick = {
                    selectedTab = BoardTab.FRIENDS.name
                    viewModel.loadFriends()
                    viewModel.loadProfile()
                }
            )
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            GameMode.entries.forEach { mode ->
                val selected = mode == selectedMode
                val modeLabel = when (mode) {
                    GameMode.NORMAL -> R.string.mode_normal
                    GameMode.NO_GUIDE -> R.string.mode_no_guide
                    GameMode.SPEED -> R.string.mode_speed
                }
                val shape = RoundedCornerShape(999.dp)
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .height(32.dp)
                        .clip(shape)
                        .background(
                            if (selected) PibardosColors.Orange.copy(alpha = 0.20f)
                            else PibardosColors.Surface.copy(alpha = 0.65f)
                        )
                        .border(
                            1.dp,
                            if (selected) PibardosColors.Orange else PibardosColors.LineDark,
                            shape
                        )
                        .clickable {
                            selectedModeName = mode.name
                            viewModel.selectMode(mode)
                        },
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = stringResource(modeLabel).uppercase(Locale.US),
                        style = MaterialTheme.typography.labelSmall,
                        color = if (selected) PibardosColors.OrangeBright else PibardosColors.MutedDark
                    )
                }
            }
        }

        if (board == BoardTab.GLOBAL) {
            LeaderboardBoard(
                entries = state.globalEntries,
                isLoading = state.isLoadingGlobal,
                errorCode = state.globalError,
                emptyText = stringResource(R.string.ranking_empty_global),
                ownRank = modeRanking?.globalRank,
                ownBest = modeRanking?.bestScore ?: 0.0,
                onRetry = {
                    viewModel.loadGlobal()
                    viewModel.loadProfile()
                },
                modifier = Modifier.weight(1f)
            )
        } else if (board == BoardTab.WEEKLY) {
            LeaderboardBoard(
                entries = state.weeklyEntries,
                isLoading = state.isLoadingWeekly,
                errorCode = state.weeklyError,
                emptyText = stringResource(R.string.ranking_empty_weekly),
                ownRank = modeRanking?.weeklyRank,
                ownBest = modeRanking?.weeklyBest ?: 0.0,
                onRetry = {
                    viewModel.loadWeekly()
                    viewModel.loadProfile()
                },
                modifier = Modifier.weight(1f)
            )
        } else {
            FriendsBoard(
                state = state,
                friendCodeInput = friendCodeInput,
                onFriendCodeChange = { value ->
                    friendCodeInput = value
                        .uppercase(Locale.US)
                        .filter { it.isLetterOrDigit() }
                        .take(6)
                    viewModel.clearFriendStatus()
                },
                onAddFriend = {
                    viewModel.addFriend(friendCodeInput)
                },
                onRemoveFriend = viewModel::removeFriend,
                onCopyCode = {
                    val code = state.profile?.friendCode.orEmpty()
                    if (code.isNotBlank()) {
                        clipboard.setText(AnnotatedString(code))
                        Toast.makeText(context, R.string.friend_code_copied, Toast.LENGTH_SHORT).show()
                    }
                },
                onRetry = {
                    viewModel.loadFriends()
                    viewModel.loadProfile()
                },
                modifier = Modifier.weight(1f)
            )
        }
    }
}

@Composable
private fun BoardTabButton(
    text: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val shape = RoundedCornerShape(999.dp)
    Box(
        modifier = modifier
            .height(42.dp)
            .clip(shape)
            .background(if (selected) PibardosColors.Orange else PibardosColors.Surface.copy(alpha = 0.85f))
            .border(
                1.dp,
                if (selected) PibardosColors.OrangeBright else PibardosColors.LineDark,
                shape
            )
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = text.uppercase(Locale.US),
            style = MaterialTheme.typography.labelMedium,
            color = if (selected) PibardosColors.Ink else PibardosColors.CreamDim
        )
    }
}

@Composable
private fun LeaderboardBoard(
    entries: List<LeaderboardEntry>,
    isLoading: Boolean,
    errorCode: String?,
    emptyText: String,
    ownRank: Int?,
    ownBest: Double,
    onRetry: () -> Unit,
    modifier: Modifier = Modifier
) {
    Column(modifier = modifier, verticalArrangement = Arrangement.spacedBy(10.dp)) {
        when {
            isLoading && entries.isEmpty() -> {
                BoardLoading(modifier = Modifier.weight(1f))
            }

            errorCode != null && entries.isEmpty() -> {
                BoardError(
                    message = remoteErrorText(errorCode),
                    onRetry = onRetry,
                    modifier = Modifier.weight(1f)
                )
            }

            entries.isEmpty() -> {
                BoardEmpty(
                    text = emptyText,
                    modifier = Modifier.weight(1f)
                )
            }

            else -> {
                LazyColumn(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    items(
                        items = entries,
                        key = { "${it.rank}:${it.username}" }
                    ) { entry ->
                        LeaderboardRow(
                            entry = entry,
                            showYouTag = true
                        )
                    }
                }
            }
        }

        if (ownBest > 0.0 && ownRank != null) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(18.dp))
                    .background(PibardosColors.Orange.copy(alpha = 0.10f))
                    .border(1.dp, PibardosColors.Orange.copy(alpha = 0.5f), RoundedCornerShape(18.dp))
                    .padding(horizontal = 14.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "#$ownRank",
                    style = MaterialTheme.typography.titleLarge.copy(fontSize = 20.sp),
                    color = PibardosColors.OrangeBright
                )
                Spacer(modifier = Modifier.width(12.dp))
                Text(
                    text = stringResource(R.string.ranking_your_position).uppercase(Locale.US),
                    style = MaterialTheme.typography.labelSmall,
                    color = PibardosColors.MutedDark,
                    modifier = Modifier.weight(1f)
                )
                Text(
                    text = formatScore(ownBest),
                    style = MaterialTheme.typography.titleLarge.copy(fontSize = 19.sp),
                    color = PibardosColors.Amber
                )
            }
        } else {
            Text(
                text = stringResource(R.string.ranking_unranked),
                style = MaterialTheme.typography.bodyMedium,
                color = PibardosColors.MutedDark
            )
        }
    }
}

@Composable
private fun FriendsBoard(
    state: RankingUiState,
    friendCodeInput: String,
    onFriendCodeChange: (String) -> Unit,
    onAddFriend: () -> Unit,
    onRemoveFriend: (String) -> Unit,
    onCopyCode: () -> Unit,
    onRetry: () -> Unit,
    modifier: Modifier = Modifier
) {
    Column(modifier = modifier, verticalArrangement = Arrangement.spacedBy(10.dp)) {
        val profile = state.profile
        if (profile != null) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(18.dp))
                    .background(PibardosColors.Surface.copy(alpha = 0.92f))
                    .border(1.dp, PibardosColors.LineDark, RoundedCornerShape(18.dp))
                    .padding(horizontal = 14.dp, vertical = 10.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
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
                            fontSize = 24.sp,
                            letterSpacing = 3.sp
                        ),
                        color = PibardosColors.OrangeBright
                    )
                    SmallPillButton(
                        text = stringResource(R.string.friend_code_copy),
                        onClick = onCopyCode
                    )
                }
                Text(
                    text = stringResource(R.string.friend_code_share_hint),
                    style = MaterialTheme.typography.bodySmall,
                    color = PibardosColors.MutedDark
                )
            }
        }

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(18.dp))
                .background(PibardosColors.Surface.copy(alpha = 0.92f))
                .border(1.dp, PibardosColors.LineDark, RoundedCornerShape(18.dp))
                .padding(horizontal = 14.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Text(
                text = stringResource(R.string.friend_add_title).uppercase(Locale.US),
                style = MaterialTheme.typography.labelSmall,
                color = PibardosColors.MutedDark
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                OutlinedTextField(
                    value = friendCodeInput,
                    onValueChange = onFriendCodeChange,
                    modifier = Modifier.weight(1f),
                    placeholder = {
                        Text(
                            text = stringResource(R.string.friend_code_placeholder),
                            style = MaterialTheme.typography.bodyMedium,
                            color = PibardosColors.MutedDark.copy(alpha = 0.7f)
                        )
                    },
                    singleLine = true,
                    textStyle = MaterialTheme.typography.bodyLarge.copy(
                        color = PibardosColors.Cream,
                        letterSpacing = 1.5.sp
                    ),
                    keyboardOptions = KeyboardOptions(
                        capitalization = KeyboardCapitalization.Characters,
                        imeAction = ImeAction.Done
                    ),
                    shape = RoundedCornerShape(14.dp),
                    colors = brandTextFieldColors()
                )
                Button(
                    onClick = onAddFriend,
                    enabled = !state.isAddingFriend,
                    modifier = Modifier.height(54.dp),
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = PibardosColors.Orange,
                        contentColor = PibardosColors.Ink
                    ),
                    contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = 16.dp)
                ) {
                    Text(
                        text = stringResource(R.string.friend_add_button),
                        fontWeight = FontWeight.Bold
                    )
                }
            }
            when {
                state.addFriendError != null -> {
                    Text(
                        text = remoteErrorText(state.addFriendError),
                        style = MaterialTheme.typography.bodySmall,
                        color = PibardosColors.Error
                    )
                }

                state.addFriendSuccess != null -> {
                    Text(
                        text = stringResource(R.string.friend_added_format, state.addFriendSuccess),
                        style = MaterialTheme.typography.bodySmall,
                        color = PibardosColors.Amber
                    )
                }
            }
        }

        when {
            state.isLoadingFriends && state.friendsEntries.isEmpty() -> {
                BoardLoading(modifier = Modifier.weight(1f))
            }

            state.friendsError != null && state.friendsEntries.isEmpty() -> {
                BoardError(
                    message = remoteErrorText(state.friendsError),
                    onRetry = onRetry,
                    modifier = Modifier.weight(1f)
                )
            }

            state.friendsEntries.isEmpty() -> {
                BoardEmpty(
                    text = stringResource(R.string.ranking_empty_friends),
                    modifier = Modifier.weight(1f)
                )
            }

            else -> {
                LazyColumn(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    items(
                        items = state.friendsEntries,
                        key = { "${it.rank}:${it.username}" }
                    ) { entry ->
                        LeaderboardRow(
                            entry = entry,
                            showYouTag = true,
                            onRemove = if (!entry.isMe) {
                                { onRemoveFriend(entry.username) }
                            } else {
                                null
                            }
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun LeaderboardRow(
    entry: LeaderboardEntry,
    showYouTag: Boolean,
    onRemove: (() -> Unit)? = null
) {
    val shape = RoundedCornerShape(16.dp)
    val highlighted = entry.isMe
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(shape)
            .background(
                if (highlighted) PibardosColors.Surface2.copy(alpha = 0.95f)
                else PibardosColors.Surface.copy(alpha = 0.82f)
            )
            .border(
                1.dp,
                if (highlighted) PibardosColors.Orange.copy(alpha = 0.55f) else PibardosColors.LineDark,
                shape
            )
            .padding(horizontal = 12.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = "#${entry.rank}",
            style = MaterialTheme.typography.titleLarge.copy(fontSize = 18.sp),
            color = rankColor(entry.rank),
            modifier = Modifier.width(48.dp)
        )
        Row(
            modifier = Modifier.weight(1f),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Text(
                text = entry.username,
                style = MaterialTheme.typography.titleSmall.copy(fontSize = 15.sp),
                color = PibardosColors.Cream,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f, fill = false)
            )
            if (showYouTag && entry.isMe) {
                BrandTag(text = stringResource(R.string.ranking_you))
            }
        }
        if (onRemove != null) {
            Text(
                text = stringResource(R.string.ranking_remove),
                style = MaterialTheme.typography.labelSmall,
                color = PibardosColors.MutedDark,
                modifier = Modifier
                    .padding(start = 6.dp)
                    .clickable(onClick = onRemove)
                    .padding(4.dp)
            )
        }
        Text(
            text = formatScore(entry.bestScore),
            style = MaterialTheme.typography.titleLarge.copy(fontSize = 17.sp),
            color = if (highlighted) PibardosColors.OrangeBright else PibardosColors.Cream,
            modifier = Modifier.padding(start = 8.dp)
        )
    }
}

@Composable
private fun SmallPillButton(
    text: String,
    onClick: () -> Unit
) {
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(999.dp))
            .background(PibardosColors.Orange.copy(alpha = 0.16f))
            .border(1.dp, PibardosColors.Orange.copy(alpha = 0.55f), RoundedCornerShape(999.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 7.dp)
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.labelLarge,
            color = PibardosColors.OrangeBright
        )
    }
}

@Composable
private fun BoardLoading(modifier: Modifier = Modifier) {
    Box(modifier = modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
        CircularProgressIndicator(
            modifier = Modifier.size(34.dp),
            color = PibardosColors.Orange,
            strokeWidth = 3.dp
        )
    }
}

@Composable
private fun BoardEmpty(
    text: String,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(18.dp))
            .background(PibardosColors.Surface.copy(alpha = 0.55f))
            .border(1.dp, PibardosColors.LineDark, RoundedCornerShape(18.dp))
            .padding(20.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.bodyMedium,
            color = PibardosColors.MutedDark
        )
    }
}

@Composable
private fun BoardError(
    message: String,
    onRetry: () -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(18.dp))
            .background(PibardosColors.Error.copy(alpha = 0.10f))
            .border(1.dp, PibardosColors.Error.copy(alpha = 0.45f), RoundedCornerShape(18.dp))
            .padding(18.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(
            text = message,
            style = MaterialTheme.typography.bodyMedium,
            color = PibardosColors.Cream
        )
        Button(
            onClick = onRetry,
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

@Composable
internal fun brandTextFieldColors() = OutlinedTextFieldDefaults.colors(
    focusedBorderColor = PibardosColors.Orange,
    unfocusedBorderColor = PibardosColors.LineDark,
    focusedTextColor = PibardosColors.Cream,
    unfocusedTextColor = PibardosColors.Cream,
    cursorColor = PibardosColors.Orange,
    focusedContainerColor = PibardosColors.Ink2,
    unfocusedContainerColor = PibardosColors.Ink2
)

private fun formatScore(score: Double): String {
    return String.format(Locale.US, "%.2f%%", score)
}

private fun rankColor(rank: Int): Color = when (rank) {
    1 -> PibardosColors.Amber
    2 -> PibardosColors.OrangeSoft
    3 -> PibardosColors.OrangeBright
    else -> PibardosColors.MutedDark
}
