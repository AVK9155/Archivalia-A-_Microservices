package com.archivalia.borrow.controller;

import com.archivalia.borrow.model.BorrowRecord;
import com.archivalia.borrow.service.BorrowService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

/**
 * BORROW CONTROLLER - REST API endpoints for borrowing/returning books.
 *
 * API Design:
 *   POST /api/borrow          -> Borrow a book
 *   PUT  /api/borrow/return/{borrowId} -> Return a book
 *   GET  /api/borrow/user/{userId}     -> Get user's borrow history
 *   GET  /api/borrow/user/{userId}/active -> Get active borrows
 *   GET  /api/borrow/overdue           -> Get all overdue (admin)
 *   GET  /api/borrow/all               -> Get all records (admin)
 *
 * Note: The Gateway already verified JWT, so we trust X-Auth-User header.
 */
@RestController
@RequestMapping("/api/borrow")
@CrossOrigin(origins = "*")
public class BorrowController {

    @Autowired
    private BorrowService borrowService;

    /**
     * BORROW a book.
     * Request body: { "userId": "user1", "bookId": 1, "bookTitle": "Spring Boot in Action" }
     *
     * X-Auth-User header comes from Gateway (after JWT validation)
     */
    @PostMapping
    public ResponseEntity<?> borrowBook(
            @RequestBody Map<String, Object> request,
            @RequestHeader(value = "X-Auth-User", required = false) String authUser) {

        String userId = (String) request.get("userId");
        Long bookId = Long.valueOf(request.get("bookId").toString());
        String bookTitle = (String) request.getOrDefault("bookTitle", "Unknown");

        // Use authenticated user if userId not provided
        if (userId == null) userId = authUser;

        try {
            BorrowRecord record = borrowService.borrowBook(userId, bookId, bookTitle);
            return ResponseEntity.status(HttpStatus.CREATED).body(record);
        } catch (IllegalStateException e) {
            return ResponseEntity.status(HttpStatus.BAD_REQUEST)
                    .body(Map.of("error", e.getMessage(), "message", e.getMessage(), "limitReached", true));
        }
    }

    /**
     * Get a user's current borrow count and configured limits.
     */
    @GetMapping("/limit/{userId}")
    public ResponseEntity<Map<String, Object>> getUserLimits(@PathVariable String userId) {
        return ResponseEntity.ok(borrowService.getUserBorrowLimits(userId));
    }

    /**
     * RETURN a book.
     * If returned late, Fine Service is automatically called.
     */
    @PutMapping("/return/{borrowId}")
    public ResponseEntity<?> returnBook(@PathVariable Long borrowId) {
        Map<String, Object> result = borrowService.returnBook(borrowId);
        return ResponseEntity.ok(result);
    }

    /**
     * Get all borrow history for a user.
     */
    @GetMapping("/user/{userId}")
    public ResponseEntity<List<BorrowRecord>> getUserBorrows(@PathVariable String userId) {
        return ResponseEntity.ok(borrowService.getUserBorrows(userId));
    }

    /**
     * Get only active (not returned) borrows for a user.
     */
    @GetMapping("/user/{userId}/active")
    public ResponseEntity<List<BorrowRecord>> getActiveBorrows(@PathVariable String userId) {
        return ResponseEntity.ok(borrowService.getActiveBorrows(userId));
    }

    /**
     * Get all overdue borrow records (admin function).
     */
    @GetMapping("/overdue")
    public ResponseEntity<List<BorrowRecord>> getOverdue() {
        return ResponseEntity.ok(borrowService.getOverdueRecords());
    }

    /**
     * Get all borrow records (admin function).
     */
    @GetMapping("/all")
    public ResponseEntity<List<BorrowRecord>> getAllBorrows() {
        return ResponseEntity.ok(borrowService.getAllBorrows());
    }
}
