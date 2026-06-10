package com.bookmate.backend.repository;

/**
 * ReadingChallengeRepository - ReadingChallenge数据访问接口
 * Spring Data JPA Repository，提供数据库 CRUD 和自定义查询
 */

import com.bookmate.backend.entity.ReadingChallengeEntity;
import org.springframework.data.jpa.repository.JpaRepository;

public interface ReadingChallengeRepository extends JpaRepository<ReadingChallengeEntity, Long> {}
