package com.example.creditbot.web.dto;

import java.time.LocalDateTime;

public record ReminderRequest(Long creditRequestId, LocalDateTime remindAt) {
}
