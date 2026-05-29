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

data class AiUiState(
    val messages: List<AiChatUi> = emptyList(),
    val loading: Boolean = false
)

class AiViewModel(
    private val repository: BookmateRepository
) : ViewModel() {

    private val _uiState = MutableStateFlow(AiUiState())
    val uiState: StateFlow<AiUiState> = _uiState.asStateFlow()

    fun setMessages(messages: List<AiChatUi>) {
        _uiState.value = _uiState.value.copy(messages = messages)
    }

    fun sendMessage(text: String) {
        if (_uiState.value.loading) return
        viewModelScope.launch {
            val current = _uiState.value.messages.toMutableList()
            current.add(AiChatUi("user", text))
            _uiState.value = _uiState.value.copy(messages = current, loading = true)
            current.add(AiChatUi("assistant", ""))
            _uiState.value = _uiState.value.copy(messages = current)

            val history = current.takeLast(12).map { AiMessage(role = it.role, content = it.text) }
            val streamResult = try {
                withTimeout(600_000L) {
                    withContext(Dispatchers.IO) {
                        val fullText = StringBuilder()
                        val result = repository.chatStream(text, history) { delta ->
                            fullText.append(delta)
                            val currentText = fullText.toString()
                            val msgs = _uiState.value.messages.toMutableList()
                            val idx = msgs.lastIndex
                            if (idx >= 0 && msgs[idx].role == "assistant") {
                                msgs[idx] = msgs[idx].copy(text = currentText)
                                _uiState.value = _uiState.value.copy(messages = msgs)
                            }
                        }
                        result
                    }
                }
            } catch (_: kotlinx.coroutines.TimeoutCancellationException) {
                null
            } catch (_: Exception) {
                null
            }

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

    fun clearMessages(defaultMessages: List<AiChatUi>) {
        _uiState.value = AiUiState(messages = defaultMessages)
    }
}

class AiViewModelFactory(
    private val repository: BookmateRepository
) : ViewModelProvider.Factory {
    override fun <T : ViewModel> create(modelClass: Class<T>): T {
        if (modelClass.isAssignableFrom(AiViewModel::class.java)) {
            @Suppress("UNCHECKED_CAST")
            return AiViewModel(repository) as T
        }
        throw IllegalArgumentException("Unknown ViewModel class")
    }
}