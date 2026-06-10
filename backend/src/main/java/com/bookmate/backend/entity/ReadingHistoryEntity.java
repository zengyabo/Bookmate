package com.bookmate.backend.entity;

/**
 * ReadingHistoryEntity - ReadingHistory数据实体类
 * JPA 实体，映射数据库表，定义字段和约束
 */

import jakarta.persistence.*;

@Entity
@Table(name = "reading_history_items")
public class ReadingHistoryEntity {
    @Id
    @GeneratedValue(strategy = GenerationType.AUTO)
    private Long id;

    @Column(nullable = false)
    private Long userId;

    @Column(nullable = false)
    private String title;

    @Column(nullable = false)
    private String progress;

    public Long getId() { return id; }
    public Long getUserId() { return userId; }
    public void setUserId(Long userId) { this.userId = userId; }
    public String getTitle() { return title; }
    public void setTitle(String title) { this.title = title; }
    public String getProgress() { return progress; }
    public void setProgress(String progress) { this.progress = progress; }
}
