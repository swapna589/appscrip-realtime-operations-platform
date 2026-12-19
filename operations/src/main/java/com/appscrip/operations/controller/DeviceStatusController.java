
package com.appscrip.operations.controller;

import com.appscrip.operations.entity.Device;
import com.appscrip.operations.repository.DeviceRepository;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.messaging.simp.SimpMessagingTemplate;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;

import java.time.LocalDateTime;
import java.util.Map;

@RestController
@RequestMapping("/api/devices")
public class DeviceStatusController {

    private final DeviceRepository deviceRepository;
    private final SimpMessagingTemplate messagingTemplate;

    public DeviceStatusController(
            DeviceRepository deviceRepository,
            SimpMessagingTemplate messagingTemplate) {
        this.deviceRepository = deviceRepository;
        this.messagingTemplate = messagingTemplate;
    }

    @PatchMapping("/{deviceCode}/status")
    @Transactional
    public ResponseEntity<?> updateDeviceStatus(
            @PathVariable String deviceCode,
            @RequestBody Map<String, String> request) {

        String status = request.get("status");

        if (status == null ||
                !(status.equalsIgnoreCase("ONLINE")
                        || status.equalsIgnoreCase("OFFLINE"))) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Status must be ONLINE or OFFLINE"
            );
        }

        status = status.toUpperCase();

        Device device = deviceRepository.findByDeviceCode(deviceCode)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Device not found: " + deviceCode
                ));

        boolean changed = !status.equals(device.getStatus());

        device.setStatus(status);

        if ("ONLINE".equals(status)) {
            device.setLastContactAt(LocalDateTime.now());
        }

        deviceRepository.save(device);

        if (changed) {
            Map<String, Object> update = Map.of(
                    "deviceCode", device.getDeviceCode(),
                    "status", device.getStatus(),
                    "message", "Device status changed to " + status,
                    "updatedAt", LocalDateTime.now().toString()
            );

            messagingTemplate.convertAndSend("/topic/devices", (Object) update);
        }

        return ResponseEntity.ok(Map.of(
                "deviceCode", device.getDeviceCode(),
                "status", device.getStatus(),
                "message", "Device status updated successfully"
        ));
    }
}
