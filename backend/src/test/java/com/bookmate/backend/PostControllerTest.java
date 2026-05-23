package com.bookmate.backend;

import jakarta.servlet.http.HttpServletRequest;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class PostControllerTest {

    @Mock PostRepository postRepo;
    @Mock CommentRepository commentRepo;
    @Mock NotificationRepository notificationRepo;
    @Mock FollowRepository followRepo;
    @Mock FavoriteItemRepository favoriteRepo;
    @Mock NotificationWebSocketHandler notificationHandler;
    @Mock ReportRepository reportRepo;
    @Mock PostLikeRepository postLikeRepo;
    @Mock AchievementTriggerService achievementTrigger;
    @Mock SensitiveWordFilter sensitiveWordFilter;
    @Mock ai.z.openapi.ZhipuAiClient zhipuAiClient;
    @Mock UserRepository userRepo;
    @Mock HttpServletRequest httpRequest;

    private PostController controller;

    @BeforeEach
    void setUp() {
        controller = new PostController(postRepo, commentRepo, notificationRepo,
                followRepo, favoriteRepo, notificationHandler, reportRepo,
                postLikeRepo, achievementTrigger, sensitiveWordFilter,
                zhipuAiClient, userRepo);
        lenient().when(httpRequest.getAttribute("authenticatedUserId")).thenReturn(1L);
        lenient().when(sensitiveWordFilter.filterAndAudit(anyString(), anyLong(), anyString(), any()))
                .thenAnswer(inv -> new SensitiveWordFilter.FilterResult(inv.getArgument(0), false, null));
    }

    private PostEntity makePostEntity(long id, long userId, String author, String content,
                                       int likes, int comments) {
        PostEntity e = new PostEntity();
        setField(e, "id", id);
        e.setUserId(userId);
        e.setAuthorName(author);
        e.setContent(content);
        e.setLikes(likes);
        e.setComments(comments);
        return e;
    }

    private NotificationEntity makeNotification(long id) {
        NotificationEntity n = new NotificationEntity(1L, "like", "test", null, "post");
        setField(n, "id", id);
        return n;
    }

    private static void setField(Object obj, String fieldName, Object value) {
        try {
            java.lang.reflect.Field f = obj.getClass().getDeclaredField(fieldName);
            f.setAccessible(true);
            f.set(obj, value);
        } catch (Exception ignored) {
        }
    }

    @Test
    void createPost_shouldSaveAndBroadcast() {
        PostEntity entity = makePostEntity(1L, 1L, "Alice", "Great book!", 0, 0);
        when(postRepo.save(any(PostEntity.class))).thenReturn(entity);
        when(commentRepo.countByPostId(anyLong())).thenReturn(0L);

        var req = new CreatePostRequest(1L, "Alice", 10L, "Great book!");
        ApiResponse<PostDto> resp = controller.createPost(req, httpRequest);

        assertTrue(resp.success());
        assertEquals("Great book!", resp.data().content());
        verify(notificationHandler).broadcast(anyString());
    }

    @Test
    void createPost_shouldRejectEmptyContent() {
        var req = new CreatePostRequest(1L, "Alice", 10L, "   ");
        ApiResponse<PostDto> resp = controller.createPost(req, httpRequest);

        assertFalse(resp.success());
        verify(postRepo, never()).save(any());
    }

    @Test
    void likePost_shouldIncrementLikes() {
        PostEntity entity = makePostEntity(1L, 1L, "Alice", "Post", 5, 0);
        NotificationEntity notif = makeNotification(100L);
        when(postRepo.existsById(1L)).thenReturn(true);
        doNothing().when(postRepo).incrementLikes(1L);
        when(postRepo.findById(1L)).thenReturn(Optional.of(entity));
        when(notificationRepo.save(any(NotificationEntity.class))).thenReturn(notif);
        when(commentRepo.countByPostId(anyLong())).thenReturn(0L);

        ApiResponse<PostDto> resp = controller.likePost(1L, null, httpRequest);

        assertTrue(resp.success());
    }

    @Test
    void commentPost_shouldIncrementCommentCount() {
        PostEntity entity = makePostEntity(1L, 1L, "Alice", "Post", 0, 3);
        NotificationEntity notif = makeNotification(100L);
        when(postRepo.existsById(1L)).thenReturn(true);
        doNothing().when(postRepo).incrementComments(1L);
        when(postRepo.findById(1L)).thenReturn(Optional.of(entity));
        when(commentRepo.countByPostId(anyLong())).thenReturn(4L);
        when(notificationRepo.save(any(NotificationEntity.class))).thenReturn(notif);

        var req = new CommentRequest("Nice!", 1L, "Bob");
        ApiResponse<PostDto> resp = controller.commentPost(1L, req, null, httpRequest);

        assertTrue(resp.success());
        verify(commentRepo).save(any(CommentEntity.class));
    }

    @Test
    void reportPost_shouldSaveReport() {
        when(postRepo.existsById(1L)).thenReturn(true);
        when(reportRepo.existsByReporterUserIdAndTargetTypeAndTargetId(2L, "post", 1L))
                .thenReturn(false);

        var req = new ReportRequest(2L, "垃圾广告");
        ApiResponse<Void> resp = controller.reportPost(1L, req);

        assertTrue(resp.success());
        verify(reportRepo).save(any(ReportEntity.class));
    }

    @Test
    void reportPost_shouldRejectDuplicateReport() {
        when(postRepo.existsById(1L)).thenReturn(true);
        when(reportRepo.existsByReporterUserIdAndTargetTypeAndTargetId(2L, "post", 1L))
                .thenReturn(true);

        var req = new ReportRequest(2L, "垃圾广告");
        ApiResponse<Void> resp = controller.reportPost(1L, req);

        assertTrue(resp.success());
        verify(reportRepo, never()).save(any());
    }

    @Test
    void getPosts_shouldReturnAllPosts() {
        PostEntity entity = makePostEntity(1L, 1L, "Alice", "Post", 0, 0);
        when(postRepo.findAllNewestFirst()).thenReturn(List.of(entity));

        ApiResponse<List<PostDto>> resp = controller.getPosts();

        assertTrue(resp.success());
        assertEquals(1, resp.data().size());
    }

    @Test
    void deletePost_shouldRemovePost() {
        PostEntity entity = makePostEntity(1L, 1L, "Alice", "Post", 0, 0);
        when(postRepo.findById(1L)).thenReturn(Optional.of(entity));

        ApiResponse<Void> resp = controller.deletePost(1L, httpRequest);

        assertTrue(resp.success());
        verify(postRepo).deleteById(1L);
    }

    @Test
    void deletePost_shouldRejectNonExistent() {
        when(postRepo.findById(999L)).thenReturn(Optional.empty());

        ApiResponse<Void> resp = controller.deletePost(999L, httpRequest);

        assertFalse(resp.success());
        verify(postRepo, never()).deleteById(anyLong());
    }
}
