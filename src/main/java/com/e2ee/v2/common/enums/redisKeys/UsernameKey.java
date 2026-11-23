package com.e2ee.v2.common.enums.redisKeys;

public enum UsernameKey {
    USERNAME_RESERVATION;

    public String key(String username){
        return "auth:username:reservation:" + username;
    }
}
