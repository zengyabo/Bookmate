/**
 * AI 对话模块的 ViewModel 层
 *
 * 本文件负责管理 AI 助手聊天界面的 UI 状态和业务逻辑，包括：
 * - AI 聊天消息列表的维护与更新
 * - 流式响应（SSE）的逐字接收与 UI 实时刷新
 * - 超时和网络异常的错误处理与用户提示
 * - 消息历史的管理（清空、恢复默认）
 *
 * 核心设计思路：
 * - 使用 StateFlow 驱动 Compose UI，保证状态的一致性和可观察性
 * - 流式聊天采用 callback 模式，每收到一个 delta 就更新 UI
 * - 聊天历史截取最近 12 条发送给服务端，控制 token 消耗
 * - 10 分钟超时保护，防止长时间挂起阻塞 UI
 */

package com.bookmate.app.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.bookmate.app.data.model.AiChatUi
import com.bookmate.app.data.model.AiMessage
import com.bookmate.app.data.repo.BookmateRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeout

/**
 * AI 聊天界面的 UI 状态数据类
 *
 * @property messages 当前会话中的所有聊天消息（包含用户消息和 AI 回复）
 * @property loading 是否正在等待 AI 回复（用于显示加载动画、禁用发送按钮）
 */
data class AiUiState(
    val messages: List<AiChatUi> = emptyList(),
    val loading: Boolean = false
)

/**
 * AI 聊天 ViewModel
 *
 * 负责管理 AI 对话的全生命周期：
 * - 发送消息并实时接收流式回复
 * - 维护本地消息列表，支持历史截断
 * - 处理超时和网络异常，给出友好的兜底文案
 *
 * @param repository 后端 API 的数据仓库，提供 chatStream 等网络接口
 */
class AiViewModel(
    private val repository: BookmateRepository
) : ViewModel() {

    // 内部可变状态流，外部通过只读的 uiState 暴露给 Compose 观察
    private val _uiState = MutableStateFlow(AiUiState())
    val uiState: StateFlow<AiUiState> = _uiState.asStateFlow()

    /**
     * 直接替换当前消息列表
     *
     * 典型场景：从 API 加载历史会话后批量恢复到 UI
     *
     * @param messages 要展示的新消息列表
     */
    fun setMessages(messages: List<AiChatUi>) {
        _uiState.value = _uiState.value.copy(messages = messages)
    }

    /**
     * 发送一条用户消息并等待 AI 的流式回复
     *
     * 处理流程：
     * 1. 防止重复发送（loading 状态为 true 时直接忽略）
     * 2. 将用户消息追加到消息列表，并置 loading = true
     * 3. 添加一个空的 assistant 占位消息（后续逐字填充）
     * 4. 截取最近 12 条消息作为历史上下文发送给 API
     * 5. 通过 chatStream 的 callback 逐字接收 AI 回复
     * 6. 如果超时或异常，将最后一行的空 assistant 消息替换为错误提示
     *
     * @param text 用户输入的文本内容
     */
    fun sendMessage(text: String) {
        // 防止加载中重复发送
        if (_uiState.value.loading) return
        viewModelScope.launch {
            // 构建新的消息列表：先追加用户消息
            val current = _uiState.value.messages.toMutableList()
            current.add(AiChatUi("user", text))
            _uiState.value = _uiState.value.copy(messages = current, loading = true)
            // 添加一个空的 AI 回复占位，供后续逐个 delta 填充
            current.add(AiChatUi("assistant", ""))
            _uiState.value = _uiState.value.copy(messages = current)

            // 截取最近 12 条消息作为上下文，控制 token 消耗
            val history = current.takeLast(12).map { AiMessage(role = it.role, content = it.text) }
            val streamResult = try {
                // 10 分钟超时保护，防止网络异常导致协程永久挂起
                withTimeout(600_000L) {
                    withContext(Dispatchers.IO) {
                        val fullText = StringBuilder()
                        // 调用流式 API，每收到一个文本片段就更新 UI
                        val result = repository.chatStream(text, history) { delta ->
                            fullText.append(delta)
                            val currentText = fullText.toString()
                            val msgs = _uiState.value.messages.toMutableList()
                            val idx = msgs.lastIndex
                            // 始终更新最后一条 assistant 消息的文本内容
                            if (idx >= 0 && msgs[idx].role == "assistant") {
                                msgs[idx] = msgs[idx].copy(text = currentText)
                                _uiState.value = _uiState.value.copy(messages = msgs)
                            }
                        }
                        result
                    }
                }
            } catch (_: kotlinx.coroutines.TimeoutCancellationException) {
                null // 超时，streamResult 为 null 触发兜底文案
            } catch (_: Exception) {
                null // 其他异常（网络错误等）
            }

            // 如果流式请求失败或返回空白，替换最后的占位消息为友好提示
            val msgs = _uiState.value.messages.toMutableList()
            if (streamResult.isNullOrBlank()) {
                val idx = msgs.lastIndex
                if (idx >= 0 && msgs[idx].role == "assistant" && msgs[idx].text.isEmpty()) {
                    msgs[idx] = msgs[idx].copy(text = "抱歉，AI 服务响应超时或连接失败，请稍后重试。")
                }
            }
            _uiState.value = _uiState.value.copy(messages = msgs, loading = false)
        }
    }

    /**
     * 清空当前消息列表并恢复为默认欢迎消息
     *
     * 典型场景：用户点击"清空对话"按钮后，重置为初始状态
     *
     * @param defaultMessages 清空后要展示的默认消息（通常是 AI 的欢迎语）
     */
    fun clearMessages(defaultMessages: List<AiChatUi>) {
        _uiState.value = AiUiState(messages = defaultMessages)
    }
}

/**
 * AiViewModel 的工厂类
 *
 * 用于在 Compose 中通过 viewModel() 函数创建带参数的 ViewModel。
 * 由于 AiViewModel 需要注入 BookmateRepository，不能直接使用无参构造函数，
 * 因此通过此工厂类完成依赖注入。
 *
 * @param repository 后端 API 数据仓库实例
 */
class AiViewModelFactory(
    private val repository: BookmateRepository
) : ViewModelProvider.Factory {
    @Suppress("UNCHECKED_CAST")
    override fun <T : ViewModel> create(modelClass: Class<T>): T {
        if (modelClass.isAssignableFrom(AiViewModel::class.java)) {
            return AiViewModel(repository) as T
        }
        throw IllegalArgumentException("Unknown ViewModel class")
    }
}
