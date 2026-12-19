package com.appscrip.operations.dto;

import java.time.LocalDateTime;

public record EventResponse(
        String eventId,
        String deviceCode,
        String eventType,
        String processingStatus,
        boolean duplicate,
        String message,
        LocalDateTime receivedAt
) {
}