package com.e2ee.winkk.userService.profileService.service;

import org.springframework.web.multipart.MultipartFile;

import java.util.UUID;

public interface ProfilePictureService {
    String uploadProfilePicture(UUID userId, MultipartFile file);
}
