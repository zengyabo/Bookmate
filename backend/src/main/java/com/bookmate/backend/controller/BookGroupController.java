package com.bookmate.backend.controller;

/**
 * BookGroupController - BookGroup模块 REST API 控制器
 * 处理客户端请求，调用 Repository 层进行数据操作，返回 JSON 响应
 */

import com.bookmate.backend.entity.UserEntity;
import com.bookmate.backend.entity.BookGroupEntity;
import com.bookmate.backend.entity.BookGroupMemberEntity;
import com.bookmate.backend.entity.GroupPostEntity;
import com.bookmate.backend.entity.GroupPostCommentEntity;
import com.bookmate.backend.repository.UserRepository;
import com.bookmate.backend.repository.BookGroupRepository;
import com.bookmate.backend.repository.BookGroupMemberRepository;
import com.bookmate.backend.repository.GroupPostRepository;
import com.bookmate.backend.repository.GroupPostCommentRepository;
import com.bookmate.backend.dto.BookGroupDto;
import com.bookmate.backend.dto.CreatePostRequest;
import com.bookmate.backend.dto.CreateBookGroupRequest;
import com.bookmate.backend.dto.ApiResponse;
import com.bookmate.backend.exception.AuthException;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@RestController
@RequestMapping("/api/bookgroups")
public class BookGroupController {

    private final BookGroupRepository repository;
    private final GroupPostRepository groupPostRepository;
    private final GroupPostCommentRepository groupPostCommentRepository;
    private final UserRepository userRepository;
    private final BookGroupMemberRepository memberRepository;

    public BookGroupController(BookGroupRepository repository,
                               GroupPostRepository groupPostRepository,
                               GroupPostCommentRepository groupPostCommentRepository,
                               UserRepository userRepository,
                               BookGroupMemberRepository memberRepository) {
        this.repository = repository;
        this.groupPostRepository = groupPostRepository;
        this.groupPostCommentRepository = groupPostCommentRepository;
        this.userRepository = userRepository;
        this.memberRepository = memberRepository;
    }

    private Long getAuthenticatedUserId(HttpServletRequest request) {
        Long userId = (Long) request.getAttribute("authenticatedUserId");
        if (userId == null) {
            throw new AuthException("请先登录");
        }
        return userId;
    }

    @GetMapping
    public ApiResponse<List<BookGroupDto>> getAllGroups() {
        List<BookGroupEntity> groups = repository.findAll();
        List<Long> groupIds = groups.stream().map(BookGroupEntity::getId).toList();
        Map<Long, Long> countMap = groupIds.isEmpty() ? Map.of()
            : memberRepository.countByGroupIdIn(groupIds).stream()
                .collect(Collectors.toMap(r -> (Long) r[0], r -> (Long) r[1], (a, b) -> a));
        List<BookGroupDto> dtos = groups.stream()
            .map(g -> new BookGroupDto(g.getId(), g.getName(), g.getDescription(),
                g.getCoverUrl(), countMap.getOrDefault(g.getId(), 0L).intValue(),
                g.getCurrentBook(), g.getStatus()))
            .toList();
        return ApiResponse.ok(dtos, "获取成功");
    }

    @GetMapping("/{id}")
    public ApiResponse<BookGroupDto> getGroup(@PathVariable Long id) {
        return repository.findById(id)
            .map(g -> {
                int count = (int) memberRepository.countByGroupId(g.getId());
                return new BookGroupDto(g.getId(), g.getName(), g.getDescription(),
                    g.getCoverUrl(), count, g.getCurrentBook(), g.getStatus());
            })
            .map(dto -> ApiResponse.ok(dto, "获取成功"))
            .orElseGet(() -> ApiResponse.fail("小组不存在"));
    }

    @PostMapping("/{id}/join")
    public ApiResponse<Void> joinGroup(@PathVariable Long id, @RequestParam Long userId, HttpServletRequest httpRequest) {
        Long authUserId = getAuthenticatedUserId(httpRequest);
        if (!authUserId.equals(userId)) {
            return ApiResponse.fail("暂无操作权限");
        }
        if (!repository.existsById(id)) {
            return ApiResponse.fail("该小组不存在");
        }
        if (memberRepository.existsByGroupIdAndUserId(id, userId)) {
            return ApiResponse.fail("你已加入该小组");
        }
        memberRepository.save(new BookGroupMemberEntity(id, userId));
        return ApiResponse.ok(null, "已加入小组");
    }

    @DeleteMapping("/{id}/leave")
    public ApiResponse<Void> leaveGroup(@PathVariable Long id, @RequestParam Long userId, HttpServletRequest httpRequest) {
        Long authUserId = getAuthenticatedUserId(httpRequest);
        if (!authUserId.equals(userId)) {
            return ApiResponse.fail("暂无操作权限");
        }
        if (!repository.existsById(id)) {
            return ApiResponse.fail("该小组不存在");
        }
        if (!memberRepository.existsByGroupIdAndUserId(id, userId)) {
            return ApiResponse.fail("你尚未加入该小组");
        }
        memberRepository.deleteByGroupIdAndUserId(id, userId);
        return ApiResponse.ok(null, "已退出小组");
    }

    @GetMapping("/joined")
    public ApiResponse<List<Long>> getJoinedGroupIds(@RequestParam Long userId) {
        List<Long> joined = memberRepository.findByUserId(userId).stream()
            .map(BookGroupMemberEntity::getGroupId)
            .toList();
        return ApiResponse.ok(joined, "获取成功");
    }

    @PostMapping
    public ApiResponse<BookGroupDto> createGroup(@RequestBody CreateBookGroupRequest request, HttpServletRequest httpRequest) {
        if (request.name() == null || request.name().isBlank()) {
            return ApiResponse.fail("小组名称不能为空");
        }
        if (request.creatorId() != null) {
            Long authUserId = getAuthenticatedUserId(httpRequest);
            if (!authUserId.equals(request.creatorId())) {
                return ApiResponse.fail("暂无操作权限");
            }
        }
        BookGroupEntity entity = new BookGroupEntity();
        entity.setName(request.name().trim());
        entity.setDescription(request.description());
        entity.setCoverUrl(request.coverUrl());
        entity.setCurrentBook(request.currentBook() != null ? request.currentBook() : "待定");
        entity.setMemberCount(1);
        entity.setStatus("活跃");
        BookGroupEntity saved = repository.save(entity);

        if (request.creatorId() != null) {
            memberRepository.save(new BookGroupMemberEntity(saved.getId(), request.creatorId()));
        }

        BookGroupDto dto = new BookGroupDto(saved.getId(), saved.getName(), saved.getDescription(),
            saved.getCoverUrl(), 1, saved.getCurrentBook(), saved.getStatus());
        return ApiResponse.ok(dto, "小组创建成功");
    }

    // ---- Group Discussion Posts ----

    @GetMapping("/{id}/posts")
    public ApiResponse<List<GroupPostDto>> getGroupPosts(@PathVariable Long id) {
        List<GroupPostDto> posts = groupPostRepository.findByGroupIdOrderByCreatedAtDesc(id).stream()
            .map(p -> {
                String username = userRepository.findById(p.getUserId())
                    .map(UserEntity::getUsername).orElse("书友");
                int commentCount = groupPostCommentRepository.countByPostId(p.getId());
                return new GroupPostDto(p.getId(), p.getGroupId(), p.getUserId(), username,
                    p.getContent(), p.getCreatedAt(), commentCount);
            })
            .toList();
        return ApiResponse.ok(posts, "获取成功");
    }

    @PostMapping("/{id}/posts")
    public ApiResponse<GroupPostDto> createGroupPost(@PathVariable Long id, @RequestBody CreatePostRequest req, HttpServletRequest httpRequest) {
        if (req.content() == null || req.content().isBlank()) {
            return ApiResponse.fail("内容不能为空，写点什么吧");
        }
        Long authUserId = getAuthenticatedUserId(httpRequest);
        if (!authUserId.equals(req.userId())) {
            return ApiResponse.fail("暂无操作权限");
        }
        GroupPostEntity entity = new GroupPostEntity(id, req.userId(), req.content());
        GroupPostEntity saved = groupPostRepository.save(entity);
        String username = userRepository.findById(saved.getUserId())
            .map(UserEntity::getUsername).orElse("书友");
        return ApiResponse.ok(new GroupPostDto(saved.getId(), saved.getGroupId(), saved.getUserId(),
            username, saved.getContent(), saved.getCreatedAt(), 0), "发言成功");
    }

    @DeleteMapping("/{id}/posts/{postId}")
    public ApiResponse<Void> deleteGroupPost(@PathVariable Long id, @PathVariable Long postId, @RequestParam Long userId) {
        var post = groupPostRepository.findById(postId).orElse(null);
        if (post == null) return ApiResponse.fail("该帖子不存在或已被删除");
        if (!post.getUserId().equals(userId)) return ApiResponse.fail("暂无操作权限");
        groupPostCommentRepository.deleteByPostId(postId);
        groupPostRepository.delete(post);
        return ApiResponse.ok(null, "删除成功");
    }

    // ---- Post Comments ----

    @GetMapping("/posts/{postId}/comments")
    public ApiResponse<List<GroupPostCommentDto>> getPostComments(@PathVariable Long postId) {
        List<GroupPostCommentDto> comments = groupPostCommentRepository.findByPostIdOrderByCreatedAtAsc(postId).stream()
            .map(c -> {
                String username = userRepository.findById(c.getUserId())
                    .map(UserEntity::getUsername).orElse("书友");
                return new GroupPostCommentDto(c.getId(), c.getPostId(), c.getUserId(), username,
                    c.getContent(), c.getCreatedAt());
            })
            .toList();
        return ApiResponse.ok(comments, "获取成功");
    }

    @PostMapping("/posts/{postId}/comments")
    public ApiResponse<GroupPostCommentDto> createPostComment(@PathVariable Long postId,
                                                               @RequestBody CreateCommentRequest req,
                                                               HttpServletRequest httpRequest) {
        if (req.content() == null || req.content().isBlank()) {
            return ApiResponse.fail("评论内容不能为空，说点什么吧");
        }
        Long authUserId = getAuthenticatedUserId(httpRequest);
        if (!authUserId.equals(req.userId())) {
            return ApiResponse.fail("暂无操作权限");
        }
        if (!groupPostRepository.existsById(postId)) {
            return ApiResponse.fail("该帖子不存在或已被删除");
        }
        GroupPostCommentEntity entity = new GroupPostCommentEntity();
        entity.setPostId(postId);
        entity.setUserId(req.userId());
        entity.setAuthorName(req.authorName() == null || req.authorName().isBlank() ? "书友" : req.authorName());
        entity.setContent(req.content());
        entity.setCreatedAt(LocalDateTime.now());
        GroupPostCommentEntity saved = groupPostCommentRepository.save(entity);
        String username = userRepository.findById(saved.getUserId())
            .map(UserEntity::getUsername).orElse("书友");
        return ApiResponse.ok(new GroupPostCommentDto(saved.getId(), saved.getPostId(), saved.getUserId(),
            username, saved.getContent(), saved.getCreatedAt()), "评论成功");
    }

    @DeleteMapping("/posts/{postId}/comments/{commentId}")
    public ApiResponse<Void> deletePostComment(@PathVariable Long postId, @PathVariable Long commentId,
                                                @RequestParam Long userId, HttpServletRequest httpRequest) {
        Long authUserId = getAuthenticatedUserId(httpRequest);
        if (!authUserId.equals(userId)) {
            return ApiResponse.fail("暂无操作权限");
        }
        var comment = groupPostCommentRepository.findById(commentId).orElse(null);
        if (comment == null) return ApiResponse.fail("该评论不存在或已被删除");
        if (!comment.getUserId().equals(authUserId)) return ApiResponse.fail("暂无操作权限");
        groupPostCommentRepository.delete(comment);
        return ApiResponse.ok(null, "删除成功");
    }

    public record GroupPostDto(Long id, Long groupId, Long userId, String username, String content,
                                java.time.LocalDateTime createdAt, int commentCount) {}
    public record GroupPostCommentDto(Long id, Long postId, Long userId, String username, String content,
                                       java.time.LocalDateTime createdAt) {}
    public record CreatePostRequest(Long userId, String content) {}
    public record CreateCommentRequest(Long userId, String authorName, String content) {}
}
