
package com.appscrip.operations.entity;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.LocalDateTime;

@Entity
@Table(name = "rules")
@Getter
@Setter
@NoArgsConstructor
public class Rule {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, length = 150)
    private String ruleName;

    // TEMPERATURE, OFFLINE, EVENT_TYPE
    @Column(nullable = false, length = 30)
    private String ruleType;

    // GREATER_THAN, LESS_THAN, EQUALS
    @Column(length = 30)
    private String conditionOperator;

    private Double thresholdValue;

    @Column(length = 100)
    private String eventType;

    private Integer offlineDurationSeconds;

    @Column(nullable = false, length = 20)
    private String severity = "MEDIUM";

    @Column(nullable = false)
    private boolean enabled = true;

    private LocalDateTime createdAt;

    @PrePersist
    protected void onCreate() {
        createdAt = LocalDateTime.now();
    }
}
