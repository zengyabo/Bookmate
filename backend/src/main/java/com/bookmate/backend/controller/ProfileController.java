package com.bookmate.backend.controller;

/**
 * ProfileController - Profile模块 REST API 控制器
 * 处理客户端请求，调用 Repository 层进行数据操作，返回 JSON 响应
 */

import com.bookmate.backend.entity.FavoriteItemEntity;
import com.bookmate.backend.entity.ReadingHistoryEntity;
import com.bookmate.backend.repository.FavoriteItemRepository;
import com.bookmate.backend.repository.ReadingHistoryRepository;
import com.bookmate.backend.dto.FavoriteItemDto;
import com.bookmate.backend.dto.ReadingHistoryDto;
import com.bookmate.backend.dto.UpdateFavoriteRequest;
import com.bookmate.backend.dto.UpdateHistoryRequest;
import com.bookmate.backend.dto.ApiResponse;
import com.bookmate.backend.exception.AuthException;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/profile")
public class ProfileController {

    private final FavoriteItemRepository favoriteRepository;
    private final ReadingHistoryRepository historyRepository;

    public ProfileController(FavoriteItemRepository favoriteRepository, ReadingHistoryRepository historyRepository) {
        this.favoriteRepository = favoriteRepository;
        this.historyRepository = historyRepository;
    }

    private Long getAuthenticatedUserId(HttpServletRequest request) {
        Long userId = (Long) request.getAttribute("authenticatedUserId");
        if (userId == null) {
            throw new AuthException("请先登录");
        }
        return userId;
    }

    @GetMapping("/favorites")
    public ApiResponse<List<FavoriteItemDto>> favorites(@RequestParam Long userId, HttpServletRequest request) {
        Long authUserId = getAuthenticatedUserId(request);
        if (!authUserId.equals(userId)) {
            return ApiResponse.fail("暂无权限查看其他用户的收藏");
        }
        List<FavoriteItemDto> items = favoriteRepository.findByUserIdOrderByIdDesc(userId).stream()
                .map(e -> new FavoriteItemDto(e.getId(), e.getTitle(), e.getNote(), e.getType(), e.getSourceId()))
                .toList();
        return ApiResponse.ok(items, "获取成功");
    }

    @DeleteMapping("/favorites/{id}")
    public ApiResponse<Void> deleteFavorite(@PathVariable Long id, HttpServletRequest request) {
        Long authUserId = getAuthenticatedUserId(request);
        var item = favoriteRepository.findById(id).orElse(null);
        if (item == null) return ApiResponse.fail("未找到该收藏记录");
        if (!item.getUserId().equals(authUserId)) return ApiResponse.fail("暂无操作权限");
        favoriteRepository.deleteById(id);
        return ApiResponse.ok(null, "删除成功");
    }

    @PutMapping("/favorites/{id}")
    public ApiResponse<FavoriteItemDto> updateFavorite(@PathVariable Long id, @RequestBody UpdateFavoriteRequest req, HttpServletRequest request) {
        Long authUserId = getAuthenticatedUserId(request);
        return favoriteRepository.findById(id)
                .map(e -> {
                    if (!e.getUserId().equals(authUserId)) return ApiResponse.<FavoriteItemDto>fail("暂无操作权限");
                    if (req.title() != null && !req.title().isBlank()) e.setTitle(req.title());
                    if (req.note() != null && !req.note().isBlank()) e.setNote(req.note());
                    FavoriteItemEntity saved = favoriteRepository.save(e);
                    return ApiResponse.ok(new FavoriteItemDto(saved.getId(), saved.getTitle(), saved.getNote(), saved.getType(), saved.getSourceId()), "更新成功");
                })
                .orElseGet(() -> ApiResponse.fail("未找到该收藏记录"));
    }

    @GetMapping("/history")
    public ApiResponse<List<ReadingHistoryDto>> history(@RequestParam Long userId, HttpServletRequest request) {
        Long authUserId = getAuthenticatedUserId(request);
        if (!authUserId.equals(userId)) {
            return ApiResponse.fail("暂无权限查看其他用户的阅读记录");
        }
        List<ReadingHistoryDto> items = historyRepository.findByUserIdOrderByIdDesc(userId).stream()
                .map(e -> new ReadingHistoryDto(e.getId(), e.getTitle(), e.getProgress()))
                .toList();
        return ApiResponse.ok(items, "获取成功");
    }

    @DeleteMapping("/history/{id}")
    public ApiResponse<Void> deleteHistory(@PathVariable Long id, HttpServletRequest request) {
        Long authUserId = getAuthenticatedUserId(request);
        var item = historyRepository.findById(id).orElse(null);
        if (item == null) return ApiResponse.fail("未找到该阅读记录");
        if (!item.getUserId().equals(authUserId)) return ApiResponse.fail("暂无操作权限");
        historyRepository.deleteById(id);
        return ApiResponse.ok(null, "删除成功");
    }

    @PutMapping("/history/{id}")
    public ApiResponse<ReadingHistoryDto> updateHistory(@PathVariable Long id, @RequestBody UpdateHistoryRequest req, HttpServletRequest request) {
        Long authUserId = getAuthenticatedUserId(request);
        return historyRepository.findById(id)
                .map(e -> {
                    if (!e.getUserId().equals(authUserId)) return ApiResponse.<ReadingHistoryDto>fail("暂无操作权限");
                    if (req.title() != null && !req.title().isBlank()) e.setTitle(req.title());
                    if (req.progress() != null && !req.progress().isBlank()) e.setProgress(req.progress());
                    ReadingHistoryEntity saved = historyRepository.save(e);
                    return ApiResponse.ok(new ReadingHistoryDto(saved.getId(), saved.getTitle(), saved.getProgress()), "更新成功");
                })
                .orElseGet(() -> ApiResponse.fail("未找到记录"));
    }
}
