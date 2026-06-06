package com.example.iot.repository;

import com.example.iot.model.Device;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.stereotype.Repository;

import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Repository
public interface DeviceRepository extends JpaRepository<Device, UUID> {

    Optional<Device> findBySerialNumber(String serialNumber);

    boolean existsBySerialNumber(String serialNumber);

    List<Device> findByStatus(Device.DeviceStatus status);

    @Query("SELECT d FROM Device d WHERE d.lastSeenAt < :threshold AND d.status = 'ONLINE'")
    List<Device> findStaleDevices(Instant threshold);
}
