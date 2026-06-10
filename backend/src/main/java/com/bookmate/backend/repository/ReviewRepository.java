package com.bookmate.backend.repository;

/**
 * ReviewRepository - Review数据访问接口
 * Spring Data JPA Repository，提供数据库 CRUD 和自定义查询
 */

import com.bookmate.backend.entity.ReviewEntity;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import java.util.List;

public interface ReviewRepository extends JpaRepository<ReviewEntity, Long> {
    List<ReviewEntity> findByBookIdOrderByCreatedAtDesc(Long bookId);
    List<ReviewEntity> findByUserIdOrderByCreatedAtDesc(Long userId);
    boolean existsByUserIdAndBookId(Long userId, Long bookId);
    int countByBookId(Long bookId);
    int countByUserId(Long userId);

    @Query("SELECT COALESCE(AVG(r.rating), 0) FROM ReviewEntity r WHERE r.bookId = :bookId")
    double averageRatingByBookId(Long bookId);

    @Query("SELECT r.rating, COUNT(r) FROM ReviewEntity r WHERE r.bookId = :bookId GROUP BY r.rating ORDER BY r.rating DESC")
    List<Object[]> ratingDistributionByBookId(Long bookId);
}
