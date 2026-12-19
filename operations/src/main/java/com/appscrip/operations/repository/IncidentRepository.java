package com.appscrip.operations.repository;

import com.appscrip.operations.entity.Incident;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface IncidentRepository extends JpaRepository<Incident, Long> {

    Optional<Incident> findByActiveDedupKey(String activeDedupKey);

    List<Incident> findByStatusOrderByOpenedAtDesc(String status);

    List<Incident> findTop50ByOrderByOpenedAtDesc();

    List<Incident> findByDevice_IdOrderByOpenedAtDesc(Long deviceId);

    long countByStatus(String status);
}