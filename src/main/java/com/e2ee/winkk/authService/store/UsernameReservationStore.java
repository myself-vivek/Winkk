package com.e2ee.winkk.authService.store;

import com.e2ee.winkk.common.enums.redisKeys.UsernameKey;
import io.valkey.springframework.data.valkey.core.StringValkeyTemplate;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.time.Duration;

@Component
@RequiredArgsConstructor
@Slf4j
public class UsernameReservationStore {

    private final StringValkeyTemplate template;

    public boolean reserve(String username, String token){

        Boolean reserved = template.opsForValue()
                .setIfAbsent(
                        UsernameKey.USERNAME_RESERVATION.key(token),
                        username,
                        Duration.ofMinutes(15)
                );

        log.debug("Reservation created: key={}, username={}, result={}",
                token, username, reserved);

        return Boolean.TRUE.equals(reserved);
    }

    public String getUsernameFromReservation(String token) {
        String key = UsernameKey.USERNAME_RESERVATION.key(token);

        String username = template.opsForValue().get(key);

        log.debug("Reservation lookup: key={}, username={}", key, username);

        return username;
    }

    public boolean isReserved(String username){
        return Boolean.TRUE.equals(
                template.hasKey(UsernameKey.USERNAME_RESERVATION.key(username))
        );
    }

    public boolean deleteReservationKey(String reservationKey){
        return Boolean.TRUE.equals(
                template.delete(UsernameKey.USERNAME_RESERVATION.key(reservationKey))
        );
    }
}
