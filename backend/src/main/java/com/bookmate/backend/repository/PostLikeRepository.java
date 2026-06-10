package com.bookmate.backend.repository;

/**
 * PostLikeRepository - PostLike数据访问接口
 * Spring Data JPA Repository，提供数据库 CRUD 和自定义查询
 */

import com.bookmate.backend.entity.PostLikeEntity;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.transaction.annotation.Transactional;

public interface PostLikeRepository extends JpaRepository<PostLikeEntity, Long> {
    boolean existsByUserIdAndPostId(Long userId, Long postId);
    @Modifying
    @Transactional
    void deleteByUserIdAndPostId(Long userId, Long postId);
}
