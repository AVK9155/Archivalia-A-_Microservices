package com.archivalia.borrow.repository;

import com.archivalia.borrow.model.BorrowRecord;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.stereotype.Repository;

import java.time.LocalDate;
import java.util.List;

@Repository
public interface BorrowRepository extends JpaRepository<BorrowRecord, Long> {

    // Get all borrows by a specific user
    List<BorrowRecord> findByUserId(String userId);

    // Get currently active borrows for a user (not returned yet)
    List<BorrowRecord> findByUserIdAndStatus(String userId, BorrowRecord.BorrowStatus status);

    // Get all overdue records (past due date, not returned)
    @Query("SELECT b FROM BorrowRecord b WHERE b.status = 'BORROWED' AND b.dueDate < :today")
    List<BorrowRecord> findOverdueRecords(LocalDate today);

    // Check if user already has this book borrowed
    List<BorrowRecord> findByUserIdAndBookIdAndStatus(String userId, Long bookId, BorrowRecord.BorrowStatus status);

    // Count total times a user has borrowed a specific book
    long countByUserIdAndBookId(String userId, Long bookId);

    // Count currently active borrows for a user
    long countByUserIdAndStatus(String userId, BorrowRecord.BorrowStatus status);
}
