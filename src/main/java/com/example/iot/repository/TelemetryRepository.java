package com.example.iot.repository;

import com.example.iot.model.TelemetryEvent;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.time.Instant;
import java.util.Optional;
import java.util.UUID;

@Repository
public interface TelemetryRepository extends JpaRepository<TelemetryEvent, UUID> {

    Page<TelemetryEvent> findByDeviceIdOrderByRecordedAtDesc(UUID deviceId, Pageable pageable);

    @Query("""
            SELECT AVG(t.temperature), AVG(t.humidity),
                   MIN(t.temperature), MAX(t.temperature), COUNT(t)
            FROM TelemetryEvent t
            WHERE t.device.id = :deviceId
              AND t.recordedAt BETWEEN :from AND :to
            """)
    Optional<Object[]> getStatsByDeviceIdAndPeriod(
            @Param("deviceId") UUID deviceId,
            @Param("from") Instant from,
            @Param("to") Instant to
    );
}
