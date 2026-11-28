package com.archivalia.fine.service;

import com.archivalia.fine.client.BorrowClient;
import com.archivalia.fine.model.Fine;
import com.archivalia.fine.model.NotificationLog;
import com.archivalia.fine.repository.FineRepository;
import com.archivalia.fine.repository.NotificationLogRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/**
 * FINE NOTIFICATION SERVICE - Automated email notifications for overdue books and pending fines.
 *
 * Runs automatically on a schedule (@Scheduled) and also supports on-demand triggers.
 * Uses JavaMailSender when SMTP is configured, and falls back to logged demo dispatch
 * when running locally without SMTP credentials.
 */
@Service
public class FineNotificationService {

    @Autowired
    private FineRepository fineRepository;

    @Autowired
    private NotificationLogRepository notificationLogRepository;

    @Autowired
    private BorrowClient borrowClient;

    @Autowired(required = false)
    private JavaMailSender mailSender;

    @Value("${notification.email.enabled:false}")
    private boolean emailEnabled;

    @Value("${notification.email.from:noreply@archivalia.edu}")
    private String fromEmail;

    @Value("${notification.email.default-domain:archivalia.edu}")
    private String defaultDomain;

    @Value("${spring.mail.host:}")
    private String mailHost;

    /**
     * Scheduled sweep: notifies users about pending fines and overdue books.
     */
    @Scheduled(fixedRateString = "${notification.schedule-ms:60000}")
    public List<NotificationLog> sendAutomatedNotifications() {
        List<NotificationLog> dispatched = new ArrayList<>();

        // 1. Notify users with PENDING fines
        List<Fine> pendingFines = fineRepository.findByStatus(Fine.FineStatus.PENDING);
        for (Fine fine : pendingFines) {
            String subject = "Archivalia Reminder: Pending Fine of Rs. " + fine.getAmount();
            String body = "Hello " + fine.getUserId() + ",\n\n"
                    + "You have a pending late-return fine of Rs. " + fine.getAmount()
                    + " for \"" + fine.getBookTitle() + "\" (" + fine.getOverdueDays() + " day(s) overdue).\n"
                    + "Please settle your payment via the Archivalia Portal.\n\nRegards,\nArchivalia Library";
            dispatched.add(dispatchEmail(fine.getUserId(), null, "PENDING_FINE", subject, body));
        }

        // 2. Notify users with OVERDUE borrowed books (via BORROW-SERVICE Feign client)
        try {
            List<Map<String, Object>> overdueRecords = borrowClient.getOverdueRecords();
            for (Map<String, Object> record : overdueRecords) {
                String userId = String.valueOf(record.getOrDefault("userId", "unknown"));
                String bookTitle = String.valueOf(record.getOrDefault("bookTitle", "Book"));
                String dueDate = String.valueOf(record.getOrDefault("dueDate", "N/A"));
                String subject = "Archivalia Alert: Overdue Book \"" + bookTitle + "\"";
                String body = "Hello " + userId + ",\n\n"
                        + "Your borrowed book \"" + bookTitle + "\" was due on " + dueDate + ".\n"
                        + "Please return it immediately to avoid additional Rs. 5/day late fees.\n\n"
                        + "Regards,\nArchivalia Library";
                dispatched.add(dispatchEmail(userId, null, "OVERDUE_BOOK", subject, body));
            }
        } catch (Exception e) {
            System.out.println(">>> [FineNotification] Could not fetch overdue records from BORROW-SERVICE: " + e.getMessage());
        }

        return dispatched;
    }

    /**
     * Immediate notification triggered when a new fine is created.
     */
    public NotificationLog notifyNewFine(Fine fine) {
        String subject = "Archivalia Fine Notice: Rs. " + fine.getAmount() + " Charged";
        String body = "Hello " + fine.getUserId() + ",\n\n"
                + "A fine of Rs. " + fine.getAmount() + " has been recorded for \"" + fine.getBookTitle()
                + "\" (" + fine.getOverdueDays() + " day(s) overdue at Rs. 5/day).\n"
                + "Please pay via the Archivalia Portal.\n\nRegards,\nArchivalia Library";
        return dispatchEmail(fine.getUserId(), null, "PENDING_FINE", subject, body);
    }

    /**
     * Send on-demand notification for a specific user (pending fines + overdue books).
     */
    public List<NotificationLog> sendNotificationForUser(String userId, String customEmail) {
        List<NotificationLog> dispatched = new ArrayList<>();
        List<Fine> userPending = fineRepository.findByUserIdAndStatus(userId, Fine.FineStatus.PENDING);

        if (userPending.isEmpty()) {
            String subject = "Archivalia Account Update";
            String body = "Hello " + userId + ",\n\nYou have no pending fines at this time.\n\nRegards,\nArchivalia Library";
            dispatched.add(dispatchEmail(userId, customEmail, "PENDING_FINE", subject, body));
            return dispatched;
        }

        for (Fine fine : userPending) {
            String subject = "Archivalia Reminder: Pending Fine of Rs. " + fine.getAmount();
            String body = "Hello " + userId + ",\n\n"
                    + "Pending fine of Rs. " + fine.getAmount() + " for \"" + fine.getBookTitle()
                    + "\" (" + fine.getOverdueDays() + " day(s) overdue).\n\nRegards,\nArchivalia Library";
            dispatched.add(dispatchEmail(userId, customEmail, "PENDING_FINE", subject, body));
        }
        return dispatched;
    }

    public List<NotificationLog> getNotificationHistory() {
        return notificationLogRepository.findAllByOrderBySentAtDesc();
    }

    public List<NotificationLog> getUserNotificationHistory(String userId) {
        return notificationLogRepository.findByUserIdOrderBySentAtDesc(userId);
    }

    private NotificationLog dispatchEmail(String userId, String customEmail, String type,
                                          String subject, String body) {
        String recipient = (customEmail != null && !customEmail.isBlank())
                ? customEmail
                : userId + "@" + defaultDomain;

        String status = "SIMULATED";
        if (emailEnabled && mailSender != null && mailHost != null && !mailHost.isBlank()) {
            try {
                SimpleMailMessage mail = new SimpleMailMessage();
                mail.setFrom(fromEmail);
                mail.setTo(recipient);
                mail.setSubject(subject);
                mail.setText(body);
                mailSender.send(mail);
                status = "SENT";
            } catch (Exception e) {
                status = "SIMULATED";
                System.out.println(">>> [FineNotification] SMTP fallback to simulated log: " + e.getMessage());
            }
        }

        System.out.println(">>> [EMAIL " + status + "] To: " + recipient + " | Subject: " + subject);
        return notificationLogRepository.save(
                new NotificationLog(userId, recipient, type, subject, body, status)
        );
    }
}
