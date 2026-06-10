package com.bookmate.backend.controller;

/**
 * ReviewController - Review模块 REST API 控制器
 * 处理客户端请求，调用 Repository 层进行数据操作，返回 JSON 响应
 */

import com.bookmate.backend.entity.UserEntity;
import com.bookmate.backend.entity.ReviewEntity;
import com.bookmate.backend.repository.UserRepository;
import com.bookmate.backend.repository.ReviewRepository;
import com.bookmate.backend.dto.ReviewDto;
import com.bookmate.backend.dto.ApiResponse;
import com.bookmate.backend.service.AchievementTriggerService;
import com.bookmate.backend.exception.AuthException;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.web.bind.annotation.*;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@RestController
@RequestMapping("/api/reviews")
public class ReviewController {

    private final ReviewRepository reviewRepository;
    private final UserRepository userRepository;
    private final AchievementTriggerService achievementTrigger;

    public ReviewController(ReviewRepository reviewRepository, UserRepository userRepository,
                           AchievementTriggerService achievementTrigger) {
        this.reviewRepository = reviewRepository;
        this.userRepository = userRepository;
        this.achievementTrigger = achievementTrigger;
    }

    private Long getAuthenticatedUserId(HttpServletRequest request) {
        Long userId = (Long) request.getAttribute("authenticatedUserId");
        if (userId == null) {
            throw new AuthException("请先登录");
        }
        return userId;
    }

    @GetMapping("/book/{bookId}")
    public ApiResponse<?> getBookReviews(@PathVariable Long bookId,
                                          @RequestParam(defaultValue = "0") int page,
                                          @RequestParam(defaultValue = "20") int size) {
        List<ReviewEntity> all = reviewRepository.findByBookIdOrderByCreatedAtDesc(bookId);
        List<ReviewDto> reviews = toDtoList(all);
        return ApiResponse.ok(reviews, "获取成功");
    }

    @GetMapping("/user/{userId}")
    public ApiResponse<?> getUserReviews(@PathVariable Long userId,
                                          @RequestParam(defaultValue = "0") int page,
                                          @RequestParam(defaultValue = "20") int size) {
        List<ReviewEntity> all = reviewRepository.findByUserIdOrderByCreatedAtDesc(userId);
        List<ReviewDto> reviews = toDtoList(all);
        return ApiResponse.ok(reviews, "获取成功");
    }

    @GetMapping("/book/{bookId}/stats")
    public ApiResponse<ReviewStats> getBookReviewStats(@PathVariable Long bookId) {
        List<ReviewEntity> reviews = reviewRepository.findByBookIdOrderByCreatedAtDesc(bookId);
        int count = reviews.size();
        double avgRating = reviews.stream().mapToInt(ReviewEntity::getRating).average().orElse(0);
        return ApiResponse.ok(new ReviewStats(count, Math.round(avgRating * 10.0) / 10.0), "获取成功");
    }

    @PostMapping
    public ApiResponse<ReviewDto> createReview(@RequestBody ReviewCreateRequest request, HttpServletRequest httpRequest) {
        if (request.bookId() == null || request.userId() == null) {
            return ApiResponse.fail("请填写完整评价信息");
        }
        Long authUserId = getAuthenticatedUserId(httpRequest);
        if (!authUserId.equals(request.userId())) {
            return ApiResponse.fail("暂无操作权限");
        }
        if (request.rating() < 1 || request.rating() > 5) {
            return ApiResponse.fail("评分需在 1～5 分之间");
        }
        if (reviewRepository.existsByUserIdAndBookId(request.userId(), request.bookId())) {
            return ApiResponse.fail("你已评价过这本书，可以编辑或删除之前的评价");
        }

        ReviewEntity entity = new ReviewEntity();
        entity.setUserId(request.userId());
        entity.setBookId(request.bookId());
        entity.setRating(request.rating());
        entity.setContent(request.content() != null ? request.content() : "");
        entity.setPros(request.pros());
        entity.setCons(request.cons());
        entity.setSuitableFor(request.suitableFor());

        ReviewEntity saved = reviewRepository.save(entity);
        achievementTrigger.onReviewCreated(authUserId);
        return ApiResponse.ok(toDto(saved), "评价发布成功，感谢你的分享");
    }

    @DeleteMapping("/{id}")
    public ApiResponse<Void> deleteReview(@PathVariable Long id, @RequestParam Long userId, HttpServletRequest httpRequest) {
        Long authUserId = getAuthenticatedUserId(httpRequest);
        if (!authUserId.equals(userId)) {
            return ApiResponse.fail("暂无操作权限");
        }
        var review = reviewRepository.findById(id).orElse(null);
        if (review == null) return ApiResponse.fail("该评价不存在或已被删除");
        if (!review.getUserId().equals(authUserId)) return ApiResponse.fail("暂无操作权限");
        reviewRepository.delete(review);
        return ApiResponse.ok(null, "删除成功");
    }

    private ReviewDto toDto(ReviewEntity e) {
        String username = userRepository.findById(e.getUserId())
            .map(UserEntity::getUsername).orElse("书友");
        return new ReviewDto(
            e.getId(), e.getUserId(), username, e.getBookId(),
            e.getRating(), e.getContent(), e.getPros(), e.getCons(),
            e.getSuitableFor(), e.getCreatedAt()
        );
    }

    private List<ReviewDto> toDtoList(List<ReviewEntity> entities) {
        if (entities.isEmpty()) return List.of();
        List<Long> userIds = entities.stream().map(ReviewEntity::getUserId).distinct().collect(Collectors.toList());
        Map<Long, String> userMap = userRepository.findAllById(userIds).stream()
                .collect(Collectors.toMap(UserEntity::getId, u -> u.getUsername() != null ? u.getUsername() : "书友", (a, b) -> a));
        return entities.stream().map(e -> new ReviewDto(
            e.getId(), e.getUserId(), userMap.getOrDefault(e.getUserId(), "书友"), e.getBookId(),
            e.getRating(), e.getContent(), e.getPros(), e.getCons(),
            e.getSuitableFor(), e.getCreatedAt()
        )).toList();
    }

    public record ReviewCreateRequest(Long userId, Long bookId, int rating, String content, String pros, String cons, String suitableFor) {}

    public record ReviewStats(int count, double avgRating) {}
}
