package com.bookmate.backend.entity;

/**
 * DailyCheckinEntity - DailyCheckin数据实体类
 * JPA 实体，映射数据库表，定义字段和约束
 */

import jakarta.persistence.*;
import java.time.LocalDate;

@Entity
@Table(name = "daily_checkins", uniqueConstraints = {
        @UniqueConstraint(name = "uk_checkin_user_date", columnNames = {"user_id", "checkin_date"})
})
public class DailyCheckinEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "user_id", nullable = false)
    private Long userId;

    @Column(name = "checkin_date", nullable = false)
    private LocalDate checkinDate;

    @Column(nullable = false)
    private int streak;

    public DailyCheckinEntity() {}

    public DailyCheckinEntity(Long userId, LocalDate checkinDate, int streak) {
        this.userId = userId;
        this.checkinDate = checkinDate;
        this.streak = streak;
    }

    public Long getId() { return id; }
    public Long getUserId() { return userId; }
    public LocalDate getCheckinDate() { return checkinDate; }
    public int getStreak() { return streak; }
    public void setStreak(int streak) { this.streak = streak; }
}
