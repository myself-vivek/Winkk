package com.e2ee.winkk.deviceService.repository;

import com.e2ee.winkk.authService.entity.Users;
import com.e2ee.winkk.deviceService.entity.Device;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.UUID;

@Repository
public interface DeviceRepository extends JpaRepository<Device, UUID> {
    boolean existsByUserAndIdentityPublicKey(Users user, String identityPublicKey);
}
