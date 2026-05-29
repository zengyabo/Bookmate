package com.bookmate.backend;

import jakarta.persistence.*;
import java.time.LocalDateTime;

@Entity
@Table(name = "book_battle_votes", uniqueConstraints = {
    @UniqueConstraint(columnNames = {"battleId", "userId"})
})
public class BookBattleVoteEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false)
    private Long battleId;

    @Column(nullable = false)
    private Long userId;

    @Column(nullable = false)
    private String side; // "A" or "B"

    @Column(nullable = false)
    private LocalDateTime votedAt;

    public BookBattleVoteEntity() {}

    public BookBattleVoteEntity(Long battleId, Long userId, String side) {
        this.battleId = battleId;
        this.userId = userId;
        this.side = side;
        this.votedAt = LocalDateTime.now();
    }

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
    public Long getBattleId() { return battleId; }
    public void setBattleId(Long battleId) { this.battleId = battleId; }
    public Long getUserId() { return userId; }
    public void setUserId(Long userId) { this.userId = userId; }
    public String getSide() { return side; }
    public void setSide(String side) { this.side = side; }
    public LocalDateTime getVotedAt() { return votedAt; }
    public void setVotedAt(LocalDateTime votedAt) { this.votedAt = votedAt; }
}
