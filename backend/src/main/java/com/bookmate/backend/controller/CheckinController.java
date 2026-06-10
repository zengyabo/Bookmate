package com.bookmate.backend.controller;

/**
 * CheckinController - Checkin模块 REST API 控制器
 * 处理客户端请求，调用 Repository 层进行数据操作，返回 JSON 响应
 */

import com.bookmate.backend.entity.DailyCheckinEntity;
import com.bookmate.backend.repository.DailyCheckinRepository;
import com.bookmate.backend.dto.ApiResponse;
import com.bookmate.backend.exception.AuthException;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDate;
import java.util.Optional;

@RestController
@RequestMapping("/api/checkin")
public class CheckinController {

    private final DailyCheckinRepository checkinRepo;

    public CheckinController(DailyCheckinRepository checkinRepo) {
        this.checkinRepo = checkinRepo;
    }

    private Long getAuthenticatedUserId(HttpServletRequest request) {
        Long userId = (Long) request.getAttribute("authenticatedUserId");
        if (userId == null) {
            throw new AuthException("请先登录");
        }
        return userId;
    }

    @PostMapping
    public ApiResponse<CheckinStatus> checkin(HttpServletRequest request) {
        Long userId = getAuthenticatedUserId(request);
        LocalDate today = LocalDate.now();

        if (checkinRepo.findByUserIdAndCheckinDate(userId, today).isPresent()) {
            return ApiResponse.fail("今日已签到");
        }

        int streak = checkinRepo.findTopByUserIdOrderByCheckinDateDesc(userId)
                .filter(c -> c.getCheckinDate().equals(today.minusDays(1)))
                .map(c -> c.getStreak() + 1)
                .orElse(1);

        DailyCheckinEntity entity = new DailyCheckinEntity(userId, today, streak);
        checkinRepo.save(entity);

        return ApiResponse.ok(new CheckinStatus(today, streak, true), "签到成功");
    }

    @GetMapping("/status")
    public ApiResponse<CheckinStatus> status(HttpServletRequest request) {
        Long userId = getAuthenticatedUserId(request);
        LocalDate today = LocalDate.now();

        Optional<DailyCheckinEntity> todayCheckin = checkinRepo.findByUserIdAndCheckinDate(userId, today);

        int streak = todayCheckin.map(DailyCheckinEntity::getStreak)
                .orElseGet(() -> checkinRepo.findTopByUserIdOrderByCheckinDateDesc(userId)
                        .filter(c -> c.getCheckinDate().equals(today.minusDays(1)))
                        .map(DailyCheckinEntity::getStreak)
                        .orElse(0));

        return ApiResponse.ok(new CheckinStatus(today, streak, todayCheckin.isPresent()), "获取成功");
    }

    public record CheckinStatus(LocalDate date, int streak, boolean checkedInToday) {}
}
