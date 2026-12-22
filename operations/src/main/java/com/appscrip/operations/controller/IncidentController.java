
package com.appscrip.operations.controller;

import com.appscrip.operations.dto.IncidentResponse;
import com.appscrip.operations.service.IncidentService;

import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/incidents")
@CrossOrigin(origins = "${app.frontend-url:http://localhost:5173}")
public class IncidentController {

    private final IncidentService incidentService;

    public IncidentController(IncidentService incidentService) {
        this.incidentService = incidentService;
    }

    @GetMapping
    public List<IncidentResponse> getIncidents(
            @RequestParam(required = false) String status) {

        if (status == null || status.isBlank()) {
            return incidentService.getAllIncidents();
        }

        return incidentService.getIncidentsByStatus(status);
    }

    @PatchMapping("/{id}/acknowledge")
    public IncidentResponse acknowledge(
            @PathVariable Long id,
            @RequestParam(defaultValue = "operator") String operator) {

        return incidentService.acknowledgeIncident(id, operator);
    }

    @PatchMapping("/{id}/resolve")
    public IncidentResponse resolve(
            @PathVariable Long id,
            @RequestParam(defaultValue = "operator") String operator) {

        return incidentService.resolveIncident(id, operator);
    }
}
