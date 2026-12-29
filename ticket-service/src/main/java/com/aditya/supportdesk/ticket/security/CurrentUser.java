package com.aditya.supportdesk.ticket.security;

import com.aditya.supportdesk.ticket.domain.Role;
import org.springframework.security.oauth2.jwt.Jwt;

public record CurrentUser(String email, Role role) {

    public static CurrentUser from(Jwt jwt) {
        return new CurrentUser(jwt.getSubject(), Role.valueOf(jwt.getClaimAsString(TokenService.ROLE_CLAIM)));
    }

    public boolean isStaff() {
        return role.isStaff();
    }
}
