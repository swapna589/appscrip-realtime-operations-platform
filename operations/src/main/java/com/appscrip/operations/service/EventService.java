
package com.appscrip.operations.service;

import com.appscrip.operations.dto.EventRequest;
import com.appscrip.operations.dto.EventResponse;
import com.appscrip.operations.entity.Device;
import com.appscrip.operations.entity.DeviceEvent;
import com.appscrip.operations.repository.DeviceEventRepository;
import com.appscrip.operations.repository.DeviceRepository;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import tools.jackson.core.JacksonException;
import tools.jackson.databind.json.JsonMapper;

@Service
public class EventService {

    private final DeviceRepository deviceRepository;
    private final DeviceEventRepository deviceEventRepository;
    private final JsonMapper jsonMapper;
    private final RuleEvaluationService ruleEvaluationService;
    private final LiveUpdateService liveUpdateService;

    public EventService(
            DeviceRepository deviceRepository,
            DeviceEventRepository deviceEventRepository,
            JsonMapper jsonMapper,
            RuleEvaluationService ruleEvaluationService,
            LiveUpdateService liveUpdateService) {

        this.deviceRepository = deviceRepository;
        this.deviceEventRepository = deviceEventRepository;
        this.jsonMapper = jsonMapper;
        this.ruleEvaluationService = ruleEvaluationService;
        this.liveUpdateService = liveUpdateService;
    }

    @Transactional
    public EventResponse ingestEvent(String deviceCode, EventRequest request) {

        Device device = deviceRepository.findByDeviceCode(deviceCode)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Device not found: " + deviceCode
                ));

        // Check duplicate delivery.
        boolean duplicate = deviceEventRepository
                .existsByDevice_IdAndEventId(
                        device.getId(),
                        request.eventId()
                );

        if (duplicate) {
            return new EventResponse(
                    request.eventId(),
                    deviceCode,
                    request.eventType(),
                    "DUPLICATE",
                    true,
                    "Event already received",
                    null
            );
        }

        // Convert event payload to JSON.
        String payloadJson;

        try {
            payloadJson = jsonMapper.writeValueAsString(request.payload());
        } catch (JacksonException exception) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Invalid event payload",
                    exception
            );
        }

        // Create event.
        DeviceEvent event = new DeviceEvent();

        event.setEventId(request.eventId());
        event.setDevice(device);
        event.setEventType(request.eventType());
        event.setEventTimestamp(request.eventTimestamp());
        event.setPayload(payloadJson);
        event.setProcessingStatus("PENDING");

        DeviceEvent savedEvent = deviceEventRepository.save(event);

        // Update device's last contact time.
        device.setStatus("ONLINE");
        device.setLastContactAt(savedEvent.getReceivedAt());

        deviceRepository.save(device);

        // Publish device status.
        liveUpdateService.publishDeviceStatus(
                device.getDeviceCode(),
                "ONLINE",
                "Device sent a new event"
        );

        // Evaluate event against enabled rules.
        ruleEvaluationService.evaluateEvent(
                device,
                savedEvent,
                request.payload()
        );

        // Mark event as processed.
        savedEvent.setProcessingStatus("PROCESSED");
        savedEvent = deviceEventRepository.save(savedEvent);

        // Publish the processed event.
        liveUpdateService.publishEvent(
                savedEvent,
                "Event received and processed successfully"
        );

        return new EventResponse(
                savedEvent.getEventId(),
                device.getDeviceCode(),
                savedEvent.getEventType(),
                savedEvent.getProcessingStatus(),
                false,
                "Event received and processed successfully",
                savedEvent.getReceivedAt()
        );
    }
}
