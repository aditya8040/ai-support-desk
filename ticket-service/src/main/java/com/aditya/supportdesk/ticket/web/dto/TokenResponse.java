package com.aditya.supportdesk.ticket.web.dto;

import com.aditya.supportdesk.ticket.security.TokenService.IssuedToken;
import java.time.Instant;

public record TokenResponse(String accessToken, String tokenType, Instant expiresAt) {

    public static TokenResponse from(IssuedToken token) {
        return new TokenResponse(token.value(), "Bearer", token.expiresAt());
    }
}
