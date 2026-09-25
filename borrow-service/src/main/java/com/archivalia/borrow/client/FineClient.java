package com.archivalia.borrow.client;

import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.PathVariable;

import java.util.List;
import java.util.Map;

/**
 * FINE SERVICE FEIGN CLIENT - How Borrow Service talks to Fine Service.
 *
 * When a book is returned late, Borrow Service calls Fine Service
 * to create a fine record. This happens AUTOMATICALLY during return.
 *
 * Example: Book due on Sept 10, returned Sept 15 -> 5 days late
 *   Borrow Service calculates 5 overdue days
 *   Calls Fine Service: createFine(userId, bookId, 5 days)
 *   Fine Service stores fine record and notifies user
 */
@FeignClient(name = "FINE-SERVICE")
public interface FineClient {

    /**
     * Create a fine for late return.
     * Calls: POST http://FINE-SERVICE/api/fine/create
     * Body: { "userId": "user1", "bookId": 1, "bookTitle": "...", "overdueDays": 5, "borrowRecordId": 10 }
     */
    @PostMapping("/api/fine/create")
    Map<String, Object> createFine(@RequestBody Map<String, Object> fineRequest);

    /**
     * Get all fines for a user.
     * Calls: GET http://FINE-SERVICE/api/fine/user/{userId}
     */
    @GetMapping("/api/fine/user/{userId}")
    List<Map<String, Object>> getUserFines(@PathVariable String userId);
}
