package com.bookmate.backend;

import org.springframework.context.annotation.Configuration;
import org.springframework.web.socket.config.annotation.EnableWebSocket;
import org.springframework.web.socket.config.annotation.WebSocketConfigurer;
import org.springframework.web.socket.config.annotation.WebSocketHandlerRegistry;

@Configuration
@EnableWebSocket
public class WebSocketConfig implements WebSocketConfigurer {

    private final NotificationWebSocketHandler notificationHandler;
    private final BuddyReadWebSocketHandler buddyReadHandler;

    public WebSocketConfig(NotificationWebSocketHandler notificationHandler,
                           BuddyReadWebSocketHandler buddyReadHandler) {
        this.notificationHandler = notificationHandler;
        this.buddyReadHandler = buddyReadHandler;
    }

    @Override
    public void registerWebSocketHandlers(WebSocketHandlerRegistry registry) {
        registry.addHandler(notificationHandler, "/ws/notifications")
                .setAllowedOrigins("*");
        registry.addHandler(buddyReadHandler, "/ws/buddy-read")
                .setAllowedOrigins("*");
    }
}
