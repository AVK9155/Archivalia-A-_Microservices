package com.archivalia.borrow;

import com.archivalia.borrow.client.BookClient;
import com.archivalia.borrow.client.FineClient;
import com.archivalia.borrow.model.BorrowRecord;
import com.archivalia.borrow.repository.BorrowRepository;
import com.archivalia.borrow.service.BorrowService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.test.util.ReflectionTestUtils;

import java.util.Collections;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

/**
 * UNIT TESTS for BorrowService business rules & per-user borrow limits.
 */
@ExtendWith(MockitoExtension.class)
class BorrowServiceUnitTest {

    @Mock
    private BorrowRepository borrowRepository;

    @Mock
    private BookClient bookClient;

    @Mock
    private FineClient fineClient;

    @InjectMocks
    private BorrowService borrowService;

    @BeforeEach
    void setUp() {
        ReflectionTestUtils.setField(borrowService, "maxActiveLimit", 3);
        ReflectionTestUtils.setField(borrowService, "maxTimesPerBook", 2);
    }

    @Test
    void borrowBook_succeedsWhenWithinLimitsAndAvailable() {
        when(borrowRepository.findByUserIdAndBookIdAndStatus("u1", 1L, BorrowRecord.BorrowStatus.BORROWED))
                .thenReturn(Collections.emptyList());
        when(borrowRepository.countByUserIdAndBookId("u1", 1L)).thenReturn(0L);
        when(borrowRepository.countByUserIdAndStatus("u1", BorrowRecord.BorrowStatus.BORROWED)).thenReturn(0L);
        when(bookClient.checkAvailability(1L)).thenReturn(Map.of("available", true));
        when(borrowRepository.save(any(BorrowRecord.class))).thenAnswer(inv -> inv.getArgument(0));

        BorrowRecord saved = borrowService.borrowBook("u1", 1L, "Clean Code");

        assertEquals("u1", saved.getUserId());
        assertEquals(BorrowRecord.BorrowStatus.BORROWED, saved.getStatus());
        verify(bookClient, times(1)).decreaseAvailability(1L);
    }

    @Test
    void borrowBook_blocksWhenMaxTimesPerBookReached() {
        when(borrowRepository.findByUserIdAndBookIdAndStatus("u1", 1L, BorrowRecord.BorrowStatus.BORROWED))
                .thenReturn(Collections.emptyList());
        when(borrowRepository.countByUserIdAndBookId("u1", 1L)).thenReturn(2L);

        assertThrows(IllegalStateException.class,
                () -> borrowService.borrowBook("u1", 1L, "Clean Code"));
        verify(bookClient, never()).decreaseAvailability(any());
    }

    @Test
    void borrowBook_blocksWhenMaxActiveLimitReached() {
        when(borrowRepository.findByUserIdAndBookIdAndStatus("u1", 4L, BorrowRecord.BorrowStatus.BORROWED))
                .thenReturn(Collections.emptyList());
        when(borrowRepository.countByUserIdAndBookId("u1", 4L)).thenReturn(0L);
        when(borrowRepository.countByUserIdAndStatus("u1", BorrowRecord.BorrowStatus.BORROWED)).thenReturn(3L);

        assertThrows(IllegalStateException.class,
                () -> borrowService.borrowBook("u1", 4L, "Design Patterns"));
    }

    @Test
    void borrowBook_blocksDuplicateActiveBorrow() {
        when(borrowRepository.findByUserIdAndBookIdAndStatus("u1", 1L, BorrowRecord.BorrowStatus.BORROWED))
                .thenReturn(List.of(new BorrowRecord("u1", 1L, "Clean Code")));

        assertThrows(RuntimeException.class,
                () -> borrowService.borrowBook("u1", 1L, "Clean Code"));
    }
}
