package com.bookmate.app.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.bookmate.app.data.model.AchievementDto
import com.bookmate.app.data.model.NotificationDto
import com.bookmate.app.data.model.ReadingStatsDto
import com.bookmate.app.data.model.UserDto
import com.bookmate.app.data.repo.BookmateRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

data class ProfileUiState(
    val user: UserDto? = null,
    val stats: ReadingStatsDto? = null,
    val achievements: List<AchievementDto> = emptyList(),
    val notifications: List<NotificationDto> = emptyList(),
    val loading: Boolean = true
) {
    val unreadCount: Long get() = notifications.count { !it.isRead }.toLong()
}

class ProfileViewModel(
    private val repository: BookmateRepository
) : ViewModel() {

    private val _uiState = MutableStateFlow(ProfileUiState())
    val uiState: StateFlow<ProfileUiState> = _uiState.asStateFlow()

    fun load(userId: Long) {
        viewModelScope.launch {
            _uiState.value = _uiState.value.copy(loading = true)
            val stats = repository.getReadingStats(userId)
            val achievements = repository.getUserAchievements(userId)
            val user = repository.getUserProfile(userId)
            _uiState.value = ProfileUiState(
                user = user,
                stats = stats,
                achievements = achievements,
                notifications = _uiState.value.notifications,
                loading = false
            )
        }
    }

    fun updateUser(user: UserDto) {
        _uiState.value = _uiState.value.copy(user = user)
    }

    fun loadNotifications(userId: Long) {
        viewModelScope.launch {
            val list = repository.getNotifications(userId)
            _uiState.value = _uiState.value.copy(notifications = list)
        }
    }

    fun markNotificationRead(id: Long) {
        viewModelScope.launch {
            repository.markNotificationAsRead(id)
            val updated = _uiState.value.notifications.map {
                if (it.id == id) it.copy(isRead = true) else it
            }
            _uiState.value = _uiState.value.copy(notifications = updated)
        }
    }

    fun markAllNotificationsRead(userId: Long) {
        viewModelScope.launch {
            repository.markAllNotificationsAsRead(userId)
            val updated = _uiState.value.notifications.map { it.copy(isRead = true) }
            _uiState.value = _uiState.value.copy(notifications = updated)
        }
    }

    fun deleteNotification(id: Long) {
        viewModelScope.launch {
            repository.deleteNotification(id)
            val updated = _uiState.value.notifications.filter { it.id != id }
            _uiState.value = _uiState.value.copy(notifications = updated)
        }
    }
}

class ProfileViewModelFactory(
    private val repository: BookmateRepository
) : ViewModelProvider.Factory {
    override fun <T : ViewModel> create(modelClass: Class<T>): T {
        if (modelClass.isAssignableFrom(ProfileViewModel::class.java)) {
            @Suppress("UNCHECKED_CAST")
            return ProfileViewModel(repository) as T
        }
        throw IllegalArgumentException("Unknown ViewModel class")
    }
}
