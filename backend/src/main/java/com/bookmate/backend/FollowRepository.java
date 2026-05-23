package com.bookmate.backend;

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
