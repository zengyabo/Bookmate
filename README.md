# BookMate — AI 驱动的社交阅读平台

> 不只是看书，而是通过书找到共鸣的人。

BookMate 是一个面向大学生和年轻职场人群的移动阅读应用。以 AI 为核心差异化，深度融合社交功能，让阅读从孤独的个人行为变成温暖的群体活动。

[![Platform](https://img.shields.io/badge/platform-Android-green)](https://developer.android.com/)
[![Backend](https://img.shields.io/badge/backend-Spring%20Boot%203.2-brightgreen)](https://spring.io/projects/spring-boot)
[![Java](https://img.shields.io/badge/java-21-blue)](https://openjdk.org/projects/jdk/21/)
[![License](https://img.shields.io/badge/license-MIT-orange)](LICENSE)

---

## 功能概览

### 📖 核心阅读
| 功能 | 说明 |
|------|------|
| 书架管理 | 添加/移除书籍，追踪阅读进度，章节跳转 |
| 阅读器 | 5 种背景主题（暖白/羊皮纸/夜间/薄荷/自定义），5 档字体大小，中英字体切换 |
| 书签 & 笔记 | 划线标注、添加笔记，导出 Markdown 格式 |
| 离线下载 | 下载书籍内容离线阅读 |

### 🤖 AI 能力
| 功能 | 说明 |
|------|------|
| AI 助手 | 流式对话，回答书中疑问、分析人物、解读情节 |
| 智能推荐 | 根据阅读偏好推荐下一本书 |
| 书架报告 | AI 分析书架生成个性化阅读报告 |
| 书评洞察 | AI 生成书籍摘要和深度分析 |
| 内容润色 | 写书评/发帖时可让 AI 润色文字 |

### 👥 社交
| 功能 | 说明 |
|------|------|
| 社区动态 | 发布帖子、评论、回复，支持点赞和收藏 |
| 关注系统 | 关注书友，查看关注/粉丝列表，互相关注推荐 |
| 共读（Buddy Read） | 邀请好友共读同一本书，实时查看对方进度 |
| 读书小组 | 创建/加入小组，组内讨论，共读书籍 |
| 个人主页 | 阅读统计、书评历史、动态展示 |

### 🏆 激励体系
| 功能 | 说明 |
|------|------|
| 排行榜 | 综合积分/阅读时长/书籍数量排行 |
| 阅读挑战 | 设定目标本数、阅读时长等多样化挑战，支持加入和追踪 |
| 成就系统 | 阅读里程碑、连续打卡、社交成就等勋章 |
| 每日签到 | 连续签到追踪，激励每日阅读 |

### 📊 个人统计
| 功能 | 说明 |
|------|------|
| 阅读报告 | 年/月/周维度阅读量统计 |
| 每日数据 | 365 天阅读日历（GitHub 风格热力图数据） |
| 分类分布 | 按书籍类别统计阅读量 |
| 时段分布 | 上午/下午/晚间阅读习惯分析 |
| 阅读目标 | 自定义每日阅读时长目标 |

### 🔔 其他
| 功能 | 说明 |
|------|------|
| 实时通知 | WebSocket 推送 + FCM 离线通知 |
| 内容安全 | 敏感词过滤，支持拦截/屏蔽模式，审核日志留存 |
| 搜索 | 书籍搜索、用户搜索、社区内容搜索 |
| 用户系统 | 注册/登录/找回密码，滑块验证码 |

---

## 技术架构

```
┌─────────────────────────────────┐
│        Android Client           │
│   Jetpack Compose + Material3   │
│   Kotlin Coroutines + Ktor      │
│   WebSocket Client              │
└──────────────┬──────────────────┘
               │ HTTP / WebSocket
┌──────────────▼──────────────────┐
│        Spring Boot 3.2          │
│  ┌──────────┐  ┌─────────────┐  │
│  │ REST API  │  │  WebSocket  │  │
│  │ (JWT 认证) │  │  (通知/共读) │  │
│  └─────┬─────┘  └──────┬──────┘  │
│  ┌─────▼────────────────▼──────┐  │
│  │        Business Layer       │  │
│  │  敏感词过滤 | 成就触发 | AI 流式 │  │
│  └─────────────┬───────────────┘  │
│  ┌─────────────▼───────────────┐  │
│  │       Data Layer (JPA)      │  │
│  │   Redis 缓存(可选) | FCM 推送  │  │
│  └─────────────┬───────────────┘  │
│  ┌─────────────▼───────────────┐  │
│  │          MySQL              │  │
│  └─────────────────────────────┘  │
├───────────────────────────────────┤
│   External Services               │
│   智谱AI (GLM) | 阿里云OSS | FCM   │
└───────────────────────────────────┘
```

### 后端技术栈
- **框架**: Spring Boot 3.2.5
- **安全**: Spring Security + JWT (jjwt 0.11.5)，Token 黑名单 DB 持久化
- **数据库**: MySQL + Spring Data JPA (Hibernate)
- **缓存**: Redis（可选，优雅降级到本地缓存）
- **实时通信**: WebSocket (TextWebSocketHandler)
- **AI**: 智谱 AI GLM-4.7（流式对话 + 内容分析）
- **存储**: 阿里云 OSS（用户头像/图片上传）
- **推送**: Firebase Cloud Messaging（可选，未配置时自动降级）
- **定时任务**: `@Scheduled`（黑名单过期清理）

### Android 技术栈
- **UI**: Jetpack Compose + Material 3
- **网络**: Ktor HttpClient + WebSocket
- **状态管理**: ViewModel + StateFlow
- **数据持久化**: SharedPreferences（SessionStore）
- **架构**: Repository 模式

---

## 快速开始

### 环境要求

| 组件 | 版本要求 |
|------|---------|
| JDK | 21+ |
| Gradle | 8.10+ |
| MySQL | 8.0+ |
| Android SDK | API 34+ |
| Redis | 7.0+ (可选) |

### 后端启动

**1. 克隆项目**
```bash
git clone https://gitee.com/niu-forced-pigeons/bookmate.git
cd bookmate/backend
```

**2. 配置数据库**
```sql
CREATE DATABASE bookmate_db DEFAULT CHARACTER SET utf8mb4;
CREATE USER 'bookmate'@'localhost' IDENTIFIED BY '你的密码';
GRANT ALL PRIVILEGES ON bookmate_db.* TO 'bookmate'@'localhost';
```

**3. 配置应用**
```bash
cp src/main/resources/application.example.yml src/main/resources/application.yml
# 编辑 application.yml，填入你的数据库密码、API Key 等
```

**4. 启动**
```bash
./gradlew bootRun
# 服务启动在 http://localhost:8080
```

### Android 构建

**1. 配置服务端地址**
编辑 `android/app/src/main/java/com/bookmate/app/data/remote/ServerConfig.kt`：
```kotlin
object ServerConfig {
    var BASE_URL = "http://你的服务器IP:8080/"
}
```

**2. 构建 APK**
```bash
cd android
./gradlew assembleDebug
# APK 在 app/build/outputs/apk/debug/
```

---

## 项目结构

```
SocialReading/
├── backend/                          # Spring Boot 后端
│   ├── src/main/java/com/bookmate/backend/
│   │   ├── AuthController.java       # 注册/登录/找回密码
│   │   ├── BookController.java       # 书籍 CRUD + 搜索 + 评分聚合
│   │   ├── ReviewController.java     # 书评管理
│   │   ├── PostController.java       # 社区动态（帖子 + 评论）
│   │   ├── FollowController.java     # 关注/取关/推荐
│   │   ├── BuddyReadController.java  # 共读管理
│   │   ├── BookGroupController.java  # 读书小组
│   │   ├── ReadingChallengeController.java  # 阅读挑战
│   │   ├── ReadingStatsController.java      # 阅读统计 + 每日数据
│   │   ├── LeaderboardController.java       # 排行榜
│   │   ├── CheckinController.java           # 每日签到
│   │   ├── AiController.java        # AI 流式对话 + 分析
│   │   ├── BookmarkController.java  # 书签/笔记 + Markdown 导出
│   │   ├── AchievementController.java # 成就系统
│   │   ├── ReadingGoalController.java  # 阅读目标
│   │   ├── ProfileController.java   # 个人主页/收藏/历史
│   │   ├── NotificationController.java  # 通知 + FCM token 管理
│   │   ├── AdminController.java     # 管理后台
│   │   ├── SearchController.java    # 全文搜索
│   │   ├── RecommendationController.java # AI 推荐
│   │   ├── JwtUtil.java             # JWT 签发/验证/黑名单
│   │   ├── SensitiveWordFilter.java # 敏感词过滤 + 审核日志
│   │   ├── FcmService.java          # FCM 推送（Firebase Admin SDK）
│   │   ├── FcmConfig.java           # Firebase 初始化配置
│   │   ├── RedisConfig.java         # Redis 缓存（可选）
│   │   ├── NotificationWebSocketHandler.java  # 通知 WebSocket
│   │   ├── BuddyReadWebSocketHandler.java     # 共读进度 WebSocket
│   │   └── ...
│   └── src/main/resources/
│       ├── application.example.yml  # 配置模板
│       └── application.yml          # 实际配置（不提交）
│
├── android/                          # Android 客户端
│   ├── app/src/main/java/com/bookmate/app/
│   │   ├── MainActivity.kt          # 主入口 + 全局路由
│   │   ├── data/
│   │   │   ├── remote/              # API 客户端 + DTO
│   │   │   ├── local/               # SessionStore / Analytics
│   │   │   ├── model/               # UI 模型
│   │   │   └── repo/                # Repository
│   │   ├── ui/
│   │   │   ├── screens/             # 各页面 Composable
│   │   │   ├── theme/               # Material3 主题（暖色调）
│   │   │   └── viewmodel/           # ViewModel
│   │   └── WebSocketManager.kt      # WebSocket 连接管理
│   └── app/build.gradle
│
├── DESIGN.md                         # 设计文档（色彩/排版/品牌）
├── PRODUCT.md                        # 产品文档（用户画像/设计原则）
├── API.md                            # API 参考文档
├── Skills.md                         # 开发工具链说明
└── .gitignore                        # Git 忽略规则（含密钥保护）
```

---

## API 概览

| 模块 | 端点前缀 | 主要功能 |
|------|----------|---------|
| 认证 | `/api/auth/*` | 注册/登录/找回密码/验证码 |
| 书籍 | `/api/books/*` | 列表/搜索/详情/评分聚合/内容生成 |
| 书架 | `/api/bookshelf/*` | 添加/移除/进度更新 |
| 书评 | `/api/reviews/*` | 创建书评/评分/按书/按人查询 |
| 书签 | `/api/bookmarks/*` | 书签/笔记 CRUD + Markdown 导出 |
| 社区 | `/api/posts/*` | 帖子/评论/点赞/收藏/回复 |
| 关注 | `/api/follow/*` | 关注/取关/列表/推荐 |
| 共读 | `/api/buddy-read/*` | 邀请/接受/拒绝/列表/进度 |
| 小组 | `/api/book-groups/*` | 创建/加入/帖子/评论 |
| 挑战 | `/api/challenges/*` | 创建/加入/列表 |
| 统计 | `/api/reading-stats/*` | 总览/每日/365天日历 |
| 排行榜 | `/api/leaderboard/*` | 综合/时长/数量排行 |
| 签到 | `/api/checkin/*` | 每日签到/状态查询 |
| 成就 | `/api/achievements/*` | 成就列表/用户成就 |
| 通知 | `/api/notifications/*` | 列表/已读/FCM token 管理 |
| AI | `/api/ai/*` | 流式对话/书架分析/推荐 |
| 管理 | `/api/admin/*` | 用户/帖子/评论/举报管理 |
| 搜索 | `/api/search/*` | 书籍/用户/帖子/书评搜索 |

完整 API 文档见 [API.md](API.md)

---

## 安全说明

- `application.yml` 包含敏感信息（数据库密码、API Key、OSS 密钥），**已加入 `.gitignore` 不会提交到仓库**
- 克隆项目后请将 `application.example.yml` 复制为 `application.yml` 并填入自己的配置
- JWT Token 注销采用黑名单机制，SHA-256 哈希后持久化到数据库，定时清理过期记录
- 敏感词过滤支持拦截模式（`sensitive-word.block-mode: true`）和屏蔽模式
- 内容审核日志自动记录，可在管理后台查阅

---

## 参与贡献

1. Fork 本仓库
2. 创建功能分支 (`git checkout -b feat/新功能`)
3. 提交代码 (`git commit -m "feat: 添加新功能"`)
4. 推送到远程 (`git push origin feat/新功能`)
5. 新建 Pull Request

---

## License

MIT License — 详见 [LICENSE](LICENSE)
