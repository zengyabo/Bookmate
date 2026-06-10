package com.bookmate.backend.repository;

/**
 * ChallengeParticipantRepository - ChallengeParticipant数据访问接口
 * Spring Data JPA Repository，提供数据库 CRUD 和自定义查询
 */

import com.bookmate.backend.entity.ChallengeParticipantEntity;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

public interface ChallengeParticipantRepository extends JpaRepository<ChallengeParticipantEntity, Long> {
    List<ChallengeParticipantEntity> findByChallengeId(Long challengeId);
    List<ChallengeParticipantEntity> findByUserId(Long userId);
    boolean existsByChallengeIdAndUserId(Long challengeId, Long userId);
    long countByChallengeId(Long challengeId);

    @Query("SELECT p.challengeId, COUNT(p) FROM ChallengeParticipantEntity p WHERE p.challengeId IN :challengeIds GROUP BY p.challengeId")
    List<Object[]> countByChallengeIdIn(@Param("challengeIds") List<Long> challengeIds);

    @Modifying
    @Transactional
    long deleteByChallengeIdAndUserId(Long challengeId, Long userId);
}
