package com.example.iot.service;

import com.example.iot.dto.DeviceDto.*;
import com.example.iot.model.Device;
import com.example.iot.model.TelemetryEvent;
import com.example.iot.repository.DeviceRepository;
import com.example.iot.repository.TelemetryRepository;
import com.example.iot.service.DeviceService.DeviceNotFoundException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.Instant;
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.BDDMockito.*;

@ExtendWith(MockitoExtension.class)
class DeviceServiceTest {

    @Mock
    private DeviceRepository deviceRepository;

    @Mock
    private TelemetryRepository telemetryRepository;

    @InjectMocks
    private DeviceService deviceService;

    private Device testDevice;

    @BeforeEach
    void setUp() {
        testDevice = Device.builder()
                .id(UUID.randomUUID())
                .serialNumber("SN-001")
                .name("Test Sensor")
                .status(Device.DeviceStatus.OFFLINE)
                .build();
    }

    @Nested
    @DisplayName("registerDevice")
    class RegisterDevice {

        @Test
        @DisplayName("should register device successfully")
        void shouldRegisterDevice() {
            given(deviceRepository.existsBySerialNumber("SN-001")).willReturn(false);
            given(deviceRepository.save(any(Device.class))).willReturn(testDevice);

            var result = deviceService.registerDevice(new CreateDeviceRequest("SN-001", "Test Sensor"));

            assertThat(result.serialNumber()).isEqualTo("SN-001");
            assertThat(result.status()).isEqualTo(Device.DeviceStatus.OFFLINE);
        }

        @Test
        @DisplayName("should throw when serial number already exists")
        void shouldThrowOnDuplicateSerial() {
            given(deviceRepository.existsBySerialNumber("SN-001")).willReturn(true);

            assertThatThrownBy(() ->
                    deviceService.registerDevice(new CreateDeviceRequest("SN-001", "Duplicate")))
                    .isInstanceOf(IllegalArgumentException.class)
                    .hasMessageContaining("SN-001");
        }
    }

    @Nested
    @DisplayName("processTelemetry")
    class ProcessTelemetry {

        @Test
        @DisplayName("should save telemetry and update device snapshot")
        void shouldProcessTelemetry() {
            var payload = new TelemetryPayload("SN-001", 22.5, 60.0, -70, Instant.now());
            given(deviceRepository.findBySerialNumber("SN-001")).willReturn(Optional.of(testDevice));
            given(telemetryRepository.save(any(TelemetryEvent.class))).willAnswer(i -> i.getArgument(0));

            deviceService.processTelemetry("SN-001", payload);

            assertThat(testDevice.getLastTemperature()).isEqualTo(22.5);
            assertThat(testDevice.getLastHumidity()).isEqualTo(60.0);
            assertThat(testDevice.getStatus()).isEqualTo(Device.DeviceStatus.ONLINE);
            assertThat(testDevice.getLastSeenAt()).isNotNull();

            var telemetryCaptor = ArgumentCaptor.forClass(TelemetryEvent.class);
            then(telemetryRepository).should().save(telemetryCaptor.capture());
            assertThat(telemetryCaptor.getValue().getTemperature()).isEqualTo(22.5);
        }

        @Test
        @DisplayName("should throw when device not found")
        void shouldThrowWhenDeviceNotFound() {
            given(deviceRepository.findBySerialNumber("UNKNOWN")).willReturn(Optional.empty());

            assertThatThrownBy(() ->
                    deviceService.processTelemetry("UNKNOWN",
                            new TelemetryPayload("UNKNOWN", 0, 0, null, Instant.now())))
                    .isInstanceOf(DeviceNotFoundException.class);
        }
    }

    @Nested
    @DisplayName("updateDeviceStatus")
    class UpdateDeviceStatus {

        @Test
        @DisplayName("should update lastSeenAt when device comes online")
        void shouldUpdateLastSeenAtOnOnline() {
            given(deviceRepository.findBySerialNumber("SN-001")).willReturn(Optional.of(testDevice));

            deviceService.updateDeviceStatus("SN-001", true);

            assertThat(testDevice.getStatus()).isEqualTo(Device.DeviceStatus.ONLINE);
            assertThat(testDevice.getLastSeenAt()).isNotNull();
        }

        @Test
        @DisplayName("should not update lastSeenAt when device goes offline")
        void shouldNotUpdateLastSeenAtOnOffline() {
            testDevice.setStatus(Device.DeviceStatus.ONLINE);
            given(deviceRepository.findBySerialNumber("SN-001")).willReturn(Optional.of(testDevice));

            deviceService.updateDeviceStatus("SN-001", false);

            assertThat(testDevice.getStatus()).isEqualTo(Device.DeviceStatus.OFFLINE);
        }
    }
}
