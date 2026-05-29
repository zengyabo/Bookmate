package com.bookmate.backend;

import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;
import java.util.Optional;

public interface BookBattleVoteRepository extends JpaRepository<BookBattleVoteEntity, Long> {
    Optional<BookBattleVoteEntity> findByBattleIdAndUserId(Long battleId, Long userId);
    List<BookBattleVoteEntity> findByBattleId(Long battleId);
    long countByBattleIdAndSide(Long battleId, String side);
}
