
package com.appscrip.operations.service;

import com.appscrip.operations.entity.Device;
import com.appscrip.operations.entity.DeviceEvent;
import com.appscrip.operations.entity.Rule;
import com.appscrip.operations.repository.RuleRepository;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Map;

import static org.mockito.Mockito.*;

class RuleEvaluationServiceTest {

    private RuleRepository ruleRepository;
    private IncidentService incidentService;

    private RuleEvaluationService ruleEvaluationService;

    private Device device;
    private DeviceEvent event;

    @BeforeEach
    void setUp() {

        ruleRepository = mock(RuleRepository.class);
        incidentService = mock(IncidentService.class);

        ruleEvaluationService = new RuleEvaluationService(
                ruleRepository,
                incidentService
        );

        device = new Device();
        device.setId(1L);
        device.setDeviceCode("DEVICE-001");

        event = new DeviceEvent();
        event.setEventId("EVENT-101");
        event.setEventType("TEMPERATURE_READING");
    }

    @Test
    void shouldCreateIncidentWhenTemperatureExceedsThreshold() {

        Rule rule = new Rule();
        rule.setRuleType("TEMPERATURE");
        rule.setConditionOperator("GT");
        rule.setThresholdValue(70.0);

        when(ruleRepository.findByEnabledTrue())
                .thenReturn(List.of(rule));

        ruleEvaluationService.evaluateEvent(
                device,
                event,
                Map.of("temperature", 95)
        );

        verify(incidentService).createOrUpdateActiveIncident(
                eq(device),
                eq(rule),
                eq(event),
                eq("High temperature detected"),
                contains("95.0")
        );
    }

    @Test
    void shouldNotCreateIncidentWhenTemperatureIsBelowThreshold() {

        Rule rule = new Rule();
        rule.setRuleType("TEMPERATURE");
        rule.setConditionOperator("GT");
        rule.setThresholdValue(70.0);

        when(ruleRepository.findByEnabledTrue())
                .thenReturn(List.of(rule));

        ruleEvaluationService.evaluateEvent(
                device,
                event,
                Map.of("temperature", 45)
        );

        verify(incidentService, never())
                .createOrUpdateActiveIncident(
                        any(),
                        any(),
                        any(),
                        anyString(),
                        anyString()
                );
    }

    @Test
    void shouldCreateIncidentForMatchingEventType() {

        Rule rule = new Rule();
        rule.setRuleType("EVENT_TYPE");
        rule.setEventType("TEMPERATURE_READING");

        when(ruleRepository.findByEnabledTrue())
                .thenReturn(List.of(rule));

        ruleEvaluationService.evaluateEvent(
                device,
                event,
                Map.of("temperature", 45)
        );

        verify(incidentService).createOrUpdateActiveIncident(
                eq(device),
                eq(rule),
                eq(event),
                eq("Specified event detected"),
                contains("TEMPERATURE_READING")
        );
    }

    @Test
    void shouldNotCreateIncidentForDifferentEventType() {

        Rule rule = new Rule();
        rule.setRuleType("EVENT_TYPE");
        rule.setEventType("HUMIDITY_READING");

        when(ruleRepository.findByEnabledTrue())
                .thenReturn(List.of(rule));

        ruleEvaluationService.evaluateEvent(
                device,
                event,
                Map.of("temperature", 45)
        );

        verify(incidentService, never())
                .createOrUpdateActiveIncident(
                        any(),
                        any(),
                        any(),
                        anyString(),
                        anyString()
                );
    }
}
