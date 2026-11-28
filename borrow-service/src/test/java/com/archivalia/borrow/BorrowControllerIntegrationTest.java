package com.archivalia.borrow;

import com.archivalia.borrow.client.BookClient;
import com.archivalia.borrow.client.FineClient;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

import java.util.Map;

import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

/**
 * INTEGRATION TESTS for BorrowController + BorrowService + H2 borrowdb
 * with mocked external Feign clients (BookClient, FineClient).
 */
@SpringBootTest(properties = {"eureka.client.enabled=false"})
@AutoConfigureMockMvc
class BorrowControllerIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @MockBean
    private BookClient bookClient;

    @MockBean
    private FineClient fineClient;

    @Test
    void borrowLimitEnforcedAcrossBorrowAndReturnCycle() throws Exception {
        when(bookClient.checkAvailability(10L)).thenReturn(Map.of("available", true));
        when(bookClient.decreaseAvailability(10L)).thenReturn(Map.of("id", 10L));
        when(bookClient.increaseAvailability(10L)).thenReturn(Map.of("id", 10L));

        // 1st borrow + return
        String r1 = mockMvc.perform(post("/api/borrow")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"userId\":\"int_user\",\"bookId\":10,\"bookTitle\":\"Test Book\"}"))
                .andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString();
        String id1 = com.fasterxml.jackson.databind.json.JsonMapper.builder().build().readTree(r1).get("id").asText();
        mockMvc.perform(put("/api/borrow/return/" + id1)).andExpect(status().isOk());

        // 2nd borrow + return
        String r2 = mockMvc.perform(post("/api/borrow")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"userId\":\"int_user\",\"bookId\":10,\"bookTitle\":\"Test Book\"}"))
                .andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString();
        String id2 = com.fasterxml.jackson.databind.json.JsonMapper.builder().build().readTree(r2).get("id").asText();
        mockMvc.perform(put("/api/borrow/return/" + id2)).andExpect(status().isOk());

        // 3rd borrow must be rejected (maxTimesPerBook = 2)
        mockMvc.perform(post("/api/borrow")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"userId\":\"int_user\",\"bookId\":10,\"bookTitle\":\"Test Book\"}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.limitReached").value(true));

        // Check limit summary endpoint
        mockMvc.perform(get("/api/borrow/limit/int_user"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.maxTimesPerBook").value(2))
                .andExpect(jsonPath("$.totalBorrows").value(2));
    }
}
