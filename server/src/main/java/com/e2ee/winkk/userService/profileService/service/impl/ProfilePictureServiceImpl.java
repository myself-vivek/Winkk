package com.e2ee.winkk.userService.profileService.service.impl;

import com.e2ee.winkk.common.dto.request.StorageUploadRequest;
import com.e2ee.winkk.common.storage.service.S3StorageService;
import com.e2ee.winkk.userService.profileService.service.ProfilePictureService;
import lombok.RequiredArgsConstructor;
import org.apache.tika.Tika;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.util.Map;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class ProfilePictureServiceImpl implements ProfilePictureService {

    private static final long MAX_FILE_SIZE = 10 * 1024 * 1024;

    private static final Map<String, String> ALLOWED_IMAGE_TYPES = Map.of(
            "image/jpeg", "jpg",
            "image/png", "png",
            "image/webp", "webp"
    );

    private final S3StorageService s3StorageService;
    private final Tika tika;

    @Override
    public String uploadProfilePicture(UUID userId, MultipartFile file) {

        if(userId == null){
            throw new IllegalArgumentException("userId is required");
        }

        if(file == null || file.isEmpty()){
            throw new IllegalArgumentException("Please select an image");
        }

        if (file.getSize() > MAX_FILE_SIZE) {
            throw new IllegalArgumentException(
                    "Profile picture cannot exceed 10 MB"
            );
        }

        try{
            byte[] imageByte = file.getBytes();

            String detectedType = tika.detect(imageByte);

            String extension = ALLOWED_IMAGE_TYPES.get(detectedType);

            if(extension == null){
                throw new IllegalArgumentException(
                        "Only JPEG, PNG and WEBP extensions are allowed"
                );
            }

            String key = String.format(
                    "profile/users/%s/%s.%s",
                    userId,
                    UUID.randomUUID(),
                    extension
            );

            s3StorageService.upload(
                    new StorageUploadRequest(
                            key,
                            new ByteArrayInputStream(imageByte),
                            imageByte.length,
                            detectedType
                    )
            );

            return key;
        } catch (IOException e){
            throw new UncheckedIOException(
                    "Unable to read profile picture",
                    e
            );
        }
    }
}
