package com.appscrip.operations.service;

import com.appscrip.operations.dto.DeviceResponse;
import com.appscrip.operations.entity.Device;
import com.appscrip.operations.repository.DeviceRepository;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;

@Service
public class DeviceService {

    private final DeviceRepository deviceRepository;

    public DeviceService(DeviceRepository deviceRepository) {
        this.deviceRepository = deviceRepository;
    }

    @Transactional
    public DeviceResponse registerDevice(
            String deviceCode,
            String deviceName,
            String location) {

        if (deviceRepository.existsByDeviceCode(deviceCode)) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "Device code already registered"
            );
        }

        Device device = new Device();
        device.setDeviceCode(deviceCode);
        device.setDeviceName(deviceName);
        device.setLocation(location);
        device.setStatus("OFFLINE");

        Device savedDevice = deviceRepository.save(device);

        return mapToResponse(savedDevice);
    }

    @Transactional(readOnly = true)
    public List<DeviceResponse> getAllDevices() {

        return deviceRepository.findAll()
                .stream()
                .map(this::mapToResponse)
                .toList();
    }

    @Transactional(readOnly = true)
    public DeviceResponse getDeviceByCode(String deviceCode) {

        Device device = deviceRepository.findByDeviceCode(deviceCode)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Device not found: " + deviceCode
                ));

        return mapToResponse(device);
    }

    private DeviceResponse mapToResponse(Device device) {

        return new DeviceResponse(
                device.getId(),
                device.getDeviceCode(),
                device.getDeviceName(),
                device.getLocation(),
                device.getStatus(),
                device.getLastContactAt(),
                device.getCreatedAt()
        );
    }
}