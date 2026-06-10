package com.bookmate.backend.repository;

/**
 * ReadingHistoryRepository - ReadingHistory数据访问接口
 * Spring Data JPA Repository，提供数据库 CRUD 和自定义查询
 */

import com.bookmate.backend.entity.ReadingHistoryEntity;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface ReadingHistoryRepository extends JpaRepository<ReadingHistoryEntity, Long> {
    List<ReadingHistoryEntity> findByUserIdOrderByIdDesc(Long userId);

    default List<ReadingHistoryEntity> findAllNewestFirst() {
        return findAll(Sort.by(Sort.Direction.DESC, "id"));
    }
}
