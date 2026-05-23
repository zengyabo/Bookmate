package com.bookmate.backend;

import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface ReadingHistoryRepository extends JpaRepository<ReadingHistoryEntity, Long> {
    List<ReadingHistoryEntity> findByUserIdOrderByIdDesc(Long userId);

    default List<ReadingHistoryEntity> findAllNewestFirst() {
        return findAll(Sort.by(Sort.Direction.DESC, "id"));
    }
}
