package com.bookmate.backend.controller;

/**
 * CommentController - Comment模块 REST API 控制器
 * 处理客户端请求，调用 Repository 层进行数据操作，返回 JSON 响应
 */

import com.bookmate.backend.entity.UserEntity;
import com.bookmate.backend.entity.CommentEntity;
import com.bookmate.backend.repository.UserRepository;
import com.bookmate.backend.repository.PostRepository;
import com.bookmate.backend.repository.CommentRepository;
import com.bookmate.backend.dto.CommentDto;
import com.bookmate.backend.dto.ApiResponse;
import com.bookmate.backend.exception.AuthException;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.web.bind.annotation.*;

import java.time.Duration;
import java.time.Instant;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.ConcurrentHashMap;

@RestController
@RequestMapping("/api/comments")
public class CommentController {

    private final CommentRepository commentRepository;
    private final PostRepository postRepository;
    private final UserRepository userRepository;
    private final ConcurrentHashMap<String, Instant> actionIdempotency = new ConcurrentHashMap<>();

    public CommentController(CommentRepository commentRepository, PostRepository postRepository, UserRepository userRepository) {
        this.commentRepository = commentRepository;
        this.postRepository = postRepository;
        this.userRepository = userRepository;
    }

    private Long getAuthenticatedUserId(HttpServletRequest request) {
        Long userId = (Long) request.getAttribute("authenticatedUserId");
        if (userId == null) {
            throw new AuthException("请先登录");
        }
        return userId;
    }

    @GetMapping("/post/{postId}")
    public ApiResponse<List<CommentDto>> getCommentsByPost(@PathVariable Long postId) {
        List<CommentDto> comments = commentRepository.findByPostIdOrderByCreatedAtAsc(postId)
                .stream()
                .map(this::toDto)
                .toList();
        return ApiResponse.ok(comments, "获取成功");
    }

    @GetMapping("/post/{postId}/tree")
    public ApiResponse<List<CommentTreeDto>> getCommentTreeByPost(@PathVariable Long postId) {
        List<CommentEntity> roots = commentRepository.findByPostIdAndParentIdIsNullOrderByCreatedAtAsc(postId);
        List<CommentTreeDto> tree = roots.stream().map(root -> {
            List<CommentDto> replies = commentRepository.findByPostIdAndParentIdOrderByCreatedAtAsc(postId, root.getId())
                    .stream()
                    .map(this::toDto)
                    .toList();
            return new CommentTreeDto(toDto(root), replies);
        }).toList();
        return ApiResponse.ok(tree, "获取成功");
    }

    @PostMapping
    public ApiResponse<CommentDto> createComment(@RequestBody CreateCommentRequest req, HttpServletRequest request) {
        if (req.content() == null || req.content().isBlank()) {
            return ApiResponse.fail("评论内容不能为空，说点什么吧");
        }
        if (!postRepository.existsById(req.postId())) {
            return ApiResponse.fail("该动态不存在或已被删除");
        }
        if (req.userId() == null) {
            return ApiResponse.fail("请先登录后再评论");
        }
        Long authUserId = getAuthenticatedUserId(request);
        if (!authUserId.equals(req.userId())) {
            return ApiResponse.fail("暂无操作权限");
        }

        CommentEntity comment = new CommentEntity();
        comment.setPostId(req.postId());
        comment.setUserId(req.userId());
        comment.setAuthorName(req.authorName() == null || req.authorName().isBlank() ? userRepository.findById(req.userId()).map(UserEntity::getUsername).orElse("书友") : req.authorName());
        comment.setContent(req.content());
        comment.setParentId(null);
        comment.setCreatedAt(LocalDateTime.now());

        CommentEntity saved = commentRepository.save(comment);

        postRepository.incrementComments(req.postId());

        return ApiResponse.ok(toDto(saved), "评论成功");
    }

    @PostMapping("/{commentId}/reply")
    public ApiResponse<CommentDto> replyComment(@PathVariable Long commentId, @RequestBody ReplyCommentRequest req, HttpServletRequest request) {
        if (req.content() == null || req.content().isBlank()) {
            return ApiResponse.fail("回复内容不能为空，说点什么吧");
        }
        if (req.userId() == null) {
            return ApiResponse.fail("请先登录后再回复");
        }
        Long authUserId = getAuthenticatedUserId(request);
        if (!authUserId.equals(req.userId())) {
            return ApiResponse.fail("暂无操作权限");
        }

        var parentOpt = commentRepository.findById(commentId);
        if (parentOpt.isEmpty()) {
            return ApiResponse.fail("该评论不存在或已被删除");
        }
        var parent = parentOpt.get();

        CommentEntity reply = new CommentEntity();
        reply.setPostId(parent.getPostId());
        reply.setUserId(req.userId());
        reply.setAuthorName(req.authorName() == null || req.authorName().isBlank() ? userRepository.findById(req.userId()).map(UserEntity::getUsername).orElse("书友") : req.authorName());
        reply.setContent(req.content());
        reply.setParentId(parent.getId());
        reply.setCreatedAt(LocalDateTime.now());

        CommentEntity saved = commentRepository.save(reply);

        postRepository.incrementComments(parent.getPostId());

        return ApiResponse.ok(toDto(saved), "回复成功");
    }

    @PostMapping("/{id}/like")
    public ApiResponse<CommentDto> likeComment(@PathVariable Long id, @RequestParam Long userId,
            @RequestHeader(value = "X-Action-Id", required = false) String actionId) {
        if (isDuplicateAction(actionId)) {
            var comment = commentRepository.findById(id).orElse(null);
            return comment != null ? ApiResponse.ok(toDto(comment), "已点过赞了")
                : ApiResponse.fail("该评论不存在或已被删除");
        }
        if (!commentRepository.existsById(id)) {
            return ApiResponse.fail("该评论不存在或已被删除");
        }
        commentRepository.incrementLikes(id);
        var comment = commentRepository.findById(id).orElseThrow();
        return ApiResponse.ok(toDto(comment), "点赞成功");
    }

    @PostMapping("/{id}/unlike")
    public ApiResponse<CommentDto> unlikeComment(@PathVariable Long id, @RequestParam Long userId,
            @RequestHeader(value = "X-Action-Id", required = false) String actionId) {
        if (isDuplicateAction(actionId)) {
            var comment = commentRepository.findById(id).orElse(null);
            return comment != null ? ApiResponse.ok(toDto(comment), "已取消点赞")
                : ApiResponse.fail("该评论不存在或已被删除");
        }
        if (!commentRepository.existsById(id)) {
            return ApiResponse.fail("该评论不存在或已被删除");
        }
        commentRepository.decrementLikes(id);
        var comment = commentRepository.findById(id).orElseThrow();
        return ApiResponse.ok(toDto(comment), "已取消点赞");
    }

    @DeleteMapping("/{id}")
    public ApiResponse<Void> deleteComment(@PathVariable Long id, HttpServletRequest request) {
        Long authUserId = getAuthenticatedUserId(request);
        return commentRepository.findById(id)
                .map(comment -> {
                    if (!comment.getUserId().equals(authUserId)) {
                        return ApiResponse.<Void>fail("暂无操作权限");
                    }
                    List<CommentEntity> toDelete = new ArrayList<>();
                    collectNestedReplies(comment, toDelete);
                    commentRepository.deleteAll(toDelete);
                    postRepository.decrementComments(comment.getPostId(), toDelete.size());
                    return ApiResponse.<Void>ok(null, "删除成功");
                })
                .orElseGet(() -> ApiResponse.<Void>fail("该评论不存在或已被删除"));
    }

    private void collectNestedReplies(CommentEntity parent, List<CommentEntity> result) {
        result.add(parent);
        List<CommentEntity> replies = commentRepository.findByPostIdAndParentIdOrderByCreatedAtAsc(parent.getPostId(), parent.getId());
        for (CommentEntity reply : replies) {
            collectNestedReplies(reply, result);
        }
    }

    private boolean isDuplicateAction(String actionId) {
        if (actionId == null || actionId.isBlank()) return false;
        Instant now = Instant.now();
        actionIdempotency.entrySet().removeIf(e -> Duration.between(e.getValue(), now).toMinutes() >= 10);
        Instant prev = actionIdempotency.putIfAbsent(actionId, now);
        return prev != null;
    }

    private CommentDto toDto(CommentEntity e) {
        String avatarUrl = userRepository.findById(e.getUserId())
                .map(UserEntity::getAvatarUrl).orElse(null);
        return new CommentDto(
                e.getId(),
                e.getPostId(),
                e.getUserId(),
                e.getAuthorName(),
                e.getContent(),
                e.getParentId(),
                e.getCreatedAt(),
                e.getLikes(),
                avatarUrl
        );
    }
}

record CreateCommentRequest(Long postId, Long userId, String authorName, String content) {}
record ReplyCommentRequest(Long userId, String authorName, String content) {}
record CommentTreeDto(CommentDto comment, List<CommentDto> replies) {}
