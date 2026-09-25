package com.archivalia.fine.model;

import jakarta.persistence.*;
import java.time.LocalDate;

/**
 * FINE ENTITY - Represents a monetary penalty for late return.
 *
 * Fine Calculation:
 *   Amount = overdueDays * ratePerDay
 *   Default: Rs. 5 per day
 *
 * Example: Returned 10 days late -> Fine = 10 * 5 = Rs. 50
 */
@Entity
@Table(name = "fines")
public class Fine {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    private String userId;       // User who incurred the fine
    private Long bookId;         // Which book was returned late
    private String bookTitle;    // For display purposes
    private Long borrowRecordId; // Reference to the borrow record

    private Long overdueDays;    // How many days past due date
    private Double amount;       // Calculated fine amount in Rs.
    private Double ratePerDay;   // Rate used for calculation (stored for audit)

    private LocalDate fineDate;  // When fine was created

    @Enumerated(EnumType.STRING)
    private FineStatus status;   // PENDING or PAID

    private LocalDate paidDate;  // When fine was paid (null if unpaid)

    // ---- Constructors ----
    public Fine() {}

    public Fine(String userId, Long bookId, String bookTitle, Long borrowRecordId,
                Long overdueDays, Double ratePerDay) {
        this.userId = userId;
        this.bookId = bookId;
        this.bookTitle = bookTitle;
        this.borrowRecordId = borrowRecordId;
        this.overdueDays = overdueDays;
        this.ratePerDay = ratePerDay;
        this.amount = overdueDays * ratePerDay;  // Auto-calculate
        this.fineDate = LocalDate.now();
        this.status = FineStatus.PENDING;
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

    public Long getBorrowRecordId() { return borrowRecordId; }
    public void setBorrowRecordId(Long borrowRecordId) { this.borrowRecordId = borrowRecordId; }

    public Long getOverdueDays() { return overdueDays; }
    public void setOverdueDays(Long overdueDays) { this.overdueDays = overdueDays; }

    public Double getAmount() { return amount; }
    public void setAmount(Double amount) { this.amount = amount; }

    public Double getRatePerDay() { return ratePerDay; }
    public void setRatePerDay(Double ratePerDay) { this.ratePerDay = ratePerDay; }

    public LocalDate getFineDate() { return fineDate; }
    public void setFineDate(LocalDate fineDate) { this.fineDate = fineDate; }

    public FineStatus getStatus() { return status; }
    public void setStatus(FineStatus status) { this.status = status; }

    public LocalDate getPaidDate() { return paidDate; }
    public void setPaidDate(LocalDate paidDate) { this.paidDate = paidDate; }

    public enum FineStatus {
        PENDING,  // Fine not yet paid
        PAID      // Fine has been paid
    }
}
