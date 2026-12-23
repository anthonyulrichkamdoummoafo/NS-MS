package com.nsms.config;

import com.nsms.domain.AppUser;
import com.nsms.domain.Role;
import com.nsms.repository.AppUserRepository;
import com.nsms.repository.RoleRepository;
import com.nsms.security.AdminProperties;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

@Component
public class AdminUserInitializer implements ApplicationRunner {

    private static final Logger log = LoggerFactory.getLogger(AdminUserInitializer.class);

    private final AppUserRepository userRepository;
    private final RoleRepository roleRepository;
    private final PasswordEncoder passwordEncoder;
    private final AdminProperties adminProperties;

    public AdminUserInitializer(
            AppUserRepository userRepository,
            RoleRepository roleRepository,
            PasswordEncoder passwordEncoder,
            AdminProperties adminProperties
    ) {
        this.userRepository = userRepository;
        this.roleRepository = roleRepository;
        this.passwordEncoder = passwordEncoder;
        this.adminProperties = adminProperties;
    }

    @Override
    @Transactional
    public void run(ApplicationArguments args) {
        var existing = userRepository.findByUsername(adminProperties.getUsername());
        if (existing.isPresent()) {
            if (passwordEncoder.matches("admin123", existing.get().getPasswordHash())) {
                log.warn("SECURITY: '{}' still uses the old default password. Change it from the Profile page now.",
                        adminProperties.getUsername());
            }
            return;
        }
        String password = adminProperties.getPassword();
        if (password == null || password.length() < 10 || password.startsWith("change-me")) {
            throw new IllegalStateException(
                    "Set NSMS_ADMIN_PASSWORD (at least 10 characters) to create the first administrator");
        }
        Role adminRole = roleRepository.findByCode("ADMIN")
                .orElseThrow(() -> new IllegalStateException("ADMIN role missing — Flyway V2 required"));
        AppUser admin = new AppUser();
        admin.setUsername(adminProperties.getUsername());
        admin.setEmail(adminProperties.getEmail());
        admin.setPasswordHash(passwordEncoder.encode(adminProperties.getPassword()));
        admin.setEnabled(true);
        admin.getRoles().add(adminRole);
        userRepository.save(admin);
        log.info("Seeded default admin user '{}'", adminProperties.getUsername());
    }
}
