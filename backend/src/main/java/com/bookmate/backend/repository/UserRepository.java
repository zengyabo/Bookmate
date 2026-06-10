package com.bookmate.backend.repository;

/**
 * UserRepository - User数据访问接口
 * Spring Data JPA Repository，提供数据库 CRUD 和自定义查询
 */

import com.bookmate.backend.entity.UserEntity;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

import java.util.Optional;

public interface UserRepository extends JpaRepository<UserEntity, Long> {
    Optional<UserEntity> findByAccount(String account);
    Optional<UserEntity> findByUsername(String username);
    boolean existsByAccount(String account);

    @Query("SELECT u FROM UserEntity u WHERE LOWER(u.username) LIKE LOWER(:keyword) OR u.account LIKE :keyword ORDER BY u.id DESC")
    Page<UserEntity> findByUsernameLikeIgnoreCaseOrAccountLike(String keyword, Pageable pageable);
}
