package com.bookmate.backend;

import jakarta.servlet.http.HttpServletRequest;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class ReadingStatsControllerTest {

    @Mock BookshelfItemRepository bookshelfRepo;
    @Mock BookRepository bookRepo;
    @Mock ReadingSessionRepository sessionRepo;
    @Mock AchievementTriggerService achievementTrigger;
    @Mock HttpServletRequest httpRequest;

    private ReadingStatsController controller;

    @BeforeEach
    void setUp() {
        controller = new ReadingStatsController(bookshelfRepo, bookRepo, sessionRepo, achievementTrigger);
        lenient().when(httpRequest.getAttribute("authenticatedUserId")).thenReturn(1L);
    }

    @Test
    void getReadingStats_shouldReturnStatsForUser() {
        BookshelfItemEntity item = new BookshelfItemEntity();
        item.setUserId(1L);
        item.setBookId(10L);
        item.setProgress(75);
        item.setCurrentPage(150);

        ReadingSessionEntity session = new ReadingSessionEntity(1L, 10L, LocalDate.of(2026, 5, 14), 45, 10);

        when(bookshelfRepo.findByUserId(1L)).thenReturn(List.of(item));
        when(sessionRepo.findByUserIdOrderByDateDesc(1L)).thenReturn(List.of(session));
        when(httpRequest.getAttribute("authenticatedUserId")).thenReturn(1L);

        ApiResponse<ReadingStatsDto> resp = controller.getReadingStats(1L, httpRequest);

        assertTrue(resp.success());
        ReadingStatsDto dto = resp.data();
        assertEquals(1, dto.totalBooksRead());
        assertEquals(10, dto.totalPagesRead());
        assertEquals(45, dto.totalMinutesRead());
    }

    @Test
    void getReadingStats_shouldHandleEmptyUser() {
        when(bookshelfRepo.findByUserId(1L)).thenReturn(List.of());
        when(sessionRepo.findByUserIdOrderByDateDesc(1L)).thenReturn(List.of());

        ApiResponse<ReadingStatsDto> resp = controller.getReadingStats(1L, httpRequest);

        assertTrue(resp.success());
        ReadingStatsDto dto = resp.data();
        assertEquals(0, dto.totalBooksRead());
        assertEquals(0, dto.totalMinutesRead());
        assertEquals(0, dto.currentStreak());
    }

    @Test
    void recordSession_shouldCreateNewSession() {
        LocalDate today = LocalDate.now();
        when(sessionRepo.findByUserIdAndDate(1L, today)).thenReturn(List.of());

        var req = new ReadingStatsController.RecordSessionRequest(1L, 10L, 30, 5, "evening");
        ApiResponse<Void> resp = controller.recordSession(req, httpRequest);

        assertTrue(resp.success());
        verify(sessionRepo).save(any(ReadingSessionEntity.class));
    }

    @Test
    void recordSession_shouldMergeExistingSession() {
        LocalDate today = LocalDate.now();
        ReadingSessionEntity existing = new ReadingSessionEntity(1L, 10L, LocalDate.now(), 20, 5);
        when(sessionRepo.findByUserIdAndDate(1L, today)).thenReturn(List.of(existing));

        var req = new ReadingStatsController.RecordSessionRequest(1L, 10L, 30, 10, "evening");
        controller.recordSession(req, httpRequest);

        assertEquals(50, existing.getMinutes());
        assertEquals(15, existing.getPagesRead());
        verify(sessionRepo).save(existing);
    }

    @Test
    void recordSession_shouldCapMinutesAt240() {
        LocalDate today = LocalDate.now();
        ReadingSessionEntity existing = new ReadingSessionEntity(1L, 10L, LocalDate.now(), 220, 10);
        when(sessionRepo.findByUserIdAndDate(1L, today)).thenReturn(List.of(existing));

        var req = new ReadingStatsController.RecordSessionRequest(1L, 10L, 50, 10, "evening");
        controller.recordSession(req, httpRequest);

        assertEquals(240, existing.getMinutes());
    }

    @Test
    void getDailyStats_shouldReturn365Days() {
        LocalDate today = LocalDate.now();
        ReadingSessionEntity session = new ReadingSessionEntity(1L, 10L, LocalDate.now(), 30, 5);

        when(sessionRepo.findByUserIdOrderByDateDesc(1L)).thenReturn(List.of(session));
        when(bookshelfRepo.findByUserId(1L)).thenReturn(List.of());

        ApiResponse<Map<String, List<ReadingStatsController.DailyReading>>> resp =
                controller.getDailyStats(1L, httpRequest);

        assertTrue(resp.success());
        assertNotNull(resp.data().get("daily"));
        assertEquals(365, resp.data().get("daily").size());
    }
}
