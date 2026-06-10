package com.bookmate.backend.entity;

/**
 * ReadingChallengeEntity - ReadingChallenge数据实体类
 * JPA 实体，映射数据库表，定义字段和约束
 */

import jakarta.persistence.*;

@Entity
@Table(name = "reading_challenges")
public class ReadingChallengeEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.AUTO)
    private Long id;

    @Column(nullable = false, length = 100)
    private String title;

    @Column(columnDefinition = "TEXT")
    private String description;

    @Column(nullable = false)
    private int targetBooks;

    @Column(length = 32)
    private String startDate;

    @Column(length = 32)
    private String endDate;

    @Column(length = 32)
    private String category;

    @Column(name = "challenge_type", nullable = false, length = 32)
    private String challengeType = "book_count";

    private Long creatorId;

    @Column(columnDefinition = "TEXT")
    private String participantIds;

    public ReadingChallengeEntity() {}

    public ReadingChallengeEntity(String title, String description, int targetBooks, String startDate, String endDate, String category) {
        this.title = title;
        this.description = description;
        this.targetBooks = targetBooks;
        this.startDate = startDate;
        this.endDate = endDate;
        this.category = category;
    }

    public Long getId() { return id; }
    public String getTitle() { return title; }
    public void setTitle(String title) { this.title = title; }
    public String getDescription() { return description; }
    public void setDescription(String description) { this.description = description; }
    public int getTargetBooks() { return targetBooks; }
    public void setTargetBooks(int targetBooks) { this.targetBooks = targetBooks; }
    public String getStartDate() { return startDate; }
    public void setStartDate(String startDate) { this.startDate = startDate; }
    public String getEndDate() { return endDate; }
    public void setEndDate(String endDate) { this.endDate = endDate; }
    public String getCategory() { return category; }
    public void setCategory(String category) { this.category = category; }
    public String getChallengeType() { return challengeType; }
    public void setChallengeType(String challengeType) { this.challengeType = challengeType; }
    public Long getCreatorId() { return creatorId; }
    public void setCreatorId(Long creatorId) { this.creatorId = creatorId; }
    public String getParticipantIds() { return participantIds; }
    public void setParticipantIds(String participantIds) { this.participantIds = participantIds; }
}
