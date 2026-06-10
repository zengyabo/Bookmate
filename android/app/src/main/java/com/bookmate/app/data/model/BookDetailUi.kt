/**
 * 图书详情页 UI 数据模型
 *
 * 专为图书详情页 UI 展示层设计的数据类。
 * 与后端返回的 [BookDto] 区别在于：
 *   - 字段命名更贴合 UI 显示（如 ratingLabel 而非 rating 数值）
 *   - 包含 AI 生成的摘要信息（aiSummary）
 *   - 数字型字段已转换为适合直接显示的字符串标签
 *
 * 这个中间层数据模型使得 UI 层不直接依赖后端 DTO 结构，
 * 便于后端字段变更时只需修改转换逻辑，无需改动 UI 代码。
 */
package com.bookmate.app.data.model

data class BookDetailUi(
    /** 图书唯一标识 */
    val id: Long,
    /** 书名 */
    val title: String,
    /** 作者 */
    val author: String,
    /** 封面图片 URL */
    val coverUrl: String,
    /** 评分的 UI 展示文本，如 "8.5分" */
    val ratingLabel: String,
    /** 读者人数的 UI 展示文本，如 "1.2万人已读" */
    val readerLabel: String,
    /** 页数的 UI 展示文本，如 "共320页" */
    val pageLabel: String,
    /** 总页数（用于计算阅读进度） */
    val pageCount: Int,
    /** AI 生成的书籍内容摘要，用于快速了解书籍概况 */
    val aiSummary: String,
    /** 图书分类，默认为空字符串 */
    val category: String = ""
)
