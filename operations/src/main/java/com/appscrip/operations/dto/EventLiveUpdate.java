
package com.appscrip.operations.dto;

import java.time.LocalDateTime;

public record EventLiveUpdate(
        String eventId,
        String deviceCode,
        String eventType,
        String processingStatus,
        LocalDateTime eventTimestamp,
        LocalDateTime receivedAt,
        String message
) {
}
