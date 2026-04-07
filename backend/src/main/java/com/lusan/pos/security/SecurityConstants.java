package com.lusan.pos.security;

public class SecurityConstants {
    public static final String HEADER_STRING = "Authorization";
    public static final String TOKEN_PREFIX = "Bearer ";
    public static final String SECRET = "lusan-pos-secret-key-must-be-at-least-256bits-long-abc123";
    public static final String TOKEN_ISSUER = "lusan-pos.com";
    public static final String TOKEN_AUDIENCE = "lusan-pos.com";
    public static final long TOKEN_EXPIRATION_MS = 86400000; // 24 hours
}