package com.beautyplatform.notifications.presentation.dto;

import com.beautyplatform.notifications.domain.Notification;
import java.time.Instant;

public record NotificationResponse(
        Long id,
        Long userId,
        String type,
        String title,
        String message,
        boolean read,
        String sourceId,
        String channel,
        Instant createdAt
) {
    public static NotificationResponse from(Notification n) {
        return new NotificationResponse(n.getId(), n.getUserId(), n.getType().name(),
                n.getTitle(), n.getMessage(), n.isRead(), n.getSourceId(),
                n.getChannel().name(), n.getCreatedAt());
    }
}
