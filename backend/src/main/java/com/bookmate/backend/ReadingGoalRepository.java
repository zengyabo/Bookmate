package com.bookmate.backend;

import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;

public interface ReadingGoalRepository extends JpaRepository<ReadingGoalEntity, Long> {
    List<ReadingGoalEntity> findByUserIdOrderByCreatedAtDesc(Long userId);
    List<ReadingGoalEntity> findByUserIdAndPeriod(Long userId, String period);
}
