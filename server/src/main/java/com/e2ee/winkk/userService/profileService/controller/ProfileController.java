package com.e2ee.winkk.userService.profileService.controller;

import com.e2ee.winkk.common.security.UserContext;
import com.e2ee.winkk.realtimeGateway.message.dto.response.ProfilePictureUploadResponse;
import com.e2ee.winkk.userService.profileService.service.ProfilePictureService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

@RestController
@RequestMapping("/profile")
@RequiredArgsConstructor
public class ProfileController {

    private final ProfilePictureService profilePictureService;
    private final UserContext  userContext;

    @PostMapping(
            value = "/picture",
            consumes = MediaType.MULTIPART_FORM_DATA_VALUE
    )
    public ResponseEntity<ProfilePictureUploadResponse> uploadProfilePicture(
            @RequestParam("file")MultipartFile file
            ){
        String key = profilePictureService.uploadProfilePicture(
                userContext.getUserId(),
                file
        );
        return ResponseEntity.ok(new ProfilePictureUploadResponse(key));
    }
}
