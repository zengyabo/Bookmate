package com.bookmate.backend.repository;

/**
 * BookBattleVoteRepository - BookBattleVote数据访问接口
 * Spring Data JPA Repository，提供数据库 CRUD 和自定义查询
 */

import com.bookmate.backend.entity.BookBattleVoteEntity;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;
import java.util.Optional;

public interface BookBattleVoteRepository extends JpaRepository<BookBattleVoteEntity, Long> {
    Optional<BookBattleVoteEntity> findByBattleIdAndUserId(Long battleId, Long userId);
    List<BookBattleVoteEntity> findByBattleId(Long battleId);
    long countByBattleIdAndSide(Long battleId, String side);
}
