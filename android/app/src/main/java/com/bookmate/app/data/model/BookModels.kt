/**
 * 图书相关数据模型
 *
 * 该文件定义了与图书、书架相关的数据传输对象。
 * 包括图书基本信息、分页查询结果以及用户书架上的图书条目。
 */
package com.bookmate.app.data.model

/**
 * 图书信息传输对象
 *
 * 服务端返回的图书基本信息，用于列表展示、搜索结果和推荐等功能。
 *
 * @property id 图书唯一标识
 * @property title 书名
 * @property author 作者姓名
 * @property coverUrl 封面图片 URL
 * @property description 图书简介/摘要
 * @property category 分类标签，如 "科幻"、"文学"、"历史" 等
 * @property rating 平均评分（0.0 ~ 10.0），由读者评价汇总得出
 * @property pageCount 总页数，用于显示阅读进度百分比
 * @property readerCount 已阅读/在读书籍的读者总人数
 */
data class BookDto(
    val id: Long,
    val title: String,
    val author: String,
    val coverUrl: String,
    val description: String,
    val category: String,
    val rating: Double,
    val pageCount: Int,
    val readerCount: Int
)

/**
 * 图书分页查询结果
 *
 * 用于支持图书列表的无限滚动加载，包含当前页的数据和分页元信息。
 *
 * @property items 当前页的图书列表
 * @property total 符合条件的图书总数，用于计算总页数
 * @property page 当前页码（从 0 开始）
 * @property size 每页大小
 */
data class BookPageDto(
    val items: List<BookDto>,
    val total: Long,
    val page: Int,
    val size: Int
)

/**
 * 书架图书条目传输对象
 *
 * 表示用户书架上的某一本书及其阅读状态。
 * 与 [BookDto] 的区别在于：它包含了用户的个人阅读进度和状态信息。
 *
 * @property userId 用户 ID，表示该书架条目属于哪个用户
 * @property bookId 图书 ID，关联到具体的图书
 * @property title 书名（冗余存储，避免查询时需关联图书表）
 * @property coverUrl 封面 URL（冗余存储）
 * @property progress 阅读进度百分比，如 45 表示已读 45%
 * @property currentPage 当前阅读到的页码
 * @property status 阅读状态："reading"（在读）、"finished"（已读完）、"wish"（想读）
 */
data class BookshelfItemDto(
    val userId: Long = 0L,
    val bookId: Long,
    val title: String,
    val coverUrl: String,
    val progress: Int,
    val currentPage: Int,
    val status: String
)
