/**
 * 书架（Shelf）相关数据模型
 *
 * 该文件定义与用户书架操作相关的请求体数据类。
 * 主要用于更新阅读进度时向上游发送的数据结构。
 */
package com.bookmate.app.data.model

/**
 * 阅读进度更新请求体
 *
 * 用户阅读过程中或手动调整进度时，发送给后端的进度数据。
 * progress 和 currentPage 两个字段共同描述阅读进度，分别满足
 * 百分比展示和精确页码定位的需求。
 *
 * @property progress 阅读进度百分比（0 ~ 100），如 45 表示已读 45%
 * @property currentPage 当前所在的绝对页码，用于精确跳转和恢复阅读位置
 */
data class ProgressUpdateRequest(
    val progress: Int,
    val currentPage: Int
)
