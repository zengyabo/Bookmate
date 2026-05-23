package com.bookmate.backend;

import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;

public interface GroupPostRepository extends JpaRepository<GroupPostEntity, Long> {
    List<GroupPostEntity> findByGroupIdOrderByCreatedAtDesc(Long groupId);
    long countByGroupId(Long groupId);
}
