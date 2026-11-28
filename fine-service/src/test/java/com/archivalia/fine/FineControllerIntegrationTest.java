package com.archivalia.fine;

import com.archivalia.fine.client.BorrowClient;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

import java.util.List;
import java.util.Map;

import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

/**
 * INTEGRATION TESTS for FineController + FineService + FineNotificationService + H2 finedb.
 */
@SpringBootTest(properties = {"eureka.client.enabled=false"})
@AutoConfigureMockMvc
class FineControllerIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @MockBean
    private BorrowClient borrowClient;

    @Test
    void createFineAndTriggerEmailNotifications_storesNotificationLogs() throws Exception {
        when(borrowClient.getOverdueRecords()).thenReturn(List.of(
                Map.of("userId", "overdue_stu", "bookTitle", "Clean Code", "dueDate", "2026-11-20")
        ));

        // 1. Create fine (triggers immediate notification)
        mockMvc.perform(post("/api/fine/create")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"userId\":\"fine_stu\",\"bookId\":1,\"bookTitle\":\"Algorithms\",\"borrowRecordId\":99,\"overdueDays\":3}"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.amount").value(15.0));

        // 2. Trigger automated sweep (pending fine + overdue borrow via Feign)
        mockMvc.perform(post("/api/fine/notifications/send"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.dispatchedCount").isNumber());

        // 3. Verify notification history persisted in H2
        mockMvc.perform(get("/api/fine/notifications/history"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].recipientEmail").isNotEmpty())
                .andExpect(jsonPath("$[0].status").value("SIMULATED"));
    }
}
