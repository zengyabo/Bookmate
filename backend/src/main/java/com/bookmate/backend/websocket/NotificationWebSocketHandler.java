package com.bookmate.backend.websocket;

/**
 * NotificationWebSocketHandler - 系统配置/组件类
 * Spring 配置、过滤器、WebSocket 处理器或应用入口
 */

import com.bookmate.backend.dto.NotificationDto;
import com.bookmate.backend.util.JwtUtil;
import com.bookmate.backend.service.FcmService;
import com.fasterxml.jackson.databind.ObjectMapper;
import io.jsonwebtoken.Claims;
import io.jsonwebtoken.JwtException;
import org.springframework.stereotype.Component;
import org.springframework.web.socket.CloseStatus;
import org.springframework.web.socket.TextMessage;
import org.springframework.web.socket.WebSocketSession;
import org.springframework.web.socket.handler.TextWebSocketHandler;

import java.io.IOException;
import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.concurrent.ConcurrentHashMap;

@Component
public class NotificationWebSocketHandler extends TextWebSocketHandler {

    private final ConcurrentHashMap<Long, List<WebSocketSession>> sessions = new ConcurrentHashMap<>();
    private final JwtUtil jwtUtil;
    private final FcmService fcmService;
    private final ObjectMapper objectMapper = new ObjectMapper();

    public NotificationWebSocketHandler(JwtUtil jwtUtil, FcmService fcmService) {
        this.jwtUtil = jwtUtil;
        this.fcmService = fcmService;
    }

    @Override
    public void afterConnectionEstablished(WebSocketSession session) {
        Long userId = getAuthenticatedUserId(session);
        if (userId != null) {
            sessions.computeIfAbsent(userId, k -> new CopyOnWriteArrayList<>()).add(session);
        } else {
            try { session.close(CloseStatus.POLICY_VIOLATION); } catch (IOException ignored) {}
        }
    }

    @Override
    public void afterConnectionClosed(WebSocketSession session, CloseStatus status) {
        Long userId = getAuthenticatedUserId(session);
        if (userId != null) {
            List<WebSocketSession> list = sessions.get(userId);
            if (list != null) {
                list.remove(session);
                if (list.isEmpty()) {
                    sessions.remove(userId);
                }
            }
        }
    }

    public void sendToUser(Long userId, String message) {
        List<WebSocketSession> list = sessions.get(userId);
        if (list == null || list.isEmpty()) return;
        for (WebSocketSession session : list) {
            if (session.isOpen()) {
                try {
                    session.sendMessage(new TextMessage(message));
                } catch (IOException ignored) {
                    // Session will be cleaned up on close callback
                }
            }
        }
    }

    /** Push a notification DTO via WebSocket (if connected) and FCM. */
    public void pushToUser(Long userId, NotificationDto dto) {
        // WebSocket real-time push
        try {
            String json = objectMapper.writeValueAsString(dto);
            sendToUser(userId, json);
        } catch (Exception ignored) {
            // Serialization failure shouldn't happen
        }

        // FCM background push
        fcmService.sendPush(userId, dto.type(), dto.content());
    }

    public void broadcast(String message) {
        sessions.forEach((userId, list) -> {
            for (WebSocketSession session : list) {
                if (session.isOpen()) {
                    try {
                        session.sendMessage(new TextMessage(message));
                    } catch (IOException ignored) {}
                }
            }
        });
    }

    private Long getAuthenticatedUserId(WebSocketSession session) {
        String query = session.getUri() != null ? session.getUri().getQuery() : null;
        String token = null;
        String userIdStr = null;
        if (query != null) {
            for (String param : query.split("&")) {
                String[] kv = param.split("=", 2);
                if (kv.length == 2) {
                    if ("token".equals(kv[0])) token = kv[1];
                    if ("userId".equals(kv[0])) userIdStr = kv[1];
                }
            }
        }
        if (token == null || token.isBlank() || userIdStr == null || userIdStr.isBlank()) {
            return null;
        }
        try {
            Claims claims = jwtUtil.validateToken(token);
            Long tokenUserId = jwtUtil.getUserId(claims);
            Long paramUserId = Long.parseLong(userIdStr);
            if (!tokenUserId.equals(paramUserId)) return null;
            return tokenUserId;
        } catch (JwtException | NumberFormatException e) {
            return null;
        }
    }
}
