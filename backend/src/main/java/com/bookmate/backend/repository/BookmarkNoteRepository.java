package com.bookmate.backend.repository;

/**
 * BookmarkNoteRepository - BookmarkNote数据访问接口
 * Spring Data JPA Repository，提供数据库 CRUD 和自定义查询
 */

import com.bookmate.backend.entity.BookmarkNoteEntity;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface BookmarkNoteRepository extends JpaRepository<BookmarkNoteEntity, Long> {
    List<BookmarkNoteEntity> findByUserId(Long userId);
    List<BookmarkNoteEntity> findByUserIdAndBookId(Long userId, Long bookId);
}
