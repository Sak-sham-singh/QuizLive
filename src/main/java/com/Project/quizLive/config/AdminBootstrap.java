package com.Project.quizLive.config;

import com.Project.quizLive.entity.Role;
import com.Project.quizLive.entity.User;
import com.Project.quizLive.repository.UserRepository;
import com.Project.quizLive.service.AuthService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

/**
 * Creates the first admin account on startup, so a fresh install can be set up without touching
 * the database. Runs only when ADMIN_EMAIL and ADMIN_PASSWORD are set and no admin exists yet;
 * once any admin exists it does nothing, so the settings can stay in place safely.
 */
@Component
public class AdminBootstrap implements ApplicationRunner {

    private static final Logger log = LoggerFactory.getLogger(AdminBootstrap.class);
    private static final int MIN_PASSWORD_LENGTH = 8;

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;
    private final String email;
    private final String password;
    private final String name;

    public AdminBootstrap(
        UserRepository userRepository,
        PasswordEncoder passwordEncoder,
        @Value("${app.admin.email:${ADMIN_EMAIL:}}") String email,
        @Value("${app.admin.password:${ADMIN_PASSWORD:}}") String password,
        @Value("${app.admin.name:${ADMIN_NAME:Administrator}}") String name
    ) {
        this.userRepository = userRepository;
        this.passwordEncoder = passwordEncoder;
        this.email = AuthService.normalizeEmail(email);
        this.password = password;
        this.name = name == null || name.isBlank() ? "Administrator" : name.trim();
    }

    @Override
    @Transactional
    public void run(ApplicationArguments args) {
        if (userRepository.existsByRole(Role.ADMIN)) {
            return;
        }
        if (email == null || email.isBlank() || password == null || password.isBlank()) {
            log.warn("No admin account exists. Set ADMIN_EMAIL and ADMIN_PASSWORD and restart to create the first one.");
            return;
        }
        if (password.length() < MIN_PASSWORD_LENGTH) {
            log.warn("ADMIN_PASSWORD is shorter than {} characters; first admin was not created.", MIN_PASSWORD_LENGTH);
            return;
        }
        if (userRepository.existsByEmail(email)) {
            // Never silently upgrade an existing account: whoever registered that email may not be the admin.
            log.warn("ADMIN_EMAIL {} already belongs to a non-admin account; first admin was not created. Use a different email.", email);
            return;
        }
        userRepository.save(
            User.builder().name(name).email(email).password(passwordEncoder.encode(password)).role(Role.ADMIN).build()
        );
        log.info("Created first admin account {}", email);
    }
}
