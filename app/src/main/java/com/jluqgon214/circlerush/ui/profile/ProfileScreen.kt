package com.jluqgon214.circlerush.ui.profile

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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.jluqgon214.circlerush.CircleRushApplication
import com.jluqgon214.circlerush.R
import com.jluqgon214.circlerush.domain.model.PlayerProfile
import com.jluqgon214.circlerush.ui.components.BrandHeader
import com.jluqgon214.circlerush.ui.components.BrandTag
import com.jluqgon214.circlerush.ui.components.remoteErrorText
import com.jluqgon214.circlerush.ui.ranking.brandTextFieldColors
import com.jluqgon214.circlerush.ui.theme.PibardosColors
import java.util.Locale

@Composable
fun ProfileScreen() {
    val app = LocalContext.current.applicationContext as CircleRushApplication
    val factory = remember(app) { ProfileViewModel.Factory(app.container.circleRushRepository) }
    val viewModel: ProfileViewModel = viewModel(factory = factory)
    val state by viewModel.uiState.collectAsState()
    val context = LocalContext.current
    val clipboard = LocalClipboardManager.current
    var usernameInput by rememberSaveable { mutableStateOf("") }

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
    onSaveUsername: () -> Unit,
    onCopyCode: () -> Unit,
    modifier: Modifier = Modifier
) {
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
                        color = PibardosColors.Cream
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

        Spacer(modifier = Modifier.height(6.dp))
    }
}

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
    accent: androidx.compose.ui.graphics.Color,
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
