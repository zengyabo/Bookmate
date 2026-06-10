package com.bookmate.backend.entity;

/**
 * ReadingSessionEntity - ReadingSession数据实体类
 * JPA 实体，映射数据库表，定义字段和约束
 */

import jakarta.persistence.*;
import java.time.LocalDate;
import java.time.LocalDateTime;

@Entity
@Table(name = "reading_sessions")
public class ReadingSessionEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.AUTO)
    private Long id;

    @Column(nullable = false)
    private Long userId;

    @Column(nullable = false)
    private Long bookId;

    @Column(nullable = false)
    private LocalDate date;

    @Column(nullable = false)
    private int minutes;

    @Column(nullable = false)
    private int pagesRead;

    @Column(length = 16)
    private String timePeriod;

    @Column(nullable = false)
    private LocalDateTime createdAt;

    @PrePersist
    protected void onCreate() {
        if (this.createdAt == null) {
            this.createdAt = LocalDateTime.now();
        }
    }

    public ReadingSessionEntity() {}

    public ReadingSessionEntity(Long userId, Long bookId, LocalDate date, int minutes, int pagesRead) {
        this.userId = userId;
        this.bookId = bookId;
        this.date = date;
        this.minutes = minutes;
        this.pagesRead = pagesRead;
        this.timePeriod = "evening";
        this.createdAt = LocalDateTime.now();
    }

    public ReadingSessionEntity(Long userId, Long bookId, LocalDate date, int minutes, int pagesRead, String timePeriod) {
        this.userId = userId;
        this.bookId = bookId;
        this.date = date;
        this.minutes = minutes;
        this.pagesRead = pagesRead;
        this.timePeriod = timePeriod;
        this.createdAt = LocalDateTime.now();
    }

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
    public Long getUserId() { return userId; }
    public void setUserId(Long userId) { this.userId = userId; }
    public Long getBookId() { return bookId; }
    public void setBookId(Long bookId) { this.bookId = bookId; }
    public LocalDate getDate() { return date; }
    public void setDate(LocalDate date) { this.date = date; }
    public int getMinutes() { return minutes; }
    public void setMinutes(int minutes) { this.minutes = minutes; }
    public int getPagesRead() { return pagesRead; }
    public void setPagesRead(int pagesRead) { this.pagesRead = pagesRead; }
    public String getTimePeriod() { return timePeriod; }
    public void setTimePeriod(String timePeriod) { this.timePeriod = timePeriod; }
    public LocalDateTime getCreatedAt() { return createdAt; }
    public void setCreatedAt(LocalDateTime createdAt) { this.createdAt = createdAt; }
}
