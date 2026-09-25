package com.archivalia.borrow.model;

import jakarta.persistence.*;
import java.time.LocalDate;
import java.time.temporal.ChronoUnit;

/**
 * BORROW RECORD - Represents a borrowing transaction.
 *
 * When a user borrows a book:
 * 1. A BorrowRecord is created with status=BORROWED
 * 2. Book Service is called to decrease availableCopies
 *
 * When a user returns a book:
 * 1. BorrowRecord status changes to RETURNED
 * 2. returnDate is set to today
 * 3. Book Service is called to increase availableCopies
 * 4. If returned LATE -> Fine Service is called to create a fine
 */
@Entity
@Table(name = "borrow_records")
public class BorrowRecord {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    private String userId;       // Who borrowed the book
    private Long bookId;         // Which book was borrowed
    private String bookTitle;    // Stored for display (denormalization)

    private LocalDate borrowDate;   // When borrowed
    private LocalDate dueDate;      // When it must be returned (borrowDate + 14 days)
    private LocalDate returnDate;   // When it was actually returned (null if not returned)

    @Enumerated(EnumType.STRING)
    private BorrowStatus status;    // BORROWED or RETURNED

    private Boolean fineCreated = false;  // Has a fine been created for late return?

    // ---- Constructors ----
    public BorrowRecord() {}

    public BorrowRecord(String userId, Long bookId, String bookTitle) {
        this.userId = userId;
        this.bookId = bookId;
        this.bookTitle = bookTitle;
        this.borrowDate = LocalDate.now();
        this.dueDate = LocalDate.now().plusDays(14);  // 14-day loan period
        this.status = BorrowStatus.BORROWED;
        this.fineCreated = false;
    }

    /**
     * Calculate how many days overdue this record is.
     * Returns 0 if returned on time or not yet due.
     */
    public long calculateOverdueDays() {
        LocalDate checkDate = (returnDate != null) ? returnDate : LocalDate.now();
        long daysDiff = ChronoUnit.DAYS.between(dueDate, checkDate);
        return daysDiff > 0 ? daysDiff : 0;
    }

    /**
     * Check if this borrow is overdue.
     */
    public boolean isOverdue() {
        return calculateOverdueDays() > 0;
    }

    // ---- Getters & Setters ----
    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public String getUserId() { return userId; }
    public void setUserId(String userId) { this.userId = userId; }

    public Long getBookId() { return bookId; }
    public void setBookId(Long bookId) { this.bookId = bookId; }

    public String getBookTitle() { return bookTitle; }
    public void setBookTitle(String bookTitle) { this.bookTitle = bookTitle; }

    public LocalDate getBorrowDate() { return borrowDate; }
    public void setBorrowDate(LocalDate borrowDate) { this.borrowDate = borrowDate; }

    public LocalDate getDueDate() { return dueDate; }
    public void setDueDate(LocalDate dueDate) { this.dueDate = dueDate; }

    public LocalDate getReturnDate() { return returnDate; }
    public void setReturnDate(LocalDate returnDate) { this.returnDate = returnDate; }

    public BorrowStatus getStatus() { return status; }
    public void setStatus(BorrowStatus status) { this.status = status; }

    public Boolean getFineCreated() { return fineCreated; }
    public void setFineCreated(Boolean fineCreated) { this.fineCreated = fineCreated; }

    public enum BorrowStatus {
        BORROWED,   // Currently checked out
        RETURNED    // Has been returned
    }
}
