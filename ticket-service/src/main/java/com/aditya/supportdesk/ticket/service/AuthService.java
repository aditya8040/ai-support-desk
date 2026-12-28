package com.aditya.supportdesk.ticket.service;

import com.aditya.supportdesk.ticket.domain.Role;
import com.aditya.supportdesk.ticket.domain.User;
import com.aditya.supportdesk.ticket.repository.UserRepository;
import com.aditya.supportdesk.ticket.security.TokenService;
import com.aditya.supportdesk.ticket.security.TokenService.IssuedToken;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class AuthService {

    private final UserRepository users;
    private final PasswordEncoder passwordEncoder;
    private final TokenService tokenService;

    public AuthService(UserRepository users, PasswordEncoder passwordEncoder, TokenService tokenService) {
        this.users = users;
        this.passwordEncoder = passwordEncoder;
        this.tokenService = tokenService;
    }

    @Transactional
    public User register(String email, String password, String fullName) {
        if (users.existsByEmailIgnoreCase(email)) {
            throw new EmailAlreadyRegisteredException(email);
        }
        return users.save(new User(email.toLowerCase(), passwordEncoder.encode(password), fullName, Role.CUSTOMER));
    }

    @Transactional(readOnly = true)
    public IssuedToken login(String email, String password) {
        User user = users.findByEmailIgnoreCase(email)
                .filter(u -> passwordEncoder.matches(password, u.getPasswordHash()))
                .orElseThrow(InvalidCredentialsException::new);
        return tokenService.issue(user);
    }
}
