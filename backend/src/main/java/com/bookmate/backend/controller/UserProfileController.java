package com.bookmate.backend.controller;

/**
 * UserProfileController - UserProfile模块 REST API 控制器
 * 处理客户端请求，调用 Repository 层进行数据操作，返回 JSON 响应
 */

import com.bookmate.backend.entity.UserEntity;
import com.bookmate.backend.repository.UserRepository;
import com.bookmate.backend.dto.UserDto;
import com.bookmate.backend.dto.UpdateProfileRequest;
import com.bookmate.backend.dto.ApiResponse;
import com.bookmate.backend.exception.AuthException;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/users")
public class UserProfileController {

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;

    public UserProfileController(UserRepository userRepository, PasswordEncoder passwordEncoder) {
        this.userRepository = userRepository;
        this.passwordEncoder = passwordEncoder;
    }

    private Long getAuthenticatedUserId(HttpServletRequest request) {
        Long userId = (Long) request.getAttribute("authenticatedUserId");
        if (userId == null) {
            throw new AuthException("请先登录");
        }
        return userId;
    }

    @GetMapping("/{userId}")
    public ApiResponse<UserDto> getUserProfile(@PathVariable Long userId) {
        return userRepository.findById(userId)
                .map(user -> {
                    UserDto dto = new UserDto(
                            user.getId(),
                            user.getUsername(),
                            user.getAccount(),
                            user.getAvatarUrl(),
                            user.getBio(),
                            null,
                            user.getTags(),
                            user.getRole()
                    );
                    return ApiResponse.ok(dto, "获取成功");
                })
                .orElseGet(() -> ApiResponse.fail("用户不存在"));
    }

    @PutMapping("/{userId}")
    public ApiResponse<UserDto> updateUserProfile(@PathVariable Long userId,
                                                   @RequestBody UpdateProfileRequest request,
                                                   HttpServletRequest httpRequest) {
        Long authUserId = getAuthenticatedUserId(httpRequest);
        if (!authUserId.equals(userId)) {
            return ApiResponse.fail("无权修改其他用户的资料");
        }
        return userRepository.findById(userId)
                .map(user -> {
                    if (request.username() != null && !request.username().isBlank()) {
                        user.setUsername(request.username());
                    }
                    if (request.avatarUrl() != null && !request.avatarUrl().isBlank()) {
                        user.setAvatarUrl(request.avatarUrl());
                    }
                    if (request.bio() != null) {
                        user.setBio(request.bio());
                    }
                    if (request.tags() != null) {
                        user.setTags(request.tags());
                    }
                    UserEntity saved = userRepository.save(user);
                    UserDto dto = new UserDto(
                            saved.getId(),
                            saved.getUsername(),
                            saved.getAccount(),
                            saved.getAvatarUrl(),
                            saved.getBio(),
                            null,
                            saved.getTags(),
                            saved.getRole()
                    );
                    return ApiResponse.ok(dto, "更新成功");
                })
                .orElseGet(() -> ApiResponse.fail("用户不存在"));
    }
}
