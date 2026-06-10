package com.bookmate.backend.controller;

/**
 * RecommendationController - Recommendation模块 REST API 控制器
 * 处理客户端请求，调用 Repository 层进行数据操作，返回 JSON 响应
 */

import com.bookmate.backend.entity.UserEntity;
import com.bookmate.backend.entity.BookEntity;
import com.bookmate.backend.entity.BookshelfItemEntity;
import com.bookmate.backend.repository.UserRepository;
import com.bookmate.backend.repository.BookRepository;
import com.bookmate.backend.repository.BookshelfItemRepository;
import com.bookmate.backend.dto.BookDto;
import com.bookmate.backend.dto.ApiResponse;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.web.bind.annotation.*;

import java.util.*;
import java.util.stream.Collectors;

@RestController
@RequestMapping("/api/recommend")
public class RecommendationController {

    private static final int MAX_BOOKS = 200;

    private final BookRepository bookRepository;
    private final BookshelfItemRepository bookshelfItemRepository;
    private final UserRepository userRepository;

    public RecommendationController(BookRepository bookRepository,
                                     BookshelfItemRepository bookshelfItemRepository,
                                     UserRepository userRepository) {
        this.bookRepository = bookRepository;
        this.bookshelfItemRepository = bookshelfItemRepository;
        this.userRepository = userRepository;
    }

    @GetMapping
    public ApiResponse<List<BookDto>> getRecommendations(
            @RequestParam(defaultValue = "hot") String type,
            @RequestParam(required = false) Long bookId,
            @RequestParam(defaultValue = "10") int limit,
            @RequestParam(required = false) Long userId) {

        List<BookEntity> topBooks = bookRepository.findAll(
                PageRequest.of(0, MAX_BOOKS, Sort.by(Sort.Direction.DESC, "readerCount"))).getContent();

        Set<String> preferredCategories = new HashSet<>();
        Set<String> userShelfBookIds = new HashSet<>();

        if (userId != null) {
            List<BookshelfItemEntity> userItems = bookshelfItemRepository.findByUserId(userId);
            for (BookshelfItemEntity item : userItems) {
                userShelfBookIds.add(item.getBookId().toString());
                bookRepository.findById(item.getBookId()).ifPresent(b -> {
                    if (b.getCategory() != null && !b.getCategory().isBlank()) {
                        preferredCategories.add(b.getCategory());
                    }
                });
            }
            userRepository.findById(userId).ifPresent(u -> {
                if (u.getTags() != null && !u.getTags().isBlank()) {
                    for (String tag : u.getTags().split(",")) {
                        preferredCategories.add(tag.trim());
                    }
                }
            });
        }

        // Pre-compute shelf counts for all candidate books in one batch query
        List<Long> allBookIds = topBooks.stream().map(BookEntity::getId).collect(Collectors.toList());
        Map<Long, Long> shelfCounts = allBookIds.isEmpty() ? Map.of()
            : bookshelfItemRepository.countByBookIdIn(allBookIds).stream()
                .collect(Collectors.toMap(r -> (Long) r[0], r -> (Long) r[1], (a, b) -> a));

        // Collaborative: find similar users' books for boosting
        Set<Long> collabBookIds = new HashSet<>();
        if (userId != null && "for-you".equals(type)) {
            collabBookIds = findCollaborativeBooks(userId, userShelfBookIds, preferredCategories);
        }

        List<BookDto> result;

        if ("similar".equals(type) && bookId != null) {
            BookEntity target = bookRepository.findById(bookId).orElse(null);
            if (target == null) return ApiResponse.fail("书籍不存在");

            result = topBooks.stream()
                .filter(b -> !b.getId().equals(bookId) && target.getCategory() != null
                    && target.getCategory().equals(b.getCategory()))
                .sorted(Comparator.<BookEntity, Long>comparing(
                    b -> shelfCounts.getOrDefault(b.getId(), 0L) * 6L).reversed())
                .limit(limit)
                .map(this::toDto)
                .collect(Collectors.toList());
        } else {
            Set<Long> finalCollabBookIds = collabBookIds;
            result = topBooks.stream()
                .filter(b -> !userShelfBookIds.contains(b.getId().toString()))
                .sorted(Comparator.<BookEntity, Long>comparing((BookEntity b) -> {
                    long score = shelfCounts.getOrDefault(b.getId(), 0L) * 6L;
                    if (userId != null && !preferredCategories.isEmpty()
                        && b.getCategory() != null && preferredCategories.contains(b.getCategory())) {
                        score += 20;
                    }
                    if (finalCollabBookIds.contains(b.getId())) {
                        score += 15;
                    }
                    return score;
                }).reversed())
                .limit(limit)
                .map(this::toDto)
                .collect(Collectors.toList());
        }

        return ApiResponse.ok(result, "获取成功");
    }

    /**
     * Find books from users with similar shelf overlap (Jaccard similarity).
     * Returns book IDs that similar users have read but current user hasn't.
     */
    private Set<Long> findCollaborativeBooks(Long userId, Set<String> userShelfBookIds,
                                              Set<String> preferredCategories) {
        Set<Long> result = new HashSet<>();
        try {
            // Find users who share categories with current user
            List<UserEntity> allUsers = userRepository.findAll();
            Map<Long, Double> userSimilarity = new HashMap<>();

            for (UserEntity other : allUsers) {
                if (other.getId().equals(userId)) continue;
                List<BookshelfItemEntity> otherItems = bookshelfItemRepository.findByUserId(other.getId());
                if (otherItems.isEmpty()) continue;

                Set<String> otherBookIds = otherItems.stream()
                    .map(i -> i.getBookId().toString())
                    .collect(Collectors.toSet());

                // Jaccard similarity on shelf overlap
                Set<String> intersection = new HashSet<>(userShelfBookIds);
                intersection.retainAll(otherBookIds);
                Set<String> union = new HashSet<>(userShelfBookIds);
                union.addAll(otherBookIds);

                double similarity = union.isEmpty() ? 0.0
                    : (double) intersection.size() / union.size();

                if (similarity > 0.1) {
                    userSimilarity.put(other.getId(), similarity);
                }
            }

            // Collect books from similar users (sorted by similarity)
            userSimilarity.entrySet().stream()
                .sorted(Map.Entry.<Long, Double>comparingByValue().reversed())
                .limit(10)
                .forEach(entry -> {
                    bookshelfItemRepository.findByUserId(entry.getKey()).stream()
                        .filter(item -> !userShelfBookIds.contains(item.getBookId().toString()))
                        .limit(5)
                        .forEach(item -> result.add(item.getBookId()));
                });
        } catch (Exception e) {
            // Collaborative filtering is best-effort, fall back to content-based
        }
        return result;
    }

    private BookDto toDto(BookEntity book) {
        return new BookDto(
            book.getId(), book.getTitle(), book.getAuthor(),
            book.getCoverUrl(), book.getDescription(), book.getCategory(),
            book.getRating(), book.getPageCount(), book.getReaderCount()
        );
    }
}
