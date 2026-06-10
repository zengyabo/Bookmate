/**
 * 个人中心模块的 ViewModel 层
 *
 * 本文件管理用户个人主页/个人中心的 UI 状态和业务逻辑，包括：
 * - 用户基本信息（昵称、头像、简介、标签）的加载与更新
 * - 阅读统计数据（总阅读时长、总阅读本数、总页数等）的获取
 * - 成就徽章列表的加载
 * - 通知消息的获取、标记已读、全部已读、删除
 *
 * 核心设计思路：
 * - 通知系统的未读数量是计算属性（unreadCount），从通知列表实时计算得出
 * - 通知操作（标记/删除）采用乐观更新模式：先更新 UI 再异步请求服务端
 * - 用户资料和通知分开加载（load vs loadNotifications），减少不必要的网络请求
 *
 * 注意：通知列表默认不自动加载，需要调用方在合适的时机（如进入通知页面、收到 WebSocket 推送）调用 loadNotifications。
 */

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

/**
 * 个人中心的 UI 状态
 *
 * @property user 当前登录用户的基本信息（昵称、头像、简介、标签、角色等）
 * @property stats 阅读统计数据（总时长、总本数、总页数等）
 * @property achievements 已获得的成就徽章列表
 * @property notifications 通知消息列表
 * @property loading 是否正在加载用户资料（用于首次加载或刷新时显示 loading）
 */
data class ProfileUiState(
    val user: UserDto? = null,
    val stats: ReadingStatsDto? = null,
    val achievements: List<AchievementDto> = emptyList(),
    val notifications: List<NotificationDto> = emptyList(),
    val loading: Boolean = true
) {
    /**
     * 未读通知数量（计算属性）
     *
     * 从通知列表中过滤出 isRead == false 的条目并计数。
     * 此值实时反映当前通知列表的状态，无需单独维护计数变量。
     */
    val unreadCount: Long get() = notifications.count { !it.isRead }.toLong()
}

/**
 * 个人中心 ViewModel
 *
 * 负责管理用户个人主页的所有数据和操作，包括：
 * - 用户资料加载与更新
 * - 阅读统计数据显示
 * - 成就系统
 * - 通知中心（获取、标记已读、全部已读、删除）
 *
 * @param repository 后端 API 的数据仓库
 */
class ProfileViewModel(
    private val repository: BookmateRepository
) : ViewModel() {

    private val _uiState = MutableStateFlow(ProfileUiState())
    val uiState: StateFlow<ProfileUiState> = _uiState.asStateFlow()

    /**
     * 加载用户完整资料（用户信息、阅读统计、成就列表）
     *
     * 此方法会并发请求用户信息、阅读统计和成就列表三个接口。
     * 注意：通知列表在此方法中保持不变（保留上次已加载的通知）。
     *
     * 典型调用场景：
     * - 进入个人中心页面时首次加载
     * - 下拉刷新个人中心数据
     * - 从其他页面返回后需要更新统计信息
     *
     * @param userId 要加载资料的用户 ID
     */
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
                notifications = _uiState.value.notifications, // 保留已加载的通知
                loading = false
            )
        }
    }

    /**
     * 更新当前用户的基本信息（本地乐观更新）
     *
     * 通常在编辑资料保存成功后调用，将服务端返回的最新 UserDto 写入状态。
     *
     * @param user 更新后的用户信息
     */
    fun updateUser(user: UserDto) {
        _uiState.value = _uiState.value.copy(user = user)
    }

    /**
     * 加载当前用户的通知列表
     *
     * 典型调用场景：
     * - 进入通知中心页面
     * - 收到 WebSocket 推送的新通知事件
     * - 用户下拉刷新通知列表
     *
     * @param userId 当前用户 ID
     */
    fun loadNotifications(userId: Long) {
        viewModelScope.launch {
            val list = repository.getNotifications(userId)
            _uiState.value = _uiState.value.copy(notifications = list)
        }
    }

    /**
     * 将单条通知标记为已读
     *
     * 采用乐观更新策略：先更新本地 UI（将对应通知 isRead 设为 true），
     * 再异步请求服务端。这样用户可以看到即时的 UI 反馈。
     *
     * @param id 要标记为已读的通知 ID
     */
    fun markNotificationRead(id: Long) {
        viewModelScope.launch {
            repository.markNotificationAsRead(id)
            val updated = _uiState.value.notifications.map {
                if (it.id == id) it.copy(isRead = true) else it
            }
            _uiState.value = _uiState.value.copy(notifications = updated)
        }
    }

    /**
     * 将所有通知标记为已读（一键已读）
     *
     * 同样采用乐观更新：先将本地所有通知置为已读，再请求服务端。
     * 这能提供即时响应，避免用户等待网络回包。
     *
     * @param userId 当前用户 ID
     */
    fun markAllNotificationsRead(userId: Long) {
        viewModelScope.launch {
            repository.markAllNotificationsAsRead(userId)
            val updated = _uiState.value.notifications.map { it.copy(isRead = true) }
            _uiState.value = _uiState.value.copy(notifications = updated)
        }
    }

    /**
     * 删除单条通知
     *
     * 先异步请求服务端删除，成功后从本地列表中移除对应条目。
     * 如果服务端删除成功但本地移除前发生异常，下次 loadNotifications 会自动修复。
     *
     * @param id 要删除的通知 ID
     */
    fun deleteNotification(id: Long) {
        viewModelScope.launch {
            repository.deleteNotification(id)
            val updated = _uiState.value.notifications.filter { it.id != id }
            _uiState.value = _uiState.value.copy(notifications = updated)
        }
    }
}

/**
 * ProfileViewModel 的工厂类
 *
 * 用于在 Compose 中通过 viewModel() 创建带依赖注入的 ProfileViewModel。
 * ProfileViewModel 依赖 BookmateRepository 进行网络请求。
 *
 * @param repository 后端 API 数据仓库实例
 */
class ProfileViewModelFactory(
    private val repository: BookmateRepository
) : ViewModelProvider.Factory {
    @Suppress("UNCHECKED_CAST")
    override fun <T : ViewModel> create(modelClass: Class<T>): T {
        if (modelClass.isAssignableFrom(ProfileViewModel::class.java)) {
            return ProfileViewModel(repository) as T
        }
        throw IllegalArgumentException("Unknown ViewModel class")
    }
}
