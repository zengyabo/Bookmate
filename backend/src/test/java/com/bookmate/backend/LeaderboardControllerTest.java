package com.bookmate.backend;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class LeaderboardControllerTest {

    @Mock BookshelfItemRepository bookshelfRepo;
    @Mock UserRepository userRepo;
    @Mock ReadingSessionRepository sessionRepo;

    private LeaderboardController controller;

    @BeforeEach
    void setUp() {
        controller = new LeaderboardController(bookshelfRepo, userRepo, sessionRepo);
    }

    private static void setField(Object obj, String fieldName, Object value) {
        try {
            java.lang.reflect.Field f = obj.getClass().getDeclaredField(fieldName);
            f.setAccessible(true);
            f.set(obj, value);
        } catch (Exception ignored) {
        }
    }

    private UserEntity makeUser(long id, String username, String avatarUrl) {
        UserEntity u = new UserEntity();
        setField(u, "id", id);
        u.setUsername(username);
        u.setAvatarUrl(avatarUrl);
        return u;
    }

    @Test
    void getLeaderboard_shouldRankByScoreDescending() {
        BookshelfItemEntity u1Book1 = new BookshelfItemEntity();
        u1Book1.setUserId(1L);
        u1Book1.setProgress(100);

        BookshelfItemEntity u1Book2 = new BookshelfItemEntity();
        u1Book2.setUserId(1L);
        u1Book2.setProgress(100);

        BookshelfItemEntity u1Book3 = new BookshelfItemEntity();
        u1Book3.setUserId(1L);
        u1Book3.setProgress(30);

        BookshelfItemEntity u2Book1 = new BookshelfItemEntity();
        u2Book1.setUserId(2L);
        u2Book1.setProgress(100);

        UserEntity user1 = makeUser(1L, "Alice", "a.jpg");
        UserEntity user2 = makeUser(2L, "Bob", "b.jpg");

        ReadingSessionEntity session1 = new ReadingSessionEntity(1L, 10L, java.time.LocalDate.of(2026, 5, 1), 100, 50);

        when(userRepo.findAll()).thenReturn(List.of(user1, user2));
        when(bookshelfRepo.findAll()).thenReturn(List.of(u1Book1, u1Book2, u1Book3, u2Book1));
        when(sessionRepo.findByUserIdOrderByDateDesc(1L)).thenReturn(List.of(session1));
        when(sessionRepo.findByUserIdOrderByDateDesc(2L)).thenReturn(List.of());

        ApiResponse<List<LeaderboardEntryDto>> resp = controller.getLeaderboard(20, "composite");

        assertTrue(resp.success());
        assertEquals(2, resp.data().size());
        assertEquals("Alice", resp.data().get(0).username());
        assertEquals(550L, resp.data().get(0).score());
        assertEquals("Bob", resp.data().get(1).username());
        assertEquals(200L, resp.data().get(1).score());
    }

    @Test
    void getLeaderboard_shouldHandleEmptyData() {
        when(userRepo.findAll()).thenReturn(List.of());
        when(bookshelfRepo.findAll()).thenReturn(List.of());

        ApiResponse<List<LeaderboardEntryDto>> resp = controller.getLeaderboard(20, "composite");

        assertTrue(resp.success());
        assertTrue(resp.data().isEmpty());
    }

    @Test
    void getUserRank_shouldReturnUserEntry() {
        UserEntity user = makeUser(1L, "Alice", "a.jpg");

        BookshelfItemEntity item = new BookshelfItemEntity();
        item.setUserId(1L);
        item.setProgress(100);

        when(userRepo.findAll()).thenReturn(List.of(user));
        when(bookshelfRepo.findAll()).thenReturn(List.of(item));
        when(sessionRepo.findByUserIdOrderByDateDesc(1L)).thenReturn(List.of());

        ApiResponse<LeaderboardEntryDto> resp = controller.getUserRank(1L);

        assertTrue(resp.success());
        assertEquals("Alice", resp.data().username());
        assertEquals(1, resp.data().rank());
    }
}
