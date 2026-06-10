package com.bookmate.backend.repository;

/**
 * DailyCheckinRepository - DailyCheckin数据访问接口
 * Spring Data JPA Repository，提供数据库 CRUD 和自定义查询
 */

import com.bookmate.backend.entity.DailyCheckinEntity;
import org.springframework.data.jpa.repository.JpaRepository;

import java.time.LocalDate;
import java.util.Optional;

public interface DailyCheckinRepository extends JpaRepository<DailyCheckinEntity, Long> {

    Optional<DailyCheckinEntity> findByUserIdAndCheckinDate(Long userId, LocalDate checkinDate);

    Optional<DailyCheckinEntity> findTopByUserIdOrderByCheckinDateDesc(Long userId);
}
