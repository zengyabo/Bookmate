package com.bookmate.backend.repository;

/**
 * BuddyReadRepository - BuddyRead数据访问接口
 * Spring Data JPA Repository，提供数据库 CRUD 和自定义查询
 */

import com.bookmate.backend.entity.BuddyReadEntity;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;

public interface BuddyReadRepository extends JpaRepository<BuddyReadEntity, Long> {
    List<BuddyReadEntity> findByUser1IdOrUser2IdOrderByCreatedAtDesc(Long user1Id, Long user2Id);
    List<BuddyReadEntity> findByBookIdAndStatus(Long bookId, String status);
    boolean existsByBookIdAndUser1IdAndUser2IdAndStatus(Long bookId, Long user1Id, Long user2Id, String status);
    List<BuddyReadEntity> findByUser2IdAndStatusOrderByCreatedAtDesc(Long user2Id, String status);
}
