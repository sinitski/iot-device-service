package com.example.iot.mqtt;

import com.example.iot.dto.DeviceDto.TelemetryPayload;
import com.example.iot.service.DeviceService;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.integration.annotation.ServiceActivator;
import org.springframework.integration.mqtt.support.MqttHeaders;
import org.springframework.messaging.Message;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
@Slf4j
public class MqttMessageHandler {

    private final DeviceService deviceService;
    private final ObjectMapper objectMapper;

    // topics pattern: devices/{serialNumber}/telemetry
    //                 devices/{serialNumber}/status
    @ServiceActivator(inputChannel = "mqttInputChannel")
    public void handleMessage(Message<?> message) {
        String topic = (String) message.getHeaders().get(MqttHeaders.RECEIVED_TOPIC);
        String payload = message.getPayload().toString();

        if (topic == null) {
            log.warn("Received MQTT message with null topic, skipping");
            return;
        }

        log.debug("MQTT message received on topic: {}", topic);

        // Pattern matching for switch — Java 17 preview / Java 21 feature,
        // here we use a clean switch on extracted topic type
        String[] parts = topic.split("/");
        if (parts.length < 3) {
            log.warn("Unexpected topic format: {}", topic);
            return;
        }

        String serialNumber = parts[1];
        String messageType = parts[2];

        switch (messageType) {
            case "telemetry" -> handleTelemetry(serialNumber, payload);
            case "status"    -> handleStatusUpdate(serialNumber, payload);
            default          -> log.warn("Unknown message type '{}' for device {}", messageType, serialNumber);
        }
    }

    private void handleTelemetry(String serialNumber, String payload) {
        try {
            var telemetry = objectMapper.readValue(payload, TelemetryPayload.class);
            deviceService.processTelemetry(serialNumber, telemetry);
        } catch (Exception e) {
            log.error("Failed to process telemetry for device {}: {}", serialNumber, e.getMessage(), e);
        }
    }

    private void handleStatusUpdate(String serialNumber, String payload) {
        try {
            var status = objectMapper.readValue(payload, StatusUpdate.class);
            deviceService.updateDeviceStatus(serialNumber, status.online());
        } catch (Exception e) {
            log.error("Failed to process status update for device {}: {}", serialNumber, e.getMessage(), e);
        }
    }

    // Simple inline record for status payload
    private record StatusUpdate(boolean online) {}
}
