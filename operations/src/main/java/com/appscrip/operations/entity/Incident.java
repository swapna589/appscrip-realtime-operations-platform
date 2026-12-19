
package com.appscrip.operations.entity;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.LocalDateTime;

@Entity
@Table(name = "incidents")
@Getter
@Setter
@NoArgsConstructor
public class Incident {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "device_id", nullable = false)
    private Device device;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "rule_id", nullable = false)
    private Rule rule;

    @Column(nullable = false, length = 200)
    private String title;

    @Column(columnDefinition = "TEXT")
    private String description;

    @Column(nullable = false, length = 20)
    private String severity;

    // OPEN, ACKNOWLEDGED, RESOLVED
    @Column(nullable = false, length = 30)
    private String status = "OPEN";

    // Unique key for preventing duplicate active incidents.
    @Column(unique = true, length = 200)
    private String activeDedupKey;

    private LocalDateTime openedAt;

    private LocalDateTime acknowledgedAt;

    private LocalDateTime resolvedAt;

    private String acknowledgedBy;

    private String resolvedBy;

    @PrePersist
    protected void onCreate() {
        openedAt = LocalDateTime.now();
    }
}
