
package com.appscrip.operations.service;

import com.appscrip.operations.dto.RuleRequest;
import com.appscrip.operations.entity.Rule;
import com.appscrip.operations.repository.RuleRepository;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;
import java.util.Locale;

@Service
public class RuleService {

    private final RuleRepository ruleRepository;

    public RuleService(RuleRepository ruleRepository) {
        this.ruleRepository = ruleRepository;
    }

    @Transactional
    public Rule createRule(RuleRequest request) {

        String type = request.ruleType().trim().toUpperCase(Locale.ROOT);

        if (!List.of("TEMPERATURE", "OFFLINE", "EVENT_TYPE").contains(type)) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Rule type must be TEMPERATURE, OFFLINE or EVENT_TYPE"
            );
        }

        if (type.equals("TEMPERATURE")) {
            if (request.thresholdValue() == null ||
                    request.conditionOperator() == null ||
                    !List.of("GT", "GTE", "LT", "LTE", "EQ")
                            .contains(request.conditionOperator().toUpperCase(Locale.ROOT))) {
                throw new ResponseStatusException(
                        HttpStatus.BAD_REQUEST,
                        "Temperature rules require a threshold and operator: GT, GTE, LT, LTE or EQ"
                );
            }
        }

        if (type.equals("OFFLINE") &&
                (request.offlineDurationSeconds() == null ||
                        request.offlineDurationSeconds() <= 0)) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Offline rules require a positive duration in seconds"
            );
        }

        if (type.equals("EVENT_TYPE") &&
                (request.eventType() == null || request.eventType().isBlank())) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Event type is required for EVENT_TYPE rules"
            );
        }

        Rule rule = new Rule();
        rule.setRuleName(request.ruleName().trim());
        rule.setRuleType(type);
        rule.setConditionOperator(
                request.conditionOperator() == null
                        ? null
                        : request.conditionOperator().toUpperCase(Locale.ROOT)
        );
        rule.setThresholdValue(request.thresholdValue());
        rule.setEventType(request.eventType());
        rule.setOfflineDurationSeconds(request.offlineDurationSeconds());
        rule.setSeverity(request.severity().trim().toUpperCase(Locale.ROOT));
        rule.setEnabled(true);

        return ruleRepository.save(rule);
    }

    public List<Rule> getAllRules() {
        return ruleRepository.findAll();
    }

    @Transactional
    public Rule updateRuleStatus(Long id, boolean enabled) {

        Rule rule = ruleRepository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Rule not found"
                ));

        rule.setEnabled(enabled);
        return ruleRepository.save(rule);
    }
}
