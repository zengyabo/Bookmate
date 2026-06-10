package com.bookmate.backend.entity;

/**
 * ContentAuditLogEntity - ContentAuditLog数据实体类
 * JPA 实体，映射数据库表，定义字段和约束
 */

import jakarta.persistence.*;
import java.time.LocalDateTime;

@Entity
@Table(name = "content_audit_logs")
public class ContentAuditLogEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "user_id", nullable = false)
    private Long userId;

    @Column(name = "content_type", nullable = false, length = 32)
    private String contentType;

    @Column(name = "target_id")
    private Long targetId;

    @Column(nullable = false, columnDefinition = "TEXT")
    private String originalText;

    @Column(columnDefinition = "TEXT")
    private String filteredText;

    @Column(nullable = false, length = 64)
    private String flagReason;

    @Column(nullable = false, length = 16)
    private String action;

    @Column(name = "created_at", nullable = false)
    private LocalDateTime createdAt;

    public ContentAuditLogEntity() {}

    public ContentAuditLogEntity(Long userId, String contentType, Long targetId,
                                  String originalText, String filteredText,
                                  String flagReason, String action) {
        this.userId = userId;
        this.contentType = contentType;
        this.targetId = targetId;
        this.originalText = originalText;
        this.filteredText = filteredText;
        this.flagReason = flagReason;
        this.action = action;
    }

    @PrePersist
    private void onCreate() {
        this.createdAt = LocalDateTime.now();
    }

    public Long getId() { return id; }
    public Long getUserId() { return userId; }
    public String getContentType() { return contentType; }
    public Long getTargetId() { return targetId; }
    public String getOriginalText() { return originalText; }
    public String getFilteredText() { return filteredText; }
    public String getFlagReason() { return flagReason; }
    public String getAction() { return action; }
    public LocalDateTime getCreatedAt() { return createdAt; }
}
