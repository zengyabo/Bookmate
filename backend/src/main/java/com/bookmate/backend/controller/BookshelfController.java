package com.bookmate.backend.controller;

/**
 * BookshelfController - Bookshelf模块 REST API 控制器
 * 处理客户端请求，调用 Repository 层进行数据操作，返回 JSON 响应
 */

import com.bookmate.backend.entity.BookEntity;
import com.bookmate.backend.entity.BookshelfItemEntity;
import com.bookmate.backend.entity.ReadingHistoryEntity;
import com.bookmate.backend.repository.BookRepository;
import com.bookmate.backend.repository.BookshelfItemRepository;
import com.bookmate.backend.repository.ReadingHistoryRepository;
import com.bookmate.backend.dto.BookshelfItemDto;
import com.bookmate.backend.dto.ProgressUpdateRequest;
import com.bookmate.backend.dto.ApiResponse;
import com.bookmate.backend.service.AchievementTriggerService;
import com.bookmate.backend.exception.AuthException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.transaction.Transactional;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/bookshelf")
public class BookshelfController {

    private final BookshelfItemRepository repository;
    private final ReadingHistoryRepository historyRepository;
    private final BookRepository bookRepository;
    private final AchievementTriggerService achievementTrigger;

    public BookshelfController(BookshelfItemRepository repository,
                               ReadingHistoryRepository historyRepository,
                               BookRepository bookRepository,
                               AchievementTriggerService achievementTrigger) {
        this.repository = repository;
        this.historyRepository = historyRepository;
        this.bookRepository = bookRepository;
        this.achievementTrigger = achievementTrigger;
    }

    @GetMapping
    public ApiResponse<List<BookshelfItemDto>> getBookshelf(@RequestParam Long userId) {
        List<BookshelfItemDto> items = repository.findByUserId(userId).stream()
                .map(this::toDto)
                .toList();
        return ApiResponse.ok(items, "获取成功");
    }

    private Long getAuthenticatedUserId(HttpServletRequest request) {
        Long userId = (Long) request.getAttribute("authenticatedUserId");
        if (userId == null) {
            throw new AuthException("请先登录");
        }
        return userId;
    }

    @PostMapping
    public ApiResponse<Void> addBook(@RequestParam Long userId, @RequestBody BookshelfItemDto request,
                                      HttpServletRequest httpRequest) {
        Long authUserId = getAuthenticatedUserId(httpRequest);
        if (!authUserId.equals(userId)) {
            return ApiResponse.fail("暂无操作权限");
        }
        if (repository.existsByUserIdAndBookId(userId, request.bookId())) {
            return ApiResponse.ok(null, "这本书已在你的书架中");
        }

        BookshelfItemEntity entity = new BookshelfItemEntity();
        entity.setUserId(userId);
        entity.setBookId(request.bookId());
        entity.setTitle(request.title());
        entity.setCoverUrl(request.coverUrl());
        entity.setProgress(request.progress());
        entity.setCurrentPage(request.currentPage());
        entity.setStatus(request.status());
        repository.save(entity);
        return ApiResponse.ok(null, "已加入书架");
    }

    @PutMapping("/{bookId}")
    public ApiResponse<Void> updateProgress(
            @RequestParam Long userId,
            @PathVariable Long bookId,
            @RequestBody ProgressUpdateRequest request,
            HttpServletRequest httpRequest) {
        Long authUserId = getAuthenticatedUserId(httpRequest);
        if (!authUserId.equals(userId)) {
            return ApiResponse.fail("暂无操作权限");
        }
        var optional = repository.findByUserIdAndBookId(userId, bookId);
        BookshelfItemEntity entity;
        if (optional.isEmpty()) {
            // Auto-create bookshelf entry if missing (e.g. reader opened before addToBookshelf completes)
            String bookTitle = bookRepository.findById(bookId)
                .map(BookEntity::getTitle)
                .orElse("未命名书籍");
            entity = new BookshelfItemEntity();
            entity.setUserId(userId);
            entity.setBookId(bookId);
            entity.setTitle(bookTitle);
            entity.setCoverUrl("");
            entity.setProgress(0);
            entity.setCurrentPage(1);
            entity.setStatus("reading");
        } else {
            entity = optional.get();
        }
        int oldProgress = entity.getProgress();
        entity.setProgress(request.progress());
        entity.setCurrentPage(request.currentPage());
        repository.save(entity);

        // 自动创建阅读历史记录（进度有实质变化时记录）
        if (request.progress() > oldProgress || request.progress() >= 100) {
            ReadingHistoryEntity history = new ReadingHistoryEntity();
            history.setUserId(userId);
            String historyTitle = entity.getTitle();
            if ("阅读中".equals(historyTitle) || "未命名书籍".equals(historyTitle)) {
                historyTitle = bookRepository.findById(bookId)
                    .map(BookEntity::getTitle)
                    .orElse(historyTitle);
            }
            history.setTitle(historyTitle);
            history.setProgress("进度 " + request.progress() + "%（第" + request.currentPage() + "页）");
            historyRepository.save(history);
        }

        // 会话记录由前端 recordSession 按实际阅读时长上报，此处不再重复创建

        if (request.progress() >= 100) {
            achievementTrigger.onBookFinished(userId);
        }

        return ApiResponse.ok(null, "阅读进度已更新");
    }

    @Transactional
    @DeleteMapping("/{bookId}")
    public ApiResponse<Void> deleteBook(@PathVariable Long bookId,
                                         HttpServletRequest httpRequest) {
        Long userId = getAuthenticatedUserId(httpRequest);
        var optional = repository.findByUserIdAndBookId(userId, bookId);
        if (optional.isPresent()) {
            repository.delete(optional.get());
            return ApiResponse.ok(null, "已从书架移除");
        }
        return ApiResponse.fail("这本书不在你的书架中");
    }

    private BookshelfItemDto toDto(BookshelfItemEntity entity) {
        return new BookshelfItemDto(
                entity.getUserId(),
                entity.getBookId(),
                entity.getTitle(),
                entity.getCoverUrl(),
                entity.getProgress(),
                entity.getCurrentPage(),
                entity.getStatus()
        );
    }
}
