package com.bookmate.backend.repository;

/**
 * ReadingSessionRepository - ReadingSession数据访问接口
 * Spring Data JPA Repository，提供数据库 CRUD 和自定义查询
 */

import com.bookmate.backend.entity.ReadingSessionEntity;
import org.springframework.data.jpa.repository.JpaRepository;
import java.time.LocalDate;
import java.util.List;

public interface ReadingSessionRepository extends JpaRepository<ReadingSessionEntity, Long> {
    List<ReadingSessionEntity> findByUserIdOrderByDateDesc(Long userId);
    List<ReadingSessionEntity> findByUserIdAndDateBetweenOrderByDateDesc(Long userId, LocalDate startDate, LocalDate endDate);
    List<ReadingSessionEntity> findByUserIdAndDate(Long userId, LocalDate date);
    boolean existsByUserIdAndDate(Long userId, LocalDate date);
}
