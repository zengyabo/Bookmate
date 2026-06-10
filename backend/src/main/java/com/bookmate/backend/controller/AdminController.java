package com.bookmate.backend.controller;

/**
 * AdminController - Admin模块 REST API 控制器
 * 处理客户端请求，调用 Repository 层进行数据操作，返回 JSON 响应
 */

import com.bookmate.backend.entity.UserEntity;
import com.bookmate.backend.entity.BookEntity;
import com.bookmate.backend.entity.PostEntity;
import com.bookmate.backend.entity.CommentEntity;
import com.bookmate.backend.entity.ReportEntity;
import com.bookmate.backend.entity.SystemConfigEntity;
import com.bookmate.backend.repository.UserRepository;
import com.bookmate.backend.repository.BookRepository;
import com.bookmate.backend.repository.PostRepository;
import com.bookmate.backend.repository.CommentRepository;
import com.bookmate.backend.repository.ReportRepository;
import com.bookmate.backend.repository.SystemConfigRepository;
import com.bookmate.backend.dto.ApiResponse;
import com.bookmate.backend.exception.AuthException;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.data.domain.Sort;
import org.springframework.web.bind.annotation.*;

import java.util.*;

@RestController
@RequestMapping("/api/admin")
public class AdminController {

    private final UserRepository userRepository;
    private final PostRepository postRepository;
    private final ReportRepository reportRepository;
    private final CommentRepository commentRepository;
    private final BookRepository bookRepository;
    private final SystemConfigRepository systemConfigRepository;

    public AdminController(UserRepository userRepository,
                          PostRepository postRepository,
                          ReportRepository reportRepository,
                          CommentRepository commentRepository,
                          BookRepository bookRepository,
                          SystemConfigRepository systemConfigRepository) {
        this.userRepository = userRepository;
        this.postRepository = postRepository;
        this.reportRepository = reportRepository;
        this.commentRepository = commentRepository;
        this.bookRepository = bookRepository;
        this.systemConfigRepository = systemConfigRepository;
    }

    private void requireAdmin(HttpServletRequest request) {
        String role = (String) request.getAttribute("authenticatedUserRole");
        if (role == null || !"admin".equalsIgnoreCase(role)) {
            throw new AuthException("需要管理员权限才能执行此操作");
        }
    }

    // ========== Dashboard Stats ==========
    @GetMapping("/stats")
    public ApiResponse<Map<String, Object>> getStats(HttpServletRequest request) {
        requireAdmin(request);

        Map<String, Object> stats = new LinkedHashMap<>();
        stats.put("totalUsers", userRepository.count());
        stats.put("totalPosts", postRepository.count());
        stats.put("totalComments", commentRepository.count());
        long pendingReports = reportRepository.countByStatus("pending");
        stats.put("pendingReports", pendingReports);
        return ApiResponse.ok(stats, "获取成功");
    }

    // ========== Report Management ==========
    @GetMapping("/reports")
    public ApiResponse<List<Map<String, Object>>> getReports(
            @RequestParam(defaultValue = "pending") String status,
            HttpServletRequest request) {
        requireAdmin(request);

        var reports = reportRepository.findByStatus(status, Sort.by(Sort.Direction.DESC, "createdAt"));

        List<Long> reporterIds = reports.stream().map(ReportEntity::getReporterUserId).distinct().toList();
        Map<Long, String> usernameMap = userRepository.findAllById(reporterIds).stream()
                .collect(java.util.stream.Collectors.toMap(UserEntity::getId, UserEntity::getUsername, (a, b) -> a));

        List<Long> postIds = reports.stream()
                .filter(r -> "post".equals(r.getTargetType()))
                .map(ReportEntity::getTargetId).distinct().toList();
        Map<Long, PostEntity> postMap = postIds.isEmpty() ? Map.of()
                : postRepository.findAllById(postIds).stream()
                    .collect(java.util.stream.Collectors.toMap(PostEntity::getId, p -> p, (a, b) -> a));

        var list = reports.stream()
                .map(r -> {
                    Map<String, Object> m = new LinkedHashMap<>();
                    m.put("id", r.getId());
                    m.put("reporterUserId", r.getReporterUserId());
                    m.put("reporterUsername", usernameMap.getOrDefault(r.getReporterUserId(), "未知"));
                    m.put("targetType", r.getTargetType());
                    m.put("targetId", r.getTargetId());
                    m.put("reason", r.getReason());
                    m.put("status", r.getStatus());
                    m.put("createdAt", r.getCreatedAt());

                    if ("post".equals(r.getTargetType())) {
                        PostEntity p = postMap.get(r.getTargetId());
                        if (p != null) {
                            m.put("targetContent", p.getContent());
                            m.put("targetAuthorId", p.getUserId());
                            m.put("targetAuthorName", p.getAuthorName());
                        }
                    }
                    return m;
                }).toList();
        return ApiResponse.ok(list, "获取成功");
    }

    @PutMapping("/reports/{id}/resolve")
    public ApiResponse<Void> resolveReport(@PathVariable Long id,
                                           @RequestParam(defaultValue = "resolved") String action,
                                           HttpServletRequest request) {
        requireAdmin(request);

        return reportRepository.findById(id).map(r -> {
            r.setStatus("resolved");
            reportRepository.save(r);
            if ("delete".equals(action) && "post".equals(r.getTargetType())) {
                postRepository.findById(r.getTargetId()).ifPresent(postRepository::delete);
            }
            return ApiResponse.<Void>ok(null, "举报已处理");
        }).orElseGet(() -> ApiResponse.fail("该举报不存在或已被处理"));
    }

    // ========== User Management ==========
    @GetMapping("/users")
    public ApiResponse<List<Map<String, Object>>> getUsers(HttpServletRequest request) {
        requireAdmin(request);

        var list = userRepository.findAll(Sort.by(Sort.Direction.DESC, "id"))
                .stream().map(u -> {
                    Map<String, Object> m = new LinkedHashMap<>();
                    m.put("id", u.getId());
                    m.put("username", u.getUsername());
                    m.put("account", u.getAccount());
                    m.put("avatarUrl", u.getAvatarUrl());
                    m.put("bio", u.getBio());
                    m.put("role", u.getRole());
                    m.put("tags", u.getTags());
                    return m;
                }).toList();
        return ApiResponse.ok(list, "获取成功");
    }

    @PutMapping("/users/{id}/role")
    public ApiResponse<Void> setUserRole(@PathVariable Long id,
                                         @RequestParam String role,
                                         HttpServletRequest request) {
        requireAdmin(request);

        return userRepository.findById(id).map(u -> {
            u.setRole(role);
            userRepository.save(u);
            return ApiResponse.<Void>ok(null, "用户角色已更新");
        }).orElseGet(() -> ApiResponse.fail("该用户不存在"));
    }

    @DeleteMapping("/users/{id}")
    public ApiResponse<Void> deleteUser(@PathVariable Long id, HttpServletRequest request) {
        requireAdmin(request);

        if (!userRepository.existsById(id)) return ApiResponse.fail("该用户不存在");

        var target = userRepository.findById(id).get();
        if ("admin".equalsIgnoreCase(target.getRole())) {
            return ApiResponse.fail("无法删除管理员账号");
        }

        userRepository.deleteById(id);
        return ApiResponse.ok(null, "该用户已被删除");
    }

    // ========== Post Management ==========
    @GetMapping("/posts")
    public ApiResponse<List<Map<String, Object>>> getPosts(
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size,
            HttpServletRequest request) {
        requireAdmin(request);

        var pageable = org.springframework.data.domain.PageRequest.of(page, size, Sort.by(Sort.Direction.DESC, "id"));
        var list = postRepository.findAll(pageable).map(p -> {
            Map<String, Object> m = new LinkedHashMap<>();
            m.put("id", p.getId());
            m.put("userId", p.getUserId());
            m.put("authorName", p.getAuthorName());
            m.put("content", p.getContent());
            m.put("likes", p.getLikes());
            m.put("comments", p.getComments());
            m.put("createdAt", p.getCreatedAt());
            return m;
        }).toList();
        return ApiResponse.ok(list, "获取成功");
    }

    @DeleteMapping("/posts/{id}")
    public ApiResponse<Void> deletePost(@PathVariable Long id, HttpServletRequest request) {
        requireAdmin(request);

        if (!postRepository.existsById(id)) return ApiResponse.fail("该动态不存在或已被删除");
        commentRepository.deleteByPostId(id);
        postRepository.deleteById(id);
        return ApiResponse.ok(null, "该动态已被删除");
    }

    // ========== Comment Management ==========
    @GetMapping("/comments")
    public ApiResponse<List<Map<String, Object>>> getComments(
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size,
            HttpServletRequest request) {
        requireAdmin(request);

        var pageable = org.springframework.data.domain.PageRequest.of(page, size, Sort.by(Sort.Direction.DESC, "id"));
        var list = commentRepository.findAll(pageable).map(c -> {
            Map<String, Object> m = new LinkedHashMap<>();
            m.put("id", c.getId());
            m.put("postId", c.getPostId());
            m.put("userId", c.getUserId());
            m.put("authorName", c.getAuthorName());
            m.put("content", c.getContent());
            m.put("parentId", c.getParentId());
            m.put("createdAt", c.getCreatedAt());
            return m;
        }).toList();
        return ApiResponse.ok(list, "获取成功");
    }

    @DeleteMapping("/comments/{id}")
    public ApiResponse<Void> deleteComment(@PathVariable Long id, HttpServletRequest request) {
        requireAdmin(request);

        var comment = commentRepository.findById(id).orElse(null);
        if (comment == null) return ApiResponse.fail("该评论不存在或已被删除");

        List<CommentEntity> toDelete = new ArrayList<>();
        collectNestedReplies(comment, toDelete);
        commentRepository.deleteAll(toDelete);
        postRepository.decrementComments(comment.getPostId(), toDelete.size());
        return ApiResponse.ok(null, "该评论已被删除");
    }

    private void collectNestedReplies(CommentEntity parent, List<CommentEntity> result) {
        result.add(parent);
        List<CommentEntity> replies = commentRepository.findByPostIdAndParentIdOrderByCreatedAtAsc(parent.getPostId(), parent.getId());
        for (CommentEntity reply : replies) {
            collectNestedReplies(reply, result);
        }
    }

    // ========== Book Management ==========
    @GetMapping("/books")
    public ApiResponse<List<Map<String, Object>>> getBooks(
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size,
            HttpServletRequest request) {
        requireAdmin(request);

        var pageable = org.springframework.data.domain.PageRequest.of(page, size, Sort.by(Sort.Direction.DESC, "id"));
        var list = bookRepository.findAll(pageable).map(b -> {
            Map<String, Object> m = new LinkedHashMap<>();
            m.put("id", b.getId());
            m.put("title", b.getTitle());
            m.put("author", b.getAuthor());
            m.put("coverUrl", b.getCoverUrl());
            m.put("description", b.getDescription());
            m.put("category", b.getCategory());
            m.put("rating", b.getRating());
            m.put("pageCount", b.getPageCount());
            m.put("readerCount", b.getReaderCount());
            m.put("tags", b.getTags());
            return m;
        }).toList();
        return ApiResponse.ok(list, "获取成功");
    }

    @DeleteMapping("/books/{id}")
    public ApiResponse<Void> deleteBook(@PathVariable Long id, HttpServletRequest request) {
        requireAdmin(request);

        if (!bookRepository.existsById(id)) return ApiResponse.fail("该书籍不存在");
        bookRepository.deleteById(id);
        return ApiResponse.ok(null, "该书籍已被删除");
    }

    @PostMapping("/books")
    public ApiResponse<Map<String, Object>> addBook(@RequestBody Map<String, Object> body,
                                                     HttpServletRequest request) {
        requireAdmin(request);

        BookEntity book = new BookEntity();
        book.setTitle(Objects.toString(body.get("title"), ""));
        book.setAuthor(Objects.toString(body.get("author"), ""));
        book.setCoverUrl(Objects.toString(body.get("coverUrl"), ""));
        book.setDescription(Objects.toString(body.get("description"), ""));
        book.setCategory(Objects.toString(body.get("category"), ""));
        book.setPageCount(Integer.parseInt(Objects.toString(body.get("pageCount"), "0")));
        book.setRating(Double.parseDouble(Objects.toString(body.get("rating"), "0")));
        book.setReaderCount(0);
        book.setTags(Objects.toString(body.get("tags"), ""));

        var saved = bookRepository.save(book);
        Map<String, Object> result = new LinkedHashMap<>();
        result.put("id", saved.getId());
        result.put("title", saved.getTitle());
        return ApiResponse.ok(result, "书籍已成功添加");
    }

    // ========== System Config ==========
    @GetMapping("/config")
    public ApiResponse<List<SystemConfigEntity>> getConfig(HttpServletRequest request) {
        requireAdmin(request);

        var list = systemConfigRepository.findAll(Sort.by(Sort.Direction.ASC, "configKey"));
        return ApiResponse.ok(list, "获取成功");
    }

    @PutMapping("/config/{key}")
    public ApiResponse<SystemConfigEntity> updateConfig(@PathVariable String key,
                                                         @RequestBody Map<String, String> body,
                                                         HttpServletRequest request) {
        requireAdmin(request);

        var config = systemConfigRepository.findByConfigKey(key)
                .orElseGet(() -> {
                    var c = new SystemConfigEntity();
                    c.setConfigKey(key);
                    return c;
                });
        config.setConfigValue(body.getOrDefault("configValue", ""));
        if (body.containsKey("description")) {
            config.setDescription(body.get("description"));
        }
        var saved = systemConfigRepository.save(config);
        return ApiResponse.ok(saved, "系统配置已更新");
    }
}
