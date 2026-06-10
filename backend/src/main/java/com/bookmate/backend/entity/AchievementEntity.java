package com.bookmate.backend.entity;

/**
 * AchievementEntity - Achievement数据实体类
 * JPA 实体，映射数据库表，定义字段和约束
 */

import jakarta.persistence.*;

@Entity
@Table(name = "achievements")
public class AchievementEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.AUTO)
    private Long id;

    @Column(nullable = false, length = 64)
    private String name;

    @Column(columnDefinition = "TEXT")
    private String description;

    @Column(length = 512)
    private String iconUrl;

    @Column(length = 32)
    private String category;

    @Column(nullable = false)
    private int thresholdValue;

    @Column(length = 32)
    private String thresholdUnit;

    public AchievementEntity() {}

    public AchievementEntity(String name, String description, String iconUrl, String category, int thresholdValue, String thresholdUnit) {
        this.name = name;
        this.description = description;
        this.iconUrl = iconUrl;
        this.category = category;
        this.thresholdValue = thresholdValue;
        this.thresholdUnit = thresholdUnit;
    }

    public Long getId() { return id; }
    public String getName() { return name; }
    public void setName(String name) { this.name = name; }
    public String getDescription() { return description; }
    public void setDescription(String description) { this.description = description; }
    public String getIconUrl() { return iconUrl; }
    public void setIconUrl(String iconUrl) { this.iconUrl = iconUrl; }
    public String getCategory() { return category; }
    public void setCategory(String category) { this.category = category; }
    public int getThresholdValue() { return thresholdValue; }
    public void setThresholdValue(int thresholdValue) { this.thresholdValue = thresholdValue; }
    public String getThresholdUnit() { return thresholdUnit; }
    public void setThresholdUnit(String thresholdUnit) { this.thresholdUnit = thresholdUnit; }
}
