package com.bookmate.backend.repository;

/**
 * FavoriteItemRepository - FavoriteItem数据访问接口
 * Spring Data JPA Repository，提供数据库 CRUD 和自定义查询
 */

import com.bookmate.backend.entity.FavoriteItemEntity;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Optional;

public interface FavoriteItemRepository extends JpaRepository<FavoriteItemEntity, Long> {
    List<FavoriteItemEntity> findByUserIdOrderByIdDesc(Long userId);

    Optional<FavoriteItemEntity> findByUserIdAndSourceId(Long userId, Long sourceId);

    @Modifying
    @Transactional
    void deleteByUserIdAndSourceId(Long userId, Long sourceId);

    default List<FavoriteItemEntity> findAllNewestFirst() {
        return findAll(Sort.by(Sort.Direction.DESC, "id"));
    }
}
