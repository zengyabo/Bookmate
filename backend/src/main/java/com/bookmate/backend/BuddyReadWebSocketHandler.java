package com.bookmate.backend;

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
import java.util.Map;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.concurrent.ConcurrentHashMap;

@Component
public class BuddyReadWebSocketHandler extends TextWebSocketHandler {

    private final ConcurrentHashMap<String, List<WebSocketSession>> sessions = new ConcurrentHashMap<>();
    private final ObjectMapper objectMapper = new ObjectMapper();
    private final JwtUtil jwtUtil;

    public BuddyReadWebSocketHandler(JwtUtil jwtUtil) {
        this.jwtUtil = jwtUtil;
    }

    @Override
    public void afterConnectionEstablished(WebSocketSession session) {
        String bookId = getParam(session, "bookId");
        Long userId = getAuthenticatedUserId(session);
        if (bookId != null && userId != null) {
            sessions.computeIfAbsent(bookId + ":" + userId, k -> new CopyOnWriteArrayList<>()).add(session);
        } else {
            try { session.close(CloseStatus.POLICY_VIOLATION); } catch (IOException ignored) {}
        }
    }

    @Override
    protected void handleTextMessage(WebSocketSession session, TextMessage message) throws Exception {
        try {
            @SuppressWarnings("unchecked")
            Map<String, Object> data = objectMapper.readValue(message.getPayload(), Map.class);
            long bookId = ((Number) data.get("bookId")).longValue();
            long userId = ((Number) data.get("userId")).longValue();
            int progress = ((Number) data.getOrDefault("progress", 0)).intValue();
            int currentPage = ((Number) data.getOrDefault("currentPage", 0)).intValue();
            sendProgressUpdate(bookId, userId, progress, currentPage);
        } catch (Exception ignored) {
            System.err.println("BuddyRead WS message error: " + ignored.getMessage());
        }
    }

    @Override
    public void afterConnectionClosed(WebSocketSession session, CloseStatus status) {
        sessions.values().forEach(list -> list.remove(session));
        sessions.entrySet().removeIf(entry -> entry.getValue().isEmpty());
    }

    public void sendProgressUpdate(long bookId, long senderUserId, int progress, int currentPage) {
        String senderKey = bookId + ":" + senderUserId;
        for (var entry : sessions.entrySet()) {
            if (!entry.getKey().equals(senderKey) && entry.getKey().startsWith(bookId + ":")) {
                for (WebSocketSession partnerSession : entry.getValue()) {
                    if (partnerSession.isOpen()) {
                        try {
                            Map<String, Object> msg = Map.of(
                                "type", "progress_update",
                                "bookId", bookId,
                                "partnerUserId", senderUserId,
                                "progress", progress,
                                "currentPage", currentPage
                            );
                            partnerSession.sendMessage(new TextMessage(objectMapper.writeValueAsString(msg)));
                        } catch (IOException ignored) {
                            System.err.println("BuddyRead WS send error: " + ignored.getMessage());
                        }
                    }
                }
            }
        }
    }

    private String getParam(WebSocketSession session, String key) {
        String query = session.getUri() != null ? session.getUri().getQuery() : null;
        if (query != null) {
            for (String param : query.split("&")) {
                String[] kv = param.split("=", 2);
                if (kv.length == 2 && key.equals(kv[0])) {
                    return kv[1];
                }
            }
        }
        return null;
    }

    private Long getAuthenticatedUserId(WebSocketSession session) {
        String token = getParam(session, "token");
        String userIdStr = getParam(session, "userId");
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
