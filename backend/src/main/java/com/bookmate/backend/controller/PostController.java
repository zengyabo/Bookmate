package com.bookmate.backend.controller;

/**
 * PostController - Post模块 REST API 控制器
 * 处理客户端请求，调用 Repository 层进行数据操作，返回 JSON 响应
 */

import com.bookmate.backend.entity.UserEntity;
import com.bookmate.backend.entity.PostEntity;
import com.bookmate.backend.entity.CommentEntity;
import com.bookmate.backend.entity.NotificationEntity;
import com.bookmate.backend.entity.FavoriteItemEntity;
import com.bookmate.backend.entity.PostLikeEntity;
import com.bookmate.backend.entity.ReportEntity;
import com.bookmate.backend.repository.UserRepository;
import com.bookmate.backend.repository.PostRepository;
import com.bookmate.backend.repository.CommentRepository;
import com.bookmate.backend.repository.FollowRepository;
import com.bookmate.backend.repository.NotificationRepository;
import com.bookmate.backend.repository.FavoriteItemRepository;
import com.bookmate.backend.repository.PostLikeRepository;
import com.bookmate.backend.repository.ReportRepository;
import com.bookmate.backend.dto.PostDto;
import com.bookmate.backend.dto.NotificationDto;
import com.bookmate.backend.dto.CreatePostRequest;
import com.bookmate.backend.dto.UpdatePostRequest;
import com.bookmate.backend.dto.CommentRequest;
import com.bookmate.backend.dto.ReportRequest;
import com.bookmate.backend.dto.UploadImageRequest;
import com.bookmate.backend.dto.ApiResponse;
import com.bookmate.backend.websocket.NotificationWebSocketHandler;
import com.bookmate.backend.service.AchievementTriggerService;
import com.bookmate.backend.exception.AuthException;
import com.bookmate.backend.service.SensitiveWordFilter;
import ai.z.openapi.ZhipuAiClient;
import ai.z.openapi.service.model.ChatCompletionCreateParams;
import ai.z.openapi.service.model.ChatCompletionResponse;
import ai.z.openapi.service.model.ChatMessage;
import ai.z.openapi.service.model.ChatMessageRole;
import com.aliyun.oss.OSS;
import com.aliyun.oss.OSSClientBuilder;
import com.fasterxml.jackson.databind.ObjectMapper;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.web.bind.annotation.*;

import java.io.ByteArrayInputStream;
import java.time.Duration;
import java.time.Instant;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.Base64;
import java.util.HashMap;
import java.util.logging.Logger;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.stream.Collectors;

@RestController
@RequestMapping("/api/posts")
public class PostController {

    private static final Logger log = Logger.getLogger(PostController.class.getName());

    private final PostRepository repository;
    private final CommentRepository commentRepository;
    private final NotificationRepository notificationRepository;
    private final FollowRepository followRepository;
    private final FavoriteItemRepository favoriteRepository;
    private final NotificationWebSocketHandler notificationHandler;
    private final ReportRepository reportRepository;
    private final PostLikeRepository postLikeRepository;
    private final AchievementTriggerService achievementTrigger;
    private final SensitiveWordFilter sensitiveWordFilter;
    private final ZhipuAiClient zhipuAiClient;
    private final UserRepository userRepository;
    private final ObjectMapper objectMapper = new ObjectMapper();
    private final ConcurrentHashMap<String, Instant> actionIdempotency = new ConcurrentHashMap<>();
    private final ExecutorService aiSummaryExecutor = Executors.newVirtualThreadPerTaskExecutor();

    /** Purge expired idempotency entries every 30 minutes. */
    @org.springframework.scheduling.annotation.Scheduled(fixedRate = 1_800_000)
    public void cleanupIdempotency() {
        Instant cutoff = Instant.now().minus(java.time.Duration.ofMinutes(10));
        actionIdempotency.entrySet().removeIf(e -> e.getValue().isBefore(cutoff));
    }

    @jakarta.annotation.PreDestroy
    public void shutdown() {
        aiSummaryExecutor.shutdown();
    }

    @Value("${oss.endpoint}")
    private String ossEndpoint;

    @Value("${oss.access-key-id}")
    private String ossAccessKeyId;

    @Value("${oss.access-key-secret}")
    private String ossAccessKeySecret;

    @Value("${oss.bucket-name}")
    private String ossBucketName;

    public PostController(
            PostRepository repository,
            CommentRepository commentRepository,
            NotificationRepository notificationRepository,
            FollowRepository followRepository,
            FavoriteItemRepository favoriteRepository,
            NotificationWebSocketHandler notificationHandler,
            ReportRepository reportRepository,
            PostLikeRepository postLikeRepository,
            AchievementTriggerService achievementTrigger,
            SensitiveWordFilter sensitiveWordFilter,
            ZhipuAiClient zhipuAiClient,
            UserRepository userRepository
    ) {
        this.repository = repository;
        this.commentRepository = commentRepository;
        this.notificationRepository = notificationRepository;
        this.followRepository = followRepository;
        this.favoriteRepository = favoriteRepository;
        this.notificationHandler = notificationHandler;
        this.reportRepository = reportRepository;
        this.postLikeRepository = postLikeRepository;
        this.achievementTrigger = achievementTrigger;
        this.sensitiveWordFilter = sensitiveWordFilter;
        this.zhipuAiClient = zhipuAiClient;
        this.userRepository = userRepository;
    }

    private Long getAuthenticatedUserId(HttpServletRequest request) {
        Long userId = (Long) request.getAttribute("authenticatedUserId");
        if (userId == null) {
            throw new AuthException("请先登录");
        }
        return userId;
    }

    @GetMapping
    public ApiResponse<List<PostDto>> getPosts() {
        List<PostDto> posts = toDtoList(repository.findAllNewestFirst());
        return ApiResponse.ok(posts, "获取成功");
    }

    @GetMapping("/{id}")
    public ApiResponse<PostDto> getPostById(@PathVariable Long id) {
        return repository.findById(id)
                .map(e -> ApiResponse.ok(toDto(e), "获取成功"))
                .orElseGet(() -> ApiResponse.fail("动态不存在或已被删除"));
    }

    @GetMapping("/page")
    public ApiResponse<Map<String, Object>> getPostsPage(
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "10") int size,
            @RequestParam(defaultValue = "latest") String mode
    ) {
        var pageable = org.springframework.data.domain.PageRequest.of(page, size);
        var pg = switch (mode) {
            case "hot" -> repository.findAllByOrderByLikesDesc(pageable);
            case "featured" -> repository.findAllByOrderByCreatedAtDesc(pageable);
            case "recommend" -> repository.findAllByOrderByIdDesc(pageable);
            default -> repository.findAllByOrderByCreatedAtDesc(pageable);
        };
        Map<String, Object> data = new HashMap<>();
        data.put("items", toDtoList(pg.getContent()));
        data.put("total", pg.getTotalElements());
        data.put("page", pg.getNumber());
        data.put("size", pg.getSize());
        data.put("hasNext", pg.hasNext());
        return ApiResponse.ok(data, "获取成功");
    }

    @GetMapping("/following")
    public ApiResponse<Map<String, Object>> getFollowingPostsPage(
            @RequestParam Long userId,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "10") int size,
            HttpServletRequest request
    ) {
        Long authUserId = getAuthenticatedUserId(request);
        if (!authUserId.equals(userId)) {
            return ApiResponse.fail("暂无权限查看关注动态");
        }
        List<Long> followingIds = followRepository.findFollowingIdsByUserId(userId);
        if (followingIds.isEmpty()) {
            Map<String, Object> empty = new HashMap<>();
            empty.put("items", List.of());
            empty.put("total", 0);
            empty.put("page", page);
            empty.put("size", size);
            empty.put("hasNext", false);
            return ApiResponse.ok(empty, "获取成功");
        }
        var pg = repository.findByUserIdInOrderByIdDesc(followingIds, org.springframework.data.domain.PageRequest.of(page, size));
        Map<String, Object> data = new HashMap<>();
        data.put("items", toDtoList(pg.getContent()));
        data.put("total", pg.getTotalElements());
        data.put("page", pg.getNumber());
        data.put("size", pg.getSize());
        data.put("hasNext", pg.hasNext());
        return ApiResponse.ok(data, "获取成功");
    }

    @GetMapping("/user/{userId}")
    public ApiResponse<List<PostDto>> getUserPosts(@PathVariable Long userId) {
        List<PostDto> posts = toDtoList(repository.findByUserIdOrderByCreatedAtDesc(userId));
        return ApiResponse.ok(posts, "获取成功");
    }

    @PostMapping
    public ApiResponse<PostDto> createPost(@RequestBody CreatePostRequest req, HttpServletRequest request) {
        if (req.content() == null || req.content().isBlank()) {
            return ApiResponse.fail("内容不能为空，写点什么吧");
        }
        if (req.userId() == null) {
            return ApiResponse.fail("请先登录后再发布动态");
        }
        Long authUserId = getAuthenticatedUserId(request);
        if (!authUserId.equals(req.userId())) {
            return ApiResponse.fail("暂无操作权限");
        }
        Long postUserId = req.userId();
        var filterResult = sensitiveWordFilter.filterAndAudit(req.content(), postUserId, "post", null);
        if (filterResult.flagged() && filterResult.filteredText() == null) {
            return ApiResponse.fail(filterResult.reason());
        }

        PostEntity post = new PostEntity();
        post.setUserId(req.userId());
        String authorName = req.authorName();
        if (authorName == null || authorName.isBlank()) {
            authorName = userRepository.findById(req.userId())
                .map(UserEntity::getUsername)
                .orElse("书友");
        }
        post.setAuthorName(authorName);
        post.setBookId(req.bookId());
        post.setContent(filterResult.filteredText());
        post.setAiSummary("");
        post.setLikes(0);
        post.setComments(0);
        post.setCreatedAt(LocalDateTime.now());
        PostEntity saved = repository.save(post);

        // Broadcast new post notification via WebSocket
        try {
            PostDto dto = toDto(saved);
            notificationHandler.broadcast(objectMapper.writeValueAsString(Map.of(
                "type", "new_post",
                "post", dto
            )));
        } catch (Exception ignored) {
            log.warning("WebSocket broadcast failed: " + ignored.getMessage());
        }

        // Generate AI summary asynchronously via virtual thread
        aiSummaryExecutor.submit(() -> generateAiSummary(saved));

        achievementTrigger.onPostCreated(authUserId);

        return ApiResponse.ok(toDto(saved), "发布成功，让更多书友看到你的想法");
    }

    @PutMapping("/{id}")
    public ApiResponse<PostDto> updatePost(@PathVariable Long id, @RequestBody UpdatePostRequest req, HttpServletRequest request) {
        if (req.content() == null || req.content().isBlank()) {
            return ApiResponse.fail("内容不能为空");
        }
        Long authUserId = getAuthenticatedUserId(request);
        return repository.findById(id)
                .map(entity -> {
                    if (!entity.getUserId().equals(authUserId)) {
                        return ApiResponse.<PostDto>fail("暂无操作权限");
                    }
                    entity.setContent(req.content());
                    return ApiResponse.ok(toDto(repository.save(entity)), "编辑成功，内容已更新");
                })
                .orElseGet(() -> ApiResponse.fail("该动态不存在或已被删除"));
    }

    @PostMapping("/upload-image")
    public ApiResponse<String> uploadImage(@RequestBody UploadImageRequest req, HttpServletRequest request) {
        getAuthenticatedUserId(request);
        if (req.base64Data() == null || req.base64Data().isBlank()) {
            return ApiResponse.fail("请选择要上传的图片");
        }
        try {
            byte[] bytes = Base64.getDecoder().decode(req.base64Data());
            String mimeType = req.mimeType() == null || req.mimeType().isBlank() ? "image/jpeg" : req.mimeType();
            String ext = ".jpg";
            if (mimeType.contains("png")) ext = ".png";
            if (mimeType.contains("webp")) ext = ".webp";

            String objectName = "bookmate/images/" + UUID.randomUUID() + ext;
            OSS ossClient = new OSSClientBuilder().build(
                    "https://" + ossEndpoint,
                    ossAccessKeyId,
                    ossAccessKeySecret
            );
            try (ByteArrayInputStream inputStream = new ByteArrayInputStream(bytes)) {
                var metadata = new com.aliyun.oss.model.ObjectMetadata();
                metadata.setContentType(mimeType);
                metadata.setContentLength(bytes.length);
                ossClient.putObject(ossBucketName, objectName, inputStream, metadata);
            } finally {
                ossClient.shutdown();
            }

            String url = "https://" + ossBucketName + "." + ossEndpoint + "/" + objectName;
            return ApiResponse.ok(url, "图片上传成功");
        } catch (Exception e) {
            return ApiResponse.fail("上传失败: " + e.getMessage());
        }
    }

    @DeleteMapping("/{id}")
    public ApiResponse<Void> deletePost(@PathVariable Long id, HttpServletRequest request) {
        Long authUserId = getAuthenticatedUserId(request);
        var post = repository.findById(id).orElse(null);
        if (post == null) {
            return ApiResponse.fail("该动态不存在或已被删除");
        }
        if (!post.getUserId().equals(authUserId)) {
            return ApiResponse.fail("暂无操作权限");
        }
        commentRepository.deleteByPostId(id);
        repository.deleteById(id);
        return ApiResponse.ok(null, "删除成功");
    }

    @PostMapping("/{id}/like")
    public ApiResponse<PostDto> likePost(@PathVariable Long id,
                                          @RequestHeader(value = "X-Action-Id", required = false) String actionId,
                                          HttpServletRequest request) {
        Long authUserId = getAuthenticatedUserId(request);
        if (!repository.existsById(id)) {
            return ApiResponse.fail("该动态不存在或已被删除");
        }
        if (postLikeRepository.existsByUserIdAndPostId(authUserId, id)) {
            PostEntity saved = repository.findById(id).orElseThrow();
            return ApiResponse.ok(toDto(saved), "已点赞，请勿重复操作");
        }
        String likeKey = actionId == null || actionId.isBlank() ? null : "like:" + id + ":" + actionId;
        if (isDuplicateAction(likeKey)) {
            PostEntity saved = repository.findById(id).orElseThrow();
            return ApiResponse.ok(toDto(saved), "已点赞，请勿重复操作");
        }
        postLikeRepository.save(new PostLikeEntity(authUserId, id));
        repository.incrementLikes(id);
        PostEntity saved = repository.findById(id).orElseThrow();
        createNotification(
                saved.getUserId(),
                "like",
                "你的动态收到一个赞",
                authUserId,
                "post"
        );
        return ApiResponse.ok(toDto(saved), "点赞成功");
    }

    @PostMapping("/{id}/unlike")
    public ApiResponse<PostDto> unlikePost(@PathVariable Long id,
                                            @RequestHeader(value = "X-Action-Id", required = false) String actionId,
                                            HttpServletRequest request) {
        Long authUserId = getAuthenticatedUserId(request);
        if (!repository.existsById(id)) {
            return ApiResponse.fail("该动态不存在或已被删除");
        }
        if (!postLikeRepository.existsByUserIdAndPostId(authUserId, id)) {
            PostEntity saved = repository.findById(id).orElseThrow();
            return ApiResponse.ok(toDto(saved), "你还没有点赞这条动态");
        }
        String unlikeKey = actionId == null || actionId.isBlank() ? null : "unlike:" + id + ":" + actionId;
        if (isDuplicateAction(unlikeKey)) {
            PostEntity saved = repository.findById(id).orElseThrow();
            return ApiResponse.ok(toDto(saved), "已取消点赞");
        }
        postLikeRepository.deleteByUserIdAndPostId(authUserId, id);
        repository.decrementLikes(id);
        PostEntity saved = repository.findById(id).orElseThrow();
        return ApiResponse.ok(toDto(saved), "已取消点赞");
    }

    @PostMapping("/{id}/comment")
    public ApiResponse<PostDto> commentPost(
            @PathVariable Long id,
            @RequestBody(required = false) CommentRequest req,
            @RequestHeader(value = "X-Action-Id", required = false) String actionId,
            HttpServletRequest request
    ) {
        if (isDuplicateAction(actionId)) {
            return repository.findById(id)
                    .map(entity -> ApiResponse.ok(toDto(entity), "重复操作已忽略"))
                    .orElseGet(() -> ApiResponse.fail("未找到该动态"));
        }
        if (!repository.existsById(id)) {
            return ApiResponse.fail("该动态不存在或已被删除");
        }

        Long authUserId = getAuthenticatedUserId(request);
        String content = req == null || req.content() == null || req.content().isBlank()
                ? "评论"
                : req.content().trim();
        Long userId = req != null && req.userId() != null ? req.userId() : authUserId;
        if (!authUserId.equals(userId)) {
            return ApiResponse.fail("暂无操作权限");
        }
        String authorName = req != null && req.authorName() != null && !req.authorName().isBlank()
                ? req.authorName().trim()
                : userRepository.findById(userId).map(UserEntity::getUsername).orElse("书友");

        var filterResult = sensitiveWordFilter.filterAndAudit(content, userId, "comment", id);
        if (filterResult.flagged() && filterResult.filteredText() == null) {
            return ApiResponse.fail(filterResult.reason());
        }

        CommentEntity comment = new CommentEntity();
        comment.setPostId(id);
        comment.setUserId(userId);
        comment.setAuthorName(authorName);
        comment.setContent(filterResult.filteredText());
        comment.setParentId(null);
        comment.setCreatedAt(LocalDateTime.now());
        commentRepository.save(comment);

        repository.incrementComments(id);
        PostEntity saved = repository.findById(id).orElseThrow();

        createNotification(
                saved.getUserId(),
                "comment",
                "你的动态收到新评论：" + content,
                userId,
                "post"
        );
        return ApiResponse.ok(toDto(saved), "评论成功");
    }

    @PostMapping("/{id}/bookmark")
    public ApiResponse<Void> bookmarkPost(
            @PathVariable Long id,
            @RequestParam Long userId,
            @RequestHeader(value = "X-Action-Id", required = false) String actionId,
            HttpServletRequest request
    ) {
        Long authUserId = getAuthenticatedUserId(request);
        if (!authUserId.equals(userId)) {
            return ApiResponse.fail("暂无操作权限");
        }
        if (isDuplicateAction(actionId)) {
            return ApiResponse.ok(null, "操作已处理");
        }
        return repository.findById(id)
                .map(entity -> {
                    // Check already bookmarked
                    if (favoriteRepository.findByUserIdAndSourceId(userId, id).isPresent()) {
                        return ApiResponse.<Void>ok(null, "已收藏过了");
                    }
                    // Persist bookmark as FavoriteItem
                    FavoriteItemEntity fav = new FavoriteItemEntity();
                    fav.setUserId(userId);
                    fav.setTitle(entity.getContent().length() > 60
                            ? entity.getContent().substring(0, 60) + "..."
                            : entity.getContent());
                    fav.setNote(entity.getAuthorName());
                    fav.setType("post_bookmark");
                    fav.setSourceId(id);
                    favoriteRepository.save(fav);

                    createNotification(
                            entity.getUserId(),
                            "bookmark",
                            "你的动态被收藏了",
                            userId,
                            "post"
                    );
                    return ApiResponse.<Void>ok(null, "收藏成功，可在个人中心查看");
                })
                .orElseGet(() -> ApiResponse.fail("该动态不存在或已被删除"));
    }

    @DeleteMapping("/{id}/bookmark")
    public ApiResponse<Void> unbookmarkPost(@PathVariable Long id, @RequestParam Long userId, HttpServletRequest request) {
        Long authUserId = getAuthenticatedUserId(request);
        if (!authUserId.equals(userId)) {
            return ApiResponse.fail("暂无操作权限");
        }
        favoriteRepository.deleteByUserIdAndSourceId(userId, id);
        return ApiResponse.ok(null, "已取消收藏");
    }

    @GetMapping("/bookmarks")
    public ApiResponse<List<Long>> getBookmarkedPostIds(@RequestParam Long userId, HttpServletRequest request) {
        Long authUserId = getAuthenticatedUserId(request);
        if (!authUserId.equals(userId)) {
            return ApiResponse.fail("暂无权限查看其他用户的收藏");
        }
        List<Long> ids = favoriteRepository.findByUserIdOrderByIdDesc(userId).stream()
                .filter(f -> "post_bookmark".equals(f.getType()) && f.getSourceId() != null)
                .map(FavoriteItemEntity::getSourceId)
                .toList();
        return ApiResponse.ok(ids, "获取成功");
    }

    @PostMapping("/{id}/share")
    public ApiResponse<Void> sharePost(@PathVariable Long id, @RequestHeader(value = "X-Action-Id", required = false) String actionId) {
        if (isDuplicateAction(actionId)) {
            return ApiResponse.ok(null, "操作已处理");
        }
        if (!repository.existsById(id)) {
            return ApiResponse.fail("该动态不存在或已被删除");
        }
        return ApiResponse.ok(null, "分享成功，让更多书友看到");
    }

    @PostMapping("/{id}/report")
    public ApiResponse<Void> reportPost(@PathVariable Long id, @RequestBody ReportRequest req) {
        if (req.reporterUserId() == null || req.reason() == null || req.reason().isBlank()) {
            return ApiResponse.fail("请选择举报原因");
        }
        if (!repository.existsById(id)) {
            return ApiResponse.fail("该动态不存在或已被删除");
        }
        if (reportRepository.existsByReporterUserIdAndTargetTypeAndTargetId(req.reporterUserId(), "post", id)) {
            return ApiResponse.ok(null, "你已举报过该内容，我们会尽快处理");
        }
        reportRepository.save(new ReportEntity(req.reporterUserId(), "post", id, req.reason()));
        return ApiResponse.ok(null, "举报已提交，感谢你的监督");
    }

    private boolean isDuplicateAction(String actionId) {
        if (actionId == null || actionId.isBlank()) return false;
        Instant now = Instant.now();
        actionIdempotency.entrySet().removeIf(e -> Duration.between(e.getValue(), now).toMinutes() >= 10);
        Instant prev = actionIdempotency.putIfAbsent(actionId, now);
        return prev != null;
    }

    private void createNotification(Long userId, String type, String content, Long fromUserId, String relatedType) {
        if (userId == null) return;
        String fromUserName = null;
        String fromUserAvatar = null;
        if (fromUserId != null) {
            var fromUser = userRepository.findById(fromUserId);
            if (fromUser.isPresent()) {
                fromUserName = fromUser.get().getUsername();
                fromUserAvatar = fromUser.get().getAvatarUrl();
            }
        }
        NotificationEntity n = new NotificationEntity(
                userId,
                type,
                content,
                fromUserId,
                relatedType
        );
        NotificationEntity saved = notificationRepository.save(n);
        notificationHandler.pushToUser(userId, new NotificationDto(
                saved.getId(),
                saved.getUserId(),
                saved.getType(),
                saved.getContent(),
                saved.getFromUserId(),
                fromUserName,
                fromUserAvatar,
                saved.getRelatedType(),
                saved.getRelatedId(),
                saved.getCreatedAt(),
                saved.getIsRead()
        ));
    }

    private void generateAiSummary(PostEntity post) {
        try {
            String content = post.getContent();
            if (content == null || content.isBlank() || content.length() < 20) {
                post.setAiSummary(content.length() < 50 ? (content.isBlank() ? "" : content) : content.substring(0, 50));
                repository.save(post);
                return;
            }

            List<ChatMessage> messages = new ArrayList<>();
            messages.add(ChatMessage.builder()
                .role(ChatMessageRole.SYSTEM.value())
                .content("你是一个阅读社区的AI助手，请为用户的帖子生成一句话总结（30字以内，纯中文，不要引号）。")
                .build());
            messages.add(ChatMessage.builder()
                .role(ChatMessageRole.USER.value())
                .content("请总结以下帖子内容：" + content)
                .build());

            ChatCompletionCreateParams params = ChatCompletionCreateParams.builder()
                .model("glm-4-flash")
                .messages(messages)
                .maxTokens(100)
                .temperature(0.5f)
                .build();

            ChatCompletionResponse response = zhipuAiClient.chat().createChatCompletion(params);

            String summary = "";
            if (response != null && response.isSuccess()
                && response.getData() != null
                && response.getData().getChoices() != null
                && !response.getData().getChoices().isEmpty()
                && response.getData().getChoices().get(0).getMessage() != null) {
                summary = String.valueOf(response.getData().getChoices().get(0).getMessage().getContent());
                if (summary.length() > 60) summary = summary.substring(0, 60);
            }

            if (summary.isBlank()) {
                summary = content.length() > 50 ? content.substring(0, 50) + "..." : content;
            }

            post.setAiSummary(summary);
            repository.save(post);
        } catch (Exception e) {
            String fallback = post.getContent().length() > 50
                ? post.getContent().substring(0, 50) + "..."
                : post.getContent();
            post.setAiSummary(fallback);
            repository.save(post);
        }
    }

    private PostDto toDto(PostEntity e) {
        long actualComments = commentRepository.countByPostId(e.getId());
        String avatarUrl = userRepository.findById(e.getUserId())
                .map(UserEntity::getAvatarUrl).orElse(null);
        return new PostDto(
                e.getId(),
                e.getUserId(),
                e.getAuthorName(),
                e.getBookId(),
                e.getContent(),
                e.getAiSummary(),
                e.getLikes(),
                (int) actualComments,
                e.getCreatedAt(),
                avatarUrl
        );
    }

    private List<PostDto> toDtoList(List<PostEntity> entities) {
        if (entities.isEmpty()) return List.of();
        List<Long> postIds = entities.stream().map(PostEntity::getId).toList();
        Map<Long, Long> commentCounts = commentRepository.countByPostIdIn(postIds).stream()
                .collect(Collectors.toMap(r -> (Long) r[0], r -> (Long) r[1], (a, b) -> a));
        List<Long> userIds = entities.stream().map(PostEntity::getUserId).distinct().toList();
        Map<Long, String> avatarMap = userRepository.findAllById(userIds).stream()
                .collect(Collectors.toMap(UserEntity::getId, u -> u.getAvatarUrl() != null ? u.getAvatarUrl() : "", (a, b) -> a));
        return entities.stream().map(e -> new PostDto(
                e.getId(), e.getUserId(), e.getAuthorName(), e.getBookId(),
                e.getContent(), e.getAiSummary(), e.getLikes(),
                commentCounts.getOrDefault(e.getId(), 0L).intValue(),
                e.getCreatedAt(), avatarMap.getOrDefault(e.getUserId(), null)
        )).toList();
    }
}
