package com.bookmate.backend;

import com.google.auth.oauth2.GoogleCredentials;
import com.google.firebase.FirebaseApp;
import com.google.firebase.FirebaseOptions;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Configuration;

import jakarta.annotation.PostConstruct;
import java.io.FileInputStream;
import java.io.IOException;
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
        Path path = Path.of(serviceAccountFile);
        if (!Files.exists(path)) {
            log.warn("FCM service-account-file not found at {} — push notifications disabled", serviceAccountFile);
            return;
        }
        try (FileInputStream stream = new FileInputStream(serviceAccountFile)) {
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
}
