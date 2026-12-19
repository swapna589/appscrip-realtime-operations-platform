
package com.appscrip.operations.dto;

import java.time.LocalDateTime;

public record IncidentLiveUpdate(
        Long incidentId,
        String deviceCode,
        String title,
        String description,
        String severity,
        String status,
        LocalDateTime openedAt,
        LocalDateTime acknowledgedAt,
        LocalDateTime resolvedAt,
        String updateType
) {
}
