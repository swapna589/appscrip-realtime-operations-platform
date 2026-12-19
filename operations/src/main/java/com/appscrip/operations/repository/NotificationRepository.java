package com.appscrip.operations.repository;

import com.appscrip.operations.entity.Notification;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface NotificationRepository extends JpaRepository<Notification, Long> {

    List<Notification> findByStatusOrderByCreatedAtAsc(String status);

    List<Notification> findByIncident_IdOrderByCreatedAtDesc(Long incidentId);
}