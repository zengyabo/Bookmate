package com.bookmate.backend;

import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;

public interface BuddyReadRepository extends JpaRepository<BuddyReadEntity, Long> {
    List<BuddyReadEntity> findByUser1IdOrUser2IdOrderByCreatedAtDesc(Long user1Id, Long user2Id);
    List<BuddyReadEntity> findByBookIdAndStatus(Long bookId, String status);
    boolean existsByBookIdAndUser1IdAndUser2IdAndStatus(Long bookId, Long user1Id, Long user2Id, String status);
    List<BuddyReadEntity> findByUser2IdAndStatusOrderByCreatedAtDesc(Long user2Id, String status);
}
