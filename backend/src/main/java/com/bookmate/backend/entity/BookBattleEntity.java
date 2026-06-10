package com.bookmate.backend.entity;

/**
 * BookBattleEntity - BookBattle数据实体类
 * JPA 实体，映射数据库表，定义字段和约束
 */

import jakarta.persistence.*;
import java.time.LocalDateTime;

@Entity
@Table(name = "book_battles")
public class BookBattleEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false)
    private Long bookAId;

    @Column(nullable = false)
    private Long bookBId;

    @Column(nullable = false)
    private int votesA;

    @Column(nullable = false)
    private int votesB;

    @Column(nullable = false)
    private LocalDateTime startTime;

    @Column(nullable = false)
    private LocalDateTime endTime;

    @Column(nullable = false)
    private boolean active = true;

    @Column(length = 512)
    private String title; // e.g., "最佳科幻小说对决"

    public BookBattleEntity() {}

    public BookBattleEntity(Long bookAId, Long bookBId, String title, LocalDateTime endTime) {
        this.bookAId = bookAId;
        this.bookBId = bookBId;
        this.title = title;
        this.votesA = 0;
        this.votesB = 0;
        this.startTime = LocalDateTime.now();
        this.endTime = endTime != null ? endTime : LocalDateTime.now().plusDays(7);
    }

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
    public Long getBookAId() { return bookAId; }
    public void setBookAId(Long bookAId) { this.bookAId = bookAId; }
    public Long getBookBId() { return bookBId; }
    public void setBookBId(Long bookBId) { this.bookBId = bookBId; }
    public int getVotesA() { return votesA; }
    public void setVotesA(int votesA) { this.votesA = votesA; }
    public int getVotesB() { return votesB; }
    public void setVotesB(int votesB) { this.votesB = votesB; }
    public LocalDateTime getStartTime() { return startTime; }
    public void setStartTime(LocalDateTime startTime) { this.startTime = startTime; }
    public LocalDateTime getEndTime() { return endTime; }
    public void setEndTime(LocalDateTime endTime) { this.endTime = endTime; }
    public boolean isActive() { return active; }
    public void setActive(boolean active) { this.active = active; }
    public String getTitle() { return title; }
    public void setTitle(String title) { this.title = title; }
}
