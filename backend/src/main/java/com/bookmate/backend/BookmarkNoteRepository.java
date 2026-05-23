package com.bookmate.backend;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface BookmarkNoteRepository extends JpaRepository<BookmarkNoteEntity, Long> {
    List<BookmarkNoteEntity> findByUserId(Long userId);
    List<BookmarkNoteEntity> findByUserIdAndBookId(Long userId, Long bookId);
}
