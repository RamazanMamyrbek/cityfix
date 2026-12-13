package com.cityfix.backend.auth.config;

import com.cityfix.backend.users.entity.Role;
import com.cityfix.backend.users.entity.User;
import com.cityfix.backend.users.repository.UserRepository;
import java.util.Locale;
import java.util.Optional;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

@Component
public class AdminAccountInitializer implements ApplicationRunner {

    private static final Logger LOG = LoggerFactory.getLogger(AdminAccountInitializer.class);

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;
    private final String adminName;
    private final String adminEmail;
    private final String adminPassword;

    public AdminAccountInitializer(
            UserRepository userRepository,
            PasswordEncoder passwordEncoder,
            @Value("${cityfix.admin.name:System Administrator}") String adminName,
            @Value("${cityfix.admin.email:admin@gmail.com}") String adminEmail,
            @Value("${cityfix.admin.password:}") String adminPassword
    ) {
        this.userRepository = userRepository;
        this.passwordEncoder = passwordEncoder;
        this.adminName = adminName;
        this.adminEmail = adminEmail;
        this.adminPassword = adminPassword;
    }

    @Override
    @Transactional
    public void run(ApplicationArguments args) {
        if (adminPassword == null || adminPassword.isBlank()) {
            LOG.info("Skipping single admin bootstrap because ADMIN_PASSWORD is not set");
            return;
        }
        String normalizedEmail = adminEmail.trim().toLowerCase(Locale.ROOT);
        Optional<User> existingAdmin = userRepository.findByRole(Role.ADMIN);
        if (existingAdmin.isPresent()) {
            User admin = existingAdmin.get();
            boolean changed = false;
            if (!admin.getEmail().equalsIgnoreCase(normalizedEmail)) {
                admin.setEmail(normalizedEmail);
                changed = true;
            }
            if (!passwordEncoder.matches(adminPassword, admin.getPasswordHash())) {
                admin.setPasswordHash(passwordEncoder.encode(adminPassword));
                changed = true;
            }
            if (changed) {
                userRepository.save(admin);
                LOG.info("Synchronized single administrator account {}", normalizedEmail);
            }
            return;
        }

        Optional<User> existingByEmail = userRepository.findByEmail(normalizedEmail);
        if (existingByEmail.isPresent()) {
            User user = existingByEmail.get();
            user.setRole(Role.ADMIN);
            user.setPasswordHash(passwordEncoder.encode(adminPassword));
            userRepository.save(user);
            LOG.info("Promoted existing account {} to single ADMIN", normalizedEmail);
            return;
        }

        userRepository.save(new User(adminName, normalizedEmail, passwordEncoder.encode(adminPassword), Role.ADMIN));
        LOG.info("Provisioned single administrator account {}", normalizedEmail);
    }
}
