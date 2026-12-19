package com.appscrip.operations.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record DeviceRegistrationRequest(

        @NotBlank(message = "Device code is required")
        @Size(max = 100)
        String deviceCode,

        @NotBlank(message = "Device name is required")
        @Size(max = 150)
        String deviceName,

        @NotBlank(message = "Device location is required")
        @Size(max = 150)
        String location
) {
}