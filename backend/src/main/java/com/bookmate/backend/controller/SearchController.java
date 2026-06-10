package com.bookmate.backend.controller;

/**
 * SearchController - Search模块 REST API 控制器
 * 处理客户端请求，调用 Repository 层进行数据操作，返回 JSON 响应
 */

import com.bookmate.backend.entity.UserEntity;
import com.bookmate.backend.entity.PostEntity;
import com.bookmate.backend.repository.UserRepository;
import com.bookmate.backend.repository.BookRepository;
import com.bookmate.backend.repository.PostRepository;
import com.bookmate.backend.repository.CommentRepository;
import com.bookmate.backend.repository.ReviewRepository;
import com.bookmate.backend.dto.UserDto;
import com.bookmate.backend.dto.BookDto;
import com.bookmate.backend.dto.PostDto;
import com.bookmate.backend.dto.ApiResponse;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.web.bind.annotation.*;

import java.util.*;
import java.util.stream.Collectors;

@RestController
@RequestMapping("/api/search")
public class SearchController {

    private final PostRepository postRepository;
    private final UserRepository userRepository;
    private final CommentRepository commentRepository;
    private final BookRepository bookRepository;
    private final ReviewRepository reviewRepository;

    public SearchController(PostRepository postRepository,
                            UserRepository userRepository,
                            CommentRepository commentRepository,
                            BookRepository bookRepository,
                            ReviewRepository reviewRepository) {
        this.postRepository = postRepository;
        this.userRepository = userRepository;
        this.commentRepository = commentRepository;
        this.bookRepository = bookRepository;
        this.reviewRepository = reviewRepository;
    }

    @GetMapping("/posts")
    public ApiResponse<Map<String, Object>> searchPosts(
            @RequestParam(defaultValue = "") String keyword,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "10") int size) {
        int safePage = Math.max(page, 0);
        int safeSize = Math.min(Math.max(size, 1), 50);

        if (keyword.isBlank()) {
            Map<String, Object> empty = new HashMap<>();
            empty.put("items", List.of());
            empty.put("total", 0);
            return ApiResponse.ok(empty, "搜索成功");
        }

        String k = "%" + keyword.trim() + "%";
        var pg = postRepository.findByContentLikeIgnoreCaseOrderByCreatedAtDesc(
                k, PageRequest.of(safePage, safeSize));

        List<PostEntity> entities = pg.getContent();
        List<Long> postIds = entities.stream().map(PostEntity::getId).toList();
        Map<Long, Long> commentCounts = postIds.isEmpty() ? Map.of()
            : commentRepository.countByPostIdIn(postIds).stream()
                .collect(Collectors.toMap(r -> (Long) r[0], r -> (Long) r[1], (a, b) -> a));
        List<Long> userIds = entities.stream().map(PostEntity::getUserId).distinct().toList();
        Map<Long, String> avatarMap = userRepository.findAllById(userIds).stream()
                .collect(Collectors.toMap(UserEntity::getId, u -> u.getAvatarUrl() != null ? u.getAvatarUrl() : "", (a, b) -> a));

        List<PostDto> items = entities.stream().map(e -> new PostDto(
                e.getId(), e.getUserId(), e.getAuthorName(), e.getBookId(),
                e.getContent(), e.getAiSummary(), e.getLikes(),
                commentCounts.getOrDefault(e.getId(), 0L).intValue(),
                e.getCreatedAt(), avatarMap.getOrDefault(e.getUserId(), null)
        )).toList();

        Map<String, Object> data = new HashMap<>();
        data.put("items", items);
        data.put("total", pg.getTotalElements());
        data.put("hasNext", pg.hasNext());
        return ApiResponse.ok(data, "搜索完成");
    }

    @GetMapping("/users")
    public ApiResponse<List<UserDto>> searchUsers(
            @RequestParam(defaultValue = "") String keyword,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "10") int size) {
        int safePage = Math.max(page, 0);
        int safeSize = Math.min(Math.max(size, 1), 50);

        if (keyword.isBlank()) {
            return ApiResponse.ok(List.of(), "请输入搜索关键词");
        }

        String k = "%" + keyword.trim() + "%";
        var pg = userRepository.findByUsernameLikeIgnoreCaseOrAccountLike(
                k, PageRequest.of(safePage, safeSize, Sort.by(Sort.Direction.DESC, "id")));

        List<UserDto> items = pg.getContent().stream().map(u -> new UserDto(
                u.getId(), u.getUsername(), u.getAccount(), u.getAvatarUrl(),
                u.getBio(), null, u.getTags(), u.getRole()
        )).toList();

        return ApiResponse.ok(items, "搜索成功");
    }

    @GetMapping("/books")
    public ApiResponse<List<BookDto>> searchBooks(
            @RequestParam(defaultValue = "") String keyword,
            @RequestParam(defaultValue = "10") int limit) {
        if (keyword.isBlank()) {
            return ApiResponse.ok(List.of(), "请输入搜索关键词");
        }
        String kw = keyword.trim().toLowerCase();
        List<BookDto> books = bookRepository.findAll().stream()
                .filter(b -> matches(b.getTitle(), kw)
                        || matches(b.getAuthor(), kw)
                        || matches(b.getDescription(), kw))
                .limit(Math.min(limit, 50))
                .map(b -> new BookDto(b.getId(), b.getTitle(), b.getAuthor(), b.getCoverUrl(),
                        b.getDescription(), b.getCategory(), b.getRating(), b.getPageCount(), b.getReaderCount()))
                .toList();
        return ApiResponse.ok(books, "搜索成功");
    }

    @GetMapping("/reviews")
    public ApiResponse<List<Map<String, Object>>> searchReviews(
            @RequestParam(defaultValue = "") String keyword,
            @RequestParam(defaultValue = "10") int limit) {
        if (keyword.isBlank()) {
            return ApiResponse.ok(List.of(), "请输入搜索关键词");
        }
        String kw = keyword.trim().toLowerCase();
        List<Map<String, Object>> reviews = reviewRepository.findAll().stream()
                .filter(r -> r.getContent() != null && r.getContent().toLowerCase().contains(kw))
                .limit(Math.min(limit, 50))
                .map(r -> {
                    var user = userRepository.findById(r.getUserId());
                    String username = user.map(UserEntity::getUsername).orElse("书友");
                    String avatarUrl = user.map(UserEntity::getAvatarUrl).orElse(null);
                    Map<String, Object> map = new LinkedHashMap<>();
                    map.put("id", r.getId());
                    map.put("userId", r.getUserId());
                    map.put("username", username);
                    map.put("avatarUrl", avatarUrl);
                    map.put("bookId", r.getBookId());
                    map.put("rating", r.getRating());
                    map.put("content", r.getContent());
                    map.put("createdAt", r.getCreatedAt());
                    return map;
                })
                .toList();
        return ApiResponse.ok(reviews, "搜索成功");
    }

    @GetMapping("/all")
    public ApiResponse<Map<String, Object>> searchAll(
            @RequestParam(defaultValue = "") String keyword,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "10") int size) {
        Map<String, Object> result = new LinkedHashMap<>();
        result.put("posts", searchPosts(keyword, page, size).data());
        result.put("users", searchUsers(keyword, page, size).data());
        result.put("books", searchBooks(keyword, size).data());
        result.put("reviews", searchReviews(keyword, size).data());
        return ApiResponse.ok(result, "搜索完成");
    }

    private boolean matches(String field, String keyword) {
        return field != null && field.toLowerCase().contains(keyword);
    }
}
