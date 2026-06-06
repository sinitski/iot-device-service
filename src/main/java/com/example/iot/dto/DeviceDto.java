package com.example.iot.dto;

import com.example.iot.model.Device;
import com.fasterxml.jackson.annotation.JsonFormat;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

import java.time.Instant;
import java.util.UUID;

public class DeviceDto {

    // Java 17 Records for immutable DTOs
    public record DeviceResponse(
            UUID id,
            String serialNumber,
            String name,
            Device.DeviceStatus status,
            Double lastTemperature,
            Double lastHumidity,
            @JsonFormat(pattern = "yyyy-MM-dd'T'HH:mm:ss'Z'", timezone = "UTC")
            Instant lastSeenAt,
            Instant createdAt
    ) {
        public static DeviceResponse from(Device device) {
            return new DeviceResponse(
                    device.getId(),
                    device.getSerialNumber(),
                    device.getName(),
                    device.getStatus(),
                    device.getLastTemperature(),
                    device.getLastHumidity(),
                    device.getLastSeenAt(),
                    device.getCreatedAt()
            );
        }
    }

    public record CreateDeviceRequest(
            @NotBlank String serialNumber,
            @NotBlank @Size(max = 100) String name
    ) {}

    public record TelemetryPayload(
            String serialNumber,
            double temperature,
            double humidity,
            Integer signalStrength,
            Instant recordedAt
    ) {}

    public record DeviceStatsResponse(
            UUID deviceId,
            String serialNumber,
            Double avgTemperature,
            Double avgHumidity,
            Double minTemperature,
            Double maxTemperature,
            long eventCount
    ) {}

    // Sealed interface для typed API responses — Java 17 feature
    public sealed interface ApiResult<T> permits ApiResult.Success, ApiResult.Failure {
        record Success<T>(T data) implements ApiResult<T> {}
        record Failure<T>(String errorCode, String message) implements ApiResult<T> {}
    }
}
