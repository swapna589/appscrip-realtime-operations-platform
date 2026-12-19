
package com.appscrip.operations.repository;

import com.appscrip.operations.entity.DeviceEvent;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface DeviceEventRepository extends JpaRepository<DeviceEvent, Long> {

    boolean existsByDevice_IdAndEventId(Long deviceId, String eventId);

    List<DeviceEvent> findByDevice_IdOrderByEventTimestampDesc(Long deviceId);

    List<DeviceEvent> findTop50ByOrderByReceivedAtDesc();

    List<DeviceEvent> findByProcessingStatus(String processingStatus);
}
