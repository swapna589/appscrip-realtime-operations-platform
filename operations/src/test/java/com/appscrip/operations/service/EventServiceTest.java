
package com.appscrip.operations.service;

import com.appscrip.operations.dto.EventRequest;
import com.appscrip.operations.dto.EventResponse;
import com.appscrip.operations.entity.Device;
import com.appscrip.operations.entity.DeviceEvent;
import com.appscrip.operations.repository.DeviceEventRepository;
import com.appscrip.operations.repository.DeviceRepository;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.web.server.ResponseStatusException;

import tools.jackson.databind.json.JsonMapper;

import java.time.LocalDateTime;
import java.util.Map;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

class EventServiceTest {

    private DeviceRepository deviceRepository;
    private DeviceEventRepository deviceEventRepository;
    private JsonMapper jsonMapper;
    private RuleEvaluationService ruleEvaluationService;
    private LiveUpdateService liveUpdateService;

    private EventService eventService;

    @BeforeEach
    void setUp() {

        deviceRepository = mock(DeviceRepository.class);
        deviceEventRepository = mock(DeviceEventRepository.class);
        jsonMapper = mock(JsonMapper.class);
        ruleEvaluationService = mock(RuleEvaluationService.class);
        liveUpdateService = mock(LiveUpdateService.class);

        eventService = new EventService(
                deviceRepository,
                deviceEventRepository,
                jsonMapper,
                ruleEvaluationService,
                liveUpdateService
        );
    }

    @Test
    void shouldProcessNewEventSuccessfully() throws Exception {

        Device device = new Device();
        device.setId(1L);
        device.setDeviceCode("DEVICE-001");

        EventRequest request = new EventRequest(
                "EVENT-101",
                "TEMPERATURE_READING",
                LocalDateTime.now(),
                Map.of("temperature", 45)
        );

        when(deviceRepository.findByDeviceCode("DEVICE-001"))
                .thenReturn(Optional.of(device));

        when(deviceEventRepository.existsByDevice_IdAndEventId(
                1L, "EVENT-101"
        )).thenReturn(false);

        when(jsonMapper.writeValueAsString(request.payload()))
                .thenReturn("{\"temperature\":45}");

        when(deviceEventRepository.save(any(DeviceEvent.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        EventResponse response =
                eventService.ingestEvent("DEVICE-001", request);

        assertEquals("EVENT-101", response.eventId());
        assertEquals("DEVICE-001", response.deviceCode());
        assertEquals("PROCESSED", response.processingStatus());
        assertFalse(response.duplicate());

        assertEquals("ONLINE", device.getStatus());

        verify(deviceEventRepository, times(2))
                .save(any(DeviceEvent.class));

        verify(ruleEvaluationService).evaluateEvent(
                eq(device),
                any(DeviceEvent.class),
                eq(request.payload())
        );

        verify(liveUpdateService).publishDeviceStatus(
                "DEVICE-001",
                "ONLINE",
                "Device sent a new event"
        );

        verify(liveUpdateService).publishEvent(
                any(DeviceEvent.class),
                anyString()
        );
    }

    @Test
    void shouldRejectDuplicateEvent() {

        Device device = new Device();
        device.setId(1L);
        device.setDeviceCode("DEVICE-001");

        EventRequest request = new EventRequest(
                "EVENT-101",
                "TEMPERATURE_READING",
                LocalDateTime.now(),
                Map.of("temperature", 45)
        );

        when(deviceRepository.findByDeviceCode("DEVICE-001"))
                .thenReturn(Optional.of(device));

        when(deviceEventRepository.existsByDevice_IdAndEventId(
                1L, "EVENT-101"
        )).thenReturn(true);

        EventResponse response =
                eventService.ingestEvent("DEVICE-001", request);

        assertTrue(response.duplicate());
        assertEquals("DUPLICATE", response.processingStatus());
        assertEquals("Event already received", response.message());

        verify(deviceEventRepository, never())
                .save(any(DeviceEvent.class));

        verify(ruleEvaluationService, never())
                .evaluateEvent(any(), any(), any());

        verify(liveUpdateService, never())
                .publishEvent(any(), anyString());
    }

    @Test
    void shouldThrowExceptionWhenDeviceDoesNotExist() {

        EventRequest request = new EventRequest(
                "EVENT-102",
                "TEMPERATURE_READING",
                LocalDateTime.now(),
                Map.of("temperature", 45)
        );

        when(deviceRepository.findByDeviceCode("UNKNOWN"))
                .thenReturn(Optional.empty());

        ResponseStatusException exception = assertThrows(
                ResponseStatusException.class,
                () -> eventService.ingestEvent("UNKNOWN", request)
        );

        assertEquals(404, exception.getStatusCode().value());

        verify(deviceEventRepository, never())
                .save(any(DeviceEvent.class));
    }
}
