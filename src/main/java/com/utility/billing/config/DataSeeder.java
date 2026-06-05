package com.utility.billing.config;

import com.utility.billing.entity.User;
import com.utility.billing.enums.Role;
import com.utility.billing.enums.UserStatus;
import com.utility.billing.repository.UserRepository;
import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.CommandLineRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;

/**
 * Seeds the default admin user on application startup if not already present.
 */
@Component
@RequiredArgsConstructor
@Slf4j
public class DataSeeder implements CommandLineRunner {

    private static final String ADMIN_EMAIL = "sitamusahauruth@gmail.com";
    private static final String ADMIN_PASSWORD = "Admin@12345";

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;

    @PersistenceContext
    private EntityManager entityManager;

    @Override
    public void run(String... args) {
        if (!userRepository.existsByEmail(ADMIN_EMAIL)) {
            User admin = User.builder()
                    .id("000")
                    .fullName("System Administrator")
                    .email(ADMIN_EMAIL)
                    .countryCode("+250")
                    .phoneNumber("788000000")
                    .password(passwordEncoder.encode(ADMIN_PASSWORD))
                    .status(UserStatus.ACTIVE)
                    .role(Role.ROLE_ADMIN)
                    .build();
            userRepository.save(admin);
            entityManager.createNativeQuery("SELECT setval('user_id_seq', 0)").getSingleResult();
            log.info("Admin user seeded with id 000: {}", ADMIN_EMAIL);
        } else {
            log.info("Admin user already exists, skipping seed");
        }
    }
}
