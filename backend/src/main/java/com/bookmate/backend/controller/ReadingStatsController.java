package com.bookmate.backend.controller;

/**
 * ReadingStatsController - ReadingStats模块 REST API 控制器
 * 处理客户端请求，调用 Repository 层进行数据操作，返回 JSON 响应
 */

import com.bookmate.backend.entity.BookEntity;
import com.bookmate.backend.entity.BookshelfItemEntity;
import com.bookmate.backend.entity.ReadingSessionEntity;
import com.bookmate.backend.repository.BookRepository;
import com.bookmate.backend.repository.BookshelfItemRepository;
import com.bookmate.backend.repository.ReadingSessionRepository;
import com.bookmate.backend.dto.ReadingStatsDto;
import com.bookmate.backend.dto.ApiResponse;
import com.bookmate.backend.service.AchievementTriggerService;
import com.bookmate.backend.exception.AuthException;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.*;
import java.util.stream.Collectors;

@RestController
@RequestMapping("/api/reading-stats")
public class ReadingStatsController {

    private final BookshelfItemRepository bookshelfRepository;
    private final BookRepository bookRepository;
    private final ReadingSessionRepository sessionRepository;
    private final AchievementTriggerService achievementTrigger;

    public ReadingStatsController(BookshelfItemRepository bookshelfRepository,
                                   BookRepository bookRepository,
                                   ReadingSessionRepository sessionRepository,
                                   AchievementTriggerService achievementTrigger) {
        this.bookshelfRepository = bookshelfRepository;
        this.bookRepository = bookRepository;
        this.sessionRepository = sessionRepository;
        this.achievementTrigger = achievementTrigger;
    }

    private Long getAuthenticatedUserId(HttpServletRequest request) {
        Long userId = (Long) request.getAttribute("authenticatedUserId");
        if (userId == null) {
            throw new AuthException("请先登录");
        }
        return userId;
    }

    @GetMapping("/{userId}")
    public ApiResponse<ReadingStatsDto> getReadingStats(@PathVariable Long userId, HttpServletRequest request) {
        Long authUserId = getAuthenticatedUserId(request);
        if (!authUserId.equals(userId)) {
            return ApiResponse.fail("暂无权限查看其他用户的阅读统计");
        }
        List<BookshelfItemEntity> userItems = bookshelfRepository.findByUserId(userId);

        int totalBooks = userItems.size();

        List<ReadingSessionEntity> sessions = sessionRepository.findByUserIdOrderByDateDesc(userId);
        int totalPages = sessions.stream().mapToInt(ReadingSessionEntity::getPagesRead).sum();
        int totalMinutes = sessions.stream().mapToInt(ReadingSessionEntity::getMinutes).sum();

        int currentStreak = computeCurrentStreak(sessions);
        int longestStreak = computeLongestStreak(sessions);

        ReadingStatsDto stats = new ReadingStatsDto(
                userId, totalBooks, totalPages, totalMinutes,
                currentStreak, longestStreak
        );
        return ApiResponse.ok(stats, "获取成功");
    }

    @GetMapping("/{userId}/daily")
    public ApiResponse<Map<String, List<DailyReading>>> getDailyStats(@PathVariable Long userId, HttpServletRequest request) {
        Long authUserId = getAuthenticatedUserId(request);
        if (!authUserId.equals(userId)) {
            return ApiResponse.fail("暂无权限查看其他用户的阅读统计");
        }
        List<ReadingSessionEntity> sessions = sessionRepository.findByUserIdOrderByDateDesc(userId);
        List<BookshelfItemEntity> userItems = bookshelfRepository.findByUserId(userId);
        DateTimeFormatter fmt = DateTimeFormatter.ofPattern("yyyy-MM-dd");
        LocalDate today = LocalDate.now();

        // 按日期聚合
        Map<LocalDate, Integer> dailyMap = new LinkedHashMap<>();
        for (ReadingSessionEntity s : sessions) {
            dailyMap.merge(s.getDate(), s.getMinutes(), Integer::sum);
        }

        // 构建近365天的每日数据
        List<DailyReading> dailyList = new ArrayList<>();
        for (int d = 364; d >= 0; d--) {
            LocalDate date = today.minusDays(d);
            int minutes = dailyMap.getOrDefault(date, 0);
            dailyList.add(new DailyReading(date.format(fmt), minutes));
        }

        Map<String, List<DailyReading>> result = new LinkedHashMap<>();
        result.put("daily", dailyList);

        // 类别分布
        Map<String, Integer> catMap = readItemsToCategoryMap(userItems);
        List<DailyReading> catList = catMap.entrySet().stream()
            .map(e -> new DailyReading(e.getKey(), e.getValue()))
            .sorted((a, b) -> Integer.compare(b.minutes(), a.minutes()))
            .toList();
        result.put("categories", catList);

        // 时段分布
        Map<String, Integer> periodMap = new LinkedHashMap<>();
        periodMap.put("上午", 0);
        periodMap.put("下午", 0);
        periodMap.put("晚上", 0);
        for (ReadingSessionEntity s : sessions) {
            String tp = s.getTimePeriod();
            if (tp == null) tp = "evening";
            switch (tp) {
                case "morning" -> periodMap.merge("上午", s.getMinutes(), Integer::sum);
                case "afternoon" -> periodMap.merge("下午", s.getMinutes(), Integer::sum);
                default -> periodMap.merge("晚上", s.getMinutes(), Integer::sum);
            }
        }
        result.put("timePeriods", periodMap.entrySet().stream()
            .map(e -> new DailyReading(e.getKey(), e.getValue()))
            .toList());

        return ApiResponse.ok(result, "获取成功");
    }

    @PostMapping("/session")
    public ApiResponse<Void> recordSession(@RequestBody RecordSessionRequest request, HttpServletRequest httpRequest) {
        Long authUserId = getAuthenticatedUserId(httpRequest);
        if (!authUserId.equals(request.userId())) {
            return ApiResponse.fail("暂无操作权限");
        }
        LocalDate today = LocalDate.now();
        int minutes = Math.max(1, Math.min(request.minutes(), 240));
        int pages = Math.max(0, request.pagesRead());

        var existing = sessionRepository.findByUserIdAndDate(request.userId(), today);
        if (!existing.isEmpty()) {
            ReadingSessionEntity s = existing.get(0);
            s.setMinutes(Math.min(s.getMinutes() + minutes, 240));
            s.setPagesRead(s.getPagesRead() + pages);
            sessionRepository.save(s);
        } else {
            sessionRepository.save(new ReadingSessionEntity(
                request.userId(), request.bookId(), today, minutes, Math.max(pages, 1),
                request.timePeriod() != null ? request.timePeriod() : "evening"));
        }
        achievementTrigger.onReadingSessionRecorded(authUserId);
        return ApiResponse.ok(null, "阅读记录已保存");
    }

    private int computeCurrentStreak(List<ReadingSessionEntity> sessions) {
        if (sessions.isEmpty()) return 0;
        Set<LocalDate> activeDays = sessions.stream()
            .map(ReadingSessionEntity::getDate)
            .collect(Collectors.toSet());
        LocalDate today = LocalDate.now();
        int streak = 0;
        for (int d = 0; d < 365; d++) {
            LocalDate date = today.minusDays(d);
            if (activeDays.contains(date)) {
                streak++;
            } else if (d > 0) {
                break;
            }
        }
        return streak;
    }

    private int computeLongestStreak(List<ReadingSessionEntity> sessions) {
        if (sessions.isEmpty()) return 0;
        Set<LocalDate> activeDays = sessions.stream()
            .map(ReadingSessionEntity::getDate)
            .collect(Collectors.toSet());
        int maxStreak = 0;
        int current = 0;
        LocalDate today = LocalDate.now();
        for (int d = 364; d >= 0; d--) {
            LocalDate date = today.minusDays(d);
            if (activeDays.contains(date)) {
                current++;
                maxStreak = Math.max(maxStreak, current);
            } else {
                current = 0;
            }
        }
        return maxStreak;
    }

    private Map<String, Integer> readItemsToCategoryMap(List<BookshelfItemEntity> items) {
        List<Long> bookIds = items.stream()
            .filter(item -> item.getProgress() > 0)
            .map(BookshelfItemEntity::getBookId)
            .distinct()
            .toList();
        Map<Long, String> catMap = bookIds.isEmpty() ? Map.of()
            : bookRepository.findAllById(bookIds).stream()
                .collect(Collectors.toMap(BookEntity::getId,
                    b -> b.getCategory() != null && !b.getCategory().isBlank() ? b.getCategory() : "其他",
                    (a, b) -> a));
        return items.stream()
            .filter(item -> item.getProgress() > 0)
            .collect(Collectors.groupingBy(
                item -> catMap.getOrDefault(item.getBookId(), "其他"),
                LinkedHashMap::new,
                Collectors.summingInt(BookshelfItemEntity::getCurrentPage)
            ));
    }

    public record DailyReading(String date, int minutes) {}
    public record RecordSessionRequest(Long userId, Long bookId, int minutes, int pagesRead, String timePeriod) {}
}
