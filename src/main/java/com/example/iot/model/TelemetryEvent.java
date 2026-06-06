package com.example.iot.model;

import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import org.hibernate.annotations.CreationTimestamp;

import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "telemetry_events", indexes = {
        @Index(name = "idx_telemetry_device_id", columnList = "device_id"),
        @Index(name = "idx_telemetry_recorded_at", columnList = "recordedAt")
})
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class TelemetryEvent {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "device_id", nullable = false)
    private Device device;

    @Column(nullable = false)
    private Double temperature;

    @Column(nullable = false)
    private Double humidity;

    @Column
    private Integer signalStrength;

    @Column(nullable = false)
    private Instant recordedAt;

    @CreationTimestamp
    private Instant createdAt;
}
