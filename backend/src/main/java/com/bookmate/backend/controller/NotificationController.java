package com.bookmate.backend.controller;

/**
 * NotificationController - Notification模块 REST API 控制器
 * 处理客户端请求，调用 Repository 层进行数据操作，返回 JSON 响应
 */

import com.bookmate.backend.entity.NotificationEntity;
import com.bookmate.backend.repository.UserRepository;
import com.bookmate.backend.repository.NotificationRepository;
import com.bookmate.backend.dto.NotificationDto;
import com.bookmate.backend.dto.ApiResponse;
import com.bookmate.backend.service.FcmService;
import com.bookmate.backend.exception.AuthException;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.web.bind.annotation.*;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/notifications")
public class NotificationController {

    private final NotificationRepository notificationRepository;
    private final FcmService fcmService;
    private final UserRepository userRepository;

    public NotificationController(NotificationRepository notificationRepository,
                                  FcmService fcmService,
                                  UserRepository userRepository) {
        this.notificationRepository = notificationRepository;
        this.fcmService = fcmService;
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
    public ApiResponse<List<NotificationDto>> getNotifications(@RequestParam Long userId, HttpServletRequest request) {
        Long authUserId = getAuthenticatedUserId(request);
        if (!authUserId.equals(userId)) {
            return ApiResponse.fail("暂无权限查看其他用户的通知");
        }
        List<NotificationDto> items = notificationRepository.findByUserIdOrderByCreatedAtDesc(userId).stream()
                .map(this::toDto)
                .toList();
        return ApiResponse.ok(items, "获取成功");
    }

    @PutMapping("/{id}/read")
    public ApiResponse<Void> markNotificationRead(@PathVariable Long id, HttpServletRequest request) {
        Long authUserId = getAuthenticatedUserId(request);
        var opt = notificationRepository.findById(id);
        if (opt.isEmpty()) {
            return ApiResponse.fail("该通知不存在或已被删除");
        }
        var entity = opt.get();
        if (!entity.getUserId().equals(authUserId)) {
            return ApiResponse.fail("暂无操作权限");
        }
        entity.setIsRead(true);
        notificationRepository.save(entity);
        return ApiResponse.ok(null, "已标记为已读");
    }

    @PutMapping("/read-all")
    public ApiResponse<Void> markAllRead(@RequestParam Long userId, HttpServletRequest request) {
        Long authUserId = getAuthenticatedUserId(request);
        if (!authUserId.equals(userId)) {
            return ApiResponse.fail("暂无操作权限");
        }
        List<NotificationEntity> items = notificationRepository.findByUserIdOrderByCreatedAtDesc(userId);
        items.forEach(it -> it.setIsRead(true));
        notificationRepository.saveAll(items);
        return ApiResponse.ok(null, "所有通知已标记为已读");
    }

    @PostMapping("/fcm-token")
    public ApiResponse<Void> registerFcmToken(@RequestBody Map<String, Object> body, HttpServletRequest request) {
        Long authUserId = getAuthenticatedUserId(request);
        String token = (String) body.get("token");
        if (token == null || token.isBlank()) {
            return ApiResponse.fail("token不能为空");
        }
        fcmService.registerToken(authUserId, token);
        return ApiResponse.ok(null, "FCM token已注册");
    }

    @DeleteMapping("/fcm-token")
    public ApiResponse<Void> unregisterFcmToken(HttpServletRequest request) {
        Long authUserId = getAuthenticatedUserId(request);
        fcmService.unregisterToken(authUserId);
        return ApiResponse.ok(null, "FCM token已移除");
    }

    @DeleteMapping("/{id}")
    public ApiResponse<Void> deleteNotification(@PathVariable Long id, HttpServletRequest request) {
        Long authUserId = getAuthenticatedUserId(request);
        var entity = notificationRepository.findById(id).orElse(null);
        if (entity == null) {
            return ApiResponse.fail("该通知不存在或已被删除");
        }
        if (!entity.getUserId().equals(authUserId)) {
            return ApiResponse.fail("暂无操作权限");
        }
        notificationRepository.deleteById(id);
        return ApiResponse.ok(null, "删除成功");
    }

    private NotificationDto toDto(NotificationEntity entity) {
        String fromUserName = null;
        String fromUserAvatar = null;
        if (entity.getFromUserId() != null) {
            var fromUser = userRepository.findById(entity.getFromUserId());
            if (fromUser.isPresent()) {
                fromUserName = fromUser.get().getUsername();
                fromUserAvatar = fromUser.get().getAvatarUrl();
            }
        }
        return new NotificationDto(
                entity.getId(),
                entity.getUserId(),
                entity.getType(),
                entity.getContent(),
                entity.getFromUserId(),
                fromUserName,
                fromUserAvatar,
                entity.getRelatedType(),
                entity.getRelatedId(),
                entity.getCreatedAt(),
                entity.getIsRead()
        );
    }
}
