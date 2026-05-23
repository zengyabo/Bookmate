package com.bookmate.backend;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;

import java.util.List;
import java.util.Optional;

public interface AiChatHistoryRepository extends JpaRepository<AiChatHistoryEntity, Long> {
    List<AiChatHistoryEntity> findByUserIdOrderByUpdatedAtDesc(Long userId);
    Optional<AiChatHistoryEntity> findByUserIdAndSessionId(Long userId, String sessionId);
    @Modifying
    void deleteByUserIdAndSessionId(Long userId, String sessionId);
    int countByUserId(Long userId);
}
