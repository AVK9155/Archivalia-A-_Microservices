package com.archivalia.book;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

/**
 * INTEGRATION TESTS for BookController + BookService + H2 database.
 */
@SpringBootTest(properties = {"eureka.client.enabled=false"})
@AutoConfigureMockMvc
class BookControllerIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Test
    void login_returnsJwtTokenForAdmin() throws Exception {
        mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"username\":\"admin\",\"password\":\"admin123\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.token").isNotEmpty())
                .andExpect(jsonPath("$.role").value("ADMIN"));
    }

    @Test
    void addBook_blocksNonAdminWith403() throws Exception {
        mockMvc.perform(post("/api/books")
                        .header("X-Auth-Role", "USER")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"title\":\"Blocked\",\"author\":\"User\",\"isbn\":\"ISBN-INT-403\",\"category\":\"CS\",\"type\":\"Textbook\",\"description\":\"Test\",\"totalCopies\":2}"))
                .andExpect(status().isForbidden());
    }

    @Test
    void fullCrudLifecycle_worksWithH2Database() throws Exception {
        // CREATE
        String createdJson = mockMvc.perform(post("/api/books")
                        .header("X-Auth-Role", "ADMIN")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"title\":\"Integration Book\",\"author\":\"Damu\",\"isbn\":\"ISBN-INT-001\",\"category\":\"CS\",\"type\":\"Textbook\",\"description\":\"Initial\",\"totalCopies\":3}"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.title").value("Integration Book"))
                .andReturn().getResponse().getContentAsString();

        String id = com.fasterxml.jackson.databind.json.JsonMapper.builder().build()
                .readTree(createdJson).get("id").asText();

        // READ
        mockMvc.perform(get("/api/books/" + id))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.isbn").value("ISBN-INT-001"));

        // UPDATE
        mockMvc.perform(put("/api/books/" + id)
                        .header("X-Auth-Role", "ADMIN")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"title\":\"Integration Book Updated\",\"author\":\"Damu\",\"category\":\"CS\",\"type\":\"Textbook\",\"description\":\"Updated\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.description").value("Updated"));

        // DELETE
        mockMvc.perform(delete("/api/books/" + id)
                        .header("X-Auth-Role", "ADMIN"))
                .andExpect(status().isNoContent());
    }
}
