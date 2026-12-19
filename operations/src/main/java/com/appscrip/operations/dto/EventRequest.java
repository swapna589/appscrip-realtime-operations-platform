package com.appscrip.operations.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

import java.time.LocalDateTime;
import java.util.Map;

public record EventRequest(

        @NotBlank(message = "Event ID is required")
        String eventId,

        @NotBlank(message = "Event type is required")
        String eventType,

        @NotNull(message = "Event timestamp is required")
        LocalDateTime eventTimestamp,

        @NotNull(message = "Event payload is required")
        Map<String, Object> payload
) {
}