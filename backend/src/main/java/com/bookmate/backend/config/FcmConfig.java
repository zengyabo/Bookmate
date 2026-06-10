package com.bookmate.backend.config;

/**
 * FcmConfig - 系统配置/组件类
 * Spring 配置、过滤器、WebSocket 处理器或应用入口
 */

import com.google.auth.oauth2.GoogleCredentials;
import com.google.firebase.FirebaseApp;
import com.google.firebase.FirebaseOptions;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.io.ClassPathResource;
import org.springframework.core.io.Resource;

import jakarta.annotation.PostConstruct;
import java.io.FileInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;

@Configuration
public class FcmConfig {

    private static final Logger log = LoggerFactory.getLogger(FcmConfig.class);

    @Value("${fcm.service-account-file:}")
    private String serviceAccountFile;

    @PostConstruct
    public void initialize() {
        if (serviceAccountFile == null || serviceAccountFile.isBlank()) {
            log.warn("FCM service-account-file not configured — push notifications disabled");
            return;
        }
        try (InputStream stream = openServiceAccountStream()) {
            if (stream == null) {
                log.warn("FCM service-account-file not found at {} — push notifications disabled", serviceAccountFile);
                return;
            }
            FirebaseOptions options = FirebaseOptions.builder()
                    .setCredentials(GoogleCredentials.fromStream(stream))
                    .build();
            if (FirebaseApp.getApps().isEmpty()) {
                FirebaseApp.initializeApp(options);
                log.info("FirebaseApp initialized successfully");
            }
        } catch (IOException e) {
            log.error("Failed to initialize FirebaseApp: {}", e.getMessage());
        }
    }

    private InputStream openServiceAccountStream() throws IOException {
        if (serviceAccountFile.startsWith("classpath:")) {
            String classpathPath = serviceAccountFile.substring("classpath:".length());
            Resource resource = new ClassPathResource(classpathPath);
            if (resource.exists()) return resource.getInputStream();
            return null;
        }
        Path path = Path.of(serviceAccountFile);
        if (!Files.exists(path)) return null;
        return new FileInputStream(serviceAccountFile);
    }
}
