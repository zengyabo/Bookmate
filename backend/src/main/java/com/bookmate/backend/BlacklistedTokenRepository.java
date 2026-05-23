package com.bookmate.backend;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;

public interface BlacklistedTokenRepository extends JpaRepository<BlacklistedTokenEntity, Long> {

    boolean existsByTokenHash(String tokenHash);

    @Modifying
    @Transactional
    @Query("DELETE FROM BlacklistedTokenEntity b WHERE b.expiresAt < :now")
    int deleteByExpiresAtBefore(Instant now);
}
