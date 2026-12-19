
package com.appscrip.operations.service;

import com.appscrip.operations.dto.DeviceStatusLiveUpdate;
import com.appscrip.operations.dto.EventLiveUpdate;
import com.appscrip.operations.dto.IncidentLiveUpdate;
import com.appscrip.operations.entity.DeviceEvent;
import com.appscrip.operations.entity.Incident;

import org.springframework.messaging.simp.SimpMessagingTemplate;
import org.springframework.stereotype.Service;

@Service
public class LiveUpdateService {

    private final SimpMessagingTemplate messagingTemplate;

    public LiveUpdateService(SimpMessagingTemplate messagingTemplate) {
        this.messagingTemplate = messagingTemplate;
    }

    public void publishEvent(DeviceEvent event, String message) {

        EventLiveUpdate update = new EventLiveUpdate(
                event.getEventId(),
                event.getDevice().getDeviceCode(),
                event.getEventType(),
                event.getProcessingStatus(),
                event.getEventTimestamp(),
                event.getReceivedAt(),
                message
        );

        messagingTemplate.convertAndSend("/topic/events", update);
    }

    public void publishIncident(Incident incident, String updateType) {

        IncidentLiveUpdate update = new IncidentLiveUpdate(
                incident.getId(),
                incident.getDevice().getDeviceCode(),
                incident.getTitle(),
                incident.getDescription(),
                incident.getSeverity(),
                incident.getStatus(),
                incident.getOpenedAt(),
                incident.getAcknowledgedAt(),
                incident.getResolvedAt(),
                updateType
        );

        messagingTemplate.convertAndSend("/topic/incidents", update);
    }

    public void publishDeviceStatus(
            String deviceCode,
            String status,
            String message) {

        messagingTemplate.convertAndSend(
                "/topic/devices",
                new DeviceStatusLiveUpdate(deviceCode, status, message)
        );
    }
}
