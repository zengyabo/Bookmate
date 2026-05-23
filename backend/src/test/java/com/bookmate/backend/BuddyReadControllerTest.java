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
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class BuddyReadControllerTest {

    @Mock BuddyReadRepository buddyRepo;
    @Mock BookshelfItemRepository bookshelfRepo;
    @Mock UserRepository userRepo;
    @Mock NotificationRepository notificationRepo;
    @Mock NotificationWebSocketHandler notificationHandler;
    @Mock HttpServletRequest httpRequest;

    private BuddyReadController controller;

    @BeforeEach
    void setUp() {
        controller = new BuddyReadController(buddyRepo, bookshelfRepo, userRepo,
                notificationRepo, notificationHandler);
        lenient().when(httpRequest.getAttribute("authenticatedUserId")).thenReturn(1L);
    }

    @Test
    void requestBuddy_shouldCreatePendingBuddyRead() {
        UserEntity sender = new UserEntity();
        sender.setUsername("Alice");
        when(userRepo.findById(1L)).thenReturn(Optional.of(sender));
        when(buddyRepo.existsByBookIdAndUser1IdAndUser2IdAndStatus(10L, 1L, 2L, "pending"))
                .thenReturn(false);
        when(buddyRepo.existsByBookIdAndUser1IdAndUser2IdAndStatus(10L, 1L, 2L, "accepted"))
                .thenReturn(false);

        BuddyReadEntity saved = new BuddyReadEntity();
        saved.setBookId(10L);
        saved.setBookTitle("Test Book");
        saved.setUser1Id(1L);
        saved.setUser2Id(2L);
        saved.setStatus("pending");
        when(buddyRepo.save(any(BuddyReadEntity.class))).thenReturn(saved);

        var req = new BuddyReadController.BuddyRequest(10L, "Test Book", 1L, 2L);
        ApiResponse<BuddyReadDto> resp = controller.requestBuddy(req, httpRequest);

        assertTrue(resp.success());
        assertEquals("pending", resp.data().status());
        verify(notificationRepo).save(any(NotificationEntity.class));
    }

    @Test
    void requestBuddy_shouldRejectDuplicate() {
        when(buddyRepo.existsByBookIdAndUser1IdAndUser2IdAndStatus(10L, 1L, 2L, "pending"))
                .thenReturn(true);

        var req = new BuddyReadController.BuddyRequest(10L, "Test Book", 1L, 2L);
        ApiResponse<BuddyReadDto> resp = controller.requestBuddy(req, httpRequest);

        assertFalse(resp.success());
        verify(buddyRepo, never()).save(any());
    }

    @Test
    void acceptBuddy_shouldChangeStatusToAccepted() {
        BuddyReadEntity entity = new BuddyReadEntity();
        entity.setBookId(10L);
        entity.setBookTitle("Test Book");
        entity.setUser1Id(1L);
        entity.setUser2Id(2L);
        entity.setStatus("pending");

        UserEntity accepter = new UserEntity();
        accepter.setUsername("Bob");
        when(buddyRepo.findById(100L)).thenReturn(Optional.of(entity));
        when(userRepo.findById(2L)).thenReturn(Optional.of(accepter));
        when(buddyRepo.save(any(BuddyReadEntity.class))).thenAnswer(i -> i.getArgument(0));

        ApiResponse<BuddyReadDto> resp = controller.acceptBuddy(100L, 2L);

        assertTrue(resp.success());
        assertEquals("accepted", resp.data().status());
    }

    @Test
    void getPartnerProgress_shouldReturnPartnerData() {
        BuddyReadEntity buddy = new BuddyReadEntity();
        buddy.setBookId(10L);
        buddy.setUser1Id(1L);
        buddy.setUser2Id(2L);
        buddy.setStatus("accepted");

        BookshelfItemEntity partnerShelf = new BookshelfItemEntity();
        partnerShelf.setBookId(10L);
        partnerShelf.setProgress(60);
        partnerShelf.setCurrentPage(180);

        UserEntity partner = new UserEntity();
        partner.setUsername("Bob");

        when(buddyRepo.findByBookIdAndStatus(10L, "accepted")).thenReturn(List.of(buddy));
        when(bookshelfRepo.findByUserId(2L)).thenReturn(List.of(partnerShelf));
        when(userRepo.findById(2L)).thenReturn(Optional.of(partner));

        ApiResponse<BuddyProgressDto> resp = controller.getPartnerProgress(10L, 1L);

        assertTrue(resp.success());
        assertEquals(60, resp.data().progress());
        assertEquals(180, resp.data().currentPage());
        assertEquals("Bob", resp.data().username());
    }

    @Test
    void getMyBuddies_shouldReturnBuddyList() {
        BuddyReadEntity entity = new BuddyReadEntity();
        entity.setBookId(10L);
        entity.setBookTitle("Test Book");
        entity.setUser1Id(1L);
        entity.setUser2Id(2L);
        entity.setStatus("accepted");

        UserEntity user1 = new UserEntity();
        user1.setUsername("Alice");
        setField(user1, "id", 1L);
        UserEntity user2 = new UserEntity();
        user2.setUsername("Bob");
        setField(user2, "id", 2L);
        when(buddyRepo.findByUser1IdOrUser2IdOrderByCreatedAtDesc(1L, 1L))
                .thenReturn(List.of(entity));
        when(userRepo.findAllById(anyList())).thenReturn(List.of(user1, user2));

        ApiResponse<List<BuddyReadDto>> resp = controller.getMyBuddies(1L);

        assertTrue(resp.success());
        assertEquals(1, resp.data().size());
        assertEquals("Alice", resp.data().get(0).user1Name());
        assertEquals("Bob", resp.data().get(0).user2Name());
    }

    private static void setField(Object obj, String fieldName, Object value) {
        try {
            java.lang.reflect.Field f = obj.getClass().getDeclaredField(fieldName);
            f.setAccessible(true);
            f.set(obj, value);
        } catch (Exception ignored) {
        }
    }
}
