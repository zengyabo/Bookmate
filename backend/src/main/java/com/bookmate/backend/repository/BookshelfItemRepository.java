package com.bookmate.backend.repository;

/**
 * BookshelfItemRepository - BookshelfItem数据访问接口
 * Spring Data JPA Repository，提供数据库 CRUD 和自定义查询
 */

import com.bookmate.backend.entity.BookshelfItemEntity;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Optional;

public interface BookshelfItemRepository extends JpaRepository<BookshelfItemEntity, Long> {
    List<BookshelfItemEntity> findByUserId(Long userId);
    Optional<BookshelfItemEntity> findByUserIdAndBookId(Long userId, Long bookId);
    boolean existsByUserIdAndBookId(Long userId, Long bookId);
    long countByUserId(Long userId);
    long countByBookId(Long bookId);

    @Query("SELECT b.bookId, COUNT(b) FROM BookshelfItemEntity b WHERE b.bookId IN :bookIds GROUP BY b.bookId")
    List<Object[]> countByBookIdIn(@Param("bookIds") List<Long> bookIds);

    @Modifying
    @Transactional
    @Query("DELETE FROM BookshelfItemEntity b WHERE b.userId = :userId AND b.bookId = :bookId")
    long deleteByUserIdAndBookId(@Param("userId") Long userId, @Param("bookId") Long bookId);
}
