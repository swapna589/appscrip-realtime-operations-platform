package com.appscrip.operations.controller;

import com.appscrip.operations.dto.EventRequest;
import com.appscrip.operations.dto.EventResponse;
import com.appscrip.operations.service.EventService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/events")
@CrossOrigin(origins = "${app.frontend-url:http://localhost:5173}")
public class EventController {

    private final EventService eventService;

    public EventController(EventService eventService) {
        this.eventService = eventService;
    }

    // Receive an event from a registered device
    @PostMapping("/device/{deviceCode}")
    public ResponseEntity<EventResponse> ingestEvent(
            @PathVariable String deviceCode,
            @Valid @RequestBody EventRequest request) {

        EventResponse response = eventService.ingestEvent(
                deviceCode,
                request
        );

        if (response.duplicate()) {
            return ResponseEntity.ok(response);
        }

        return ResponseEntity.status(HttpStatus.CREATED)
                .body(response);
    }
}