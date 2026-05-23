package com.bookmate.backend;

import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface ReportRepository extends JpaRepository<ReportEntity, Long> {
    boolean existsByReporterUserIdAndTargetTypeAndTargetId(Long reporterUserId, String targetType, Long targetId);
    List<ReportEntity> findByStatus(String status, Sort sort);
    long countByStatus(String status);
}
