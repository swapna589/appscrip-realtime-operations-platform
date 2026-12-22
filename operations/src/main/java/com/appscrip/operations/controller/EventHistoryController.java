
package com.appscrip.operations.controller;

import com.appscrip.operations.repository.DeviceEventRepository;
import org.springframework.web.bind.annotation.CrossOrigin;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/events")
@CrossOrigin(origins = "${app.frontend-url:http://localhost:5173}")
public class EventHistoryController {

    private final DeviceEventRepository eventRepository;

    public EventHistoryController(DeviceEventRepository eventRepository) {
        this.eventRepository = eventRepository;
    }

    @GetMapping("/recent")
    public List<Map<String, Object>> getRecentEvents() {

        return eventRepository.findTop50ByOrderByReceivedAtDesc()
                .stream()
                .map(event -> Map.<String, Object>of(
                        "eventId", event.getEventId(),
                        "deviceCode", event.getDevice().getDeviceCode(),
                        "eventType", event.getEventType(),
                        "processingStatus", event.getProcessingStatus(),
                        "eventTimestamp", event.getEventTimestamp(),
                        "receivedAt", event.getReceivedAt()
                ))
                .toList();
    }
}
