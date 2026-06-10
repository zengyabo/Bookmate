package com.bookmate.backend.repository;

/**
 * GroupPostCommentRepository - GroupPostComment数据访问接口
 * Spring Data JPA Repository，提供数据库 CRUD 和自定义查询
 */

import com.bookmate.backend.entity.GroupPostCommentEntity;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;

public interface GroupPostCommentRepository extends JpaRepository<GroupPostCommentEntity, Long> {
    List<GroupPostCommentEntity> findByPostIdOrderByCreatedAtAsc(Long postId);
    int countByPostId(Long postId);
    void deleteByPostId(Long postId);
}
