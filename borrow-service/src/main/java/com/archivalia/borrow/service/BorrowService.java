package com.archivalia.borrow.service;

import com.archivalia.borrow.client.BookClient;
import com.archivalia.borrow.client.FineClient;
import com.archivalia.borrow.model.BorrowRecord;
import com.archivalia.borrow.repository.BorrowRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.time.LocalDate;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * BORROW SERVICE - Core business logic for borrowing and returning books.
 *
 * This demonstrates INTER-SERVICE COMMUNICATION:
 * Borrow Service uses Feign Clients to call Book Service and Fine Service.
 *
 * BORROW FLOW:
 * 1. Check if book exists and is available (call Book Service)
 * 2. Create BorrowRecord in our database
 * 3. Tell Book Service to decrease available copies (call Book Service)
 *
 * RETURN FLOW:
 * 1. Find the BorrowRecord
 * 2. Calculate overdue days
 * 3. If overdue -> create fine (call Fine Service)
 * 4. Tell Book Service to increase available copies (call Book Service)
 * 5. Update BorrowRecord status to RETURNED
 */
@Service
public class BorrowService {

    @Autowired
    private BorrowRepository borrowRepository;

    @Autowired
    private BookClient bookClient;  // Feign client to Book Service

    @Autowired
    private FineClient fineClient;  // Feign client to Fine Service

    @Value("${borrow.max-active-limit:3}")
    private int maxActiveLimit;

    @Value("${borrow.max-times-per-book:2}")
    private int maxTimesPerBook;

    /**
     * BORROW A BOOK - Main borrowing logic
     */
    public BorrowRecord borrowBook(String userId, Long bookId, String bookTitle) {
        // Step 1: Check if user already has this book
        List<BorrowRecord> existingBorrows = borrowRepository
                .findByUserIdAndBookIdAndStatus(userId, bookId, BorrowRecord.BorrowStatus.BORROWED);
        if (!existingBorrows.isEmpty()) {
            throw new RuntimeException("User " + userId + " already has this book borrowed");
        }

        // Step 1b: Enforce max times a user can borrow the same book
        long timesBorrowedBook = borrowRepository.countByUserIdAndBookId(userId, bookId);
        if (timesBorrowedBook >= maxTimesPerBook) {
            throw new IllegalStateException("Borrow limit reached: User " + userId +
                    " has already borrowed book #" + bookId + " the maximum " + maxTimesPerBook + " time(s).");
        }

        // Step 1c: Enforce max active borrows per user
        long activeBorrows = borrowRepository.countByUserIdAndStatus(userId, BorrowRecord.BorrowStatus.BORROWED);
        if (activeBorrows >= maxActiveLimit) {
            throw new IllegalStateException("Active borrow limit reached: User " + userId +
                    " already has " + activeBorrows + "/" + maxActiveLimit + " active book(s) borrowed.");
        }

        // Step 2: Check availability via Book Service (inter-service call!)
        Map<String, Object> availabilityResponse = bookClient.checkAvailability(bookId);
        Boolean isAvailable = (Boolean) availabilityResponse.get("available");
        if (!isAvailable) {
            throw new RuntimeException("Book is not available for borrowing");
        }

        // Step 3: Create borrow record in our database
        BorrowRecord record = new BorrowRecord(userId, bookId, bookTitle);
        BorrowRecord saved = borrowRepository.save(record);

        // Step 4: Tell Book Service to decrease available copies
        bookClient.decreaseAvailability(bookId);

        return saved;
    }

    /**
     * RETURN A BOOK - Handles return + fine calculation
     */
    public Map<String, Object> returnBook(Long borrowId) {
        BorrowRecord record = borrowRepository.findById(borrowId)
                .orElseThrow(() -> new RuntimeException("Borrow record not found: " + borrowId));

        if (record.getStatus() == BorrowRecord.BorrowStatus.RETURNED) {
            throw new RuntimeException("This book has already been returned");
        }

        // Set return date and status
        record.setReturnDate(LocalDate.now());
        record.setStatus(BorrowRecord.BorrowStatus.RETURNED);

        Map<String, Object> result = new HashMap<>();
        result.put("borrowRecord", record);
        result.put("message", "Book returned successfully");

        // Check if late return -> Create fine via Fine Service
        long overdueDays = record.calculateOverdueDays();
        if (overdueDays > 0 && !record.getFineCreated()) {
            // Call Fine Service to create fine (inter-service call!)
            Map<String, Object> fineRequest = new HashMap<>();
            fineRequest.put("userId", record.getUserId());
            fineRequest.put("bookId", record.getBookId());
            fineRequest.put("bookTitle", record.getBookTitle());
            fineRequest.put("overdueDays", overdueDays);
            fineRequest.put("borrowRecordId", record.getId());

            try {
                Map<String, Object> fineResponse = fineClient.createFine(fineRequest);
                record.setFineCreated(true);
                result.put("fine", fineResponse);
                result.put("message", "Book returned LATE. Fine created: Rs. " + (overdueDays * 5) + " (" + overdueDays + " days x Rs. 5/day)");
            } catch (Exception e) {
                result.put("fineWarning", "Could not create fine: " + e.getMessage());
            }
        }

        // Tell Book Service to increase copies
        bookClient.increaseAvailability(record.getBookId());

        borrowRepository.save(record);
        return result;
    }

    /** Get all borrow history for a user */
    public List<BorrowRecord> getUserBorrows(String userId) {
        return borrowRepository.findByUserId(userId);
    }

    /** Get active (not returned) borrows for a user */
    public List<BorrowRecord> getActiveBorrows(String userId) {
        return borrowRepository.findByUserIdAndStatus(userId, BorrowRecord.BorrowStatus.BORROWED);
    }

    /** Get all overdue records (admin function) */
    public List<BorrowRecord> getOverdueRecords() {
        return borrowRepository.findOverdueRecords(LocalDate.now());
    }

    /** Get all borrow records (admin) */
    public List<BorrowRecord> getAllBorrows() {
        return borrowRepository.findAll();
    }

    /** Get a user's current borrow count and configured limits */
    public Map<String, Object> getUserBorrowLimits(String userId) {
        long activeCount = borrowRepository.countByUserIdAndStatus(userId, BorrowRecord.BorrowStatus.BORROWED);
        long totalCount = borrowRepository.findByUserId(userId).size();
        Map<String, Object> limits = new HashMap<>();
        limits.put("userId", userId);
        limits.put("activeBorrows", activeCount);
        limits.put("maxActiveLimit", maxActiveLimit);
        limits.put("remainingActiveSlots", Math.max(0, maxActiveLimit - activeCount));
        limits.put("maxTimesPerBook", maxTimesPerBook);
        limits.put("totalBorrows", totalCount);
        return limits;
    }
}
