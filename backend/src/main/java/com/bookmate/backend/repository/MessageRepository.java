package com.bookmate.backend.repository;

/**
 * MessageRepository - Message数据访问接口
 * Spring Data JPA Repository，提供数据库 CRUD 和自定义查询
 */

import com.bookmate.backend.entity.MessageEntity;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import java.util.List;

public interface MessageRepository extends JpaRepository<MessageEntity, Long> {

    @Query("SELECT m FROM MessageEntity m WHERE " +
           "(m.senderId = :user1 AND m.receiverId = :user2) OR " +
           "(m.senderId = :user2 AND m.receiverId = :user1) " +
           "ORDER BY m.sentAt ASC")
    List<MessageEntity> findConversation(@Param("user1") Long user1, @Param("user2") Long user2);

    @Query("SELECT DISTINCT CASE WHEN m.senderId = :userId THEN m.receiverId ELSE m.senderId END " +
           "FROM MessageEntity m WHERE m.senderId = :userId OR m.receiverId = :userId")
    List<Long> findConversationPartnerIds(@Param("userId") Long userId);

    @Query("SELECT m FROM MessageEntity m WHERE m.receiverId = :userId AND m.read = false " +
           "ORDER BY m.sentAt DESC")
    List<MessageEntity> findUnreadMessages(@Param("userId") Long userId);

    @Query("SELECT COUNT(m) FROM MessageEntity m WHERE m.receiverId = :userId AND m.read = false")
    long countUnread(@Param("userId") Long userId);
}
