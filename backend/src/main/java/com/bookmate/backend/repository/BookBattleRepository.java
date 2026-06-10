package com.bookmate.backend.repository;

/**
 * BookBattleRepository - BookBattle数据访问接口
 * Spring Data JPA Repository，提供数据库 CRUD 和自定义查询
 */

import com.bookmate.backend.entity.BookBattleEntity;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import java.time.LocalDateTime;
import java.util.List;

public interface BookBattleRepository extends JpaRepository<BookBattleEntity, Long> {

    List<BookBattleEntity> findByActiveTrueOrderByStartTimeDesc();

    @Query("SELECT b FROM BookBattleEntity b WHERE b.active = true AND b.endTime > :now ORDER BY b.startTime DESC")
    List<BookBattleEntity> findCurrentBattlesSince(@Param("now") LocalDateTime now);

    default List<BookBattleEntity> findCurrentBattles() {
        return findCurrentBattlesSince(LocalDateTime.now());
    }

    @Query("SELECT b FROM BookBattleEntity b WHERE b.active = false OR b.endTime <= :now ORDER BY b.endTime DESC")
    List<BookBattleEntity> findFinishedBattlesSince(@Param("now") LocalDateTime now);

    default List<BookBattleEntity> findFinishedBattles() {
        return findFinishedBattlesSince(LocalDateTime.now());
    }
}
