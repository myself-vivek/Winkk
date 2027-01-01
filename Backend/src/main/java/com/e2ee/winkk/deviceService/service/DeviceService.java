package com.e2ee.winkk.deviceService.service;

import com.e2ee.winkk.authService.entity.Users;
import com.e2ee.winkk.deviceService.dto.request.DeviceRegistrationRequest;
import com.e2ee.winkk.deviceService.entity.Device;

import java.util.UUID;

public interface DeviceService {
    public UUID registerDevice(Users user, DeviceRegistrationRequest request, String reservationId);
}
