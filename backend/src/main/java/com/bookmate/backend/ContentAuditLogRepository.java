package com.bookmate.backend;

import org.springframework.data.jpa.repository.JpaRepository;

public interface ContentAuditLogRepository extends JpaRepository<ContentAuditLogEntity, Long> {
}
