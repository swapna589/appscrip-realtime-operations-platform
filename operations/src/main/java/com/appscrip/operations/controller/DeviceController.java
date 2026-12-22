package com.appscrip.operations.controller;

import com.appscrip.operations.dto.DeviceRegistrationRequest;
import com.appscrip.operations.dto.DeviceResponse;
import com.appscrip.operations.service.DeviceService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/devices")
@CrossOrigin(origins = "${app.frontend-url:http://localhost:5173}")
public class DeviceController {

    private final DeviceService deviceService;

    public DeviceController(DeviceService deviceService) {
        this.deviceService = deviceService;
    }

    // Register a new device
    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public DeviceResponse registerDevice(
            @Valid @RequestBody DeviceRegistrationRequest request) {

        return deviceService.registerDevice(
                request.deviceCode(),
                request.deviceName(),
                request.location()
        );
    }

    // Get all registered devices
    @GetMapping
    public List<DeviceResponse> getAllDevices() {
        return deviceService.getAllDevices();
    }

    // Get device details using device code
    @GetMapping("/{deviceCode}")
    public DeviceResponse getDeviceByCode(
            @PathVariable String deviceCode) {

        return deviceService.getDeviceByCode(deviceCode);
    }
}