package com.bikevalue.auth;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;

/**
 * Seeds the single demo user from DEMO_USERNAME / DEMO_PASSWORD env vars on startup.
 * No public sign-up endpoint exists by design.
 */
@Component
public class DemoUserSeeder implements ApplicationRunner {

    private static final Logger log = LoggerFactory.getLogger(DemoUserSeeder.class);

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;
    private final String demoUsername;
    private final String demoPassword;

    public DemoUserSeeder(
            UserRepository userRepository,
            PasswordEncoder passwordEncoder,
            @Value("${app.demo-user.username:}") String demoUsername,
            @Value("${app.demo-user.password:}") String demoPassword
    ) {
        this.userRepository = userRepository;
        this.passwordEncoder = passwordEncoder;
        this.demoUsername = demoUsername;
        this.demoPassword = demoPassword;
    }

    @Override
    public void run(ApplicationArguments args) {
        if (demoUsername == null || demoUsername.isBlank()
                || demoPassword == null || demoPassword.isBlank()) {
            log.info("DEMO_USERNAME / DEMO_PASSWORD not set; skipping demo user seeding.");
            return;
        }
        String trimmed = demoUsername.trim();
        var existingOpt = userRepository.findByUsernameIgnoreCase(trimmed);
        if (existingOpt.isPresent()) {
            UserEntity existing = existingOpt.get();
            if (!passwordEncoder.matches(demoPassword, existing.getPasswordHash())) {
                existing.setPasswordHash(passwordEncoder.encode(demoPassword));
                userRepository.save(existing);
                log.info("Updated password for existing demo user '{}'.", trimmed);
            }
            return;
        }
        userRepository.save(new UserEntity(trimmed, passwordEncoder.encode(demoPassword), "USER"));
        log.info("Seeded demo user '{}'.", trimmed);
    }
}
