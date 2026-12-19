
package com.appscrip.operations.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Positive;

public record RuleRequest(

        @NotBlank(message = "Rule name is required")
        String ruleName,

        @NotBlank(message = "Rule type is required")
        String ruleType,

        String conditionOperator,

        Double thresholdValue,

        String eventType,

        @Positive(message = "Offline duration must be positive")
        Integer offlineDurationSeconds,

        @NotBlank(message = "Severity is required")
        String severity

) {
}
