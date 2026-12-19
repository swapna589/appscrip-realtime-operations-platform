
package com.appscrip.operations.service;

import com.appscrip.operations.dto.IncidentResponse;
import com.appscrip.operations.entity.Device;
import com.appscrip.operations.entity.DeviceEvent;
import com.appscrip.operations.entity.Incident;
import com.appscrip.operations.entity.IncidentEvent;
import com.appscrip.operations.entity.Notification;
import com.appscrip.operations.entity.Rule;

import com.appscrip.operations.repository.IncidentEventRepository;
import com.appscrip.operations.repository.IncidentRepository;
import com.appscrip.operations.repository.NotificationRepository;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.time.LocalDateTime;
import java.util.List;

@Service
public class IncidentService {

    private final IncidentRepository incidentRepository;
    private final IncidentEventRepository incidentEventRepository;
    private final NotificationRepository notificationRepository;
    private final LiveUpdateService liveUpdateService;

    public IncidentService(
            IncidentRepository incidentRepository,
            IncidentEventRepository incidentEventRepository,
            NotificationRepository notificationRepository,
            LiveUpdateService liveUpdateService) {

        this.incidentRepository = incidentRepository;
        this.incidentEventRepository = incidentEventRepository;
        this.notificationRepository = notificationRepository;
        this.liveUpdateService = liveUpdateService;
    }

    @Transactional
    public Incident createOrUpdateActiveIncident(
            Device device,
            Rule rule,
            DeviceEvent event,
            String title,
            String description) {

        String dedupKey = device.getId() + ":" + rule.getId();

        Incident incident = incidentRepository
                .findByActiveDedupKey(dedupKey)
                .orElse(null);

        boolean created = false;
        boolean eventAssociated = false;

        if (incident == null) {

            incident = new Incident();
            incident.setDevice(device);
            incident.setRule(rule);
            incident.setTitle(title);
            incident.setDescription(description);
            incident.setSeverity(rule.getSeverity());
            incident.setStatus("OPEN");
            incident.setActiveDedupKey(dedupKey);
            incident.setOpenedAt(LocalDateTime.now());

            incident = incidentRepository.save(incident);
            created = true;

            Notification notification = new Notification();
            notification.setIncident(incident);
            notification.setRecipient("OPERATOR");
            notification.setMessage(
                    "New " + rule.getSeverity() + " incident: " + title
            );
            notification.setChannel("IN_APP");
            notification.setStatus("PENDING");
            notification.setRetryCount(0);

            notificationRepository.save(notification);
        }

        if (event != null &&
                !incidentEventRepository.existsByIncident_IdAndEvent_Id(
                        incident.getId(),
                        event.getId())) {

            IncidentEvent incidentEvent = new IncidentEvent();
            incidentEvent.setIncident(incident);
            incidentEvent.setEvent(event);

            incidentEventRepository.save(incidentEvent);
            eventAssociated = true;
        }

        if (created) {
            liveUpdateService.publishIncident(incident, "INCIDENT_CREATED");
        } else if (eventAssociated) {
            liveUpdateService.publishIncident(incident, "INCIDENT_UPDATED");
        }

        return incident;
    }

    public List<IncidentResponse> getAllIncidents() {

        return incidentRepository.findTop50ByOrderByOpenedAtDesc()
                .stream()
                .map(this::toResponse)
                .toList();
    }

    public List<IncidentResponse> getIncidentsByStatus(String status) {

        return incidentRepository.findByStatusOrderByOpenedAtDesc(
                        status.toUpperCase()
                )
                .stream()
                .map(this::toResponse)
                .toList();
    }

    @Transactional
    public IncidentResponse acknowledgeIncident(Long id, String operator) {

        Incident incident = getIncident(id);

        if ("RESOLVED".equalsIgnoreCase(incident.getStatus())) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "A resolved incident cannot be acknowledged"
            );
        }

        incident.setStatus("ACKNOWLEDGED");
        incident.setAcknowledgedAt(LocalDateTime.now());
        incident.setAcknowledgedBy(operator);

        incident = incidentRepository.save(incident);

        liveUpdateService.publishIncident(
                incident,
                "INCIDENT_ACKNOWLEDGED"
        );

        return toResponse(incident);
    }

    @Transactional
    public IncidentResponse resolveIncident(Long id, String operator) {

        Incident incident = getIncident(id);

        if ("RESOLVED".equalsIgnoreCase(incident.getStatus())) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Incident is already resolved"
            );
        }

        incident.setStatus("RESOLVED");
        incident.setResolvedAt(LocalDateTime.now());
        incident.setResolvedBy(operator);

        // Release active deduplication key.
        incident.setActiveDedupKey(null);

        incident = incidentRepository.save(incident);

        liveUpdateService.publishIncident(
                incident,
                "INCIDENT_RESOLVED"
        );

        return toResponse(incident);
    }

    private Incident getIncident(Long id) {

        return incidentRepository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Incident not found"
                ));
    }

    private IncidentResponse toResponse(Incident incident) {

        return new IncidentResponse(
                incident.getId(),
                incident.getDevice().getDeviceCode(),
                incident.getDevice().getDeviceName(),
                incident.getRule().getRuleName(),
                incident.getTitle(),
                incident.getDescription(),
                incident.getSeverity(),
                incident.getStatus(),
                incident.getOpenedAt(),
                incident.getAcknowledgedAt(),
                incident.getResolvedAt(),
                incident.getAcknowledgedBy(),
                incident.getResolvedBy()
        );
    }
}
