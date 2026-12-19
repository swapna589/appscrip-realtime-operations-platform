package com.appscrip.operations.dto;

import java.time.LocalDateTime;

public record DeviceResponse(
        Long id,
        String deviceCode,
        String deviceName,
        String location,
        String status,
        LocalDateTime lastContactAt,
        LocalDateTime createdAt
) {
}