package com.apimonitor.auth;

public record TokenResponse(String token, long expiresInSeconds) {
}