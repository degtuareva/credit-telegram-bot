package com.example.creditbot.domain;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.LocalDateTime;

@Setter
@Getter
@Entity
@NoArgsConstructor
@Table(name = "payment_reminders")
public class PaymentReminder {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "telegram_user_id", nullable = false)
    private Long telegramUserId;


    @Column(name = "user_id")
    private Long userId;

    @Column(name = "credit_request_id")
    private Long creditRequestId;

    @Column(name = "remind_at", nullable = false)
    private LocalDateTime remindAt;


    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private ReminderStatus status;

    @Column(nullable = false)
    private LocalDateTime createdAt;

    public PaymentReminder(
            Long telegramUserId,
            Long creditRequestId,
            LocalDateTime remindAt
    ) {
        this.telegramUserId = telegramUserId;
        this.creditRequestId = creditRequestId;
        this.remindAt = remindAt;
        this.status = ReminderStatus.PENDING;
        this.createdAt = LocalDateTime.now();
    }
}