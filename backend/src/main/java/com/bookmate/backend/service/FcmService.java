package com.bookmate.backend.service;

/**
 * FcmService - 业务服务类
 * 封装核心业务逻辑，协调多个 Repository 完成复杂操作
 */

import com.bookmate.backend.entity.UserEntity;
import com.bookmate.backend.repository.UserRepository;
import com.google.firebase.messaging.FirebaseMessaging;
import com.google.firebase.messaging.FirebaseMessagingException;
import com.google.firebase.messaging.Message;
import com.google.firebase.messaging.Notification;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

@Service
public class FcmService {

    private static final Logger log = LoggerFactory.getLogger(FcmService.class);
    private final UserRepository userRepository;

    public FcmService(UserRepository userRepository) {
        this.userRepository = userRepository;
    }

    /** Register a device token for FCM push notifications (persisted to DB). */
    public void registerToken(Long userId, String token) {
        userRepository.findById(userId).ifPresent(user -> {
            user.setFcmToken(token);
            userRepository.save(user);
            log.info("FCM token registered for userId={}", userId);
        });
    }

    /** Remove the device token (e.g., on logout). */
    public void unregisterToken(Long userId) {
        userRepository.findById(userId).ifPresent(user -> {
            user.setFcmToken(null);
            userRepository.save(user);
        });
    }

    /** Send a push notification via FCM. Falls back to log if Firebase is not configured. */
    public void sendPush(Long userId, String title, String body) {
        String token = userRepository.findById(userId)
                .map(UserEntity::getFcmToken)
                .orElse(null);

        if (token == null || token.isBlank()) {
            log.debug("No FCM token for userId={}, skipping push", userId);
            return;
        }

        if (!isFirebaseReady()) {
            log.info("[FCM-not-ready] Push to userId={}: {} - {}", userId, title, body);
            return;
        }

        try {
            Message message = Message.builder()
                    .setToken(token)
                    .setNotification(Notification.builder()
                            .setTitle(title)
                            .setBody(body)
                            .build())
                    .build();
            String response = FirebaseMessaging.getInstance().send(message);
            log.debug("FCM sent to userId={}, messageId={}", userId, response);
        } catch (FirebaseMessagingException e) {
            log.error("FCM send failed for userId={}: {}", userId, e.getMessage());
            // Remove invalid/stale token
            if (e.getMessagingErrorCode() != null &&
                    e.getMessagingErrorCode().toString().contains("UNREGISTERED")) {
                unregisterToken(userId);
            }
        }
    }

    public boolean hasToken(Long userId) {
        return userRepository.findById(userId)
                .map(u -> u.getFcmToken() != null && !u.getFcmToken().isBlank())
                .orElse(false);
    }

    private static boolean isFirebaseReady() {
        try {
            return !com.google.firebase.FirebaseApp.getApps().isEmpty();
        } catch (Exception e) {
            return false;
        }
    }
}
