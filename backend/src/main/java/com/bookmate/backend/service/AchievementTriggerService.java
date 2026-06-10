package com.bookmate.backend.service;

/**
 * AchievementTriggerService - 业务服务类
 * 封装核心业务逻辑，协调多个 Repository 完成复杂操作
 */

import com.bookmate.backend.entity.NotificationEntity;
import com.bookmate.backend.entity.ReadingSessionEntity;
import com.bookmate.backend.entity.AchievementEntity;
import com.bookmate.backend.entity.UserAchievementEntity;
import com.bookmate.backend.repository.PostRepository;
import com.bookmate.backend.repository.FollowRepository;
import com.bookmate.backend.repository.NotificationRepository;
import com.bookmate.backend.repository.ReviewRepository;
import com.bookmate.backend.repository.BookshelfItemRepository;
import com.bookmate.backend.repository.ReadingSessionRepository;
import com.bookmate.backend.repository.AchievementRepository;
import com.bookmate.backend.repository.UserAchievementRepository;
import com.bookmate.backend.repository.AiChatHistoryRepository;
import com.bookmate.backend.dto.NotificationDto;
import com.bookmate.backend.websocket.NotificationWebSocketHandler;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.logging.Logger;

@Service
public class AchievementTriggerService {

    private static final Logger log = Logger.getLogger(AchievementTriggerService.class.getName());

    private final AchievementRepository achievementRepository;
    private final UserAchievementRepository userAchievementRepository;
    private final BookshelfItemRepository bookshelfRepository;
    private final PostRepository postRepository;
    private final FollowRepository followRepository;
    private final ReadingSessionRepository sessionRepository;
    private final ReviewRepository reviewRepository;
    private final AiChatHistoryRepository chatHistoryRepository;
    private final NotificationRepository notificationRepository;
    private final NotificationWebSocketHandler notificationHandler;

    public AchievementTriggerService(AchievementRepository achievementRepository,
                                     UserAchievementRepository userAchievementRepository,
                                     BookshelfItemRepository bookshelfRepository,
                                     PostRepository postRepository,
                                     FollowRepository followRepository,
                                     ReadingSessionRepository sessionRepository,
                                     ReviewRepository reviewRepository,
                                     AiChatHistoryRepository chatHistoryRepository,
                                     NotificationRepository notificationRepository,
                                     NotificationWebSocketHandler notificationHandler) {
        this.achievementRepository = achievementRepository;
        this.userAchievementRepository = userAchievementRepository;
        this.bookshelfRepository = bookshelfRepository;
        this.postRepository = postRepository;
        this.followRepository = followRepository;
        this.sessionRepository = sessionRepository;
        this.reviewRepository = reviewRepository;
        this.chatHistoryRepository = chatHistoryRepository;
        this.notificationRepository = notificationRepository;
        this.notificationHandler = notificationHandler;
    }

    public void onBookFinished(Long userId) {
        int finishedCount = (int) bookshelfRepository.findByUserId(userId).stream()
                .filter(i -> i.getProgress() >= 100).count();
        checkByCategory("阅读", finishedCount, userId);
        checkByCategory("入门", 1, userId);
    }

    public void onPostCreated(Long userId) {
        int postCount = (int) postRepository.countByUserId(userId);
        checkByCategory("互动", postCount, userId);
    }

    public void onFollowerGained(Long userId) {
        long followerCount = followRepository.countByFollowingId(userId);
        checkByCategory("社交", (int) followerCount, userId);
    }

    public void onReadingSessionRecorded(Long userId) {
        List<ReadingSessionEntity> sessions = sessionRepository.findByUserIdOrderByDateDesc(userId);
        if (sessions.isEmpty()) return;
        int streak = computeCurrentStreak(sessions);
        checkByCategory("毅力", streak, userId);
    }

    public void onReviewCreated(Long userId) {
        int reviewCount = reviewRepository.countByUserId(userId);
        checkByCategory("互动", reviewCount, userId);
    }

    public void onAiChatUsed(Long userId) {
        int chatCount = chatHistoryRepository.countByUserId(userId);
        checkByCategory("探索", chatCount, userId);
    }

    private void checkByCategory(String category, int userValue, Long userId) {
        List<AchievementEntity> candidates = achievementRepository.findAll().stream()
                .filter(a -> category.equals(a.getCategory()) && userValue >= a.getThresholdValue())
                .toList();

        for (AchievementEntity a : candidates) {
            if (userAchievementRepository.existsByUserIdAndAchievementId(userId, a.getId())) {
                continue;
            }
            UserAchievementEntity ua = new UserAchievementEntity(userId, a.getId());
            userAchievementRepository.save(ua);
            notifyAchievement(userId, a);
            log.info("Achievement unlocked: userId=" + userId + " achievement=" + a.getName());
        }
    }

    private void notifyAchievement(Long userId, AchievementEntity achievement) {
        try {
            NotificationEntity n = new NotificationEntity(
                    userId, "achievement",
                    "恭喜获得成就：「" + achievement.getName() + "」— " + achievement.getDescription(),
                    null, "achievement"
            );
            NotificationEntity saved = notificationRepository.save(n);
            notificationHandler.pushToUser(userId, new NotificationDto(
                    saved.getId(), saved.getUserId(), saved.getType(), saved.getContent(),
                    saved.getFromUserId(), null, null,
                    saved.getRelatedType(), saved.getRelatedId(), saved.getCreatedAt(), saved.getIsRead()
            ));
        } catch (Exception e) {
            log.warning("Achievement notification failed: " + e.getMessage());
        }
    }

    private int computeCurrentStreak(List<ReadingSessionEntity> sessions) {
        java.util.Set<java.time.LocalDate> activeDays = sessions.stream()
                .map(ReadingSessionEntity::getDate)
                .collect(java.util.stream.Collectors.toSet());
        java.time.LocalDate today = java.time.LocalDate.now();
        int streak = 0;
        for (int d = 0; d < 365; d++) {
            if (activeDays.contains(today.minusDays(d))) {
                streak++;
            } else if (d > 0) {
                break;
            }
        }
        return streak;
    }
}
