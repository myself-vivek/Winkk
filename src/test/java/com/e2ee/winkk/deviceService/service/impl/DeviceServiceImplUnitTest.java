package com.e2ee.winkk.deviceService.service.impl;

import com.e2ee.winkk.authService.entity.Users;
import com.e2ee.winkk.common.dto.exception.DeviceAlreadyExits;
import com.e2ee.winkk.common.dto.exception.InvalidDeviceKeyException;
import com.e2ee.winkk.deviceService.dto.request.DeviceRegistrationRequest;
import com.e2ee.winkk.deviceService.entity.Device;
import com.e2ee.winkk.deviceService.repository.DeviceRepository;
import com.e2ee.winkk.deviceService.service.DeviceSignupSignatureVerifier;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;

import org.mockito.ArgumentCaptor;
import org.mockito.InOrder;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.dao.DataIntegrityViolationException;

import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class DeviceServiceImplUnitTest {

    @Mock
    private DeviceSignupSignatureVerifier signatureVerifier;

    @Mock
    private DeviceRepository deviceRepository;

    @InjectMocks
    private DeviceServiceImpl deviceService;

    private DeviceRegistrationRequest validRequest() {
        return new DeviceRegistrationRequest(
                "Vivek's Laptop",
                "web",
                "IDENTITY_PUBLIC_KEY_BASE64",
                "SIGNUP_SIGNATURE_BASE64"
        );
    }

    @Test
    void registerDevice_shouldSaveDeviceAndReturnId_whenRegistrationIsValid() {


        Users user = mock(Users.class);

        String reservationId = "reservation-123";

        DeviceRegistrationRequest request = validRequest();

        UUID deviceId = UUID.randomUUID();

        Device savedDevice = Device.builder()
                .id(deviceId)
                .build();

        when(deviceRepository.existsByUserAndIdentityPublicKey(
                user,
                request.identityPublicKey()
        )).thenReturn(false);

        when(deviceRepository.save(any(Device.class)))
                .thenReturn(savedDevice);


        UUID result = deviceService.registerDevice(
                user,
                request,
                reservationId
        );


        assertEquals(deviceId, result);


        ArgumentCaptor<Device> deviceCaptor =
                ArgumentCaptor.forClass(Device.class);

        InOrder inOrder = inOrder(
                signatureVerifier,
                deviceRepository
        );


        inOrder.verify(signatureVerifier).verify(
                reservationId,
                request.identityPublicKey(),
                request.signupSignature()
        );


        inOrder.verify(deviceRepository).existsByUserAndIdentityPublicKey(
                user,
                request.identityPublicKey()
        );


        inOrder.verify(deviceRepository).save(deviceCaptor.capture());


        Device capturedDevice = deviceCaptor.getValue();

        assertEquals(user, capturedDevice.getUser());
        assertEquals(request.deviceName(), capturedDevice.getDeviceName());
        assertEquals(request.platform(), capturedDevice.getPlatform());
        assertEquals(
                request.identityPublicKey(),
                capturedDevice.getIdentityPublicKey()
        );
    }

    @Test
    void registerDevice_shouldThrowException_whenDeviceAlreadyExists() {

        Users user = mock(Users.class);

        String reservationId = "reservation-123";

        DeviceRegistrationRequest request = validRequest();

        when(deviceRepository.existsByUserAndIdentityPublicKey(
                user,
                request.identityPublicKey()
        )).thenReturn(true);

        DeviceAlreadyExits exception = assertThrows(
                DeviceAlreadyExits.class,
                () -> deviceService.registerDevice(
                        user,
                        request,
                        reservationId
                )
        );

        assertEquals("Device already exists", exception.getMessage());

        // Verify execution order.
        InOrder inOrder = inOrder(signatureVerifier, deviceRepository);

        inOrder.verify(signatureVerifier).verify(
                reservationId,
                request.identityPublicKey(),
                request.signupSignature()
        );

        inOrder.verify(deviceRepository).existsByUserAndIdentityPublicKey(
                user,
                request.identityPublicKey()
        );


        verify(deviceRepository, never()).save(any(Device.class));
    }

    @Test
    void registerDevice_shouldThrowException_whenSignupSignatureIsInvalid() {

        Users user = mock(Users.class);

        String reservationId = "reservation-123";

        DeviceRegistrationRequest request = validRequest();

        doThrow(new InvalidDeviceKeyException("Invalid signature"))
                .when(signatureVerifier)
                .verify(
                        reservationId,
                        request.identityPublicKey(),
                        request.signupSignature()
                );

        InvalidDeviceKeyException exception = assertThrows(
                InvalidDeviceKeyException.class,
                () -> deviceService.registerDevice(
                        user,
                        request,
                        reservationId
                )
        );

        assertEquals("Invalid signature", exception.getMessage());

        verify(signatureVerifier).verify(
                reservationId,
                request.identityPublicKey(),
                request.signupSignature()
        );

        verifyNoInteractions(deviceRepository);
    }

    @Test
    void registerDevice_shouldPropagateException_whenDatabaseSaveFails() {

        Users user = mock(Users.class);
        String reservationId = "reservation-123";
        DeviceRegistrationRequest request = validRequest();

        when(deviceRepository.existsByUserAndIdentityPublicKey(
                user,
                request.identityPublicKey()
        )).thenReturn(false);

        when(deviceRepository.save(any(Device.class)))
                .thenThrow(new DataIntegrityViolationException(
                        "Unique constraint violation"
                ));

        DataIntegrityViolationException exception = assertThrows(
                DataIntegrityViolationException.class,
                () -> deviceService.registerDevice(
                        user,
                        request,
                        reservationId
                )
        );

        assertEquals(
                "Unique constraint violation",
                exception.getMessage()
        );

        verify(signatureVerifier).verify(
                reservationId,
                request.identityPublicKey(),
                request.signupSignature()
        );

        verify(deviceRepository).existsByUserAndIdentityPublicKey(
                user,
                request.identityPublicKey()
        );

        verify(deviceRepository).save(any(Device.class));
    }


}