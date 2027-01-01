package com.e2ee.winkk.authService.store;

import com.e2ee.winkk.common.enums.redisKeys.UsernameKey;
import io.valkey.springframework.data.valkey.core.StringValkeyTemplate;
import io.valkey.springframework.data.valkey.core.script.DefaultValkeyScript;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.time.Duration;
import java.util.List;

@Component
@RequiredArgsConstructor
@Slf4j
public class UsernameReservationStore {

    private final StringValkeyTemplate template;

    private static final Duration RESERVATION_TTL =  Duration.ofMinutes(15);


    private static final DefaultValkeyScript<Long> RESERVE_SCRIPT =
            new  DefaultValkeyScript<Long>("""
                    if redis.call('EXISTS', KEYS[1]) == 1 then
                                        return 0
                                    end
                    
                                    redis.call('SET', KEYS[1], ARGV[2], 'EX', ARGV[3])
                                    redis.call('SET', KEYS[2], ARGV[1], 'EX', ARGV[3])
                    
                                    return 1
                    """, Long.class);

    private static final DefaultValkeyScript<Long> RELEASE_SCRIPT =
            new DefaultValkeyScript<>("""
                local currentToken = redis.call('GET', KEYS[1])

                if currentToken == ARGV[1] then
                    redis.call('DEL', KEYS[1])
                    redis.call('DEL', KEYS[2])
                    return 1
                end

                return 0
                """, Long.class);

    public boolean reserve(String username, String token){


        String usernameKey = UsernameKey.USERNAME_RESERVATION.key(username);

        String tokenKey = UsernameKey.USERNAME_RESERVATION.key(token);

        Long result = template.execute(
                RESERVE_SCRIPT,
                List.of(usernameKey, tokenKey),
                username,
                token,
                String.valueOf(RESERVATION_TTL.toSeconds())
        );

        boolean reserved = Long.valueOf(1L).equals(result);

        log.debug(
                "Username reservation: username={}, reserved={}",
                username,
                reserved
        );

        return reserved;
    }

    public String getUsernameFromReservation(String token) {
        return template.opsForValue().get(UsernameKey.USERNAME_RESERVATION.key(token));
    }

    public boolean isReserved(String username){
        return Boolean.TRUE.equals(
                template.hasKey(UsernameKey.USERNAME_RESERVATION.key(username))
        );
    }

    public boolean deleteReservationKey(String token){
        String tokenKey =
                UsernameKey.RESERVATION_TOKEN.key(token);

        String username = getUsernameFromReservation(token);

        if (username == null) {
            return false;
        }

        String usernameKey =
                UsernameKey.USERNAME_RESERVATION.key(username);

        Long result = template.execute(
                RELEASE_SCRIPT,
                List.of(usernameKey, tokenKey),
                token
        );
        return Long.valueOf(1L).equals(result);
    }
}
