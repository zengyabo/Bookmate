package com.bookmate.backend;

import org.springframework.data.jpa.repository.JpaRepository;
import java.time.LocalDate;
import java.util.List;

public interface ReadingSessionRepository extends JpaRepository<ReadingSessionEntity, Long> {
    List<ReadingSessionEntity> findByUserIdOrderByDateDesc(Long userId);
    List<ReadingSessionEntity> findByUserIdAndDateBetweenOrderByDateDesc(Long userId, LocalDate startDate, LocalDate endDate);
    List<ReadingSessionEntity> findByUserIdAndDate(Long userId, LocalDate date);
    boolean existsByUserIdAndDate(Long userId, LocalDate date);
}
