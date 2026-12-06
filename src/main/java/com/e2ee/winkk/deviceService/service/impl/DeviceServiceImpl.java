package com.e2ee.winkk.deviceService.service.impl;

import com.e2ee.winkk.authService.entity.Users;
import com.e2ee.winkk.common.dto.exception.DeviceAlreadyExits;
import com.e2ee.winkk.deviceService.dto.request.DeviceRegistrationRequest;
import com.e2ee.winkk.deviceService.entity.Device;
import com.e2ee.winkk.deviceService.repository.DeviceRepository;
import com.e2ee.winkk.deviceService.service.DeviceService;
import com.e2ee.winkk.deviceService.service.DeviceSignupSignatureVerifier;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.UUID;

@Service
@RequiredArgsConstructor
public class DeviceServiceImpl implements DeviceService {

    private final DeviceSignupSignatureVerifier signatureVerifier;
    private final DeviceRepository deviceRepository;

    @Override
    @Transactional
    public UUID registerDevice(Users user, DeviceRegistrationRequest request, String reservationId) {
        signatureVerifier.verify(reservationId,
                request.identityPublicKey(),
                request.signupSignature()
        );

        if(deviceRepository.existsByUserAndIdentityPublicKey(user, request.identityPublicKey())) {
            throw new DeviceAlreadyExits("Device already exists");
        }

        Device device = Device.builder()
                .user(user)
                .deviceName(request.deviceName())
                .platform(request.platform())
                .identityPublicKey(request.identityPublicKey())
                .build();

        Device savedDevice = deviceRepository.save(device);

        return savedDevice.getId();
    }
}
