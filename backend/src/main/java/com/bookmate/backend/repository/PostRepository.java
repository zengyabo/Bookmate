package com.bookmate.backend.repository;

/**
 * PostRepository - Post数据访问接口
 * Spring Data JPA Repository，提供数据库 CRUD 和自定义查询
 */

import com.bookmate.backend.entity.PostEntity;
import jakarta.transaction.Transactional;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;

import java.util.List;

public interface PostRepository extends JpaRepository<PostEntity, Long> {
    default List<PostEntity> findAllNewestFirst() {
        return findAll(Sort.by(Sort.Direction.DESC, "id"));
    }

    Page<PostEntity> findAllByOrderByIdDesc(Pageable pageable);
    Page<PostEntity> findAllByOrderByLikesDesc(Pageable pageable);
    Page<PostEntity> findAllByOrderByCreatedAtDesc(Pageable pageable);
    Page<PostEntity> findByUserIdInOrderByIdDesc(List<Long> userIds, Pageable pageable);

    List<PostEntity> findByUserIdOrderByCreatedAtDesc(Long userId);

    long countByUserId(Long userId);

    @org.springframework.data.jpa.repository.Query(
        "SELECT p FROM PostEntity p WHERE LOWER(p.content) LIKE LOWER(:keyword) ORDER BY p.createdAt DESC")
    org.springframework.data.domain.Page<PostEntity> findByContentLikeIgnoreCaseOrderByCreatedAtDesc(
        String keyword, Pageable pageable);

    @Modifying
    @Transactional
    @Query("UPDATE PostEntity p SET p.likes = p.likes + 1 WHERE p.id = :id")
    void incrementLikes(Long id);

    @Modifying
    @Transactional
    @Query("UPDATE PostEntity p SET p.likes = p.likes - 1 WHERE p.id = :id AND p.likes > 0")
    void decrementLikes(Long id);

    @Modifying
    @Transactional
    @Query("UPDATE PostEntity p SET p.comments = p.comments + 1 WHERE p.id = :id")
    void incrementComments(Long id);

    @Modifying
    @Transactional
    @Query("UPDATE PostEntity p SET p.comments = p.comments - :count WHERE p.id = :id AND p.comments >= :count")
    void decrementComments(Long id, int count);
}
