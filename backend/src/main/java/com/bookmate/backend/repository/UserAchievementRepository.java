package com.bookmate.backend.repository;

/**
 * UserAchievementRepository - UserAchievement数据访问接口
 * Spring Data JPA Repository，提供数据库 CRUD 和自定义查询
 */

import com.bookmate.backend.entity.UserAchievementEntity;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;

public interface UserAchievementRepository extends JpaRepository<UserAchievementEntity, Long> {
    List<UserAchievementEntity> findByUserId(Long userId);
    boolean existsByUserIdAndAchievementId(Long userId, Long achievementId);
}
