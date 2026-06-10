package com.bookmate.backend.repository;

/**
 * GroupPostRepository - GroupPost数据访问接口
 * Spring Data JPA Repository，提供数据库 CRUD 和自定义查询
 */

import com.bookmate.backend.entity.GroupPostEntity;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;

public interface GroupPostRepository extends JpaRepository<GroupPostEntity, Long> {
    List<GroupPostEntity> findByGroupIdOrderByCreatedAtDesc(Long groupId);
    long countByGroupId(Long groupId);
}
