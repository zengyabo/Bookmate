package com.bookmate.backend.repository;

/**
 * BookGroupMemberRepository - BookGroupMember数据访问接口
 * Spring Data JPA Repository，提供数据库 CRUD 和自定义查询
 */

import com.bookmate.backend.entity.BookGroupMemberEntity;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

public interface BookGroupMemberRepository extends JpaRepository<BookGroupMemberEntity, Long> {
    List<BookGroupMemberEntity> findByGroupId(Long groupId);
    List<BookGroupMemberEntity> findByUserId(Long userId);
    boolean existsByGroupIdAndUserId(Long groupId, Long userId);
    long countByGroupId(Long groupId);

    @Query("SELECT m.groupId, COUNT(m) FROM BookGroupMemberEntity m WHERE m.groupId IN :groupIds GROUP BY m.groupId")
    List<Object[]> countByGroupIdIn(@Param("groupIds") List<Long> groupIds);

    @Modifying
    @Transactional
    long deleteByGroupIdAndUserId(Long groupId, Long userId);
}
