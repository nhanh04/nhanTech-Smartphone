package com.nhantech.store.user.internal;

import com.nhantech.store.audit.AuditCommand;
import com.nhantech.store.audit.AuditService;
import com.nhantech.store.user.UserStatus;
import java.time.Instant;
import java.util.Locale;
import java.util.Set;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

/**
 * Seeds the initial ADMIN user on first boot when no active ADMIN exists (P1-07).
 */
@Component
class AdminSeedRunner implements ApplicationRunner {

    private static final Logger log = LoggerFactory.getLogger(AdminSeedRunner.class);

    private final UserRepository userRepository;
    private final RoleRepository roleRepository;
    private final PasswordEncoder passwordEncoder;
    private final AuditService auditService;
    private final boolean enabled;
    private final String adminEmail;
    private final String adminPassword;
    private final String adminFullName;

    AdminSeedRunner(
        UserRepository userRepository,
        RoleRepository roleRepository,
        PasswordEncoder passwordEncoder,
        AuditService auditService,
        @Value("${app.seed.admin-enabled:true}") boolean enabled,
        @Value("${app.seed.admin-email:admin@nhantech.vn}") String adminEmail,
        @Value("${app.seed.admin-password:Admin@123456}") String adminPassword,
        @Value("${app.seed.admin-full-name:Quản trị viên nhanTech}") String adminFullName
    ) {
        this.userRepository = userRepository;
        this.roleRepository = roleRepository;
        this.passwordEncoder = passwordEncoder;
        this.auditService = auditService;
        this.enabled = enabled;
        this.adminEmail = adminEmail;
        this.adminPassword = adminPassword;
        this.adminFullName = adminFullName;
    }

    @Override
    @Transactional
    public void run(ApplicationArguments args) {
        if (!enabled) {
            return;
        }
        long activeAdminCount = userRepository.countByRoleCodeAndStatus("ADMIN", UserStatus.ACTIVE);
        if (activeAdminCount > 0) {
            return;
        }

        String normalizedEmail = adminEmail.trim().toLowerCase(Locale.ROOT);
        if (userRepository.existsByEmailIgnoreCase(normalizedEmail)) {
            return;
        }

        RoleEntity adminRole = roleRepository.findByCode("ADMIN")
            .orElseThrow(() -> new IllegalStateException("Missing ADMIN role in database"));

        UserEntity admin = new UserEntity();
        admin.setEmail(normalizedEmail);
        admin.setPasswordHash(passwordEncoder.encode(adminPassword));
        admin.setFullName(adminFullName);
        admin.setStatus(UserStatus.ACTIVE);
        admin.setEmailVerified(true);
        admin.setEmailVerifiedAt(Instant.now());
        admin.setRoles(Set.of(adminRole));

        UserEntity saved = userRepository.save(admin);
        auditService.record(AuditCommand.success(
            saved.getId(),
            saved.getEmail(),
            "ADMIN_SEEDED",
            "USER",
            String.valueOf(saved.getId()),
            "Seeded initial ADMIN account",
            "127.0.0.1"
        ));
        log.info("Seeded initial ADMIN account: {}", saved.getEmail());
    }
}
