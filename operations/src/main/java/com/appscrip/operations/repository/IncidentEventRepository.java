package com.appscrip.operations.repository;

import com.appscrip.operations.entity.IncidentEvent;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface IncidentEventRepository extends JpaRepository<IncidentEvent, Long> {

    List<IncidentEvent> findByIncident_Id(Long incidentId);

    boolean existsByIncident_IdAndEvent_Id(Long incidentId, Long eventId);
}