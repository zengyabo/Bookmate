package com.bookmate.backend.repository;

/**
 * ContentAuditLogRepository - ContentAuditLog数据访问接口
 * Spring Data JPA Repository，提供数据库 CRUD 和自定义查询
 */

import com.bookmate.backend.entity.ContentAuditLogEntity;
import org.springframework.data.jpa.repository.JpaRepository;

public interface ContentAuditLogRepository extends JpaRepository<ContentAuditLogEntity, Long> {
}
