package com.bookmate.backend.repository;

/**
 * ReportRepository - Report数据访问接口
 * Spring Data JPA Repository，提供数据库 CRUD 和自定义查询
 */

import com.bookmate.backend.entity.ReportEntity;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface ReportRepository extends JpaRepository<ReportEntity, Long> {
    boolean existsByReporterUserIdAndTargetTypeAndTargetId(Long reporterUserId, String targetType, Long targetId);
    List<ReportEntity> findByStatus(String status, Sort sort);
    long countByStatus(String status);
}
