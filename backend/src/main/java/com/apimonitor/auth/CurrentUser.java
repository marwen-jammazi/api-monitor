package com.apimonitor.auth;

import org.springframework.security.oauth2.jwt.Jwt;

public final class CurrentUser {

    private CurrentUser() {
    }

    public static Long id(Jwt jwt) {
        return Long.valueOf(jwt.getSubject());
    }
    public static boolean isGuest(Jwt jwt) {
        return Boolean.TRUE.equals(jwt.getClaimAsBoolean("guest"));
    }
}