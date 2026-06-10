package com.bookmate.backend.controller;

/**
 * MessageController - Message模块 REST API 控制器
 * 处理客户端请求，调用 Repository 层进行数据操作，返回 JSON 响应
 */

import com.bookmate.backend.entity.UserEntity;
import com.bookmate.backend.entity.MessageEntity;
import com.bookmate.backend.repository.UserRepository;
import com.bookmate.backend.repository.MessageRepository;
import com.bookmate.backend.dto.NotificationDto;
import com.bookmate.backend.dto.ApiResponse;
import com.bookmate.backend.websocket.NotificationWebSocketHandler;
import com.bookmate.backend.service.FcmService;
import com.bookmate.backend.exception.AuthException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.transaction.Transactional;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.web.bind.annotation.*;

import java.util.*;

@RestController
@RequestMapping("/api/messages")
public class MessageController {

    private static final Logger log = LoggerFactory.getLogger(MessageController.class);

    private final MessageRepository messageRepository;
    private final UserRepository userRepository;
    private final FcmService fcmService;
    private final NotificationWebSocketHandler notificationHandler;

    public MessageController(MessageRepository messageRepository, UserRepository userRepository,
                             FcmService fcmService, NotificationWebSocketHandler notificationHandler) {
        this.messageRepository = messageRepository;
        this.userRepository = userRepository;
        this.fcmService = fcmService;
        this.notificationHandler = notificationHandler;
    }

    private Long getAuthenticatedUserId(HttpServletRequest request) {
        Long userId = (Long) request.getAttribute("authenticatedUserId");
        if (userId == null) throw new AuthException("请先登录");
        return userId;
    }

    @GetMapping("/conversations")
    public ApiResponse<List<Map<String, Object>>> getConversations(@RequestParam Long userId, HttpServletRequest request) {
        Long authUserId = getAuthenticatedUserId(request);
        if (!authUserId.equals(userId)) return ApiResponse.fail("无权查看");

        List<Long> partnerIds = messageRepository.findConversationPartnerIds(userId);
        List<Map<String, Object>> result = new ArrayList<>();

        for (Long partnerId : partnerIds) {
            List<MessageEntity> msgs = messageRepository.findConversation(userId, partnerId);
            if (msgs.isEmpty()) continue;

            MessageEntity lastMsg = msgs.get(msgs.size() - 1);
            UserEntity partner = userRepository.findById(partnerId).orElse(null);
            long unread = msgs.stream().filter(m -> m.getReceiverId().equals(userId) && !m.isRead()).count();

            Map<String, Object> conv = new LinkedHashMap<>();
            conv.put("partnerId", partnerId);
            conv.put("partnerName", partner != null ? partner.getUsername() : "用户" + partnerId);
            conv.put("partnerAvatar", partner != null ? partner.getAvatarUrl() : "");
            conv.put("lastMessage", lastMsg.getContent().length() > 40 ? lastMsg.getContent().substring(0, 40) + "..." : lastMsg.getContent());
            conv.put("lastTime", lastMsg.getSentAt().toString());
            conv.put("unread", unread);
            result.add(conv);
        }

        result.sort((a, b) -> ((String) b.get("lastTime")).compareTo((String) a.get("lastTime")));
        return ApiResponse.ok(result, "获取成功");
    }

    @GetMapping
    public ApiResponse<List<Map<String, Object>>> getMessages(
            @RequestParam Long userId, @RequestParam Long partnerId, HttpServletRequest request) {
        Long authUserId = getAuthenticatedUserId(request);
        if (!authUserId.equals(userId)) return ApiResponse.fail("无权查看");

        List<MessageEntity> msgs = messageRepository.findConversation(userId, partnerId);
        List<Map<String, Object>> result = new ArrayList<>();
        for (MessageEntity m : msgs) {
            Map<String, Object> dto = new LinkedHashMap<>();
            dto.put("id", m.getId());
            dto.put("senderId", m.getSenderId());
            dto.put("receiverId", m.getReceiverId());
            dto.put("content", m.getContent());
            dto.put("sentAt", m.getSentAt().toString());
            dto.put("read", m.isRead());
            result.add(dto);
        }
        return ApiResponse.ok(result, "获取成功");
    }

    @PostMapping
    @Transactional
    public ApiResponse<Map<String, Object>> sendMessage(@RequestBody Map<String, Object> body, HttpServletRequest request) {
        Long authUserId = getAuthenticatedUserId(request);
        Long senderId = authUserId;
        Long receiverId = ((Number) body.get("receiverId")).longValue();
        String content = (String) body.get("content");

        if (content == null || content.isBlank()) return ApiResponse.fail("消息不能为空");
        if (content.length() > 2000) return ApiResponse.fail("消息过长");

        MessageEntity msg = new MessageEntity(senderId, receiverId, content.trim());
        msg = messageRepository.save(msg);

        Map<String, Object> dto = new LinkedHashMap<>();
        dto.put("id", msg.getId());
        dto.put("senderId", msg.getSenderId());
        dto.put("receiverId", msg.getReceiverId());
        dto.put("content", msg.getContent());
        dto.put("sentAt", msg.getSentAt().toString());
        dto.put("read", msg.isRead());

        log.info("消息发送: {} -> {}", senderId, receiverId);

        // Push notification to receiver
        try {
            String senderName = userRepository.findById(senderId)
                .map(UserEntity::getUsername).orElse("用户" + senderId);
            notificationHandler.pushToUser(receiverId, new NotificationDto(
                null, receiverId, "message",
                senderName + " 发来了一条消息",
                senderId, senderName, null, null, null, null, false));
        } catch (Exception e) {
            log.warn("消息推送失败: {}", e.getMessage());
        }

        return ApiResponse.ok(dto, "发送成功");
    }

    @PutMapping("/read")
    @Transactional
    public ApiResponse<Void> markRead(@RequestParam Long userId, @RequestParam Long partnerId, HttpServletRequest request) {
        Long authUserId = getAuthenticatedUserId(request);
        if (!authUserId.equals(userId)) return ApiResponse.fail("无权操作");

        List<MessageEntity> unread = messageRepository.findConversation(userId, partnerId).stream()
                .filter(m -> m.getReceiverId().equals(userId) && !m.isRead())
                .toList();
        for (MessageEntity m : unread) {
            m.setRead(true);
        }
        messageRepository.saveAll(unread);
        return ApiResponse.ok(null, "已读");
    }

    @GetMapping("/unread-count")
    public ApiResponse<Map<String, Object>> getUnreadCount(@RequestParam Long userId, HttpServletRequest request) {
        Long authUserId = getAuthenticatedUserId(request);
        if (!authUserId.equals(userId)) return ApiResponse.fail("无权查看");

        long count = messageRepository.countUnread(userId);
        return ApiResponse.ok(Map.of("count", count), "获取成功");
    }
}
