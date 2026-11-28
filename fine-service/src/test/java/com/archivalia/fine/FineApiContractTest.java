package com.archivalia.fine;

import com.archivalia.fine.controller.FineController;
import com.archivalia.fine.model.Fine;
import com.archivalia.fine.model.NotificationLog;
import com.archivalia.fine.service.FineNotificationService;
import com.archivalia.fine.service.FineService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

import java.util.List;

import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

/**
 * CONTRACT TESTS verifying the HTTP/JSON API contract exposed by FINE-SERVICE
 * to its Feign consumer (BORROW-SERVICE FineClient) and notification consumers.
 */
@WebMvcTest(FineController.class)
class FineApiContractTest {

    @Autowired
    private MockMvc mockMvc;

    @MockBean
    private FineService fineService;

    @MockBean
    private FineNotificationService fineNotificationService;

    @Test
    void createFineContract_matchesBorrowServiceFineClient() throws Exception {
        Fine fine = new Fine("student001", 1L, "Algorithms", 5L, 4L, 5.0);
        fine.setId(1L);
        when(fineService.createFine(anyString(), anyLong(), anyString(), anyLong(), anyLong())).thenReturn(fine);

        mockMvc.perform(post("/api/fine/create")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"userId\":\"student001\",\"bookId\":1,\"bookTitle\":\"Algorithms\",\"borrowRecordId\":5,\"overdueDays\":4}"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").value(1))
                .andExpect(jsonPath("$.userId").value("student001"))
                .andExpect(jsonPath("$.amount").value(20.0))
                .andExpect(jsonPath("$.status").value("PENDING"));
    }

    @Test
    void notificationHistoryContract_returnsExpectedSchema() throws Exception {
        NotificationLog log = new NotificationLog("student001", "student001@archivalia.edu",
                "PENDING_FINE", "Fine Notice", "Please pay Rs. 20", "SIMULATED");
        when(fineNotificationService.getNotificationHistory()).thenReturn(List.of(log));

        mockMvc.perform(get("/api/fine/notifications/history"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].userId").value("student001"))
                .andExpect(jsonPath("$[0].recipientEmail").value("student001@archivalia.edu"))
                .andExpect(jsonPath("$[0].type").value("PENDING_FINE"))
                .andExpect(jsonPath("$[0].status").value("SIMULATED"));
    }
}
