package com.infosys.vms.config;

import com.infosys.vms.entity.Permission;
import com.infosys.vms.entity.Role;
import com.infosys.vms.entity.User;
import com.infosys.vms.enums.PermissionAction;
import com.infosys.vms.enums.UserRole;
import com.infosys.vms.repository.PermissionRepository;
import com.infosys.vms.repository.RoleRepository;
import com.infosys.vms.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.CommandLineRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;

import java.util.HashSet;
import java.util.List;
import java.util.Set;

@Component
@RequiredArgsConstructor
@Slf4j
public class DataInitializer implements CommandLineRunner {

    private final UserRepository userRepository;
    private final RoleRepository roleRepository;
    private final PermissionRepository permissionRepository;
    private final PasswordEncoder passwordEncoder;

    @Override
    public void run(String... args) {
        seedPermissions();
        seedRoles();
        seedDefaultUsers();
    }

    private void seedDefaultUsers() {
        if (!userRepository.existsByEmail("admin@vms.com")) {
            User admin = User.builder()
                    .name("System Administrator")
                    .email("admin@vms.com")
                    .password(passwordEncoder.encode("Admin@123"))
                    .role(UserRole.ADMIN)
                    .isActive(true)
                    .isLocked(false)
                    .failedLoginAttempts(0)
                    .build();
            userRepository.save(admin);
            log.info("Created default ADMIN user: admin@vms.com / Admin@123");
        }
        if (!userRepository.existsByEmail("manager@vms.com")) {
            User m = User.builder()
                    .name("Procurement Manager")
                    .email("manager@vms.com")
                    .password(passwordEncoder.encode("Manager@123"))
                    .role(UserRole.PROCUREMENT_MANAGER)
                    .isActive(true)
                    .isLocked(false)
                    .failedLoginAttempts(0)
                    .build();
            userRepository.save(m);
            log.info("Created default PROCUREMENT_MANAGER: manager@vms.com / Manager@123");
        }
        if (!userRepository.existsByEmail("compliance@vms.com")) {
            User c = User.builder()
                    .name("Compliance Officer")
                    .email("compliance@vms.com")
                    .password(passwordEncoder.encode("Compliance@123"))
                    .role(UserRole.COMPLIANCE_OFFICER)
                    .isActive(true)
                    .isLocked(false)
                    .failedLoginAttempts(0)
                    .build();
            userRepository.save(c);
            log.info("Created default COMPLIANCE_OFFICER: compliance@vms.com / Compliance@123");
        }
    }

    private void seedPermissions() {
        List<String> modules = List.of("VENDOR", "RFQ", "QUOTATION", "PO", "AUDIT", "USER", "ROLE", "ANALYTICS");
        for (String m : modules) {
            for (PermissionAction a : PermissionAction.values()) {
                if (permissionRepository.findByModuleAndAction(m, a).isEmpty()) {
                    permissionRepository.save(Permission.builder().module(m).action(a).build());
                }
            }
        }
    }

    private void seedRoles() {
        Set<Permission> all = new HashSet<>(permissionRepository.findAll());
        for (UserRole role : UserRole.values()) {
            if (roleRepository.findByRoleName(role.name()).isEmpty()) {
                Role r = Role.builder()
                        .roleName(role.name())
                        .isSystemDefault(true)
                        .permissions(role == UserRole.ADMIN ? all : new HashSet<>())
                        .build();
                roleRepository.save(r);
            }
        }
    }
}
