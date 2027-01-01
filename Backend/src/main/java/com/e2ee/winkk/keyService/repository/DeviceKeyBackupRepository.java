package com.e2ee.winkk.keyService.repository;

import com.e2ee.winkk.keyService.entity.DeviceKeyBackup;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;
import java.util.UUID;

public interface DeviceKeyBackupRepository extends JpaRepository<DeviceKeyBackup, UUID> {

    Optional<DeviceKeyBackup> findByDevice_Id (UUID deviceId);

    boolean existsByDevice_Id(UUID deviceId);
}
