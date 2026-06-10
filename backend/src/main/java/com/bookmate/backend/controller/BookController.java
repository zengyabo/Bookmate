package com.bookmate.backend.controller;

/**
 * BookController - Book模块 REST API 控制器
 * 处理客户端请求，调用 Repository 层进行数据操作，返回 JSON 响应
 */

import com.bookmate.backend.entity.BookEntity;
import com.bookmate.backend.repository.BookRepository;
import com.bookmate.backend.repository.ReviewRepository;
import com.bookmate.backend.dto.BookDto;
import com.bookmate.backend.dto.BookPageDto;
import com.bookmate.backend.dto.ApiResponse;
import com.bookmate.backend.service.ContentGenerator;
import jakarta.persistence.criteria.Predicate;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.web.bind.annotation.*;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;

@RestController
@RequestMapping("/api/books")
public class BookController {

    private final BookRepository repository;
    private final ReviewRepository reviewRepository;

    public BookController(BookRepository repository, ReviewRepository reviewRepository) {
        this.repository = repository;
        this.reviewRepository = reviewRepository;
    }

    @GetMapping
    public ApiResponse<List<BookDto>> getBooks() {
        var items = repository.findAll(Sort.by(Sort.Direction.DESC, "readerCount"))
                .stream().map(this::toDto).toList();
        return ApiResponse.ok(items, "获取成功");
    }

    @GetMapping("/search")
    public ApiResponse<BookPageDto> searchBooks(
            @RequestParam(defaultValue = "") String keyword,
            @RequestParam(required = false) String category,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "10") int size
    ) {
        int safePage = Math.max(page, 0);
        int safeSize = Math.min(Math.max(size, 1), 50);

        String normalizedKeyword = normalize(keyword);
        List<String> expandedTerms = expandTerms(normalizedKeyword);

        Specification<BookEntity> spec = (root, query, cb) -> {
            List<Predicate> predicates = new ArrayList<>();

            if (!expandedTerms.isEmpty()) {
                List<Predicate> orParts = new ArrayList<>();
                for (String term : expandedTerms) {
                    String k = "%" + term + "%";
                    orParts.add(cb.like(cb.lower(root.get("title")), k));
                    orParts.add(cb.like(cb.lower(root.get("author")), k));
                    orParts.add(cb.like(cb.lower(root.get("description")), k));
                }
                predicates.add(cb.or(orParts.toArray(new Predicate[0])));
            }

            if (category != null && !category.isBlank()) {
                predicates.add(cb.equal(root.get("category"), category.trim()));
            }

            return cb.and(predicates.toArray(new Predicate[0]));
        };

        var result = repository.findAll(spec, PageRequest.of(safePage, safeSize, Sort.by(Sort.Direction.DESC, "readerCount")));

        if (result.isEmpty() && !normalizedKeyword.isBlank()) {
            List<BookDto> allBooks = repository.findAll(Sort.by(Sort.Direction.DESC, "readerCount"))
                    .stream()
                    .filter(e -> category == null || category.isBlank() || category.trim().equals(e.getCategory()))
                    .map(this::toDto)
                    .toList();

            List<BookDto> fallback = allBooks.stream()
                    .map(b -> new ScoredBook(b, scoreBook(b, normalizedKeyword, expandedTerms)))
                    .filter(sb -> sb.score >= 20)
                    .sorted(Comparator
                            .comparingInt(ScoredBook::score).reversed()
                            .thenComparing((ScoredBook sb) -> sb.book.readerCount(), Comparator.reverseOrder())
                            .thenComparing((ScoredBook sb) -> sb.book.rating(), Comparator.reverseOrder()))
                    .skip((long) safePage * safeSize)
                    .limit(safeSize)
                    .map(ScoredBook::book)
                    .toList();

            int totalFiltered = (int) allBooks.stream()
                    .map(b -> new ScoredBook(b, scoreBook(b, normalizedKeyword, expandedTerms)))
                    .filter(sb -> sb.score >= 20)
                    .count();
            var fallbackPayload = new BookPageDto(
                    fallback,
                    totalFiltered,
                    safePage,
                    safeSize
            );
            return ApiResponse.ok(fallbackPayload, fallback.isEmpty() ? "暂未找到匹配的书籍，试试其他关键词吧" : "获取成功");
        }

        var payload = new BookPageDto(
                result.getContent().stream().map(this::toDto).toList(),
                result.getTotalElements(),
                safePage,
                safeSize
        );
        return ApiResponse.ok(payload, result.isEmpty() && !normalizedKeyword.isBlank() ? "暂未找到匹配的书籍，试试其他关键词吧" : "获取成功");
    }

    @GetMapping("/{id}")
    public ApiResponse<BookDto> getBookById(@PathVariable Long id) {
        return repository.findById(id)
                .map(b -> ApiResponse.ok(toDto(b), "获取成功"))
                .orElseGet(() -> ApiResponse.fail("该书籍不存在"));
    }

    @GetMapping("/ranking")
    public ApiResponse<List<BookDto>> ranking() {
        return getBooks();
    }

    @GetMapping("/{id}/rating-summary")
    public ApiResponse<RatingSummaryDto> getRatingSummary(@PathVariable Long id) {
        if (!repository.existsById(id)) {
            return ApiResponse.fail("该书籍不存在");
        }
        double avg = reviewRepository.averageRatingByBookId(id);
        List<Object[]> distribution = reviewRepository.ratingDistributionByBookId(id);
        var distMap = new java.util.LinkedHashMap<Integer, Long>();
        for (int i = 5; i >= 1; i--) distMap.put(i, 0L);
        for (Object[] row : distribution) {
            distMap.put(((Number) row[0]).intValue(), (Long) row[1]);
        }
        int totalReviews = reviewRepository.countByBookId(id);
        return ApiResponse.ok(new RatingSummaryDto(Math.round(avg * 10) / 10.0, distMap, totalReviews), "获取成功");
    }

    public record RatingSummaryDto(double averageRating, java.util.Map<Integer, Long> distribution, int totalReviews) {}

    @GetMapping("/{id}/content")
    public ApiResponse<List<String>> getBookContent(@PathVariable Long id) {
        var book = repository.findById(id).orElse(null);
        if (book == null) {
            return ApiResponse.fail("该书籍不存在");
        }
        List<String> pages = ContentGenerator.generate(book.getTitle(), book.getAuthor(), book.getCategory(), book.getPageCount());
        return ApiResponse.ok(pages, "获取成功");
    }

    @GetMapping(value = "/{id}/download", produces = "text/plain; charset=UTF-8")
    public @ResponseBody String downloadBook(@PathVariable Long id) {
        var book = repository.findById(id).orElse(null);
        if (book == null) {
            return "书籍不存在";
        }
        List<String> pages = ContentGenerator.generate(book.getTitle(), book.getAuthor(), book.getCategory(), book.getPageCount());
        StringBuilder sb = new StringBuilder();
        sb.append(book.getTitle()).append("\n");
        sb.append("作者：").append(book.getAuthor()).append("\n");
        sb.append("=".repeat(40)).append("\n\n");
        for (int i = 0; i < pages.size(); i++) {
            sb.append(pages.get(i)).append("\n\n");
            sb.append("--- 第").append(i + 1).append("页 ---\n\n");
        }
        return sb.toString();
    }

    private BookDto toDto(BookEntity e) {
        return new BookDto(
                e.getId(),
                e.getTitle(),
                e.getAuthor(),
                e.getCoverUrl(),
                e.getDescription(),
                e.getCategory(),
                e.getRating(),
                e.getPageCount(),
                e.getReaderCount()
        );
    }

    private String normalize(String s) {
        if (s == null) return "";
        return s.toLowerCase(Locale.ROOT)
                .replaceAll("\\s+", "")
                .replaceAll("[·•・,，。.!！?？:：;；\\-_/\\(\\)\\[\\]{}'\"`~]", "")
                .trim();
    }

    private List<String> expandTerms(String keyword) {
        if (keyword == null || keyword.isBlank()) return List.of();

        Set<String> terms = new LinkedHashSet<>();
        terms.add(keyword);

        if (keyword.contains("三体") || keyword.contains("santi")) {
            terms.add("三体");
            terms.add("地球往事");
            terms.add("刘慈欣");
            terms.add("科幻");
            terms.add("santi");
            terms.add("liucixin");
        }
        if (keyword.contains("红楼梦") || keyword.contains("石头记") || keyword.contains("hongloumeng")) {
            terms.add("红楼梦");
            terms.add("石头记");
            terms.add("曹雪芹");
            terms.add("古典文学");
            terms.add("hongloumeng");
            terms.add("caoxueqin");
        }
        if (keyword.contains("东野") || keyword.contains("圭吾") || keyword.contains("higashino") || keyword.contains("dongyeguiwu")) {
            terms.add("东野圭吾");
            terms.add("白夜行");
            terms.add("解忧杂货店");
            terms.add("higashino");
            terms.add("dongyeguiwu");
        }
        if (keyword.contains("余华") || keyword.contains("yuhua")) {
            terms.add("余华");
            terms.add("活着");
            terms.add("许三观卖血记");
            terms.add("yuhua");
        }
        if (keyword.contains("简史") || keyword.contains("jianshi") || keyword.contains("sapiens") || keyword.contains("harari")) {
            terms.add("人类简史");
            terms.add("赫拉利");
            terms.add("sapiens");
            terms.add("harari");
        }

        return terms.stream().map(this::normalize).filter(s -> !s.isBlank()).toList();
    }

    private int scoreBook(BookDto b, String keyword, List<String> expandedTerms) {
        String title = normalize(b.title());
        String author = normalize(b.author());
        String desc = normalize(b.description());

        int score = 0;

        for (String term : expandedTerms) {
            if (term.isBlank()) continue;

            if (title.equals(term)) score += 200;
            if (author.equals(term)) score += 150;

            if (title.contains(term)) score += 100;
            if (author.contains(term)) score += 80;
            if (desc.contains(term)) score += 10;

            if (term.length() >= 2) {
                for (int i = 0; i < term.length() - 1; i++) {
                    String bi = term.substring(i, i + 2);
                    if (title.contains(bi)) score += 6;
                    else if (author.contains(bi)) score += 4;
                }
            }

            int maxDistance = term.length() <= 3 ? 1 : 2;
            if (levenshtein(term, title) <= maxDistance) score += 60;
            if (levenshtein(term, author) <= maxDistance) score += 45;
        }

        if (!keyword.isBlank()) {
            if (title.startsWith(keyword)) score += 30;
            if (author.startsWith(keyword)) score += 20;
        }

        return score;
    }

    private int levenshtein(String a, String b) {
        if (a == null || b == null) return Integer.MAX_VALUE;
        if (a.equals(b)) return 0;
        if (a.isBlank() || b.isBlank()) return Math.max(a.length(), b.length());

        int n = a.length();
        int m = b.length();
        int[] prev = new int[m + 1];
        int[] curr = new int[m + 1];

        for (int j = 0; j <= m; j++) prev[j] = j;

        for (int i = 1; i <= n; i++) {
            curr[0] = i;
            char ca = a.charAt(i - 1);
            for (int j = 1; j <= m; j++) {
                int cost = (ca == b.charAt(j - 1)) ? 0 : 1;
                curr[j] = Math.min(
                        Math.min(curr[j - 1] + 1, prev[j] + 1),
                        prev[j - 1] + cost
                );
            }
            int[] tmp = prev;
            prev = curr;
            curr = tmp;
        }

        return prev[m];
    }

    private record ScoredBook(BookDto book, int score) {}
}
