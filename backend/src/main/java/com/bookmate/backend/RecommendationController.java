package com.bookmate.backend;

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
            result = topBooks.stream()
                .filter(b -> !userShelfBookIds.contains(b.getId().toString()))
                .sorted(Comparator.<BookEntity, Long>comparing((BookEntity b) -> {
                    long score = shelfCounts.getOrDefault(b.getId(), 0L) * 6L;
                    if (userId != null && !preferredCategories.isEmpty()
                        && b.getCategory() != null && preferredCategories.contains(b.getCategory())) {
                        score += 20;
                    }
                    return score;
                }).reversed())
                .limit(limit)
                .map(this::toDto)
                .collect(Collectors.toList());
        }

        return ApiResponse.ok(result, "获取成功");
    }

    private BookDto toDto(BookEntity book) {
        return new BookDto(
            book.getId(), book.getTitle(), book.getAuthor(),
            book.getCoverUrl(), book.getDescription(), book.getCategory(),
            book.getRating(), book.getPageCount(), book.getReaderCount()
        );
    }
}
