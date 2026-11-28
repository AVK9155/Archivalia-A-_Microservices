package com.archivalia.fine.model;

import jakarta.persistence.*;
import java.time.LocalDateTime;

/**
 * Stores email notifications dispatched for overdue books and pending fine payments.
 */
@Entity
@Table(name = "notification_logs")
public class NotificationLog {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false)
    private String userId;

    @Column(nullable = false)
    private String recipientEmail;

    @Column(nullable = false)
    private String type; // OVERDUE_BOOK or PENDING_FINE

    @Column(nullable = false)
    private String subject;

    @Column(length = 1000)
    private String message;

    @Column(nullable = false)
    private String status; // SENT or SIMULATED

    @Column(nullable = false)
    private LocalDateTime sentAt;

    public NotificationLog() {
        this.sentAt = LocalDateTime.now();
    }

    public NotificationLog(String userId, String recipientEmail, String type,
                           String subject, String message, String status) {
        this.userId = userId;
        this.recipientEmail = recipientEmail;
        this.type = type;
        this.subject = subject;
        this.message = message;
        this.status = status;
        this.sentAt = LocalDateTime.now();
    }

    public Long getId() { return id; }
    public String getUserId() { return userId; }
    public String getRecipientEmail() { return recipientEmail; }
    public String getType() { return type; }
    public String getSubject() { return subject; }
    public String getMessage() { return message; }
    public String getStatus() { return status; }
    public LocalDateTime getSentAt() { return sentAt; }
}
