
## 附录A：数据库完整SQL建表语句

```sql
-- 数据库：bookmate
-- 字符集：utf8mb4
-- 引擎：InnoDB

-- 1. 用户表
CREATE TABLE `users` (
    `id` BIGINT AUTO_INCREMENT PRIMARY KEY,
    `username` VARCHAR(64) NOT NULL,
    `phone` VARCHAR(32) NOT NULL,
    `password_hash` VARCHAR(120) NOT NULL,
    `avatar_url` VARCHAR(512) DEFAULT NULL,
    `bio` TEXT DEFAULT NULL,
    `tags` VARCHAR(512) DEFAULT NULL,
    `role` VARCHAR(16) NOT NULL DEFAULT 'user',
    UNIQUE KEY `uk_users_phone` (`phone`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

-- 2. 书籍表
CREATE TABLE `books` (
    `id` BIGINT AUTO_INCREMENT PRIMARY KEY,
    `title` VARCHAR(255) NOT NULL,
    `author` VARCHAR(255) NOT NULL,
    `cover_url` VARCHAR(1024) NOT NULL,
    `description` VARCHAR(2048) NOT NULL,
    `category` VARCHAR(64) NOT NULL,
    `rating` DOUBLE NOT NULL DEFAULT 0.0,
    `page_count` INT NOT NULL DEFAULT 0,
    `reader_count` INT NOT NULL DEFAULT 0,
    `tags` VARCHAR(512) DEFAULT NULL
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

-- 3. 书架项表
CREATE TABLE `bookshelf_items` (
    `id` BIGINT AUTO_INCREMENT PRIMARY KEY,
    `user_id` BIGINT NOT NULL,
    `book_id` BIGINT NOT NULL,
    `title` VARCHAR(255) NOT NULL,
    `cover_url` VARCHAR(512) NOT NULL,
    `progress` INT NOT NULL DEFAULT 0,
    `current_page` INT NOT NULL DEFAULT 0,
    `status` VARCHAR(32) NOT NULL DEFAULT 'reading',
    INDEX `idx_user_id` (`user_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

-- 4. 阅读历史表
CREATE TABLE `reading_history_items` (
    `id` BIGINT AUTO_INCREMENT PRIMARY KEY,
    `user_id` BIGINT NOT NULL,
    `title` VARCHAR(255) NOT NULL,
    `progress` VARCHAR(64) NOT NULL,
    INDEX `idx_user_id` (`user_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

-- 5. 阅读会话表
CREATE TABLE `reading_sessions` (
    `id` BIGINT AUTO_INCREMENT PRIMARY KEY,
    `user_id` BIGINT NOT NULL,
    `book_id` BIGINT NOT NULL,
    `date` VARCHAR(10) NOT NULL,
    `minutes` INT NOT NULL DEFAULT 0,
    `pages_read` INT NOT NULL DEFAULT 0,
    `created_at` VARCHAR(64) NOT NULL,
    INDEX `idx_user_id` (`user_id`),
    INDEX `idx_user_date` (`user_id`, `date`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

-- 6. 动态表
CREATE TABLE `posts` (
    `id` BIGINT AUTO_INCREMENT PRIMARY KEY,
    `user_id` BIGINT NOT NULL,
    `author_name` VARCHAR(64) NOT NULL,
    `book_id` BIGINT DEFAULT NULL,
    `content` VARCHAR(4096) NOT NULL,
    `ai_summary` VARCHAR(1024) NOT NULL DEFAULT '',
    `likes` INT NOT NULL DEFAULT 0,
    `comments` INT NOT NULL DEFAULT 0,
    `created_at` VARCHAR(64) NOT NULL,
    INDEX `idx_user_id` (`user_id`),
    INDEX `idx_created_at` (`created_at`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

-- 7. 评论表
CREATE TABLE `comments` (
    `id` BIGINT AUTO_INCREMENT PRIMARY KEY,
    `post_id` BIGINT NOT NULL,
    `user_id` BIGINT NOT NULL,
    `author_name` VARCHAR(64) NOT NULL,
    `content` TEXT NOT NULL,
    `parent_id` BIGINT DEFAULT NULL,
    `created_at` VARCHAR(64) NOT NULL,
    INDEX `idx_post_id` (`post_id`),
    INDEX `idx_parent_id` (`parent_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

-- 8. 关注表
CREATE TABLE `follows` (
    `id` BIGINT AUTO_INCREMENT PRIMARY KEY,
    `follower_id` BIGINT NOT NULL,
    `following_id` BIGINT NOT NULL,
    `created_at` VARCHAR(64) NOT NULL,
    INDEX `idx_follower_id` (`follower_id`),
    INDEX `idx_following_id` (`following_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

-- 9. 通知表
CREATE TABLE `notifications` (
    `id` BIGINT AUTO_INCREMENT PRIMARY KEY,
    `user_id` BIGINT NOT NULL,
    `type` VARCHAR(32) NOT NULL,
    `content` TEXT NOT NULL,
    `from_user_id` BIGINT DEFAULT NULL,
    `related_type` VARCHAR(32) DEFAULT NULL,
    `created_at` VARCHAR(64) NOT NULL,
    `is_read` TINYINT(1) DEFAULT 0,
    INDEX `idx_user_id` (`user_id`),
    INDEX `idx_is_read` (`is_read`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

-- 10. 书签笔记表
CREATE TABLE `bookmark_notes` (
    `id` BIGINT AUTO_INCREMENT PRIMARY KEY,
    `user_id` BIGINT NOT NULL,
    `book_id` BIGINT NOT NULL,
    `book_title` VARCHAR(255) DEFAULT NULL,
    `content` TEXT NOT NULL,
    `note` TEXT DEFAULT NULL,
    `page` INT DEFAULT NULL,
    `type` VARCHAR(32) NOT NULL,
    `created_at` VARCHAR(64) DEFAULT NULL,
    INDEX `idx_user_id` (`user_id`),
    INDEX `idx_book_id` (`book_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

-- 11. 收藏项表
CREATE TABLE `favorite_items` (
    `id` BIGINT AUTO_INCREMENT PRIMARY KEY,
    `user_id` BIGINT NOT NULL,
    `title` VARCHAR(255) NOT NULL,
    `note` TEXT NOT NULL,
    `type` VARCHAR(32) NOT NULL DEFAULT 'favorite',
    `source_id` BIGINT DEFAULT NULL,
    INDEX `idx_user_id` (`user_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

-- 12. 成就表
CREATE TABLE `achievements` (
    `id` BIGINT AUTO_INCREMENT PRIMARY KEY,
    `name` VARCHAR(64) NOT NULL,
    `description` TEXT DEFAULT NULL,
    `icon_url` VARCHAR(512) DEFAULT NULL,
    `category` VARCHAR(32) DEFAULT NULL,
    `threshold_value` INT NOT NULL DEFAULT 0,
    `threshold_unit` VARCHAR(32) DEFAULT NULL
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

-- 13. 用户成就表
CREATE TABLE `user_achievements` (
    `id` BIGINT AUTO_INCREMENT PRIMARY KEY,
    `user_id` BIGINT NOT NULL,
    `achievement_id` BIGINT NOT NULL,
    `unlocked_at` VARCHAR(32) DEFAULT NULL,
    UNIQUE KEY `uk_user_achievement` (`user_id`, `achievement_id`),
    INDEX `idx_user_id` (`user_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

-- 14. 读书小组表
CREATE TABLE `book_groups` (
    `id` BIGINT AUTO_INCREMENT PRIMARY KEY,
    `name` VARCHAR(100) NOT NULL,
    `description` TEXT DEFAULT NULL,
    `cover_url` VARCHAR(512) DEFAULT NULL,
    `member_count` INT NOT NULL DEFAULT 0,
    `current_book` VARCHAR(64) DEFAULT NULL,
    `status` VARCHAR(32) DEFAULT 'active',
    `member_ids` TEXT DEFAULT NULL
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

-- 15. 小组帖子表
CREATE TABLE `group_posts` (
    `id` BIGINT AUTO_INCREMENT PRIMARY KEY,
    `group_id` BIGINT NOT NULL,
    `user_id` BIGINT NOT NULL,
    `content` TEXT NOT NULL,
    `created_at` VARCHAR(64) NOT NULL,
    INDEX `idx_group_id` (`group_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

-- 16. 举报表
CREATE TABLE `reports` (
    `id` BIGINT AUTO_INCREMENT PRIMARY KEY,
    `reporter_user_id` BIGINT NOT NULL,
    `target_type` VARCHAR(16) NOT NULL,
    `target_id` BIGINT NOT NULL,
    `reason` VARCHAR(256) NOT NULL,
    `status` VARCHAR(16) NOT NULL DEFAULT 'pending',
    `created_at` VARCHAR(64) NOT NULL,
    INDEX `idx_target` (`target_type`, `target_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

-- 17. AI聊天历史表
CREATE TABLE `ai_chat_history` (
    `id` BIGINT AUTO_INCREMENT PRIMARY KEY,
    `user_id` BIGINT NOT NULL,
    `session_id` VARCHAR(64) NOT NULL,
    `messages` TEXT NOT NULL,
    `title` VARCHAR(200) DEFAULT NULL,
    `created_at` VARCHAR(64) NOT NULL,
    `updated_at` VARCHAR(64) NOT NULL,
    INDEX `idx_user_id` (`user_id`),
    INDEX `idx_session_id` (`session_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

-- 18. 系统配置表
CREATE TABLE `system_config` (
    `id` BIGINT AUTO_INCREMENT PRIMARY KEY,
    `config_key` VARCHAR(128) NOT NULL UNIQUE,
    `config_value` TEXT DEFAULT NULL,
    `description` VARCHAR(256) DEFAULT NULL
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

-- 19. 阅读挑战表
CREATE TABLE `reading_challenges` (
    `id` BIGINT AUTO_INCREMENT PRIMARY KEY,
    `user_id` BIGINT NOT NULL,
    `title` VARCHAR(128) NOT NULL,
    `target_days` INT NOT NULL,
    `target_minutes_per_day` INT NOT NULL,
    `start_date` VARCHAR(32) NOT NULL,
    `end_date` VARCHAR(32) NOT NULL,
    `status` VARCHAR(32) NOT NULL DEFAULT 'active',
    `created_at` VARCHAR(64) NOT NULL,
    INDEX `idx_user_id` (`user_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

-- 20. 排行榜表
CREATE TABLE `leaderboard` (
    `id` BIGINT AUTO_INCREMENT PRIMARY KEY,
    `user_id` BIGINT NOT NULL,
    `username` VARCHAR(64) NOT NULL,
    `avatar_url` VARCHAR(512) DEFAULT NULL,
    `total_minutes` INT NOT NULL DEFAULT 0,
    `total_books` INT NOT NULL DEFAULT 0,
    `total_posts` INT NOT NULL DEFAULT 0,
    `score` INT NOT NULL DEFAULT 0,
    `updated_at` VARCHAR(64) NOT NULL,
    INDEX `idx_score` (`score` DESC)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

-- 21. 共读伙伴表
CREATE TABLE `reading_partners` (
    `id` BIGINT AUTO_INCREMENT PRIMARY KEY,
    `user_id` BIGINT NOT NULL,
    `partner_id` BIGINT NOT NULL,
    `book_id` BIGINT NOT NULL,
    `status` VARCHAR(32) NOT NULL DEFAULT 'active',
    `created_at` VARCHAR(64) NOT NULL,
    INDEX `idx_user_id` (`user_id`),
    INDEX `idx_partner_id` (`partner_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;
```

---

## 附录B：API接口完整文档

### B.1 用户认证模块

#### B.1.1 用户注册
- **接口**: `POST /api/auth/register`
- **请求体**:
```json
{
  "username": "张三",
  "account": "13800138000",
  "password": "123456"
}
```
- **响应**:
```json
{
  "success": true,
  "data": {
    "id": 1,
    "username": "张三",
    "account": "13800138000",
    "avatarUrl": null,
    "bio": null,
    "token": "token-1-1715000000000",
    "tags": null,
    "role": "user"
  },
  "message": "注册成功"
}
```

#### B.1.2 用户登录
- **接口**: `POST /api/auth/login`
- **请求体**:
```json
{
  "account": "13800138000",
  "password": "123456"
}
```
- **响应**: 同注册响应格式

#### B.1.3 忘记密码
- **接口**: `POST /api/auth/forgot-password`
- **请求体**:
```json
{
  "username": "张三",
  "account": "13800138000",
  "newPassword": "newpass123"
}
```
- **说明**: 需要用户名+账号双重验证，5分钟内最多3次尝试，失败后锁定15分钟

#### B.1.4 修改密码
- **接口**: `POST /api/auth/change-password`
- **请求头**: `Authorization: Bearer token-{userId}-{timestamp}`
- **请求体**:
```json
{
  "oldPassword": "123456",
  "newPassword": "newpass123"
}
```

### B.2 用户管理模块

#### B.2.1 获取当前用户信息
- **接口**: `GET /api/users/me`
- **请求头**: `Authorization: Bearer token-{userId}-{timestamp}`
- **响应**: 用户信息对象

#### B.2.2 更新用户资料
- **接口**: `PUT /api/users/me`
- **请求头**: `Authorization: Bearer token-{userId}-{timestamp}`
- **请求体**:
```json
{
  "username": "新昵称",
  "bio": "新个性签名",
  "tags": "文学,科幻",
  "avatarUrl": "https://..."
}
```

#### B.2.3 搜索用户
- **接口**: `GET /api/users/search?keyword=xxx&page=0&size=20`
- **响应**: 分页用户列表

#### B.2.4 获取用户详情
- **接口**: `GET /api/users/{userId}`
- **响应**: 用户详细信息

### B.3 书籍模块

#### B.3.1 获取书籍列表
- **接口**: `GET /api/books?category=xxx&page=0&size=20&sortBy=readerCount`
- **响应**: 分页书籍列表

#### B.3.2 搜索书籍
- **接口**: `GET /api/books/search?keyword=xxx`
- **说明**: 使用Levenshtein距离算法进行模糊匹配，按评分排序
- **响应**: 匹配书籍列表

#### B.3.3 获取书籍详情
- **接口**: `GET /api/books/{bookId}`
- **响应**: 书籍详细信息

### B.4 书架模块

#### B.4.1 获取我的书架
- **接口**: `GET /api/bookshelf`
- **请求头**: `Authorization: Bearer token-{userId}-{timestamp}`
- **响应**: 书架书籍列表

#### B.4.2 加入书架
- **接口**: `POST /api/bookshelf`
- **请求体**:
```json
{
  "bookId": 1,
  "title": "书名",
  "coverUrl": "https://..."
}
```

#### B.4.3 更新阅读进度
- **接口**: `PUT /api/bookshelf/{bookshelfId}/progress`
- **请求体**:
```json
{
  "currentPage": 50,
  "progress": 25
}
```
- **说明**: 自动创建阅读历史记录

#### B.4.4 从书架移除
- **接口**: `DELETE /api/bookshelf/{bookshelfId}`

### B.5 阅读统计模块

#### B.5.1 获取阅读历史
- **接口**: `GET /api/reading-history`
- **响应**: 阅读历史列表

#### B.5.2 记录阅读会话
- **接口**: `POST /api/reading-sessions`
- **请求体**:
```json
{
  "bookId": 1,
  "date": "2024-05-15",
  "minutes": 30,
  "pagesRead": 15
}
```

#### B.5.3 获取阅读统计
- **接口**: `GET /api/reading-stats?startDate=2024-05-01&endDate=2024-05-15`
- **响应**: 阅读时长、书籍数量等统计信息

### B.6 社交模块

#### B.6.1 发布动态
- **接口**: `POST /api/posts`
- **请求体**:
```json
{
  "content": "今天读了《百年孤独》，感触很深...",
  "bookId": 1
}
```
- **说明**: 异步调用AI生成摘要，通过WebSocket广播新动态

#### B.6.2 获取动态列表
- **接口**: `GET /api/posts?mode=newest&page=0&size=20`
- **mode参数**: `newest`（最新）、`hot`（热门）、`recommended`（推荐）
- **响应**: 分页动态列表

#### B.6.3 点赞动态
- **接口**: `POST /api/posts/{postId}/like`
- **说明**: 防重复点赞，同时发送通知

#### B.6.4 评论动态
- **接口**: `POST /api/posts/{postId}/comments`
- **请求体**:
```json
{
  "content": "写得太好了！",
  "parentId": null
}
```

#### B.6.5 获取评论列表
- **接口**: `GET /api/posts/{postId}/comments`
- **响应**: 评论列表（支持嵌套回复）

#### B.6.6 关注/取消关注
- **接口**: `POST /api/follows/{followingId}` / `DELETE /api/follows/{followingId}`

#### B.6.7 获取粉丝/关注列表
- **接口**: `GET /api/follows/followers` / `GET /api/follows/following`

#### B.6.8 收藏动态
- **接口**: `POST /api/favorites`
- **请求体**:
```json
{
  "title": "收藏的动态标题",
  "note": "备注",
  "type": "post_bookmark",
  "sourceId": 1
}
```

### B.7 通知模块

#### B.7.1 获取通知列表
- **接口**: `GET /api/notifications?page=0&size=20`
- **响应**: 分页通知列表

#### B.7.2 标记已读
- **接口**: `PUT /api/notifications/{notificationId}/read`

#### B.7.3 WebSocket实时推送
- **端点**: `/ws/notifications`
- **说明**: 建立WebSocket连接后实时接收新通知推送

### B.8 AI模块

#### B.8.1 AI对话（同步）
- **接口**: `POST /api/ai/chat`
- **请求体**:
```json
{
  "sessionId": "session-1",
  "message": "请帮我分析这本书的主题思想",
  "bookContext": "百年孤独"
}
```
- **响应**: AI回复内容（超时120秒）

#### B.8.2 AI对话（流式）
- **接口**: `POST /api/ai/chat/stream`
- **响应**: SSE流式响应，首字响应<1秒

#### B.8.3 获取对话历史
- **接口**: `GET /api/ai/history?sessionId=xxx`

#### B.8.4 生成书架阅读报告
- **接口**: `POST /api/ai/reading-report`
- **说明**: 根据用户书架数据生成个性化阅读报告

### B.9 成就与激励模块

#### B.9.1 获取成就列表
- **接口**: `GET /api/achievements?category=reading`
- **category参数**: `reading`（阅读）、`social`（社交）、`perseverance`（毅力）

#### B.9.2 获取用户已解锁成就
- **接口**: `GET /api/achievements/unlocked`

#### B.9.3 获取排行榜
- **接口**: `GET /api/leaderboard?page=0&size=50`
- **响应**: 按积分排序的用户列表

### B.10 管理员模块

#### B.10.1 获取用户列表
- **接口**: `GET /api/admin/users?page=0&size=20`
- **权限**: 仅管理员

#### B.10.2 修改用户角色
- **接口**: `PUT /api/admin/users/{userId}/role`
- **请求体**: `{"role": "admin"}`

#### B.10.3 删除用户
- **接口**: `DELETE /api/admin/users/{userId}`

#### B.10.4 管理动态
- **接口**: `GET /api/admin/posts` / `DELETE /api/admin/posts/{postId}`

#### B.10.5 处理举报
- **接口**: `GET /api/admin/reports` / `PUT /api/admin/reports/{reportId}/resolve`

#### B.10.6 系统配置
- **接口**: `GET /api/admin/config` / `PUT /api/admin/config/{key}`

---

## 附录C：关键代码片段

### C.1 Token认证过滤器（TokenFilter.java）

```java
package com.bookmate.backend;

import jakarta.servlet.*;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;

public class TokenFilter implements Filter {

    @Override
    public void doFilter(ServletRequest request, ServletResponse response, FilterChain chain)
            throws IOException, ServletException {
        HttpServletRequest req = (HttpServletRequest) request;
        HttpServletResponse res = (HttpServletResponse) response;
        String method = req.getMethod();
        String path = req.getRequestURI();

        // GET requests are public (browsing books, posts, community content)
        // Auth endpoints are public
        if ("GET".equalsIgnoreCase(method) || path.startsWith("/api/auth/")) {
            chain.doFilter(request, response);
            return;
        }

        // All other write operations (POST/PUT/DELETE) require token
        String authHeader = req.getHeader("Authorization");
        if (authHeader == null || !authHeader.startsWith("Bearer ")) {
            res.setStatus(401);
            res.getWriter().write("{\"success\":false,\"data\":null,\"message\":\"请先登录\"}");
            return;
        }

        String token = authHeader.substring(7);
        // Token format: token-{userId}-{timestamp}
        if (!token.startsWith("token-")) {
            res.setStatus(401);
            res.getWriter().write("{\"success\":false,\"data\":null,\"message\":\"Token格式错误\"}");
            return;
        }

        // Extract userId from token
        String[] parts = token.split("-");
        if (parts.length < 3) {
            res.setStatus(401);
            res.getWriter().write("{\"success\":false,\"data\":null,\"message\":\"Token无效\"}");
            return;
        }

        try {
            Long userId = Long.parseLong(parts[1]);
            req.setAttribute("userId", userId);
            chain.doFilter(request, response);
        } catch (NumberFormatException e) {
            res.setStatus(401);
            res.getWriter().write("{\"success\":false,\"data\":null,\"message\":\"Token解析失败\"}");
        }
    }
}
```

### C.2 书籍搜索算法（BookController.java - Levenshtein距离）

```java
private int scoreBook(BookDto b, String keyword, List<String> expandedTerms) {
    String title = normalize(b.title());
    String author = normalize(b.author());
    String desc = normalize(b.description());
    int score = 0;
    
    for (String term : expandedTerms) {
        // 精确匹配最高分
        if (title.equals(term)) score += 200;
        if (author.equals(term)) score += 150;
        
        // 包含匹配
        if (title.contains(term)) score += 100;
        if (author.contains(term)) score += 80;
        if (desc.contains(term)) score += 10;
        
        // 双字符子串匹配
        if (term.length() >= 2) {
            for (int i = 0; i < term.length() - 1; i++) {
                String bi = term.substring(i, i + 2);
                if (title.contains(bi)) score += 6;
                else if (author.contains(bi)) score += 4;
            }
        }
        
        // Levenshtein距离容错匹配
        int maxDistance = term.length() <= 3 ? 1 : 2;
        if (levenshtein(term, title) <= maxDistance) score += 60;
        if (levenshtein(term, author) <= maxDistance) score += 45;
    }
    return score;
}

private int levenshtein(String s1, String s2) {
    int m = s1.length(), n = s2.length();
    int[][] dp = new int[m + 1][n + 1];
    for (int i = 0; i <= m; i++) dp[i][0] = i;
    for (int j = 0; j <= n; j++) dp[0][j] = j;
    for (int i = 1; i <= m; i++) {
        for (int j = 1; j <= n; j++) {
            int cost = s1.charAt(i - 1) == s2.charAt(j - 1) ? 0 : 1;
            dp[i][j] = Math.min(Math.min(dp[i-1][j] + 1, dp[i][j-1] + 1), dp[i-1][j-1] + cost);
        }
    }
    return dp[m][n];
}
```

### C.3 WebSocket通知处理（NotificationWebSocketHandler.java）

```java
package com.bookmate.backend;

import org.springframework.web.socket.CloseStatus;
import org.springframework.web.socket.TextMessage;
import org.springframework.web.socket.WebSocketSession;
import org.springframework.web.socket.handler.TextWebSocketHandler;
import java.util.concurrent.ConcurrentHashMap;
import java.util.Map;

public class NotificationWebSocketHandler extends TextWebSocketHandler {
    
    private static final Map<Long, WebSocketSession> userSessions = new ConcurrentHashMap<>();
    
    @Override
    public void afterConnectionEstablished(WebSocketSession session) {
        String userIdParam = session.getUri().getQuery();
        Long userId = extractUserId(userIdParam);
        if (userId != null) {
            userSessions.put(userId, session);
        }
    }
    
    @Override
    public void afterConnectionClosed(WebSocketSession session, CloseStatus status) {
        userSessions.values().remove(session);
    }
    
    public static void sendNotification(Long userId, String message) {
        WebSocketSession session = userSessions.get(userId);
        if (session != null && session.isOpen()) {
            try {
                session.sendMessage(new TextMessage(message));
            } catch (Exception e) {
                // Log error
            }
        }
    }
    
    public static void broadcastNewPost(String message) {
        for (WebSocketSession session : userSessions.values()) {
            if (session.isOpen()) {
                try {
                    session.sendMessage(new TextMessage(message));
                } catch (Exception e) {
                    // Log error
                }
            }
        }
    }
}
```

### C.4 忘记密码速率限制（AuthController.java）

```java
// 忘记密码尝试记录
private final Map<String, ForgotPasswordAttempt> forgotPasswordAttempts = new ConcurrentHashMap<>();

@PostMapping("/forgot-password")
public ApiResponse<String> forgotPassword(@RequestBody ForgotPasswordRequest request) {
    String key = request.username() + ":" + request.account();
    ForgotPasswordAttempt attempt = forgotPasswordAttempts.computeIfAbsent(key, 
        k -> new ForgotPasswordAttempt());
    
    // 检查是否在锁定期间
    if (attempt.isLocked()) {
        return ApiResponse.fail("操作过于频繁，请15分钟后再试");
    }
    
    // 5分钟内最多3次尝试
    if (attempt.isRateLimited()) {
        attempt.lock();
        return ApiResponse.fail("尝试次数过多，已锁定15分钟");
    }
    
    var userOpt = userRepository.findByAccount(request.account());
    if (userOpt.isEmpty()) return ApiResponse.fail("账号不存在");
    var user = userOpt.get();
    if (!user.getUsername().equals(request.username())) {
        attempt.recordAttempt();
        return ApiResponse.fail("用户名与账号不匹配");
    }
    
    // 验证通过，更新密码
    user.setPasswordHash(passwordEncoder.encode(request.newPassword()));
    userRepository.save(user);
    forgotPasswordAttempts.remove(key);
    return ApiResponse.ok(null, "密码重置成功");
}

static class ForgotPasswordAttempt {
    private int count = 0;
    private long firstAttemptTime = 0;
    private long lockUntil = 0;
    
    boolean isLocked() {
        return System.currentTimeMillis() < lockUntil;
    }
    
    boolean isRateLimited() {
        long now = System.currentTimeMillis();
        if (now - firstAttemptTime > 5 * 60 * 1000) {
            count = 0;
            firstAttemptTime = now;
        }
        return count >= 3;
    }
    
    void recordAttempt() {
        if (firstAttemptTime == 0) firstAttemptTime = System.currentTimeMillis();
        count++;
    }
    
    void lock() {
        lockUntil = System.currentTimeMillis() + 15 * 60 * 1000;
    }
}
```

### C.5 AI流式响应处理（AiController.java）

```java
@PostMapping("/ai/chat/stream")
public SseEmitter chatStream(@RequestBody AiChatRequest request) {
    SseEmitter emitter = new SseEmitter(120_000L);
    
    // 构建系统提示词
    String systemPrompt = "你是一个专业的读书助手，擅长分析书籍主题、总结内容要点、"
        + "提供阅读建议。请用简洁清晰的语言回答，对关键信息使用**粗体**标注。";
    
    // 调用智谱AI API
    zhipuAiService.streamChat(systemPrompt, request.getMessage(), 
        request.getBookContext(),
        chunk -> {
            try {
                emitter.send(SseEmitter.event()
                    .name("message")
                    .data(chunk));
            } catch (Exception e) {
                emitter.completeWithError(e);
            }
        },
        () -> emitter.complete(),
        error -> emitter.completeWithError(error)
    );
    
    return emitter;
}
```

### C.6 成就解锁检查（AchievementService.java）

```java
public void checkAndUnlockAchievements(Long userId) {
    // 阅读类成就
    long totalReadingMinutes = readingSessionRepository
        .findByUserIdOrderByDateDesc(userId)
        .stream().mapToInt(ReadingSessionEntity::getMinutes).sum();
    
    checkAchievement(userId, "reading_30min", totalReadingMinutes >= 30);
    checkAchievement(userId, "reading_5hours", totalReadingMinutes >= 300);
    checkAchievement(userId, "reading_100hours", totalReadingMinutes >= 6000);
    
    // 社交类成就
    long postCount = postRepository.countByUserId(userId);
    checkAchievement(userId, "first_post", postCount >= 1);
    checkAchievement(userId, "social_butterfly", postCount >= 50);
    
    // 毅力类成就
    int consecutiveDays = calculateConsecutiveDays(userId);
    checkAchievement(userId, "three_day_streak", consecutiveDays >= 3);
    checkAchievement(userId, "seven_day_streak", consecutiveDays >= 7);
    checkAchievement(userId, "thirty_day_streak", consecutiveDays >= 30);
}

private void checkAchievement(Long userId, String achievementName, boolean condition) {
    if (!condition) return;
    
    AchievementEntity achievement = achievementRepository
        .findByName(achievementName).orElse(null);
    if (achievement == null) return;
    
    if (!userAchievementRepository.existsByUserIdAndAchievementId(
            userId, achievement.getId())) {
        userAchievementRepository.save(
            new UserAchievementEntity(userId, achievement.getId(), 
                LocalDateTime.now().toString()));
        
        // 发送成就解锁通知
        notificationService.sendAchievementNotification(
            userId, achievement.getName());
    }
}
```

---

## 附录D：系统界面截图汇总

### D.1 用户模块界面

**图D-1 登录界面**
- 界面说明：展示登录界面布局，包括账号密码输入框、登录按钮、注册和忘记密码入口
- 关键元素：Material3风格输入框、登录按钮、底部导航链接

**图D-2 注册界面**
- 界面说明：展示注册界面，包括用户名、账号（手机号）、密码输入框
- 关键元素：表单验证提示、注册按钮

**图D-3 个人主页界面**
- 界面说明：展示用户个人主页，包括头像、昵称、个性签名、标签、阅读统计数据
- 关键元素：用户信息卡片、编辑按钮、成就徽章

**图D-4 用户搜索界面**
- 界面说明：展示用户搜索功能，包括搜索框和搜索结果列表
- 关键元素：搜索输入框、用户卡片列表、关注按钮

### D.2 书籍与阅读界面

**图D-5 书城首页**
- 界面说明：展示书城首页，包括分类导航、热门书籍推荐、新书上架
- 关键元素：分类标签、书籍卡片网格、轮播图

**图D-6 书籍详情页**
- 界面说明：展示书籍详细信息，包括封面、书名、作者、简介、评分、阅读人数
- 关键元素：加入书架按钮、开始阅读按钮、书评区域

**图D-7 我的书架**
- 界面说明：展示用户个人书架，包括正在阅读、已读完的书籍列表
- 关键元素：书籍卡片、阅读进度条、状态标签

**图D-8 阅读器界面**
- 界面说明：展示在线阅读器界面，包括正文内容、翻页控制、进度显示
- 关键元素：正文区域、翻页按钮、进度条、设置菜单

**图D-9 书签笔记界面**
- 界面说明：展示书签和笔记管理界面
- 关键元素：书签列表、笔记内容、添加按钮

**图D-10 阅读统计界面**
- 界面说明：展示阅读统计数据，包括日阅读时长分布、阅读类别分布
- 关键元素：柱状图、饼图、统计数据卡片

### D.3 社交互动界面

**图D-11 动态广场**
- 界面说明：展示动态广场首页，包括最新、热门、推荐三种模式切换
- 关键元素：动态卡片列表、点赞按钮、评论入口、发布按钮

**图D-12 发布动态界面**
- 界面说明：展示发布动态的编辑界面
- 关键元素：文本输入框、图片上传按钮、发布按钮

**图D-13 动态详情与评论**
- 界面说明：展示动态详情和评论区
- 关键元素：动态内容、AI摘要、评论列表、回复输入框

**图D-14 关注列表界面**
- 界面说明：展示用户的关注和粉丝列表
- 关键元素：用户卡片列表、取消关注按钮

**图D-15 通知中心**
- 界面说明：展示通知中心，包括点赞、评论、收藏、共读邀请等通知
- 关键元素：通知列表、已读/未读状态标记

### D.4 AI服务界面

**图D-16 AI对话界面**
- 界面说明：展示AI读书助手对话界面
- 关键元素：对话气泡、输入框、发送按钮、流式响应动画

**图D-17 AI对话历史**
- 界面说明：展示AI对话历史列表，支持多会话管理
- 关键元素：会话列表、新建会话按钮、会话标题

**图D-18 书架阅读报告**
- 界面说明：展示AI根据书架数据生成的个性化阅读报告
- 关键元素：报告内容、阅读偏好分析、建议

### D.5 激励与管理界面

**图D-19 成就中心**
- 界面说明：展示成就中心，按阅读、社交、毅力分类展示
- 关键元素：成就卡片、解锁状态、进度条

**图D-20 排行榜界面**
- 界面说明：展示用户积分排行榜
- 关键元素：排名列表、用户信息、积分显示

**图D-21 读书小组列表**
- 界面说明：展示读书小组列表和详情
- 关键元素：小组卡片、成员数量、加入按钮

**图D-22 管理员-用户管理**
- 界面说明：展示管理员后台的用户管理界面
- 关键元素：用户列表、角色修改、删除按钮

**图D-23 管理员-内容管理**
- 界面说明：展示管理员的内容管理界面
- 关键元素：动态/评论/书籍管理、举报处理

**图D-24 管理员-系统配置**
- 界面说明：展示系统配置项管理界面
- 关键元素：配置项列表、编辑按钮

### D.6 其他界面

**图D-25 应用启动页**
- 界面说明：展示应用启动页和Logo
- 关键元素：Logo、应用名称、加载动画

**图D-26 主界面导航**
- 界面说明：展示应用主界面的底部导航栏
- 关键元素：首页、书架、动态、AI助手、我的五个Tab

---

## 参考文献

[1] 李刚. 疯狂Android讲义[M]. 第5版. 北京: 电子工业出版社, 2021.

[2] 郭霖. 第一行代码——Android[M]. 第3版. 北京: 人民邮电出版社, 2022.

[3] 杨丰盛. Jetpack Compose从入门到实战[M]. 北京: 机械工业出版社, 2023.

[4] Walls C. Spring Boot in Action[M]. Greenwich: Manning Publications, 2016.

[5] 智谱AI. GLM大模型技术文档[EB/OL]. https://open.bigmodel.cn, 2024.

[6] 阿里巴巴Java开发手册[EB/OL]. https://github.com/alibaba/p3c, 2023.

[7] 耿祥义. 软件工程[M]. 北京: 清华大学出版社, 2020.

[8] 王珊, 萨师煊. 数据库系统概论[M]. 第5版. 北京: 高等教育出版社, 2014.

[9] 刘伟. 基于Android的移动阅读应用设计与实现[J]. 计算机技术与发展, 2023, 33(2): 145-150.

[10] 张明. 社交化阅读平台用户行为研究[J]. 现代情报, 2022, 42(8): 89-96.

[11] 陈静. 基于Spring Boot的Web应用开发实践[J]. 软件工程, 2023, 26(4): 34-38.

[12] 赵晓东. 大语言模型在智能客服中的应用研究[J]. 人工智能, 2024, 15(1): 56-63.

[13] Gamma E, Helm R, Johnson R, et al. Design Patterns: Elements of Reusable Object-Oriented Software[M]. Boston: Addison-Wesley, 1994.

[14] Fowler M. Patterns of Enterprise Application Architecture[M]. Boston: Addison-Wesley, 2002.

[15] Kleppmann M. Designing Data-Intensive Applications[M]. Sebastopol: O'Reilly Media, 2017.
