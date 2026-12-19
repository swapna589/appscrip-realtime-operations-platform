
package com.appscrip.operations.entity;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.LocalDateTime;

@Entity
@Table(name = "notifications")
@Getter
@Setter
@NoArgsConstructor
public class Notification {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "incident_id", nullable = false)
    private Incident incident;

    private String recipient;

    @Column(nullable = false, columnDefinition = "TEXT")
    private String message;

    // IN_APP
    @Column(nullable = false, length = 30)
    private String channel = "IN_APP";

    // PENDING, SENT, FAILED
    @Column(nullable = false, length = 20)
    private String status = "PENDING";

    private Integer retryCount = 0;

    private LocalDateTime createdAt;

    private LocalDateTime sentAt;

    @PrePersist
    protected void onCreate() {
        createdAt = LocalDateTime.now();
    }
}
