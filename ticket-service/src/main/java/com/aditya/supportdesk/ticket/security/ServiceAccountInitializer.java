package com.aditya.supportdesk.ticket.security;

import com.aditya.supportdesk.ticket.domain.Role;
import com.aditya.supportdesk.ticket.domain.User;
import com.aditya.supportdesk.ticket.repository.UserRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;

@Component
@EnableConfigurationProperties(ServiceAccountProperties.class)
class ServiceAccountInitializer implements ApplicationRunner {

    private static final Logger log = LoggerFactory.getLogger(ServiceAccountInitializer.class);

    private final ServiceAccountProperties properties;
    private final UserRepository users;
    private final PasswordEncoder passwordEncoder;

    ServiceAccountInitializer(
            ServiceAccountProperties properties, UserRepository users, PasswordEncoder passwordEncoder) {
        this.properties = properties;
        this.users = users;
        this.passwordEncoder = passwordEncoder;
    }

    @Override
    public void run(ApplicationArguments args) {
        if (!properties.isConfigured() || users.existsByEmailIgnoreCase(properties.email())) {
            return;
        }
        users.save(new User(
                properties.email().toLowerCase(),
                passwordEncoder.encode(properties.password()),
                "Service account",
                Role.AGENT));
        log.info("Created service account {}", properties.email());
    }
}
