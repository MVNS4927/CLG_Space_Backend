package com.clgspace.config;

import com.clgspace.entity.User;
import com.clgspace.enums.Enums.*;
import com.clgspace.repository.*;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.*;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

@Component
public class AdminSeeder implements ApplicationRunner {
    private final UserRepository users;
    private final RoleRepository roles;
    private final PasswordEncoder encoder;
    private final String email, password;

    public AdminSeeder(UserRepository users, RoleRepository roles, PasswordEncoder encoder,
            @Value("${app.admin-email}") String email, @Value("${app.admin-password}") String password) {
        this.users = users; this.roles = roles; this.encoder = encoder; this.email = email; this.password = password;
    }

    @Override @Transactional
    public void run(ApplicationArguments args) {
        if (users.existsByEmailIgnoreCase(email)) return;
        if (password.length() < 12) throw new IllegalStateException("ADMIN_PASSWORD must be at least 12 characters");
        var u = new User();
        u.firstName = "Super"; u.lastName = "Admin"; u.collegeId = "SUPERADMIN"; u.department = Department.OTHER;
        u.mobile = "9000000000"; u.email = email.toLowerCase(); u.passwordHash = encoder.encode(password); u.status = UserStatus.ACTIVE;
        u.roles.add(roles.findByName("SUPERADMIN"));
        users.save(u);
    }
}
