package com.e2ee.winkk.authService.controller;

import com.e2ee.winkk.authService.dto.request.AccountCreationRequest;
import com.e2ee.winkk.authService.dto.request.LoginRequest;
import com.e2ee.winkk.authService.dto.request.UsernameCheckRequest;
import com.e2ee.winkk.authService.dto.response.AccountCreationResponse;
import com.e2ee.winkk.authService.dto.response.LoginResponse;
import com.e2ee.winkk.authService.dto.response.UserNameResponse;
import com.e2ee.winkk.authService.service.UserService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/v1/account")
@RequiredArgsConstructor
public class AccountController {

    private final UserService userService;

    @PostMapping("/check")
    public ResponseEntity<UserNameResponse> checkUsername(@Valid @RequestBody UsernameCheckRequest usernameCheckRequest) {
        return ResponseEntity.ok(userService.getUsernameCheckRequest(usernameCheckRequest));
    }


    @PostMapping("/create-account")
    public ResponseEntity<AccountCreationResponse>
    createAccount(@Valid @RequestBody AccountCreationRequest accountCreationRequest) {
        return ResponseEntity.ok(userService.createAccount(accountCreationRequest));
    }

    @PostMapping("/login")
    public ResponseEntity<LoginResponse>
    login(@Valid @RequestBody LoginRequest loginRequest) {
        return null;
    }
}
