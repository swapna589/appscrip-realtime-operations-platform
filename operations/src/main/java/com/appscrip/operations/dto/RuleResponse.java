
package com.appscrip.operations.dto;

import java.time.LocalDateTime;

public record RuleResponse(
        Long id,
        String ruleName,
        String ruleType,
        String conditionOperator,
        Double thresholdValue,
        String eventType,
        Integer offlineDurationSeconds,
        String severity,
        Boolean enabled,
        LocalDateTime createdAt
) {
}
