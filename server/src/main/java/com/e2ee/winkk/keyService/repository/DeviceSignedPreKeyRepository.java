package com.e2ee.winkk.keyService.repository;

import com.e2ee.winkk.deviceService.entity.Device;
import com.e2ee.winkk.keyService.entity.DeviceSignedPreKey;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;
import java.util.UUID;

public interface DeviceSignedPreKeyRepository extends JpaRepository<DeviceSignedPreKey, UUID> {
    Optional<DeviceSignedPreKey> findByDeviceAndKeyId(Device device, Integer keyId);

    boolean existsByDeviceAndKeyId(Device device, Integer keyId);
}
