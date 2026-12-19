
package com.appscrip.operations.dto;

import java.time.LocalDateTime;

public record DeviceStatusLiveUpdate(
        String deviceCode,
        String status,
        String message,
        LocalDateTime updatedAt
) {
    public DeviceStatusLiveUpdate(
            String deviceCode,
            String status,
            String message) {
        this(deviceCode, status, message, LocalDateTime.now());
    }
}
