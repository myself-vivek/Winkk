package com.e2ee.winkk.common.utils;

import jakarta.servlet.http.HttpServletResponse;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpHeaders;
import org.springframework.http.ResponseCookie;
import org.springframework.stereotype.Component;

import java.time.Duration;

@Component
public class CookieUtil {

    private static final String ACCESS_TOKEN = "access_token";
    private static final String REFRESH_TOKEN = "refresh_token";

    private static final String ACCESS_COOKIE_PATH = "/";
    private static final String REFRESH_COOKIE_PATH = "/v1/account";

    @Value("${app.profile.prod}")
    private boolean SECURE_PRODUCTION;

    private String getSameSite() {
        return SECURE_PRODUCTION ? "None" : "Lax";
    }

    public void setAuthCookie(
            HttpServletResponse response,
            String accessToken,
            String refreshToken,
            long accessTokenExpiration,
            long refreshTokenExpiration
    ){
        ResponseCookie accessCookie = ResponseCookie
                .from(ACCESS_TOKEN, accessToken)
                .httpOnly(true)
                .secure(SECURE_PRODUCTION)
                .path(ACCESS_COOKIE_PATH)
                .sameSite(getSameSite())
                .maxAge(Duration.ofSeconds(accessTokenExpiration))
                .build();

        ResponseCookie refreshCookie = ResponseCookie
                .from(REFRESH_TOKEN, refreshToken)
                .httpOnly(true)
                .secure(SECURE_PRODUCTION)
                .path(REFRESH_COOKIE_PATH)
                .sameSite(getSameSite())
                .maxAge(Duration.ofSeconds(refreshTokenExpiration))
                .build();

        response.addHeader(HttpHeaders.SET_COOKIE, accessCookie.toString());
        response.addHeader(HttpHeaders.SET_COOKIE, refreshCookie.toString());
    }

    public void clearAuthCookie(HttpServletResponse response){

        ResponseCookie accessCookie = ResponseCookie
                .from(ACCESS_TOKEN, "")
                .httpOnly(true)
                .secure(SECURE_PRODUCTION)
                .path(ACCESS_COOKIE_PATH)
                .sameSite(getSameSite())
                .maxAge(Duration.ZERO)
                .build();

        ResponseCookie refreshCookie = ResponseCookie
                .from(REFRESH_TOKEN, "")
                .httpOnly(true)
                .secure(SECURE_PRODUCTION)
                .path(REFRESH_COOKIE_PATH)
                .sameSite(getSameSite())
                .maxAge(Duration.ZERO)
                .build();

        response.addHeader(HttpHeaders.SET_COOKIE, accessCookie.toString());
        response.addHeader(HttpHeaders.SET_COOKIE, refreshCookie.toString());
    }
}
