package com.bookmate.backend.repository;

/**
 * FollowRepository - Follow数据访问接口
 * Spring Data JPA Repository，提供数据库 CRUD 和自定义查询
 */

import com.bookmate.backend.entity.FollowEntity;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;

public interface FollowRepository extends JpaRepository<FollowEntity, Long> {
    boolean existsByFollowerIdAndFollowingId(Long followerId, Long followingId);
    @Modifying
    void deleteByFollowerIdAndFollowingId(Long followerId, Long followingId);
    long countByFollowerId(Long followerId);
    long countByFollowingId(Long followingId);

    @Query("SELECT f.followingId FROM FollowEntity f WHERE f.followerId = :userId")
    List<Long> findFollowingIdsByUserId(@Param("userId") Long userId);

    @Query("SELECT f.followerId FROM FollowEntity f WHERE f.followingId = :userId")
    List<Long> findFollowerIdsByUserId(@Param("userId") Long userId);
}
