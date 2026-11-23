package com.e2ee.v2.authService.controller;

import com.e2ee.v2.authService.dto.request.UsernameCheckRequest;
import com.e2ee.v2.authService.dto.response.UserNameResponse;
import com.e2ee.v2.authService.service.UserService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/users")
@RequiredArgsConstructor
public class UserController {

    private final UserService userService;

    @PostMapping("/check")
    public ResponseEntity<UserNameResponse> checkUsername(@Valid @RequestBody UsernameCheckRequest usernameCheckRequest) {
        return ResponseEntity.ok(userService.getUsernameCheckRequest(usernameCheckRequest));
    }

}
