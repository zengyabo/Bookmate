package com.bookmate.backend;

import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;

public interface GroupPostCommentRepository extends JpaRepository<GroupPostCommentEntity, Long> {
    List<GroupPostCommentEntity> findByPostIdOrderByCreatedAtAsc(Long postId);
    int countByPostId(Long postId);
    void deleteByPostId(Long postId);
}
