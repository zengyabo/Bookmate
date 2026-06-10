package com.bookmate.backend.controller;

/**
 * BookmarkController - Bookmark模块 REST API 控制器
 * 处理客户端请求，调用 Repository 层进行数据操作，返回 JSON 响应
 */

import com.bookmate.backend.entity.BookmarkNoteEntity;
import com.bookmate.backend.repository.BookmarkNoteRepository;
import com.bookmate.backend.dto.BookmarkNoteDto;
import com.bookmate.backend.dto.BookmarkNoteRequest;
import com.bookmate.backend.dto.ApiResponse;
import com.bookmate.backend.exception.AuthException;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/bookmarks")
public class BookmarkController {

    private final BookmarkNoteRepository bookmarkNoteRepository;

    public BookmarkController(BookmarkNoteRepository bookmarkNoteRepository) {
        this.bookmarkNoteRepository = bookmarkNoteRepository;
    }

    private Long getAuthenticatedUserId(HttpServletRequest request) {
        Long userId = (Long) request.getAttribute("authenticatedUserId");
        if (userId == null) {
            throw new AuthException("请先登录");
        }
        return userId;
    }

    @GetMapping
    public ApiResponse<List<BookmarkNoteDto>> getBookmarkNotes(
            @RequestParam Long userId,
            @RequestParam(required = false) Long bookId,
            HttpServletRequest httpRequest) {
        Long authUserId = getAuthenticatedUserId(httpRequest);
        if (!authUserId.equals(userId)) {
            return ApiResponse.fail("暂无权限查看其他用户的书签");
        }
        List<BookmarkNoteDto> items;
        if (bookId != null) {
            items = bookmarkNoteRepository.findByUserIdAndBookId(userId, bookId).stream()
                    .map(this::toDto)
                    .toList();
        } else {
            items = bookmarkNoteRepository.findByUserId(userId).stream()
                    .map(this::toDto)
                    .toList();
        }
        return ApiResponse.ok(items, "获取成功");
    }

    @PostMapping
    public ApiResponse<BookmarkNoteDto> createBookmarkNote(@RequestBody BookmarkNoteRequest request,
                                                            HttpServletRequest httpRequest) {
        Long authUserId = getAuthenticatedUserId(httpRequest);
        if (!authUserId.equals(request.userId())) {
            return ApiResponse.fail("暂无操作权限");
        }
        BookmarkNoteEntity entity = new BookmarkNoteEntity();
        entity.setUserId(request.userId());
        entity.setBookId(request.bookId());
        entity.setBookTitle(request.bookTitle());
        entity.setContent(request.content());
        entity.setNote(request.note());
        entity.setPage(request.page());
        entity.setType(request.type());
        BookmarkNoteEntity saved = bookmarkNoteRepository.save(entity);
        return ApiResponse.ok(toDto(saved), "书签添加成功");
    }

    @GetMapping(value = "/export", produces = "text/plain; charset=UTF-8")
    public @ResponseBody String exportBookmarkNotes(@RequestParam Long userId,
                                                     @RequestParam(required = false) Long bookId,
                                                     HttpServletRequest httpRequest) {
        Long authUserId = getAuthenticatedUserId(httpRequest);
        if (!authUserId.equals(userId)) {
            return "暂无操作权限";
        }
        List<BookmarkNoteEntity> items;
        if (bookId != null) {
            items = bookmarkNoteRepository.findByUserIdAndBookId(userId, bookId);
        } else {
            items = bookmarkNoteRepository.findByUserId(userId);
        }
        if (items.isEmpty()) {
            return "暂无书签/笔记数据";
        }

        StringBuilder sb = new StringBuilder();
        sb.append("BookMate 书签/笔记导出\n");
        sb.append("导出时间：").append(java.time.LocalDateTime.now()).append("\n");
        sb.append("=".repeat(50)).append("\n\n");

        String currentBook = "";
        for (BookmarkNoteEntity item : items) {
            String bookLabel = item.getBookTitle() != null ? item.getBookTitle() : "未知书籍";
            if (!bookLabel.equals(currentBook)) {
                currentBook = bookLabel;
                sb.append("【").append(currentBook).append("】\n");
                sb.append("-".repeat(40)).append("\n");
            }
            sb.append("类型：").append("bookmark".equals(item.getType()) ? "书签" : "笔记").append("\n");
            if (item.getPage() != null) {
                sb.append("页码：第").append(item.getPage()).append("页\n");
            }
            sb.append("内容：").append(item.getContent()).append("\n");
            if (item.getNote() != null && !item.getNote().isBlank()) {
                sb.append("笔记：").append(item.getNote()).append("\n");
            }
            sb.append("时间：").append(item.getCreatedAt()).append("\n\n");
        }

        return sb.toString();
    }

    @DeleteMapping("/{id}")
    public ApiResponse<Void> deleteBookmarkNote(@PathVariable Long id, HttpServletRequest request) {
        Long authUserId = getAuthenticatedUserId(request);
        var entity = bookmarkNoteRepository.findById(id).orElse(null);
        if (entity == null) {
            return ApiResponse.fail("未找到该书签记录");
        }
        if (!entity.getUserId().equals(authUserId)) {
            return ApiResponse.fail("暂无操作权限");
        }
        bookmarkNoteRepository.deleteById(id);
        return ApiResponse.ok(null, "删除成功");
    }

    private BookmarkNoteDto toDto(BookmarkNoteEntity entity) {
        return new BookmarkNoteDto(
                entity.getId(),
                entity.getUserId(),
                entity.getBookId(),
                entity.getBookTitle(),
                entity.getContent(),
                entity.getNote(),
                entity.getPage(),
                entity.getType(),
                entity.getCreatedAt()
        );
    }
}
