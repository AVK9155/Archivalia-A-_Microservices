package com.archivalia.fine;

import com.archivalia.fine.model.Fine;
import com.archivalia.fine.repository.FineRepository;
import com.archivalia.fine.service.FineNotificationService;
import com.archivalia.fine.service.FineService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.test.util.ReflectionTestUtils;

import java.util.Map;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

/**
 * UNIT TESTS for FineService penalty calculation, payment, and notification trigger.
 */
@ExtendWith(MockitoExtension.class)
class FineServiceUnitTest {

    @Mock
    private FineRepository fineRepository;

    @Mock
    private FineNotificationService fineNotificationService;

    @InjectMocks
    private FineService fineService;

    @BeforeEach
    void setUp() {
        ReflectionTestUtils.setField(fineService, "ratePerDay", 5.0);
    }

    @Test
    void createFine_calculatesAmountAndTriggersNotification() {
        when(fineRepository.save(any(Fine.class))).thenAnswer(inv -> inv.getArgument(0));

        Fine fine = fineService.createFine("u1", 1L, "Algorithms", 10L, 4L);

        assertEquals(20.0, fine.getAmount());
        assertEquals(Fine.FineStatus.PENDING, fine.getStatus());
        verify(fineNotificationService, times(1)).notifyNewFine(fine);
    }

    @Test
    void payFine_marksFineAsPaid() {
        Fine fine = new Fine("u1", 1L, "Algorithms", 10L, 3L, 5.0);
        when(fineRepository.findById(1L)).thenReturn(Optional.of(fine));
        when(fineRepository.save(any(Fine.class))).thenAnswer(inv -> inv.getArgument(0));

        Fine paid = fineService.payFine(1L);

        assertEquals(Fine.FineStatus.PAID, paid.getStatus());
        assertNotNull(paid.getPaidDate());
    }

    @Test
    void calculateFine_returnsPreviewMap() {
        Map<String, Object> preview = fineService.calculateFine(6L);
        assertEquals(30.0, preview.get("totalAmount"));
        assertEquals("INR", preview.get("currency"));
    }
}
