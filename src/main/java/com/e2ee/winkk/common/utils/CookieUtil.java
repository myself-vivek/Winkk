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

    @Value("${app.profile.prod}")
    private boolean SECURE_PRODUCTION;

    private static final String SAME_SITE = "None";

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
                .path("/")
                .sameSite(SAME_SITE)
                .maxAge(Duration.ofSeconds(accessTokenExpiration))
                .build();

        ResponseCookie refreshCookie = ResponseCookie
                .from(REFRESH_TOKEN, refreshToken)
                .httpOnly(true)
                .secure(SECURE_PRODUCTION)
                .path("/v1/account")
                .sameSite(SAME_SITE)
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
                .path("/")
                .sameSite(SAME_SITE)
                .maxAge(Duration.ZERO)
                .build();

        ResponseCookie refreshCookie = ResponseCookie
                .from(REFRESH_TOKEN, "")
                .httpOnly(true)
                .secure(SECURE_PRODUCTION)
                .path("/account")
                .sameSite(SAME_SITE)
                .maxAge(Duration.ZERO)
                .build();

        response.addHeader(HttpHeaders.SET_COOKIE, accessCookie.toString());
        response.addHeader(HttpHeaders.SET_COOKIE, refreshCookie.toString());
    }
}
