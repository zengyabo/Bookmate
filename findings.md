# 深度审计：Bookmate App 剩余薄弱点 (2026-05-14)

审计方法：逐文件阅读全部 28 个 Screen + 19 个 Controller + 5 个 ViewModel + 全部 Repository/Entity

## 一、数据造假问题 (严重 — 用户看到的图表数据是假的)

### 1. 每日阅读统计使用随机数生成
**文件：** [ReadingStatsController.java:63](backend/src/main/java/com/bookmate/backend/ReadingStatsController.java#L63)
```java
Random rng = new Random(userId);  // 用userId做种子生成假数据
```
- `getDailyStats()` 的整个 daily 列表用 Random 生成，不是真实阅读记录
- 前端 StatsDetailScreen 的"最近7天趋势"、"阅读热力图"、"月度趋势"展示的全是随机数
- 用户会以为这是自己的真实阅读数据，实际上完全是伪造的
- **影响：** StatsDetailScreen 3 种图表（柱状图/折线图/热力图）+ ProfileScreen 统计卡

### 2. 连续阅读天数（Streak）是估算值
**文件：** [ReadingStatsController.java:38-39](backend/src/main/java/com/bookmate/backend/ReadingStatsController.java#L38)
```java
int currentStreak = readItems.isEmpty() ? 0 : Math.min(30, Math.max(1, booksInProgress + 1));
int longestStreak = Math.max(currentStreak, Math.min(60, totalBooks + booksInProgress));
```
- 不是从真实的每日签到/阅读记录计算的，而是 `正在读的书数 + 1`
- 用户看到"连续阅读 5 天"实际上是"正在读 4 本书"

### 3. 阅读时长估算不准确
**文件：** [ReadingStatsController.java:28-30](backend/src/main/java/com/bookmate/backend/ReadingStatsController.java#L28)
```java
Math.max(item.getCurrentPage(), 1) * 2  // 每页假定2分钟
```
- 排行榜和统计中的"阅读时长"都是 `页数 × 2 分钟`，不是实际计时

### 4. 关注推荐完全随机
**文件：** [FollowController.java:186-187](backend/src/main/java/com/bookmate/backend/FollowController.java#L186)
```java
Random random = new Random();
recommendations.sort((a, b) -> random.nextInt(3) - 1);
```
- "推荐关注"列表是随机排序的，不是基于共同兴趣/共同关注

## 二、功能空壳/单薄 (中等)

### 5. 社区分类页"推荐"Tab 无缓存
**文件：** [BookmateExtraScreens.kt:849](android/app/src/main/java/com/bookmate/app/ui/screens/BookmateExtraScreens.kt#L849)
- `CommunityCategoryScreen` "推荐"标签每次切换都调用 AI API
- 无本地缓存，切换标签即重新请求，浪费 API 额度且慢

### 6. 无内容举报/审核机制
- 发帖、评论、书评没有任何举报入口
- 后端无 content moderation flag
- 这在社交阅读 App 中是必要功能

### 7. 离线下载列表缺少删除按钮
**文件：** [BookmateExtraScreens.kt:1079-1114](android/app/src/main/java/com/bookmate/app/ui/screens/BookmateExtraScreens.kt#L1079)
- `OfflineDownloadsScreen` 展示已下载书籍时只有"继续阅读"按钮
- 没有删除单本离线书籍的功能（DownloadManager 有 deleteDownloadedBook 但 UI 未调用）

### 8. AI 历史页未接入后端
- `AiHistoryScreen` 的数据来源是 `AiSessionUi`（从 SharedPreferences 读取）
- GAP-9 已添加后端持久化 API，但 AiHistoryScreen 并未使用新 API
- 前后端断链

### 9. 排行榜积分公式随意
**文件：** [LeaderboardController.java:46](backend/src/main/java/com/bookmate/backend/LeaderboardController.java#L46)
```java
long score = booksRead * 100L + minutesRead;
```
- 积分 = 读书数 × 100 + 分钟数（分钟数本身也是页数×2估算的）
- 无文档说明、无权重调整、无分段计分

### 10. 书籍详情页"阅读"按钮后无直接跳转
- DetailScreen 显示书籍详情，但"开始阅读"需要先加入书架
- 用户期望点击后直接打开阅读器（即使未加入书架也应自动加入并打开）

### 11. 读书挑战进度更新不及时
- 挑战进度 `currentBooks` 在打开挑战页时才计算
- 如果用户在阅读器中读完书，挑战进度不会实时更新
- 需要刷新整个挑战列表才能看到变化

## 三、体验缺陷 (轻微)

### 12. 书签笔记无搜索/筛选
- BookmarksNotesScreen 展示全部书签笔记的列表
- 无按书籍筛选、无搜索、无分类（书签/笔记）切换

### 13. 书架"未开始"分类下无排序
- `selectedCategory` 筛选逻辑在客户端做，但无排序选项（最近添加/书名/作者）

### 14. 帖子无"查看原帖"功能
- 在 PostDetailScreen 查看帖子详情时，如果是从搜索结果进来的，无法直接跳转到该书

### 15. 个人主页无书架展示
- UserProfileScreen 展示用户动态+统计，但不显示对方在读什么书
- 社交场景下，查看别人书架是最基本的需求

### 16. 社区Feed无"只看书评"筛选
- 五个Tab（最新/关注/热门/精华/推荐）但没有按内容类型筛选

## 四、优先级建议

| 优先级 | 问题 | 理由 |
|--------|------|------|
| **P0** | #1 每日统计用随机数 | 数据造假，直接影响论文答辩演示的可信度 |
| **P0** | #2 阅读天数假计算 | 同#1，统计数据全链路不可信 |
| **P1** | #3 阅读时长假估算 | 排行榜积分、统计数据都依赖这个 |
| **P1** | #8 AI历史未接后端 | GAP-9 后端已做，前端断链浪费 |
| **P1** | #7 离线下载无删除 | 用户体验断裂 |
| **P2** | #4 关注推荐随机 | "推荐"名不副实 |
| **P2** | #5 社区推荐无缓存 | 每次切tab调AI，浪费且慢 |
| **P2** | #6 无内容举报 | 社交App基本功能 |
| **P2** | #11 挑战进度不实时 | 体验不一致 |
| **P3** | #10 详情页阅读流程 | 多一步操作 |
| **P3** | #12 书签笔记无搜索 | 功能增强 |
| **P3** | #15 他人书架不可见 | 社交体验 |

## 五、与上次审计对比

上次审计(14项)已全部修复。本次审计发现 **16 项新问题**，其中：
- **数据造假 4 项**（上次未检出，因为上次只看代码结构未看数据来源）
- **功能空壳 7 项**
- **体验缺陷 5 项**

最关键的发现是：**ReadingStatsController.getDailyStats 使用 Random 生成假图表数据**。
这在论文答辩/演示中如果被问到"这个热力图数据从哪来的"，
将无法回答。这是优先级最高的问题。
