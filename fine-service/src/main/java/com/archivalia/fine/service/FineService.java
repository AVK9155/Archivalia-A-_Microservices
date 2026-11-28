package com.archivalia.fine.service;

import com.archivalia.fine.model.Fine;
import com.archivalia.fine.repository.FineRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.time.LocalDate;
import java.util.List;
import java.util.Map;

/**
 * FINE SERVICE - Business logic for fine calculation and management.
 *
 * Fine Rate: Rs. 5 per overdue day (configurable in application.yml)
 *
 * This service is CALLED BY Borrow Service via Feign Client when:
 * - A book is returned late (overdue)
 *
 * Users can also:
 * - View their fines
 * - Pay their fines
 * - Get total pending fine amount
 */
@Service
public class FineService {

    @Autowired
    private FineRepository fineRepository;

    @Autowired
    private FineNotificationService fineNotificationService;

    @Value("${fine.rate-per-day}")
    private Double ratePerDay;

    /**
     * CREATE a fine for late return.
     * Called automatically by Borrow Service when book is returned late.
     */
    public Fine createFine(String userId, Long bookId, String bookTitle,
                           Long borrowRecordId, Long overdueDays) {
        Fine fine = new Fine(userId, bookId, bookTitle, borrowRecordId, overdueDays, ratePerDay);
        Fine saved = fineRepository.save(fine);
        System.out.println(">>> Fine created: User=" + userId + ", Book=" + bookTitle +
                ", Days=" + overdueDays + ", Amount=Rs." + fine.getAmount());
        fineNotificationService.notifyNewFine(saved);
        return saved;
    }

    /**
     * GET all fines for a user.
     */
    public List<Fine> getUserFines(String userId) {
        return fineRepository.findByUserId(userId);
    }

    /**
     * GET only pending (unpaid) fines for a user.
     */
    public List<Fine> getPendingFines(String userId) {
        return fineRepository.findByUserIdAndStatus(userId, Fine.FineStatus.PENDING);
    }

    /**
     * PAY a fine - mark it as paid.
     */
    public Fine payFine(Long fineId) {
        Fine fine = fineRepository.findById(fineId)
                .orElseThrow(() -> new RuntimeException("Fine not found: " + fineId));

        if (fine.getStatus() == Fine.FineStatus.PAID) {
            throw new RuntimeException("Fine already paid");
        }

        fine.setStatus(Fine.FineStatus.PAID);
        fine.setPaidDate(LocalDate.now());
        return fineRepository.save(fine);
    }

    /**
     * GET total pending fine amount for a user.
     */
    public Double getTotalPendingAmount(String userId) {
        Double total = fineRepository.getTotalPendingFines(userId);
        return total != null ? total : 0.0;
    }

    /**
     * GET all fines in the system (admin function).
     */
    public List<Fine> getAllFines() {
        return fineRepository.findAll();
    }

    /**
     * DELETE / waive a fine record (admin function).
     */
    public void deleteFine(Long fineId) {
        fineRepository.deleteById(fineId);
    }

    /**
     * Calculate fine amount for given overdue days (without creating a record).
     * Useful for preview before actual return.
     */
    public Map<String, Object> calculateFine(Long overdueDays) {
        double amount = overdueDays * ratePerDay;
        return Map.of(
                "overdueDays", overdueDays,
                "ratePerDay", ratePerDay,
                "totalAmount", amount,
                "currency", "INR"
        );
    }
}
