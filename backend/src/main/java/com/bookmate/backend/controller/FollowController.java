package com.bookmate.backend.controller;

/**
 * FollowController - Follow模块 REST API 控制器
 * 处理客户端请求，调用 Repository 层进行数据操作，返回 JSON 响应
 */

import com.bookmate.backend.entity.UserEntity;
import com.bookmate.backend.entity.BookEntity;
import com.bookmate.backend.entity.FollowEntity;
import com.bookmate.backend.entity.NotificationEntity;
import com.bookmate.backend.repository.UserRepository;
import com.bookmate.backend.repository.BookRepository;
import com.bookmate.backend.repository.FollowRepository;
import com.bookmate.backend.repository.NotificationRepository;
import com.bookmate.backend.repository.BookshelfItemRepository;
import com.bookmate.backend.dto.UserDto;
import com.bookmate.backend.dto.NotificationDto;
import com.bookmate.backend.dto.ApiResponse;
import com.bookmate.backend.websocket.NotificationWebSocketHandler;
import com.bookmate.backend.service.AchievementTriggerService;
import com.bookmate.backend.exception.AuthException;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.web.bind.annotation.*;

import java.util.*;
import java.util.stream.Collectors;

@RestController
@RequestMapping("/api/follow")
public class FollowController {

    private final FollowRepository followRepository;
    private final UserRepository userRepository;
    private final NotificationRepository notificationRepository;
    private final NotificationWebSocketHandler notificationHandler;
    private final BookshelfItemRepository bookshelfRepository;
    private final BookRepository bookRepository;
    private final AchievementTriggerService achievementTrigger;

    public FollowController(FollowRepository followRepository,
                          UserRepository userRepository,
                          NotificationRepository notificationRepository,
                          NotificationWebSocketHandler notificationHandler,
                          BookshelfItemRepository bookshelfRepository,
                          BookRepository bookRepository,
                          AchievementTriggerService achievementTrigger) {
        this.followRepository = followRepository;
        this.userRepository = userRepository;
        this.notificationRepository = notificationRepository;
        this.notificationHandler = notificationHandler;
        this.bookshelfRepository = bookshelfRepository;
        this.bookRepository = bookRepository;
        this.achievementTrigger = achievementTrigger;
    }

    private Long getAuthenticatedUserId(HttpServletRequest request) {
        Long userId = (Long) request.getAttribute("authenticatedUserId");
        if (userId == null) {
            throw new AuthException("请先登录");
        }
        return userId;
    }

    @PostMapping("/{userId}")
    public ApiResponse<Map<String, Object>> followUser(@RequestBody Map<String, Long> request,
                                                        @PathVariable Long userId, HttpServletRequest httpRequest) {
        Long authUserId = getAuthenticatedUserId(httpRequest);
        if (!authUserId.equals(userId)) {
            return ApiResponse.fail("暂无操作权限");
        }
        Long targetUserId = request.get("targetUserId");
        if (targetUserId == null) {
            return ApiResponse.fail("目标用户ID不能为空");
        }
        if (userId.equals(targetUserId)) {
            return ApiResponse.fail("不能关注自己");
        }
        if (!userRepository.existsById(targetUserId)) {
            return ApiResponse.fail("该用户不存在");
        }
        if (followRepository.existsByFollowerIdAndFollowingId(userId, targetUserId)) {
            return ApiResponse.fail("你已关注该用户");
        }

        FollowEntity follow = new FollowEntity(userId, targetUserId);
        try {
            followRepository.save(follow);
        } catch (DataIntegrityViolationException e) {
            return ApiResponse.fail("你已关注该用户");
        }

        // 创建关注通知
        UserEntity follower = userRepository.findById(userId).orElse(null);
        if (follower != null) {
            NotificationEntity notification = new NotificationEntity(
                    targetUserId,
                    "follow",
                    follower.getUsername() + " 关注了你",
                    userId,
                    "user"
            );
            NotificationEntity saved = notificationRepository.save(notification);
            notificationHandler.pushToUser(targetUserId, new NotificationDto(
                    saved.getId(),
                    saved.getUserId(),
                    saved.getType(),
                    saved.getContent(),
                    saved.getFromUserId(),
                    follower.getUsername(),
                    follower.getAvatarUrl(),
                    saved.getRelatedType(),
                    saved.getRelatedId(),
                    saved.getCreatedAt(),
                    saved.getIsRead()
            ));
        }

        achievementTrigger.onFollowerGained(targetUserId);

        Map<String, Object> result = new HashMap<>();
        result.put("followed", true);
        result.put("targetUserId", targetUserId);
        return ApiResponse.ok(result, "关注成功，TA 的阅读动态将出现在你的信息流中");
    }

    @DeleteMapping("/{userId}")
    public ApiResponse<Map<String, Object>> unfollowUser(@RequestBody Map<String, Long> request,
                                                          @PathVariable Long userId, HttpServletRequest httpRequest) {
        Long authUserId = getAuthenticatedUserId(httpRequest);
        if (!authUserId.equals(userId)) {
            return ApiResponse.fail("暂无操作权限");
        }
        Long targetUserId = request.get("targetUserId");
        if (targetUserId == null) {
            return ApiResponse.fail("目标用户ID不能为空");
        }
        if (!followRepository.existsByFollowerIdAndFollowingId(userId, targetUserId)) {
            return ApiResponse.fail("你尚未关注该用户");
        }

        followRepository.deleteByFollowerIdAndFollowingId(userId, targetUserId);

        Map<String, Object> result = new HashMap<>();
        result.put("followed", false);
        result.put("targetUserId", targetUserId);
        return ApiResponse.ok(result, "已取消关注");
    }

    @GetMapping("/{userId}/following")
    public ApiResponse<List<UserDto>> getFollowing(@PathVariable Long userId) {
        List<Long> followingIds = followRepository.findFollowingIdsByUserId(userId);
        List<UserDto> following = userRepository.findAllById(followingIds).stream()
                .map(u -> new UserDto(u.getId(), u.getUsername(), u.getAccount(), u.getAvatarUrl(), u.getBio(), null, u.getTags(), u.getRole()))
                .toList();
        return ApiResponse.ok(following, "获取成功");
    }

    @GetMapping("/{userId}/followers")
    public ApiResponse<List<UserDto>> getFollowers(@PathVariable Long userId) {
        List<Long> followerIds = followRepository.findFollowerIdsByUserId(userId);
        List<UserDto> followers = userRepository.findAllById(followerIds).stream()
                .map(u -> new UserDto(u.getId(), u.getUsername(), u.getAccount(), u.getAvatarUrl(), u.getBio(), null, u.getTags(), u.getRole()))
                .toList();
        return ApiResponse.ok(followers, "获取成功");
    }

    @GetMapping("/{userId}/following/count")
    public ApiResponse<Map<String, Long>> getFollowingCount(@PathVariable Long userId) {
        Map<String, Long> result = new HashMap<>();
        result.put("count", followRepository.countByFollowerId(userId));
        return ApiResponse.ok(result, "获取成功");
    }

    @GetMapping("/{userId}/followers/count")
    public ApiResponse<Map<String, Long>> getFollowersCount(@PathVariable Long userId) {
        Map<String, Long> result = new HashMap<>();
        result.put("count", followRepository.countByFollowingId(userId));
        return ApiResponse.ok(result, "获取成功");
    }

    @GetMapping("/{userId}/check/{targetUserId}")
    public ApiResponse<Map<String, Boolean>> checkFollowing(@PathVariable Long userId, 
                                                             @PathVariable Long targetUserId) {
        Map<String, Boolean> result = new HashMap<>();
        result.put("isFollowing", followRepository.existsByFollowerIdAndFollowingId(userId, targetUserId));
        return ApiResponse.ok(result, "获取成功");
    }

    // 新增：批量关注
    @PostMapping("/{userId}/batch")
    public ApiResponse<Map<String, Object>> batchFollow(@RequestBody Map<String, List<Long>> request,
                                                        @PathVariable Long userId, HttpServletRequest httpRequest) {
        Long authUserId = getAuthenticatedUserId(httpRequest);
        if (!authUserId.equals(userId)) {
            return ApiResponse.fail("暂无操作权限");
        }
        List<Long> targetUserIds = request.get("targetUserIds");
        if (targetUserIds == null || targetUserIds.isEmpty()) {
            return ApiResponse.fail("用户ID列表不能为空");
        }

        int successCount = 0;
        int failCount = 0;

        for (Long targetUserId : targetUserIds) {
            if (!userId.equals(targetUserId) && 
                userRepository.existsById(targetUserId) && 
                !followRepository.existsByFollowerIdAndFollowingId(userId, targetUserId)) {
                
                FollowEntity follow = new FollowEntity(userId, targetUserId);
                followRepository.save(follow);
                successCount++;
            } else {
                failCount++;
            }
        }

        Map<String, Object> result = new HashMap<>();
        result.put("successCount", successCount);
        result.put("failCount", failCount);
        return ApiResponse.ok(result, "批量关注完成");
    }

    // 基于兴趣的推荐关注
    @GetMapping("/{userId}/recommendations")
    public ApiResponse<List<UserDto>> getRecommendations(@PathVariable Long userId,
                                                         @RequestParam(defaultValue = "10") int limit) {
        List<Long> followingIds = followRepository.findFollowingIdsByUserId(userId);
        followingIds.add(userId);

        // 获取当前用户的兴趣类别
        Set<String> myCategories = getUserCategorySet(userId);

        // 计算每个候选用户的兴趣相似度
        List<UserDto> candidates = userRepository.findAll().stream()
                .filter(u -> !followingIds.contains(u.getId()))
                .map(u -> new UserDto(u.getId(), u.getUsername(), u.getAccount(), u.getAvatarUrl(), u.getBio(), null, u.getTags(), u.getRole()))
                .collect(Collectors.toList());

        // 按兴趣匹配度 + 粉丝数排序
        candidates.sort((a, b) -> {
            int scoreA = getInterestScore(myCategories, getUserCategorySet(a.id()));
            int scoreB = getInterestScore(myCategories, getUserCategorySet(b.id()));
            if (scoreB != scoreA) return Integer.compare(scoreB, scoreA);
            // 同分按粉丝数降序
            long fansA = followRepository.countByFollowingId(a.id());
            long fansB = followRepository.countByFollowingId(b.id());
            return Long.compare(fansB, fansA);
        });

        if (candidates.size() > limit) {
            candidates = candidates.subList(0, limit);
        }

        return ApiResponse.ok(candidates, "获取成功");
    }

    private Set<String> getUserCategorySet(Long userId) {
        return bookshelfRepository.findByUserId(userId).stream()
                .filter(item -> item.getProgress() > 0)
                .map(item -> bookRepository.findById(item.getBookId())
                        .map(BookEntity::getCategory)
                        .filter(c -> c != null && !c.isBlank())
                        .orElse("其他"))
                .collect(Collectors.toSet());
    }

    private int getInterestScore(Set<String> myCategories, Set<String> otherCategories) {
        if (myCategories.isEmpty() || otherCategories.isEmpty()) return 0;
        Set<String> intersection = new HashSet<>(myCategories);
        intersection.retainAll(otherCategories);
        return intersection.size();
    }

    // 新增：获取共同关注
    @GetMapping("/{userId}/mutual/{targetUserId}")
    public ApiResponse<List<UserDto>> getMutualFollowing(@PathVariable Long userId,
                                                        @PathVariable Long targetUserId) {
        List<Long> userFollowing = followRepository.findFollowingIdsByUserId(userId);
        List<Long> targetFollowing = followRepository.findFollowingIdsByUserId(targetUserId);

        List<Long> mutualIds = userFollowing.stream()
                .filter(targetFollowing::contains)
                .collect(Collectors.toList());

        List<UserDto> mutualUsers = userRepository.findAllById(mutualIds).stream()
                .map(u -> new UserDto(u.getId(), u.getUsername(), u.getAccount(), u.getAvatarUrl(), u.getBio(), null, u.getTags(), u.getRole()))
                .toList();

        return ApiResponse.ok(mutualUsers, "获取成功");
    }
}
