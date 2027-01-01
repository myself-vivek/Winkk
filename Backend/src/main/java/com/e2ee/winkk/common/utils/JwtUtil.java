package com.e2ee.winkk.common.utils;

import com.e2ee.winkk.authService.entity.Users;
import io.jsonwebtoken.Claims;
import io.jsonwebtoken.JwtException;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import javax.crypto.SecretKey;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.Date;
import java.util.UUID;

@Component
public class JwtUtil {

    private static final long ACCESS_TOKEN_TTL_SECONDS = 60 * 5;
    private static final long REFRESH_TOKEN_TTL_SECONDS = 60 * 60 * 24 * 180;

    @Value("${Jwt.master-key}")
    private String masterKey;

    private SecretKey secretKey(){
        return Keys.hmacShaKeyFor(masterKey.getBytes(StandardCharsets.UTF_8));
    }


    public long getAccessTokenExpirationSeconds() {
        return ACCESS_TOKEN_TTL_SECONDS;
    }

    public long getRefreshTokenExpirationSeconds() {
        return REFRESH_TOKEN_TTL_SECONDS;
    }

    public String generateAccessToken(Users user, UUID deviceId, UUID sessionId){
        Instant now = Instant.now();
        return Jwts.builder()
                .subject(user.getId().toString())
                .id(UUID.randomUUID().toString())
                .claim("deviceID", deviceId.toString())
                .claim("username", user.getUsername())
                .claim("sid", sessionId.toString())
                .claim("token_type", "access")
                .issuedAt(Date.from(now))
                .expiration(Date.from(now.plusSeconds(ACCESS_TOKEN_TTL_SECONDS)))
                .signWith(secretKey())
                .compact();
    }

    public String generateRefreshToken(Users user,  UUID deviceId,  UUID sessionId){
        Instant now = Instant.now();
        return Jwts.builder()
                .subject(user.getId().toString())
                .id(UUID.randomUUID().toString())
                .claim("deviceID", deviceId.toString())
                .claim("sid",  sessionId.toString())
                .claim("token_type", "refresh")
                .issuedAt(Date.from(now))
                .expiration(Date.from(now.plusSeconds(REFRESH_TOKEN_TTL_SECONDS)))
                .signWith(secretKey())
                .compact();
    }

    public UUID getUserId(String token){
        Claims claims = Jwts.parser()
                .verifyWith(secretKey())
                .build()
                .parseSignedClaims(token)
                .getPayload();

        return UUID.fromString(claims.getSubject());
    }

    public boolean validateToken(String token){
        try{
            Jwts.parser()
                    .verifyWith(secretKey())
                    .build()
                    .parseSignedClaims(token);
            return true;
        } catch (JwtException | IllegalArgumentException e){
            return false;
        }
    }

    public UUID getSessionId(String token){
        Claims claims = Jwts.parser()
                .verifyWith(secretKey())
                .build()
                .parseSignedClaims(token)
                .getPayload();
        return UUID.fromString(claims.get("sid").toString());
    }

    public UUID getDeviceId(String token){
        Claims claims = Jwts.parser()
                .verifyWith(secretKey())
                .build()
                .parseSignedClaims(token)
                .getPayload();
        return UUID.fromString(claims.get("deviceID").toString());
    }

    public boolean isAccessToken(String token){
        try{
            Claims claims = Jwts.parser()
                    .verifyWith(secretKey())
                    .build()
                    .parseSignedClaims(token)
                    .getPayload();

            return "access".equals(claims.get("token_type"));
        } catch (JwtException | IllegalArgumentException e){
            return false;
        }
    }

    public boolean isRefreshToken(String token){
        try{
            Claims claims = Jwts.parser()
                    .verifyWith(secretKey())
                    .build()
                    .parseSignedClaims(token)
                    .getPayload();

            return "refresh".equals(claims.get("token_type"));
        } catch (JwtException | IllegalArgumentException e){
            return false;
        }
    }
}
