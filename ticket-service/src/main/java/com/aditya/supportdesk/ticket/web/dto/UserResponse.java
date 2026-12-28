package com.aditya.supportdesk.ticket.web.dto;

import com.aditya.supportdesk.ticket.domain.Role;
import com.aditya.supportdesk.ticket.domain.User;

public record UserResponse(Long id, String email, String fullName, Role role) {

    public static UserResponse from(User user) {
        return new UserResponse(user.getId(), user.getEmail(), user.getFullName(), user.getRole());
    }
}
