package com.bookmate.backend.controller;

/**
 * ReadingGoalController - ReadingGoal模块 REST API 控制器
 * 处理客户端请求，调用 Repository 层进行数据操作，返回 JSON 响应
 */

import com.bookmate.backend.entity.ReadingGoalEntity;
import com.bookmate.backend.repository.ReadingGoalRepository;
import com.bookmate.backend.dto.ApiResponse;
import com.bookmate.backend.exception.AuthException;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDate;
import java.util.List;

@RestController
@RequestMapping("/api/goals")
public class ReadingGoalController {

    private final ReadingGoalRepository goalRepository;

    public ReadingGoalController(ReadingGoalRepository goalRepository) {
        this.goalRepository = goalRepository;
    }

    private Long getAuthenticatedUserId(HttpServletRequest request) {
        Long userId = (Long) request.getAttribute("authenticatedUserId");
        if (userId == null) {
            throw new AuthException("请先登录");
        }
        return userId;
    }

    @GetMapping
    public ApiResponse<List<ReadingGoalDto>> getUserGoals(@RequestParam Long userId, HttpServletRequest request) {
        Long authUserId = getAuthenticatedUserId(request);
        if (!authUserId.equals(userId)) {
            return ApiResponse.fail("暂无权限查看其他用户的阅读目标");
        }
        List<ReadingGoalDto> goals = goalRepository.findByUserIdOrderByCreatedAtDesc(userId).stream()
                .map(this::toDto)
                .toList();
        return ApiResponse.ok(goals, "获取成功");
    }

    @PostMapping
    public ApiResponse<ReadingGoalDto> createGoal(@RequestBody CreateGoalRequest req, HttpServletRequest request) {
        Long authUserId = getAuthenticatedUserId(request);
        if (!authUserId.equals(req.userId())) {
            return ApiResponse.fail("暂无操作权限");
        }
        if (req.goalType() == null || req.targetValue() <= 0) {
            return ApiResponse.fail("请填写完整的阅读目标信息");
        }
        ReadingGoalEntity entity = new ReadingGoalEntity();
        entity.setUserId(req.userId());
        entity.setGoalType(req.goalType());
        entity.setTargetValue(req.targetValue());
        entity.setCurrentValue(0);
        entity.setStartDate(req.startDate() != null ? req.startDate() : LocalDate.now());
        entity.setEndDate(req.endDate() != null ? req.endDate() : LocalDate.now().plusMonths(1));
        entity.setPeriod(req.period() != null ? req.period() : "monthly");
        ReadingGoalEntity saved = goalRepository.save(entity);
        return ApiResponse.ok(toDto(saved), "阅读目标创建成功，加油");
    }

    @PutMapping("/{id}/progress")
    public ApiResponse<ReadingGoalDto> updateProgress(@PathVariable Long id, @RequestBody UpdateProgressRequest req,
                                                       HttpServletRequest request) {
        Long authUserId = getAuthenticatedUserId(request);
        var goal = goalRepository.findById(id).orElse(null);
        if (goal == null) return ApiResponse.fail("该阅读目标不存在或已被删除");
        if (!goal.getUserId().equals(authUserId)) return ApiResponse.fail("暂无操作权限");
        goal.setCurrentValue(Math.min(req.currentValue(), goal.getTargetValue()));
        ReadingGoalEntity saved = goalRepository.save(goal);
        return ApiResponse.ok(toDto(saved), "目标进度已更新");
    }

    @DeleteMapping("/{id}")
    public ApiResponse<Void> deleteGoal(@PathVariable Long id, HttpServletRequest request) {
        Long authUserId = getAuthenticatedUserId(request);
        var goal = goalRepository.findById(id).orElse(null);
        if (goal == null) return ApiResponse.fail("该阅读目标不存在或已被删除");
        if (!goal.getUserId().equals(authUserId)) return ApiResponse.fail("暂无操作权限");
        goalRepository.delete(goal);
        return ApiResponse.ok(null, "阅读目标已删除");
    }

    private ReadingGoalDto toDto(ReadingGoalEntity e) {
        return new ReadingGoalDto(e.getId(), e.getUserId(), e.getGoalType(),
                e.getTargetValue(), e.getCurrentValue(), e.getProgressPercent(),
                e.getStartDate(), e.getEndDate(), e.getPeriod(), e.getCreatedAt());
    }

    public record ReadingGoalDto(Long id, Long userId, String goalType, int targetValue,
                                  int currentValue, int progressPercent, LocalDate startDate,
                                  LocalDate endDate, String period, java.time.LocalDateTime createdAt) {}
    public record CreateGoalRequest(Long userId, String goalType, int targetValue,
                                     LocalDate startDate, LocalDate endDate, String period) {}
    public record UpdateProgressRequest(int currentValue) {}
}
