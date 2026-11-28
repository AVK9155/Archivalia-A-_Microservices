package com.archivalia.fine.controller;

import com.archivalia.fine.model.Fine;
import com.archivalia.fine.service.FineService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

/**
 * FINE CONTROLLER - REST API endpoints for fine management.
 *
 * API Design:
 *   POST /api/fine/create              -> Create fine (called by Borrow Service)
 *   GET  /api/fine/user/{userId}       -> Get all fines for a user
 *   GET  /api/fine/user/{userId}/pending -> Get unpaid fines
 *   GET  /api/fine/user/{userId}/total   -> Get total pending amount
 *   PUT  /api/fine/pay/{fineId}        -> Pay a fine
 *   GET  /api/fine/calculate?days=5    -> Calculate fine amount (preview)
 *   GET  /api/fine/all                 -> Get all fines (admin)
 */
@RestController
@RequestMapping("/api/fine")
@CrossOrigin(origins = "*")
public class FineController {

    @Autowired
    private FineService fineService;

    /**
     * CREATE fine - called by Borrow Service via Feign when book returned late.
     * Body: { "userId": "user1", "bookId": 1, "bookTitle": "...", "overdueDays": 5, "borrowRecordId": 10 }
     */
    @PostMapping("/create")
    public ResponseEntity<Fine> createFine(@RequestBody Map<String, Object> request) {
        String userId = (String) request.get("userId");
        Long bookId = Long.valueOf(request.get("bookId").toString());
        String bookTitle = (String) request.get("bookTitle");
        Long borrowRecordId = Long.valueOf(request.get("borrowRecordId").toString());
        Long overdueDays = Long.valueOf(request.get("overdueDays").toString());

        Fine fine = fineService.createFine(userId, bookId, bookTitle, borrowRecordId, overdueDays);
        return ResponseEntity.status(HttpStatus.CREATED).body(fine);
    }

    /**
     * GET all fines for a specific user.
     */
    @GetMapping("/user/{userId}")
    public ResponseEntity<List<Fine>> getUserFines(@PathVariable String userId) {
        return ResponseEntity.ok(fineService.getUserFines(userId));
    }

    /**
     * GET only pending (unpaid) fines for a user.
     */
    @GetMapping("/user/{userId}/pending")
    public ResponseEntity<List<Fine>> getPendingFines(@PathVariable String userId) {
        return ResponseEntity.ok(fineService.getPendingFines(userId));
    }

    /**
     * GET total unpaid fine amount for a user.
     */
    @GetMapping("/user/{userId}/total")
    public ResponseEntity<Map<String, Object>> getTotalFines(@PathVariable String userId) {
        Double total = fineService.getTotalPendingAmount(userId);
        return ResponseEntity.ok(Map.of(
                "userId", userId,
                "totalPendingAmount", total,
                "currency", "INR"
        ));
    }

    /**
     * PAY a fine - mark it as paid.
     */
    @PutMapping("/pay/{fineId}")
    public ResponseEntity<Fine> payFine(@PathVariable Long fineId) {
        return ResponseEntity.ok(fineService.payFine(fineId));
    }

    /**
     * CALCULATE fine amount preview (without creating a record).
     * Usage: GET /api/fine/calculate?days=7
     */
    @GetMapping("/calculate")
    public ResponseEntity<Map<String, Object>> calculateFine(@RequestParam Long days) {
        return ResponseEntity.ok(fineService.calculateFine(days));
    }

    /**
     * GET all fines in system (admin).
     */
    @GetMapping("/all")
    public ResponseEntity<List<Fine>> getAllFines() {
        return ResponseEntity.ok(fineService.getAllFines());
    }

    /**
     * DELETE a fine (waive / cancel - ADMIN only).
     */
    @DeleteMapping("/{fineId}")
    public ResponseEntity<?> deleteFine(
            @PathVariable Long fineId,
            @RequestHeader(value = "X-Auth-Role", required = false) String role) {
        if (role != null && !"ADMIN".equalsIgnoreCase(role)) {
            return ResponseEntity.status(HttpStatus.FORBIDDEN)
                    .body(Map.of("error", "Access Denied: Only ADMIN role can waive or delete fines"));
        }
        fineService.deleteFine(fineId);
        return ResponseEntity.noContent().build();
    }
}
