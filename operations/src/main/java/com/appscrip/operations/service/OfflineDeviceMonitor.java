
package com.appscrip.operations.service;

import com.appscrip.operations.entity.Device;
import com.appscrip.operations.entity.Rule;
import com.appscrip.operations.repository.DeviceRepository;
import com.appscrip.operations.repository.RuleRepository;

import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.time.Duration;
import java.time.LocalDateTime;
import java.util.List;

@Component
public class OfflineDeviceMonitor {

    private final DeviceRepository deviceRepository;
    private final RuleRepository ruleRepository;
    private final IncidentService incidentService;

    public OfflineDeviceMonitor(
            DeviceRepository deviceRepository,
            RuleRepository ruleRepository,
            IncidentService incidentService) {

        this.deviceRepository = deviceRepository;
        this.ruleRepository = ruleRepository;
        this.incidentService = incidentService;
    }

    @Scheduled(fixedDelay = 15000)
    @Transactional
    public void checkOfflineDevices() {

        List<Device> devices = deviceRepository.findAll();

        List<Rule> offlineRules =
                ruleRepository.findByRuleTypeAndEnabledTrue("OFFLINE");

        LocalDateTime now = LocalDateTime.now();

        for (Device device : devices) {

            LocalDateTime lastContact = device.getLastContactAt();

            if (lastContact == null) {
                lastContact = device.getCreatedAt();
            }

            if (lastContact == null) {
                continue;
            }

            long offlineSeconds =
                    Duration.between(lastContact, now).getSeconds();

            for (Rule rule : offlineRules) {

                Integer duration = rule.getOfflineDurationSeconds();

                if (duration != null &&
                        duration > 0 &&
                        offlineSeconds >= duration) {

                    device.setStatus("OFFLINE");

                    incidentService.createOrUpdateActiveIncident(
                            device,
                            rule,
                            null,
                            "Device is offline",
                            "Device " + device.getDeviceCode()
                                    + " has not reported for "
                                    + offlineSeconds + " seconds."
                    );
                }
            }
        }

        deviceRepository.saveAll(devices);
    }
}
