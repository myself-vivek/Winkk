package com.e2ee.winkk.realtimeGateway.interceptor;

import com.e2ee.winkk.authService.service.SessionService;
import com.e2ee.winkk.common.utils.JwtUtil;
import jakarta.servlet.http.Cookie;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.jspecify.annotations.Nullable;
import org.springframework.http.server.ServerHttpRequest;
import org.springframework.http.server.ServerHttpResponse;
import org.springframework.http.server.ServletServerHttpRequest;
import org.springframework.stereotype.Component;
import org.springframework.web.socket.WebSocketHandler;
import org.springframework.web.socket.server.HandshakeInterceptor;

import java.util.Arrays;
import java.util.Map;
import java.util.UUID;

@Slf4j
@Component
@RequiredArgsConstructor
public class WebSocketAuthInterceptor implements HandshakeInterceptor {

    private static final String ACCESS_TOKEN = "access_token";

    private final JwtUtil jwtUtil;
    private final SessionService  sessionService;

    @Override
    public boolean beforeHandshake(ServerHttpRequest request, ServerHttpResponse response, WebSocketHandler wsHandler, Map<String, Object> attributes) throws Exception {

        if(!(request instanceof ServletServerHttpRequest serverHttpRequest)){
            return false;
        }

        Cookie[] cookies = serverHttpRequest.getServletRequest().getCookies();

        if(cookies == null){
            return false;
        }

        String token = Arrays.stream(cookies)
                .filter(cookie -> ACCESS_TOKEN.equals(cookie.getName()))
                .map(Cookie::getValue)
                .findFirst()
                .orElse(null);

        if(token == null || token.isBlank()){
            return false;
        }

        try{
            if(!jwtUtil.isAccessToken(token)){
                return false;
            }

            UUID userId = jwtUtil.getUserId(token);
            UUID sessionId = jwtUtil.getSessionId(token);
            UUID deviceId = jwtUtil.getDeviceId(token);

            if(!sessionService.isSessionValid(sessionId, userId, deviceId)){
                return false;
            }

            attributes.put("userId", userId);
            attributes.put("sessionId", sessionId);
            attributes.put("deviceId", deviceId);

            return true;
        } catch (Exception e){
            log.error("WebSocketAuthInterceptor Exception", e);
            return false;
        }
    }

    @Override
    public void afterHandshake(ServerHttpRequest request, ServerHttpResponse response, WebSocketHandler wsHandler, @Nullable Exception exception) {

    }
}
