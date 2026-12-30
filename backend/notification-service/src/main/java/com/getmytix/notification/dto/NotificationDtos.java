package com.getmytix.notification.dto;

import com.getmytix.notification.entity.Notification;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

import java.time.Instant;

public final class NotificationDtos {
    private NotificationDtos() { }

    /** Internal/admin creation (demo + manual announcements). */
    public record CreateNotificationRequest(
            @NotNull Long userId,
            @NotBlank String type,
            @NotBlank String title,
            String message) { }

    public record NotificationResponse(Long id, Long userId, String type, String title,
                                       String message, boolean read, Instant createdAt) {
        public static NotificationResponse from(Notification n) {
            return new NotificationResponse(n.getId(), n.getUserId(), n.getType(), n.getTitle(),
                    n.getMessage(), n.isReadFlag(), n.getCreatedAt());
        }
    }
}
