package com.e2ee.winkk.authService.controller;

import com.e2ee.winkk.authService.dto.internal.AccountCreationResult;
import com.e2ee.winkk.authService.dto.internal.RefreshTokenResult;
import com.e2ee.winkk.authService.dto.request.AccountCreationRequest;
import com.e2ee.winkk.authService.dto.request.LoginRequest;
import com.e2ee.winkk.authService.dto.request.UsernameCheckRequest;
import com.e2ee.winkk.authService.dto.response.AccountCreationResponse;
import com.e2ee.winkk.authService.dto.response.LoginResponse;
import com.e2ee.winkk.authService.dto.response.UserNameResponse;
import com.e2ee.winkk.authService.service.AuthService;
import com.e2ee.winkk.authService.service.UserService;
import com.e2ee.winkk.common.utils.CookieUtil;
import com.e2ee.winkk.common.utils.JwtUtil;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/account")
@RequiredArgsConstructor
public class AccountController {

    private final UserService userService;
    private final CookieUtil cookieUtil;
    private final JwtUtil jwtUtil;
    private final AuthService authService;

    @PostMapping("/check")
    public ResponseEntity<UserNameResponse> checkUsername(@Valid @RequestBody UsernameCheckRequest usernameCheckRequest) {
        return ResponseEntity.ok(userService.getUsernameCheckRequest(usernameCheckRequest));
    }


    @PostMapping("/create-account")
    public ResponseEntity<AccountCreationResponse>
    createAccount(@Valid @RequestBody AccountCreationRequest accountCreationRequest,
                  @RequestHeader(value = HttpHeaders.USER_AGENT, required = false) String userAgent,
                  HttpServletResponse response) {

        AccountCreationResult result = userService.createAccount(accountCreationRequest, userAgent);

        cookieUtil.setAuthCookie(
                response,
                result.accessToken(),
                result.refreshToken(),
                jwtUtil.getAccessTokenExpirationSeconds(),
                jwtUtil.getRefreshTokenExpirationSeconds()
                );

        return ResponseEntity.status(HttpStatus.CREATED).body(result.response());
    }

    @PostMapping("/refresh")
    public ResponseEntity<Void> refreshToken(
            @CookieValue(value = "refresh_token", required = false)
            String refreshToken,
            HttpServletResponse response
    ){
        RefreshTokenResult result = authService.refreshToken(refreshToken);

        cookieUtil.setAuthCookie(
                response,
                result.accessToken(),
                result.refreshToken(),
                jwtUtil.getAccessTokenExpirationSeconds(),
                jwtUtil.getRefreshTokenExpirationSeconds()
        );
        return ResponseEntity.noContent().build();
    }

    @GetMapping("/me")
    public ResponseEntity<Void> me (){
        return ResponseEntity.noContent().build();
    }

    @PostMapping("/logout")
    public ResponseEntity<Void> logout(
            @CookieValue(value = "refresh_token", required = false) String refreshToken,
            HttpServletResponse response
    ){
        authService.logout(refreshToken);

        cookieUtil.clearAuthCookie(response);

        return ResponseEntity.noContent().build();
    }

    @PostMapping("/login")
    public ResponseEntity<LoginResponse>
    login(@Valid @RequestBody LoginRequest loginRequest) {
        return null;
    }
}
