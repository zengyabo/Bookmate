package com.bookmate.backend.controller;

/**
 * LeaderboardController - Leaderboard模块 REST API 控制器
 * 处理客户端请求，调用 Repository 层进行数据操作，返回 JSON 响应
 */

import com.bookmate.backend.entity.UserEntity;
import com.bookmate.backend.entity.BookshelfItemEntity;
import com.bookmate.backend.entity.ReadingSessionEntity;
import com.bookmate.backend.repository.UserRepository;
import com.bookmate.backend.repository.BookshelfItemRepository;
import com.bookmate.backend.repository.ReadingSessionRepository;
import com.bookmate.backend.dto.LeaderboardEntryDto;
import com.bookmate.backend.dto.ApiResponse;
import org.springframework.web.bind.annotation.*;

import java.util.*;
import java.util.stream.Collectors;

@RestController
@RequestMapping("/api/leaderboard")
public class LeaderboardController {

    private final BookshelfItemRepository bookshelfRepository;
    private final UserRepository userRepository;
    private final ReadingSessionRepository sessionRepository;

    public LeaderboardController(BookshelfItemRepository bookshelfRepository,
                                  UserRepository userRepository,
                                  ReadingSessionRepository sessionRepository) {
        this.bookshelfRepository = bookshelfRepository;
        this.userRepository = userRepository;
        this.sessionRepository = sessionRepository;
    }

    @GetMapping
    public ApiResponse<List<LeaderboardEntryDto>> getLeaderboard(
            @RequestParam(defaultValue = "20") int limit,
            @RequestParam(required = false) String type) {

        List<UserEntity> users = userRepository.findAll();
        List<BookshelfItemEntity> allItems = bookshelfRepository.findAll();

        Map<Long, List<BookshelfItemEntity>> byUser = allItems.stream()
            .collect(Collectors.groupingBy(BookshelfItemEntity::getUserId));

        List<LeaderboardEntryDto> entries = new ArrayList<>();

        for (UserEntity user : users) {
            List<BookshelfItemEntity> userItems = byUser.getOrDefault(user.getId(), List.of());
            int completedBooks = (int) userItems.stream().filter(item -> item.getProgress() >= 100).count();
            int booksInProgress = (int) userItems.stream().filter(item -> item.getProgress() > 0 && item.getProgress() < 100).count();
            int realMinutes = sessionRepository.findByUserIdOrderByDateDesc(user.getId())
                .stream().mapToInt(ReadingSessionEntity::getMinutes).sum();

            long score = "minutes".equals(type) ? realMinutes :
                completedBooks * 200L + booksInProgress * 50L + realMinutes;

            entries.add(new LeaderboardEntryDto(
                user.getId(), user.getUsername(),
                user.getAvatarUrl(), 0, score,
                completedBooks, realMinutes
            ));
        }

        entries.sort((a, b) -> Long.compare(b.score(), a.score()));
        List<LeaderboardEntryDto> top = entries.stream()
            .limit(limit)
            .collect(Collectors.toList());

        List<LeaderboardEntryDto> ranked = new ArrayList<>();
        for (int i = 0; i < top.size(); i++) {
            LeaderboardEntryDto e = top.get(i);
            ranked.add(new LeaderboardEntryDto(
                e.userId(), e.username(), e.avatarUrl(),
                i + 1, e.score(), e.booksRead(), e.minutesRead()
            ));
        }

        return ApiResponse.ok(ranked, "获取成功");
    }

    @GetMapping("/user/{userId}")
    public ApiResponse<LeaderboardEntryDto> getUserRank(@PathVariable Long userId) {
        List<UserEntity> users = userRepository.findAll();
        List<BookshelfItemEntity> allItems = bookshelfRepository.findAll();

        Map<Long, List<BookshelfItemEntity>> byUser = allItems.stream()
            .collect(Collectors.groupingBy(BookshelfItemEntity::getUserId));

        List<ScoredUser> scored = new ArrayList<>();

        for (UserEntity user : users) {
            List<BookshelfItemEntity> userItems = byUser.getOrDefault(user.getId(), List.of());
            int completedBooks = (int) userItems.stream().filter(item -> item.getProgress() >= 100).count();
            int booksInProgress = (int) userItems.stream().filter(item -> item.getProgress() > 0 && item.getProgress() < 100).count();
            int realMinutes = sessionRepository.findByUserIdOrderByDateDesc(user.getId())
                .stream().mapToInt(ReadingSessionEntity::getMinutes).sum();

            long score = completedBooks * 200L + booksInProgress * 50L + realMinutes;
            scored.add(new ScoredUser(user.getId(), user.getUsername(), user.getAvatarUrl(),
                score, completedBooks, realMinutes));
        }

        scored.sort((a, b) -> Long.compare(b.score, a.score));

        for (int i = 0; i < scored.size(); i++) {
            ScoredUser su = scored.get(i);
            if (su.userId.equals(userId)) {
                return ApiResponse.ok(new LeaderboardEntryDto(
                    su.userId, su.username, su.avatarUrl,
                    i + 1, su.score, su.booksRead, su.minutesRead
                ), "获取成功");
            }
        }

        return ApiResponse.fail("该用户暂未上榜，继续阅读吧");
    }

    private record ScoredUser(Long userId, String username, String avatarUrl, long score, int booksRead, int minutesRead) {}
}
