package com.e2ee.v2.authService.store;

import com.e2ee.v2.common.enums.redisKeys.UsernameKey;
import io.valkey.springframework.data.valkey.core.StringValkeyTemplate;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;
import org.springframework.web.bind.annotation.RestControllerAdvice;

import java.time.Duration;

@Component
@RequiredArgsConstructor
public class UsernameReservationStore {

    private final StringValkeyTemplate template;

    public boolean reserve(String username, String token){

        Boolean reserved = template.opsForValue()
                .setIfAbsent(
                        UsernameKey.USERNAME_RESERVATION.key(username),
                        token,
                        Duration.ofMinutes(15)
                );
        return Boolean.TRUE.equals(reserved);
    }

    public boolean isReserved(String username){
        return Boolean.TRUE.equals(
                template.hasKey(UsernameKey.USERNAME_RESERVATION.key(username))
        );
    }
}
