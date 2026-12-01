package com.e2ee.winkk.common.enums.redisKeys;

public enum UsernameKey {
    USERNAME_RESERVATION;

    public String key(String username){
        return "auth:username:reservation:" + username;
    }
}
