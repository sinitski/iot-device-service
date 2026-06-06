package com.example.iot.service;

import com.example.iot.dto.DeviceDto.*;
import com.example.iot.model.Device;
import com.example.iot.model.TelemetryEvent;
import com.example.iot.repository.DeviceRepository;
import com.example.iot.repository.TelemetryRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.List;
import java.util.UUID;

@Service
@RequiredArgsConstructor
@Slf4j
public class DeviceService {

    private static final int STALE_DEVICE_THRESHOLD_MINUTES = 5;

    private final DeviceRepository deviceRepository;
    private final TelemetryRepository telemetryRepository;

    @Transactional
    public DeviceResponse registerDevice(CreateDeviceRequest request) {
        if (deviceRepository.existsBySerialNumber(request.serialNumber())) {
            throw new IllegalArgumentException(
                    "Device with serial number '%s' already registered".formatted(request.serialNumber()));
        }

        var device = Device.builder()
                .serialNumber(request.serialNumber())
                .name(request.name())
                .status(Device.DeviceStatus.OFFLINE)
                .build();

        return DeviceResponse.from(deviceRepository.save(device));
    }

    @Transactional
    public void processTelemetry(String serialNumber, TelemetryPayload payload) {
        var device = findDeviceBySerialOrThrow(serialNumber);

        // Update device snapshot
        device.setLastTemperature(payload.temperature());
        device.setLastHumidity(payload.humidity());
        device.setLastSeenAt(Instant.now());
        device.setStatus(Device.DeviceStatus.ONLINE);

        // Persist telemetry event
        var event = TelemetryEvent.builder()
                .device(device)
                .temperature(payload.temperature())
                .humidity(payload.humidity())
                .signalStrength(payload.signalStrength())
                .recordedAt(payload.recordedAt() != null ? payload.recordedAt() : Instant.now())
                .build();

        telemetryRepository.save(event);
        log.debug("Telemetry saved for device {}: temp={}, humidity={}",
                serialNumber, payload.temperature(), payload.humidity());
    }

    @Transactional
    public void updateDeviceStatus(String serialNumber, boolean online) {
        var device = findDeviceBySerialOrThrow(serialNumber);
        var newStatus = online ? Device.DeviceStatus.ONLINE : Device.DeviceStatus.OFFLINE;

        if (device.getStatus() != newStatus) {
            log.info("Device {} status changed: {} -> {}", serialNumber, device.getStatus(), newStatus);
            device.setStatus(newStatus);

            if (online) {
                device.setLastSeenAt(Instant.now());
            }
        }
    }

    @Transactional(readOnly = true)
    public DeviceResponse getDevice(UUID deviceId) {
        return deviceRepository.findById(deviceId)
                .map(DeviceResponse::from)
                .orElseThrow(() -> new DeviceNotFoundException(deviceId));
    }

    @Transactional(readOnly = true)
    public List<DeviceResponse> getAllDevices() {
        return deviceRepository.findAll().stream()
                .map(DeviceResponse::from)
                .toList();
    }

    @Transactional(readOnly = true)
    public Page<TelemetryEvent> getDeviceTelemetry(UUID deviceId, Pageable pageable) {
        if (!deviceRepository.existsById(deviceId)) {
            throw new DeviceNotFoundException(deviceId);
        }
        return telemetryRepository.findByDeviceIdOrderByRecordedAtDesc(deviceId, pageable);
    }

    @Transactional(readOnly = true)
    public DeviceStatsResponse getDeviceStats(UUID deviceId, Instant from, Instant to) {
        var device = deviceRepository.findById(deviceId)
                .orElseThrow(() -> new DeviceNotFoundException(deviceId));

        return telemetryRepository.getStatsByDeviceIdAndPeriod(deviceId, from, to)
                .map(row -> new DeviceStatsResponse(
                        deviceId,
                        device.getSerialNumber(),
                        (Double) row[0],
                        (Double) row[1],
                        (Double) row[2],
                        (Double) row[3],
                        (Long)   row[4]
                ))
                .orElse(new DeviceStatsResponse(deviceId, device.getSerialNumber(),
                        null, null, null, null, 0L));
    }

    // Scheduled job — marks devices OFFLINE if no telemetry received recently
    @Scheduled(fixedDelayString = "${iot.stale-check.interval-ms:60000}")
    @Transactional
    public void markStaleDevicesOffline() {
        var threshold = Instant.now().minus(STALE_DEVICE_THRESHOLD_MINUTES, ChronoUnit.MINUTES);
        var staleDevices = deviceRepository.findStaleDevices(threshold);

        if (!staleDevices.isEmpty()) {
            log.warn("Marking {} stale device(s) as OFFLINE", staleDevices.size());
            staleDevices.forEach(d -> d.setStatus(Device.DeviceStatus.OFFLINE));
        }
    }

    private Device findDeviceBySerialOrThrow(String serialNumber) {
        return deviceRepository.findBySerialNumber(serialNumber)
                .orElseThrow(() -> new DeviceNotFoundException(
                        "Device not found: " + serialNumber));
    }

    // Domain exceptions as nested classes — keeps the service file self-contained
    public static class DeviceNotFoundException extends RuntimeException {
        public DeviceNotFoundException(UUID id) {
            super("Device not found with id: " + id);
        }
        public DeviceNotFoundException(String message) {
            super(message);
        }
    }
}
