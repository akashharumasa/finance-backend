package com.vignesh.finance.config;

import com.vignesh.finance.entity.Role;
import com.vignesh.finance.entity.User;
import com.vignesh.finance.enums.RoleType;
import com.vignesh.finance.enums.UserStatus;
import com.vignesh.finance.repository.RoleRepository;
import com.vignesh.finance.repository.UserRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.CommandLineRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;

import java.util.HashSet;
import java.util.Set;

@Component
public class DataInitializer implements CommandLineRunner {

    @Autowired
    private RoleRepository roleRepository;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private PasswordEncoder passwordEncoder;

    @Override
    public void run(String... args) throws Exception {
        // Step 1: Create roles if they don't exist
        createRoleIfNotFound(RoleType.ADMIN, "Administrator with full access");
        createRoleIfNotFound(RoleType.ANALYST, "Can view and analyze records");
        createRoleIfNotFound(RoleType.VIEWER, "Can only view dashboard summaries");

        // Step 2: Create default admin user if no users exist
        if (userRepository.count() == 0) {
            createDefaultAdmin();
            System.out.println("========================================");
            System.out.println("Default admin created!");
            System.out.println("Username: admin");
            System.out.println("Password: admin123");
            System.out.println("========================================");
        }
    }

    private void createRoleIfNotFound(RoleType name, String description) {
        if (!roleRepository.existsByName(name)) {
            Role role = new Role();
            role.setName(name);
            role.setDescription(description);
            roleRepository.save(role);
            System.out.println("Created role: " + name);
        }
    }

    private void createDefaultAdmin() {
        Role adminRole = roleRepository.findByName(RoleType.ADMIN)
                .orElseThrow(() -> new RuntimeException("Admin role not found"));

        User admin = new User();
        admin.setUsername("admin");
        admin.setEmail("admin@finance.com");
        admin.setPassword(passwordEncoder.encode("admin123"));
        admin.setStatus(UserStatus.ACTIVE);

        Set<Role> roles = new HashSet<>();
        roles.add(adminRole);
        admin.setRoles(roles);

        userRepository.save(admin);
    }
}