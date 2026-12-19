
package com.appscrip.operations.entity;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Entity
@Table(
        name = "incident_events",
        uniqueConstraints = {
                @UniqueConstraint(
                        name = "uk_incident_event",
                        columnNames = {"incident_id", "event_record_id"}
                )
        }
)
@Getter
@Setter
@NoArgsConstructor
public class IncidentEvent {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "incident_id", nullable = false)
    private Incident incident;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "event_record_id", nullable = false)
    private DeviceEvent event;
}
