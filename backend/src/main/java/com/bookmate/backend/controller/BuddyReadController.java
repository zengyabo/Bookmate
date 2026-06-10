package com.bookmate.backend.controller;

/**
 * BuddyReadController - BuddyRead模块 REST API 控制器
 * 处理客户端请求，调用 Repository 层进行数据操作，返回 JSON 响应
 */

import com.bookmate.backend.entity.UserEntity;
import com.bookmate.backend.entity.NotificationEntity;
import com.bookmate.backend.entity.BuddyReadEntity;
import com.bookmate.backend.repository.UserRepository;
import com.bookmate.backend.repository.NotificationRepository;
import com.bookmate.backend.repository.BookshelfItemRepository;
import com.bookmate.backend.repository.BuddyReadRepository;
import com.bookmate.backend.dto.NotificationDto;
import com.bookmate.backend.dto.ApiResponse;
import com.bookmate.backend.websocket.NotificationWebSocketHandler;
import com.bookmate.backend.exception.AuthException;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.web.bind.annotation.*;

import java.util.ArrayList;
import java.util.List;
import java.util.logging.Logger;

@RestController
@RequestMapping("/api/buddy")
public class BuddyReadController {

    private static final Logger log = Logger.getLogger(BuddyReadController.class.getName());

    private final BuddyReadRepository buddyRepository;
    private final BookshelfItemRepository bookshelfRepository;
    private final UserRepository userRepository;
    private final NotificationRepository notificationRepository;
    private final NotificationWebSocketHandler notificationHandler;

    public BuddyReadController(BuddyReadRepository buddyRepository,
                               BookshelfItemRepository bookshelfRepository,
                               UserRepository userRepository,
                               NotificationRepository notificationRepository,
                               NotificationWebSocketHandler notificationHandler) {
        this.buddyRepository = buddyRepository;
        this.bookshelfRepository = bookshelfRepository;
        this.userRepository = userRepository;
        this.notificationRepository = notificationRepository;
        this.notificationHandler = notificationHandler;
    }

    private Long getAuthenticatedUserId(HttpServletRequest request) {
        Long userId = (Long) request.getAttribute("authenticatedUserId");
        if (userId == null) {
            throw new AuthException("请先登录");
        }
        return userId;
    }

    @GetMapping("/{userId}")
    public ApiResponse<List<BuddyReadDto>> getMyBuddies(@PathVariable Long userId) {
        List<BuddyReadDto> list = toDtoList(buddyRepository.findByUser1IdOrUser2IdOrderByCreatedAtDesc(userId, userId));
        return ApiResponse.ok(list, "获取成功");
    }

    // 获取待处理的邀请（别人发给我的）
    @GetMapping("/{userId}/pending-requests")
    public ApiResponse<List<BuddyReadDto>> getPendingRequests(@PathVariable Long userId) {
        List<BuddyReadDto> list = toDtoList(buddyRepository.findByUser2IdAndStatusOrderByCreatedAtDesc(userId, "pending"));
        return ApiResponse.ok(list, "获取成功");
    }

    @PostMapping("/request")
    public ApiResponse<BuddyReadDto> requestBuddy(@RequestBody BuddyRequest req, HttpServletRequest httpRequest) {
        if (req.bookId() == null || req.userId() == null || req.targetUserId() == null) {
            return ApiResponse.fail("请填写完整的共读信息");
        }
        Long authUserId = getAuthenticatedUserId(httpRequest);
        if (!authUserId.equals(req.userId())) {
            return ApiResponse.fail("暂无操作权限");
        }
        boolean exists = buddyRepository.existsByBookIdAndUser1IdAndUser2IdAndStatus(
            req.bookId(), req.userId(), req.targetUserId(), "pending");
        if (exists) {
            return ApiResponse.fail("你已向该用户发送过共读邀请");
        }
        exists = buddyRepository.existsByBookIdAndUser1IdAndUser2IdAndStatus(
            req.bookId(), req.userId(), req.targetUserId(), "accepted");
        if (exists) {
            return ApiResponse.fail("你们已经是共读伙伴了");
        }

        BuddyReadEntity entity = new BuddyReadEntity();
        entity.setBookId(req.bookId());
        entity.setBookTitle(req.bookTitle() != null ? req.bookTitle() : "");
        entity.setUser1Id(req.userId());
        entity.setUser2Id(req.targetUserId());
        entity.setStatus("pending");

        BuddyReadEntity saved = buddyRepository.save(entity);

        // 通知对方：收到共读邀请
        String requesterName = userRepository.findById(req.userId())
            .map(UserEntity::getUsername).orElse("书友");
        notifyUser(req.targetUserId(), "buddy_request",
            requesterName + " 邀请你共读《" + entity.getBookTitle() + "》", req.bookId());

        return ApiResponse.ok(toDto(saved), "共读邀请已发送，等待对方回应");
    }

    @PostMapping("/{id}/accept")
    public ApiResponse<BuddyReadDto> acceptBuddy(@PathVariable Long id, @RequestParam Long userId) {
        var buddy = buddyRepository.findById(id).orElse(null);
        if (buddy == null) return ApiResponse.fail("共读记录不存在");
        if (!buddy.getUser2Id().equals(userId)) return ApiResponse.fail("暂无操作权限");
        buddy.setStatus("accepted");
        BuddyReadEntity saved = buddyRepository.save(buddy);

        // 通知发起者：对方接受了邀请
        String accepterName = userRepository.findById(userId)
            .map(UserEntity::getUsername).orElse("书友");
        notifyUser(saved.getUser1Id(), "buddy_accepted",
            accepterName + " 接受了你的共读邀请！开始共读《" + saved.getBookTitle() + "》吧", saved.getBookId());

        return ApiResponse.ok(toDto(saved), "已接受共读邀请，开始共读吧");
    }

    @PostMapping("/{id}/decline")
    public ApiResponse<Void> declineBuddy(@PathVariable Long id, @RequestParam Long userId) {
        var buddy = buddyRepository.findById(id).orElse(null);
        if (buddy == null) return ApiResponse.fail("共读记录不存在");
        if (!buddy.getUser2Id().equals(userId)) return ApiResponse.fail("暂无操作权限");

        // 通知发起者：对方拒绝了邀请
        String declinerName = userRepository.findById(userId)
            .map(UserEntity::getUsername).orElse("书友");
        notifyUser(buddy.getUser1Id(), "buddy_declined",
            declinerName + " 暂时不方便共读《" + buddy.getBookTitle() + "》", buddy.getBookId());

        buddyRepository.delete(buddy);
        return ApiResponse.ok(null, "已拒绝");
    }

    @GetMapping("/{bookId}/partner-progress")
    public ApiResponse<BuddyProgressDto> getPartnerProgress(@PathVariable Long bookId, @RequestParam Long userId) {
        var buddy = buddyRepository.findByBookIdAndStatus(bookId, "accepted").stream()
            .filter(b -> (b.getUser1Id().equals(userId) || b.getUser2Id().equals(userId)))
            .findFirst().orElse(null);

        if (buddy == null) return ApiResponse.fail("暂未找到共读伙伴");

        Long partnerId = buddy.getUser1Id().equals(userId) ? buddy.getUser2Id() : buddy.getUser1Id();
        var shelfItem = bookshelfRepository.findByUserId(partnerId).stream()
            .filter(item -> item.getBookId().equals(bookId))
            .findFirst().orElse(null);

        String username = userRepository.findById(partnerId).map(UserEntity::getUsername).orElse("书友");
        int progress = shelfItem != null ? shelfItem.getProgress() : 0;
        int currentPage = shelfItem != null ? shelfItem.getCurrentPage() : 0;

        return ApiResponse.ok(new BuddyProgressDto(partnerId, username, progress, currentPage), "获取成功");
    }

    private void notifyUser(Long userId, String type, String content, Long relatedId) {
        try {
            NotificationEntity n = new NotificationEntity(
                userId, type, content, null, "buddy", relatedId
            );
            NotificationEntity saved = notificationRepository.save(n);
            notificationHandler.pushToUser(userId, new NotificationDto(
                saved.getId(), saved.getUserId(), saved.getType(), saved.getContent(),
                saved.getFromUserId(), null, null,
                saved.getRelatedType(), saved.getRelatedId(), saved.getCreatedAt(), saved.getIsRead()
            ));
        } catch (Exception ignored) {
            log.warning("Notification failed for user " + userId + ": " + ignored.getMessage());
        }
    }

    private BuddyReadDto toDto(BuddyReadEntity e) {
        String user1Name = userRepository.findById(e.getUser1Id()).map(UserEntity::getUsername).orElse("书友");
        String user2Name = userRepository.findById(e.getUser2Id()).map(UserEntity::getUsername).orElse("书友");
        return new BuddyReadDto(
            e.getId(), e.getBookId(), e.getBookTitle(),
            e.getUser1Id(), user1Name,
            e.getUser2Id(), user2Name,
            e.getStatus(), e.getCreatedAt()
        );
    }

    private List<BuddyReadDto> toDtoList(List<BuddyReadEntity> entities) {
        if (entities.isEmpty()) return List.of();
        var userIds = new java.util.HashSet<Long>();
        entities.forEach(e -> { userIds.add(e.getUser1Id()); userIds.add(e.getUser2Id()); });
        var userMap = userRepository.findAllById(new ArrayList<>(userIds)).stream()
                .collect(java.util.stream.Collectors.toMap(com.bookmate.backend.entity.UserEntity::getId, u -> u.getUsername() != null ? u.getUsername() : "书友", (a, b) -> a));
        return entities.stream().map(e -> new BuddyReadDto(
            e.getId(), e.getBookId(), e.getBookTitle(),
            e.getUser1Id(), userMap.getOrDefault(e.getUser1Id(), "书友"),
            e.getUser2Id(), userMap.getOrDefault(e.getUser2Id(), "书友"),
            e.getStatus(), e.getCreatedAt()
        )).toList();
    }

    public record BuddyRequest(Long bookId, String bookTitle, Long userId, Long targetUserId) {}
}

record BuddyReadDto(
    Long id, Long bookId, String bookTitle,
    Long user1Id, String user1Name,
    Long user2Id, String user2Name,
    String status, java.time.LocalDateTime createdAt
) {}

record BuddyProgressDto(Long partnerId, String username, int progress, int currentPage) {}
