package com.nhauyen.flower.config;

import com.nhauyen.flower.entity.User;
import com.nhauyen.flower.repository.UserRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.CommandLineRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import org.springframework.util.StringUtils;

@Component
public class DataSeeder implements CommandLineRunner {

    private static final Logger log = LoggerFactory.getLogger(DataSeeder.class);

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;

    @Value("${app.admin.seed-enabled:true}")
    private boolean seedEnabled;

    @Value("${app.admin.username:admin}")
    private String adminUsername;

    @Value("${app.admin.password:}")
    private String adminPassword;

    @Value("${app.admin.email:admin@nhauyenflower.local}")
    private String adminEmail;

    public DataSeeder(UserRepository userRepository, PasswordEncoder passwordEncoder) {
        this.userRepository = userRepository;
        this.passwordEncoder = passwordEncoder;
    }

    @Override
    public void run(String... args) {
        if (!seedEnabled) {
            return;
        }
        if (userRepository.findByUsername(adminUsername) != null) {
            return;
        }
        if (!StringUtils.hasText(adminPassword)) {
            log.warn("Bo qua tao tai khoan admin mac dinh vi chua cau hinh app.admin.password (APP_ADMIN_PASSWORD).");
            return;
        }

        User admin = new User();
        admin.setUsername(adminUsername);
        admin.setPassword(passwordEncoder.encode(adminPassword));
        admin.setFullName("Quản Trị Viên");
        admin.setEmail(StringUtils.hasText(adminEmail) ? adminEmail.trim().toLowerCase() : null);
        admin.setRole("ADMIN");

        userRepository.save(admin);
        log.info("Da khoi tao tai khoan admin mac dinh '{}'.", adminUsername);
    }
}
