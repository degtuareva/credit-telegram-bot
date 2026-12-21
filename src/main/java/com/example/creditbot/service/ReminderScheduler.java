package com.example.creditbot.service;

import com.example.creditbot.bot.support.TelegramMessageSender;
import com.example.creditbot.domain.PaymentReminder;
import com.example.creditbot.domain.ReminderStatus;
import com.example.creditbot.domain.User;
import com.example.creditbot.repository.PaymentReminderRepository;
import com.example.creditbot.repository.UserRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.List;

@Service
public class ReminderScheduler {

    private static final Logger log =
            LoggerFactory.getLogger(ReminderScheduler.class);

    private static final DateTimeFormatter DATE_TIME_FORMATTER =
            DateTimeFormatter.ofPattern("dd.MM.yyyy HH:mm");

    private final PaymentReminderRepository reminderRepository;
    private final TelegramMessageSender messageSender;
    private final UserRepository userRepository;
    private final PushNotificationService pushNotificationService;

    public ReminderScheduler(
            PaymentReminderRepository reminderRepository,
            TelegramMessageSender messageSender,
            UserRepository userRepository,
            PushNotificationService pushNotificationService
    ) {
        this.reminderRepository = reminderRepository;
        this.messageSender = messageSender;
        this.userRepository = userRepository;
        this.pushNotificationService = pushNotificationService;
    }

    @Scheduled(fixedRate = 60000)
    @Transactional
    public void sendDueReminders() {
        List<PaymentReminder> reminders =
                reminderRepository.findByStatusAndRemindAtLessThanEqual(
                        ReminderStatus.PENDING,
                        LocalDateTime.now()
                );

        for (PaymentReminder reminder : reminders) {
            String text = """
                    🔔 Напоминание о платеже

                    Время напоминания: %s

                    Не забудьте проверить график платежей
                    в кредитном помощнике.
                    """.formatted(
                    reminder.getRemindAt().format(DATE_TIME_FORMATTER)
            );

            // 1. Telegram (отдельный try/catch, чтобы ошибка не блокировала push)
            try {
                messageSender.send(reminder.getTelegramUserId(), text);
            } catch (RuntimeException exception) {
                log.error(
                        "Не удалось отправить Telegram-напоминание {} пользователю {}",
                        reminder.getId(),
                        reminder.getTelegramUserId(),
                        exception
                );
            }

            // 2. Push для Android (отдельный try/catch)
            try {
                User user = null;
                if (reminder.getUserId() != null) {
                    user = userRepository.findById(reminder.getUserId()).orElse(null);
                }
                if (user == null) {
                    user = userRepository.findByTelegramUserId(reminder.getTelegramUserId()).orElse(null);
                }

                if (user != null && user.getFcmToken() != null && !user.getFcmToken().isEmpty()) {
                    pushNotificationService.sendPush(
                            user.getFcmToken(),
                            "Напоминание о платеже",
                            "Не забудьте проверить график платежей."
                    );
                }
            } catch (RuntimeException exception) {
                log.error(
                        "Не удалось отправить push-напоминание {} пользователю {}",
                        reminder.getId(),
                        reminder.getTelegramUserId(),
                        exception
                );
            }

            // 3. Отмечаем как SENT (даже если Telegram упал)
            reminder.setStatus(ReminderStatus.SENT);
            reminderRepository.save(reminder);

            log.info(
                    "Обработано напоминание {} пользователю {}",
                    reminder.getId(),
                    reminder.getTelegramUserId()
            );
        }
    }
}