package com.bookmate.backend.controller;

/**
 * AchievementController - Achievement模块 REST API 控制器
 * 处理客户端请求，调用 Repository 层进行数据操作，返回 JSON 响应
 */

import com.bookmate.backend.entity.AchievementEntity;
import com.bookmate.backend.entity.UserAchievementEntity;
import com.bookmate.backend.repository.PostRepository;
import com.bookmate.backend.repository.FollowRepository;
import com.bookmate.backend.repository.BookshelfItemRepository;
import com.bookmate.backend.repository.ReadingHistoryRepository;
import com.bookmate.backend.repository.AchievementRepository;
import com.bookmate.backend.repository.UserAchievementRepository;
import com.bookmate.backend.dto.AchievementDto;
import com.bookmate.backend.dto.ApiResponse;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@RestController
@RequestMapping("/api/achievements")
public class AchievementController {

    private final AchievementRepository achievementRepository;
    private final UserAchievementRepository userAchievementRepository;
    private final BookshelfItemRepository bookshelfRepository;
    private final PostRepository postRepository;
    private final FollowRepository followRepository;
    private final ReadingHistoryRepository historyRepository;

    public AchievementController(AchievementRepository achievementRepository,
                                 UserAchievementRepository userAchievementRepository,
                                 BookshelfItemRepository bookshelfRepository,
                                 PostRepository postRepository,
                                 FollowRepository followRepository,
                                 ReadingHistoryRepository historyRepository) {
        this.achievementRepository = achievementRepository;
        this.userAchievementRepository = userAchievementRepository;
        this.bookshelfRepository = bookshelfRepository;
        this.postRepository = postRepository;
        this.followRepository = followRepository;
        this.historyRepository = historyRepository;
    }

    @GetMapping
    public ApiResponse<List<AchievementDto>> getAllAchievements(@RequestParam(required = false) Long userId) {
        Map<Long, UserAchievementEntity> unlockedMap = userId != null
            ? userAchievementRepository.findByUserId(userId).stream()
                .collect(Collectors.toMap(UserAchievementEntity::getAchievementId, ua -> ua, (a, b) -> a))
            : Map.of();

        List<AchievementDto> achievements = achievementRepository.findAll().stream()
            .map(a -> {
                UserAchievementEntity ua = unlockedMap.get(a.getId());
                boolean unlocked = ua != null;
                return new AchievementDto(a.getId(), a.getName(), a.getDescription(), a.getIconUrl(),
                    a.getCategory(), a.getThresholdValue(), a.getThresholdUnit(), unlocked,
                    ua != null ? ua.getUnlockedAt() : null);
            })
            .collect(Collectors.toList());
        return ApiResponse.ok(achievements, "获取成功");
    }

    @GetMapping("/user/{userId}")
    public ApiResponse<List<AchievementDto>> getUserAchievements(@PathVariable Long userId) {
        Map<Long, UserAchievementEntity> unlockedMap = userAchievementRepository.findByUserId(userId).stream()
            .collect(Collectors.toMap(UserAchievementEntity::getAchievementId, ua -> ua, (a, b) -> a));

        List<AchievementDto> result = achievementRepository.findAll().stream()
            .map(a -> {
                UserAchievementEntity ua = unlockedMap.get(a.getId());
                boolean unlocked = ua != null;
                return new AchievementDto(a.getId(), a.getName(), a.getDescription(), a.getIconUrl(),
                    a.getCategory(), a.getThresholdValue(), a.getThresholdUnit(), unlocked,
                    ua != null ? ua.getUnlockedAt() : null);
            })
            .collect(Collectors.toList());
        return ApiResponse.ok(result, "获取成功");
    }

    @PostMapping("/check/{userId}")
    public ApiResponse<Void> checkAndUnlock(@PathVariable Long userId, HttpServletRequest httpRequest) {
        Long authUserId = (Long) httpRequest.getAttribute("authenticatedUserId");
        if (authUserId == null || !authUserId.equals(userId)) {
            return ApiResponse.fail("暂无操作权限");
        }
        // Compute real user stats for threshold comparison
        int userBookCount = (int) bookshelfRepository.countByUserId(userId);
        int userPostCount = (int) postRepository.countByUserId(userId);
        long userFollowerCount = followRepository.countByFollowingId(userId);
        int userReadBooks = (int) bookshelfRepository.findByUserId(userId).stream()
            .filter(i -> i.getProgress() > 0).count();
        int userReadingDays = (int) historyRepository.findByUserIdOrderByIdDesc(userId).size();

        List<AchievementEntity> all = achievementRepository.findAll();
        for (AchievementEntity a : all) {
            if (userAchievementRepository.existsByUserIdAndAchievementId(userId, a.getId())) {
                continue; // already unlocked
            }

            boolean shouldUnlock = switch (a.getThresholdUnit()) {
                case "次" -> {
                    if (a.getCategory().equals("入门")) yield true;
                    yield switch (a.getCategory()) {
                        case "阅读" -> userReadBooks >= a.getThresholdValue();
                        case "互动" -> userPostCount >= a.getThresholdValue();
                        case "毅力" -> userReadingDays >= a.getThresholdValue();
                        default -> userBookCount >= a.getThresholdValue();
                    };
                }
                case "本" -> {
                    if (a.getCategory().equals("毅力")) yield userReadingDays >= a.getThresholdValue();
                    yield userBookCount >= a.getThresholdValue();
                }
                case "条" -> userPostCount >= a.getThresholdValue();
                case "人" -> userFollowerCount >= a.getThresholdValue();
                case "天" -> userReadingDays >= a.getThresholdValue();
                case "篇" -> userPostCount >= a.getThresholdValue();
                default -> false;
            };

            if (shouldUnlock) {
                UserAchievementEntity ua = new UserAchievementEntity(userId, a.getId());
                userAchievementRepository.save(ua);
            }
        }
        return ApiResponse.ok(null, "成就检查完成");
    }
}
