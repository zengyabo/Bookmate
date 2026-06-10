package com.bookmate.backend.repository;

/**
 * ReadingGoalRepository - ReadingGoal数据访问接口
 * Spring Data JPA Repository，提供数据库 CRUD 和自定义查询
 */

import com.bookmate.backend.entity.ReadingGoalEntity;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;

public interface ReadingGoalRepository extends JpaRepository<ReadingGoalEntity, Long> {
    List<ReadingGoalEntity> findByUserIdOrderByCreatedAtDesc(Long userId);
    List<ReadingGoalEntity> findByUserIdAndPeriod(Long userId, String period);
}
