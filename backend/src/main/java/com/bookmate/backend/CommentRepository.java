package com.bookmate.backend;

import jakarta.transaction.Transactional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import java.util.List;
import java.util.Optional;

public interface CommentRepository extends JpaRepository<CommentEntity, Long> {
    List<CommentEntity> findByPostIdOrderByCreatedAtAsc(Long postId);
    List<CommentEntity> findByPostIdAndParentIdOrderByCreatedAtAsc(Long postId, Long parentId);
    List<CommentEntity> findByPostIdAndParentIdIsNullOrderByCreatedAtAsc(Long postId);
    Optional<CommentEntity> findByIdAndPostId(Long id, Long postId);
    long countByPostId(Long postId);

    @Query("SELECT c.postId, COUNT(c) FROM CommentEntity c WHERE c.postId IN :postIds GROUP BY c.postId")
    List<Object[]> countByPostIdIn(List<Long> postIds);

    @Modifying
    @Transactional
    @Query("UPDATE CommentEntity c SET c.likes = c.likes + 1 WHERE c.id = :id")
    void incrementLikes(Long id);

    @Modifying
    @Transactional
    @Query("UPDATE CommentEntity c SET c.likes = c.likes - 1 WHERE c.id = :id AND c.likes > 0")
    void decrementLikes(Long id);

    @Modifying
    @Transactional
    @Query("DELETE FROM CommentEntity c WHERE c.postId = :postId")
    void deleteByPostId(Long postId);
}
