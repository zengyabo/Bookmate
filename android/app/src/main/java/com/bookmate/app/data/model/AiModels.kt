/**
 * AI 功能相关的数据模型
 *
 * 该文件定义了与 AI 聊天功能相关的所有数据传输对象，
 * 包括服务端通信用的数据类和服务端返回给 UI 层的展示数据类。
 */
package com.bookmate.app.data.model

/**
 * AI 消息数据类
 *
 * 表示 AI 对话中的单条消息，用于前后端通信。
 * 遵循 OpenAI 兼容的消息格式，包含角色和内容两个核心字段。
 *
 * @property role 消息发送者角色，如 "user"（用户）、"assistant"（AI助手）、"system"（系统提示）
 * @property content 消息的文本内容
 */
data class AiMessage(
    val role: String,
    val content: String
)

/**
 * AI 聊天请求数据类
 *
 * 发送给后端 AI 服务的请求体，包含用户当前输入和历史对话上下文。
 * 携带历史记录可以让 AI 在多轮对话中保持上下文连贯性。
 *
 * @property message 用户当前输入的文本
 * @property history 历史对话消息列表，用于提供上下文，默认为空列表（首轮对话）
 */
data class AiChatRequest(
    val message: String,
    val history: List<AiMessage> = emptyList()
)

/**
 * AI 聊天 UI 展示数据类
 *
 * 专为前端 UI 层设计的数据模型，从后端数据转换而来。
 * 与 [AiMessage] 的区别在于字段命名更符合 UI 层的使用习惯。
 *
 * @property role 消息角色，用于决定气泡样式（用户靠右、AI靠左）及头像显示
 * @property text 消息文本内容，等价于 [AiMessage.content]
 */
data class AiChatUi(
    val role: String,
    val text: String
)
