package com.pibardoslabs.circlerush.ui.profile

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.pibardoslabs.circlerush.domain.model.GameHistoryEntry
import com.pibardoslabs.circlerush.domain.model.PlayerProfile
import com.pibardoslabs.circlerush.domain.model.RemoteException
import com.pibardoslabs.circlerush.domain.model.averageScore
import com.pibardoslabs.circlerush.domain.model.bestStreak
import com.pibardoslabs.circlerush.domain.model.evaluateAchievements
import com.pibardoslabs.circlerush.domain.repository.AchievementRepository
import com.pibardoslabs.circlerush.domain.repository.CircleRushRepository
import com.pibardoslabs.circlerush.domain.repository.GameHistoryRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class ProfileUiState(
    val profile: PlayerProfile? = null,
    val isLoading: Boolean = false,
    val errorCode: String? = null,
    val isSaving: Boolean = false,
    val saveErrorCode: String? = null,
    val saveSuccess: Boolean = false,
    val history: List<GameHistoryEntry> = emptyList(),
    val averageScore: Double? = null,
    val bestStreak: Int = 0,
    val friendCount: Int = 0,
    val isDeletingAccount: Boolean = false,
    val deleteAccountError: String? = null,
    val accountDeleted: Boolean = false
)

class ProfileViewModel(
    private val repository: CircleRushRepository,
    private val historyRepository: GameHistoryRepository,
    private val achievementRepository: AchievementRepository? = null,
    private val clearLocalData: () -> Unit = {}
) : ViewModel() {

    private val _uiState = MutableStateFlow(ProfileUiState())
    val uiState: StateFlow<ProfileUiState> = _uiState.asStateFlow()

    fun refresh() {
        loadLocalHistory()
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true, errorCode = null) }
            runCatching { repository.getProfile() }
                .onSuccess { profile ->
                    _uiState.update { it.copy(profile = profile, isLoading = false, errorCode = null) }
                    syncAchievementStore()
                }
                .onFailure { error ->
                    _uiState.update {
                        it.copy(isLoading = false, errorCode = error.toErrorCode())
                    }
                }
        }
        viewModelScope.launch {
            runCatching { repository.getFriendsLeaderboard() }
                .onSuccess { entries ->
                    _uiState.update {
                        it.copy(friendCount = entries.count { entry -> !entry.isMe })
                    }
                    syncAchievementStore()
                }
        }
    }

    private fun syncAchievementStore() {
        val state = _uiState.value
        val profile = state.profile ?: return
        achievementRepository?.unlockNew(
            evaluateAchievements(
                bestScore = profile.bestScore,
                gamesPlayed = profile.gamesPlayed,
                globalRank = profile.globalRank,
                history = state.history,
                friendCount = state.friendCount
            )
        )
    }

    private fun loadLocalHistory() {
        val entries = historyRepository.getAll()
        _uiState.update {
            it.copy(
                history = entries,
                averageScore = averageScore(entries),
                bestStreak = bestStreak(entries)
            )
        }
    }

    fun updateUsername(input: String) {
        val clean = input.trim()
        if (clean.length !in 3..20 || !clean.matches(Regex("^[A-Za-z0-9_]+$"))) {
            _uiState.update { it.copy(saveErrorCode = "username_invalid", saveSuccess = false) }
            return
        }
        if (_uiState.value.isSaving) return

        viewModelScope.launch {
            _uiState.update {
                it.copy(isSaving = true, saveErrorCode = null, saveSuccess = false)
            }
            runCatching { repository.updateUsername(clean) }
                .onSuccess { profile ->
                    _uiState.update {
                        it.copy(
                            profile = profile,
                            isSaving = false,
                            saveErrorCode = null,
                            saveSuccess = true
                        )
                    }
                }
                .onFailure { error ->
                    _uiState.update {
                        it.copy(
                            isSaving = false,
                            saveErrorCode = error.toErrorCode(),
                            saveSuccess = false
                        )
                    }
                }
        }
    }

    fun clearSaveStatus() {
        _uiState.update { it.copy(saveErrorCode = null, saveSuccess = false) }
    }

    fun deleteAccount() {
        if (_uiState.value.isDeletingAccount) return
        viewModelScope.launch {
            _uiState.update {
                it.copy(isDeletingAccount = true, deleteAccountError = null)
            }
            runCatching { repository.deleteAccount() }
                .onSuccess {
                    clearLocalData()
                    _uiState.value = ProfileUiState(accountDeleted = true)
                }
                .onFailure { error ->
                    _uiState.update {
                        it.copy(
                            isDeletingAccount = false,
                            deleteAccountError = error.toErrorCode()
                        )
                    }
                }
        }
    }

    class Factory(
        private val repository: CircleRushRepository,
        private val historyRepository: GameHistoryRepository,
        private val achievementRepository: AchievementRepository? = null,
        private val clearLocalData: () -> Unit = {}
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            if (modelClass.isAssignableFrom(ProfileViewModel::class.java)) {
                return ProfileViewModel(
                    repository,
                    historyRepository,
                    achievementRepository,
                    clearLocalData
                ) as T
            }
            throw IllegalArgumentException("Unknown ViewModel class: ${modelClass.name}")
        }
    }
}

internal fun Throwable.toErrorCode(): String =
    (this as? RemoteException)?.code ?: "network_error"
