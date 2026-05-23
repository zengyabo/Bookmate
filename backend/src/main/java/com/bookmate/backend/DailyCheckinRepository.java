package com.bookmate.backend;

import org.springframework.data.jpa.repository.JpaRepository;

import java.time.LocalDate;
import java.util.Optional;

public interface DailyCheckinRepository extends JpaRepository<DailyCheckinEntity, Long> {

    Optional<DailyCheckinEntity> findByUserIdAndCheckinDate(Long userId, LocalDate checkinDate);

    Optional<DailyCheckinEntity> findTopByUserIdOrderByCheckinDateDesc(Long userId);
}
