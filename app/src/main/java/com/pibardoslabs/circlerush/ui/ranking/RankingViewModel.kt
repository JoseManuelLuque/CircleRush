package com.pibardoslabs.circlerush.ui.ranking

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.pibardoslabs.circlerush.domain.model.LeaderboardEntry
import com.pibardoslabs.circlerush.domain.model.PlayerProfile
import com.pibardoslabs.circlerush.domain.repository.CircleRushRepository
import com.pibardoslabs.circlerush.ui.profile.toErrorCode
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class RankingUiState(
    val globalEntries: List<LeaderboardEntry> = emptyList(),
    val weeklyEntries: List<LeaderboardEntry> = emptyList(),
    val friendsEntries: List<LeaderboardEntry> = emptyList(),
    val profile: PlayerProfile? = null,
    val isLoadingGlobal: Boolean = false,
    val isLoadingWeekly: Boolean = false,
    val isLoadingFriends: Boolean = false,
    val globalError: String? = null,
    val weeklyError: String? = null,
    val friendsError: String? = null,
    val isAddingFriend: Boolean = false,
    val addFriendError: String? = null,
    val addFriendSuccess: String? = null
)

class RankingViewModel(
    private val repository: CircleRushRepository
) : ViewModel() {

    private val _uiState = MutableStateFlow(RankingUiState())
    val uiState: StateFlow<RankingUiState> = _uiState.asStateFlow()

    fun refreshAll() {
        loadProfile()
        loadGlobal()
        loadWeekly()
        loadFriends()
    }

    fun loadProfile() {
        viewModelScope.launch {
            runCatching { repository.getProfile() }
                .onSuccess { profile ->
                    _uiState.update { it.copy(profile = profile) }
                }
        }
    }

    fun loadGlobal() {
        viewModelScope.launch {
            _uiState.update { it.copy(isLoadingGlobal = true, globalError = null) }
            runCatching { repository.getGlobalLeaderboard(50) }
                .onSuccess { entries ->
                    _uiState.update {
                        it.copy(globalEntries = entries, isLoadingGlobal = false)
                    }
                }
                .onFailure { error ->
                    _uiState.update {
                        it.copy(isLoadingGlobal = false, globalError = error.toErrorCode())
                    }
                }
        }
    }

    fun loadWeekly() {
        viewModelScope.launch {
            _uiState.update { it.copy(isLoadingWeekly = true, weeklyError = null) }
            runCatching { repository.getWeeklyLeaderboard(50) }
                .onSuccess { entries ->
                    _uiState.update {
                        it.copy(weeklyEntries = entries, isLoadingWeekly = false)
                    }
                }
                .onFailure { error ->
                    _uiState.update {
                        it.copy(isLoadingWeekly = false, weeklyError = error.toErrorCode())
                    }
                }
        }
    }

    fun loadFriends() {
        viewModelScope.launch {
            _uiState.update { it.copy(isLoadingFriends = true, friendsError = null) }
            runCatching { repository.getFriendsLeaderboard() }
                .onSuccess { entries ->
                    _uiState.update {
                        it.copy(friendsEntries = entries, isLoadingFriends = false)
                    }
                }
                .onFailure { error ->
                    _uiState.update {
                        it.copy(isLoadingFriends = false, friendsError = error.toErrorCode())
                    }
                }
        }
    }

    fun addFriend(codeInput: String) {
        val code = codeInput.trim().uppercase()
        if (code.length != 6) {
            _uiState.update {
                it.copy(addFriendError = "friend_code_invalid", addFriendSuccess = null)
            }
            return
        }
        if (_uiState.value.isAddingFriend) return

        viewModelScope.launch {
            _uiState.update {
                it.copy(isAddingFriend = true, addFriendError = null, addFriendSuccess = null)
            }
            runCatching { repository.addFriendByCode(code) }
                .onSuccess { username ->
                    _uiState.update {
                        it.copy(
                            isAddingFriend = false,
                            addFriendSuccess = username,
                            addFriendError = null
                        )
                    }
                    loadFriends()
                    loadProfile()
                }
                .onFailure { error ->
                    _uiState.update {
                        it.copy(isAddingFriend = false, addFriendError = error.toErrorCode())
                    }
                }
        }
    }

    fun removeFriend(username: String) {
        viewModelScope.launch {
            runCatching { repository.removeFriendByUsername(username) }
                .onSuccess { loadFriends() }
                .onFailure { error ->
                    _uiState.update { it.copy(friendsError = error.toErrorCode()) }
                }
        }
    }

    fun clearFriendStatus() {
        _uiState.update { it.copy(addFriendError = null, addFriendSuccess = null) }
    }

    class Factory(
        private val repository: CircleRushRepository
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            if (modelClass.isAssignableFrom(RankingViewModel::class.java)) {
                return RankingViewModel(repository) as T
            }
            throw IllegalArgumentException("Unknown ViewModel class: ${modelClass.name}")
        }
    }
}
