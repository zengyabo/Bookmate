package com.bookmate.backend.controller;

/**
 * ReadingChallengeController - ReadingChallenge模块 REST API 控制器
 * 处理客户端请求，调用 Repository 层进行数据操作，返回 JSON 响应
 */

import com.bookmate.backend.entity.ReadingChallengeEntity;
import com.bookmate.backend.entity.ChallengeParticipantEntity;
import com.bookmate.backend.repository.BookshelfItemRepository;
import com.bookmate.backend.repository.ReadingChallengeRepository;
import com.bookmate.backend.repository.ChallengeParticipantRepository;
import com.bookmate.backend.dto.ReadingChallengeDto;
import com.bookmate.backend.dto.CreateChallengeRequest;
import com.bookmate.backend.dto.ApiResponse;
import com.bookmate.backend.exception.AuthException;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@RestController
@RequestMapping("/api/challenges")
public class ReadingChallengeController {

    private final ReadingChallengeRepository repository;
    private final BookshelfItemRepository bookshelfRepository;
    private final ChallengeParticipantRepository participantRepository;

    public ReadingChallengeController(ReadingChallengeRepository repository,
                                       BookshelfItemRepository bookshelfRepository,
                                       ChallengeParticipantRepository participantRepository) {
        this.repository = repository;
        this.bookshelfRepository = bookshelfRepository;
        this.participantRepository = participantRepository;
    }

    private Long getAuthenticatedUserId(HttpServletRequest request) {
        Long userId = (Long) request.getAttribute("authenticatedUserId");
        if (userId == null) {
            throw new AuthException("请先登录");
        }
        return userId;
    }

    @GetMapping
    public ApiResponse<List<ReadingChallengeDto>> getAllChallenges(@RequestParam(required = false) Long userId) {
        int userBookCount = userId != null
            ? (int) bookshelfRepository.findByUserId(userId).stream()
                .filter(item -> item.getProgress() > 0)
                .count()
            : 0;

        List<ReadingChallengeEntity> challenges = repository.findAll();
        List<Long> challengeIds = challenges.stream().map(ReadingChallengeEntity::getId).toList();
        Map<Long, Long> countMap = challengeIds.isEmpty() ? Map.of()
            : participantRepository.countByChallengeIdIn(challengeIds).stream()
                .collect(Collectors.toMap(r -> (Long) r[0], r -> (Long) r[1], (a, b) -> a));
        Map<Long, Boolean> joinedMap = Map.of();
        if (userId != null && !challengeIds.isEmpty()) {
            List<Long> joinedIds = participantRepository.findByUserId(userId).stream()
                .map(ChallengeParticipantEntity::getChallengeId)
                .toList();
            joinedMap = joinedIds.stream()
                .collect(Collectors.toMap(id -> id, id -> true, (a, b) -> a));
        }
        Map<Long, Boolean> finalJoinedMap = joinedMap;

        List<ReadingChallengeDto> dtos = challenges.stream()
            .map(c -> {
                boolean completed = userBookCount >= c.getTargetBooks();
                boolean joined = finalJoinedMap.getOrDefault(c.getId(), false);
                return new ReadingChallengeDto(
                    c.getId(), c.getTitle(), c.getDescription(),
                    c.getTargetBooks(), Math.min(userBookCount, c.getTargetBooks()),
                    c.getStartDate(), c.getEndDate(), c.getCategory(),
                    c.getChallengeType(),
                    completed, countMap.getOrDefault(c.getId(), 0L).intValue(), joined
                );
            })
            .toList();
        return ApiResponse.ok(dtos, "获取成功");
    }

    @PostMapping
    public ApiResponse<ReadingChallengeDto> createChallenge(@RequestBody CreateChallengeRequest request, HttpServletRequest httpRequest) {
        if (request.title() == null || request.title().isBlank()) {
            return ApiResponse.fail("请输入挑战名称");
        }
        if (request.creatorId() != null) {
            Long authUserId = getAuthenticatedUserId(httpRequest);
            if (!authUserId.equals(request.creatorId())) {
                return ApiResponse.fail("暂无操作权限");
            }
        }
        ReadingChallengeEntity entity = new ReadingChallengeEntity();
        entity.setTitle(request.title().trim());
        entity.setDescription(request.description());
        entity.setTargetBooks(request.targetBooks());
        entity.setStartDate(request.startDate());
        entity.setEndDate(request.endDate());
        entity.setCategory(request.category() != null ? request.category() : "自定义");
        entity.setChallengeType(request.challengeType() != null ? request.challengeType() : "book_count");
        entity.setCreatorId(request.creatorId());
        ReadingChallengeEntity saved = repository.save(entity);

        if (request.creatorId() != null) {
            participantRepository.save(new ChallengeParticipantEntity(saved.getId(), request.creatorId()));
        }

        ReadingChallengeDto dto = new ReadingChallengeDto(
            saved.getId(), saved.getTitle(), saved.getDescription(),
            saved.getTargetBooks(), 0, saved.getStartDate(), saved.getEndDate(),
            saved.getCategory(), saved.getChallengeType(), false, 1, true
        );
        return ApiResponse.ok(dto, "阅读挑战创建成功");
    }

    @PostMapping("/{id}/join")
    public ApiResponse<ReadingChallengeDto> joinChallenge(@PathVariable Long id, @RequestParam Long userId, HttpServletRequest httpRequest) {
        Long authUserId = getAuthenticatedUserId(httpRequest);
        if (!authUserId.equals(userId)) {
            return ApiResponse.fail("暂无操作权限");
        }
        var challenge = repository.findById(id).orElse(null);
        if (challenge == null) {
            return ApiResponse.fail("该挑战不存在或已结束");
        }
        if (participantRepository.existsByChallengeIdAndUserId(id, userId)) {
            return ApiResponse.fail("你已加入该挑战");
        }
        participantRepository.save(new ChallengeParticipantEntity(id, userId));

        int participantCount = (int) participantRepository.countByChallengeId(id);
        int userBookCount = (int) bookshelfRepository.findByUserId(userId).stream()
            .filter(item -> item.getProgress() > 0).count();
        boolean completed = userBookCount >= challenge.getTargetBooks();
        ReadingChallengeDto dto = new ReadingChallengeDto(
            challenge.getId(), challenge.getTitle(), challenge.getDescription(),
            challenge.getTargetBooks(), Math.min(userBookCount, challenge.getTargetBooks()),
            challenge.getStartDate(), challenge.getEndDate(), challenge.getCategory(),
            challenge.getChallengeType(), completed, participantCount, true
        );
        return ApiResponse.ok(dto, "已加入阅读挑战，加油");
    }
}
