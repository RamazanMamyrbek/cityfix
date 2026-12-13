package com.cityfix.backend.auth.config;

import com.cityfix.backend.users.entity.Role;
import com.cityfix.backend.users.entity.User;
import com.cityfix.backend.users.repository.UserRepository;
import java.util.Optional;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.annotation.Profile;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

@Component
@Profile("demo")
@ConditionalOnProperty(name = "cityfix.demo.seed-enabled", havingValue = "true")
public class DemoDataSeeder implements ApplicationRunner {

    private static final Logger LOG = LoggerFactory.getLogger(DemoDataSeeder.class);

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;
    private final String citizenPassword;
    private final String employeePassword;
    private final String employee2Password;

    public DemoDataSeeder(
            UserRepository userRepository,
            PasswordEncoder passwordEncoder,
            @Value("${cityfix.demo.citizen-password:}") String citizenPassword,
            @Value("${cityfix.demo.employee-password:}") String employeePassword,
            @Value("${cityfix.demo.employee2-password:}") String employee2Password
    ) {
        this.userRepository = userRepository;
        this.passwordEncoder = passwordEncoder;
        this.citizenPassword = citizenPassword;
        this.employeePassword = employeePassword;
        this.employee2Password = employee2Password;
    }

    @Override
    @Transactional
    public void run(ApplicationArguments args) {
        seedOrSyncUser("Demo Citizen", "citizen@cityfix.local", citizenPassword, Role.CITIZEN);
        seedOrSyncUser("Demo Employee", "employee@cityfix.local", employeePassword, Role.EMPLOYEE);
        seedOrSyncUser("Second Employee", "employee2@cityfix.local", employee2Password, Role.EMPLOYEE);
    }

    private void seedOrSyncUser(String name, String email, String rawPassword, Role role) {
        if (rawPassword == null || rawPassword.isBlank()) {
            LOG.warn("Skipping demo account {} because password environment variable is not set", email);
            return;
        }
        Optional<User> existing = userRepository.findByEmail(email);
        if (existing.isPresent()) {
            User user = existing.get();
            if (!passwordEncoder.matches(rawPassword, user.getPasswordHash())) {
                user.setPasswordHash(passwordEncoder.encode(rawPassword));
                userRepository.save(user);
                LOG.info("Updated password for demo account {}", email);
            }
            return;
        }
        userRepository.save(new User(name, email, passwordEncoder.encode(rawPassword), role));
        LOG.info("Provisioned demo account {} with role {}", email, role);
    }
}
