package com.e2ee.winkk.common.enums.redisKeys;

public enum UsernameKey {
    USERNAME_RESERVATION,
    RESERVATION_TOKEN;

    public String key(String value) {
        return switch (this) {
            case USERNAME_RESERVATION -> "auth:username:reservation:" + value;

            case RESERVATION_TOKEN -> "auth:reservation:token:" + value;
        };
    }
}
