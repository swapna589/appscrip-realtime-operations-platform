
package com.appscrip.operations.dto;

import java.time.LocalDateTime;

public record IncidentResponse(
        Long id,
        String deviceCode,
        String deviceName,
        String ruleName,
        String title,
        String description,
        String severity,
        String status,
        LocalDateTime openedAt,
        LocalDateTime acknowledgedAt,
        LocalDateTime resolvedAt,
        String acknowledgedBy,
        String resolvedBy
) {
}
