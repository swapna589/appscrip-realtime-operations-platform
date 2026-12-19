
package com.appscrip.operations.service;

import com.appscrip.operations.entity.Device;
import com.appscrip.operations.entity.DeviceEvent;
import com.appscrip.operations.entity.Rule;
import com.appscrip.operations.repository.RuleRepository;

import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Map;

@Service
public class RuleEvaluationService {

    private final RuleRepository ruleRepository;
    private final IncidentService incidentService;

    public RuleEvaluationService(
            RuleRepository ruleRepository,
            IncidentService incidentService) {

        this.ruleRepository = ruleRepository;
        this.incidentService = incidentService;
    }

    public void evaluateEvent(
            Device device,
            DeviceEvent event,
            Map<String, Object> payload) {

        List<Rule> rules = ruleRepository.findByEnabledTrue();

        for (Rule rule : rules) {

            if ("TEMPERATURE".equalsIgnoreCase(rule.getRuleType())) {

                Object value = payload.get("temperature");

                if (value instanceof Number number) {

                    double temperature = number.doubleValue();

                    if (matchesCondition(
                            temperature,
                            rule.getConditionOperator(),
                            rule.getThresholdValue())) {

                        incidentService.createOrUpdateActiveIncident(
                                device,
                                rule,
                                event,
                                "High temperature detected",
                                "Device " + device.getDeviceCode()
                                        + " reported temperature "
                                        + temperature
                                        + ". Configured threshold: "
                                        + rule.getThresholdValue()
                        );
                    }
                }
            }

            else if ("EVENT_TYPE".equalsIgnoreCase(rule.getRuleType())) {

                if (rule.getEventType() != null &&
                        rule.getEventType().equalsIgnoreCase(event.getEventType())) {

                    incidentService.createOrUpdateActiveIncident(
                            device,
                            rule,
                            event,
                            "Specified event detected",
                            "Device " + device.getDeviceCode()
                                    + " generated event type "
                                    + event.getEventType()
                    );
                }
            }
        }
    }

    private boolean matchesCondition(
            double actual,
            String operator,
            Double threshold) {

        if (operator == null || threshold == null) {
            return false;
        }

        return switch (operator.toUpperCase()) {
            case "GT" -> actual > threshold;
            case "GTE" -> actual >= threshold;
            case "LT" -> actual < threshold;
            case "LTE" -> actual <= threshold;
            case "EQ" -> Double.compare(actual, threshold) == 0;
            default -> false;
        };
    }
}
