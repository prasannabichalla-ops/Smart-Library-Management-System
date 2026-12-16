package com.smartlibrary.config;

import com.smartlibrary.model.User;
import com.smartlibrary.repository.UserRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.core.annotation.Order;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;

import java.util.Locale;
import java.util.Optional;

/**
 * Creates / updates YOUR administrator account when the app starts.
 *
 * Your email and password are NOT written in the source code. You give them to the app through
 * two environment variables (see start.bat):
 *     SMARTLIB_ADMIN_EMAIL      e.g. you@example.com
 *     SMARTLIB_ADMIN_PASSWORD   at least 8 characters
 * The password is stored only as a BCrypt hash in the database.
 * To change the admin password later, start the app again with a new SMARTLIB_ADMIN_PASSWORD.
 */
@Component
@Order(2)
public class AdminBootstrap implements ApplicationRunner {

    private static final Logger log = LoggerFactory.getLogger(AdminBootstrap.class);
    private static final String DEMO_EMAIL = "admin@library.com";
    private static final String DEMO_PASSWORD = "admin123";

    private final UserRepository users;
    private final PasswordEncoder encoder;

    @Value("${smartlibrary.admin.email:}")
    private String adminEmail;
    @Value("${smartlibrary.admin.password:}")
    private String adminPassword;
    @Value("${smartlibrary.admin.name:Library Admin}")
    private String adminName;
    @Value("${smartlibrary.admin.remove-demo-admin:true}")
    private boolean removeDemoAdmin;

    public AdminBootstrap(UserRepository users, PasswordEncoder encoder) {
        this.users = users;
        this.encoder = encoder;
    }

    @Override
    public void run(ApplicationArguments args) {
        String email = adminEmail == null ? "" : adminEmail.trim().toLowerCase(Locale.ROOT);
        String password = adminPassword == null ? "" : adminPassword;

        if (email.isEmpty() && password.isEmpty()) {
            warnAboutDemoAdmin();
            return;
        }
        if (email.isEmpty() || password.isEmpty()) {
            log.error("ADMIN SETUP SKIPPED: set BOTH SMARTLIB_ADMIN_EMAIL and SMARTLIB_ADMIN_PASSWORD.");
            return;
        }
        if (!email.matches("^[^@\\s]+@[^@\\s]+\\.[^@\\s]+$")) {
            log.error("ADMIN SETUP SKIPPED: SMARTLIB_ADMIN_EMAIL is not a valid email address.");
            return;
        }
        if (password.length() < 8 || password.length() > 64) {
            log.error("ADMIN SETUP SKIPPED: the admin password must be 8 to 64 characters long.");
            return;
        }

        Optional<User> existing = users.findByEmail(email);
        if (existing.isPresent()) {
            User u = existing.get();
            if (!u.isAdmin()) {
                log.error("ADMIN SETUP SKIPPED: {} already exists as a STUDENT account. "
                        + "Choose a different admin email.", email);
                return;
            }
            if (!encoder.matches(password, u.getPassword())) {
                users.updatePassword(u.getId(), encoder.encode(password));
                log.info("Admin password updated for {}.", email);
            } else {
                log.info("Admin account {} is ready.", email);
            }
        } else {
            User admin = new User();
            admin.setName(adminName == null || adminName.isBlank() ? "Library Admin" : adminName.trim());
            admin.setEmail(email);
            admin.setPassword(encoder.encode(password));
            admin.setRole("admin");
            users.insert(admin);
            log.info("Admin account created for {}.", email);
        }

        if (removeDemoAdmin && !DEMO_EMAIL.equalsIgnoreCase(email)) {
            users.findByEmail(DEMO_EMAIL).filter(User::isAdmin).ifPresent(demo -> {
                users.deleteById(demo.getId());
                log.info("The demo admin account ({}) was removed because your own admin is configured.", DEMO_EMAIL);
            });
        }
    }

    private void warnAboutDemoAdmin() {
        users.findByEmail(DEMO_EMAIL).filter(User::isAdmin).ifPresent(demo -> {
            if (encoder.matches(DEMO_PASSWORD, demo.getPassword())) {
                log.warn("The demo admin ({} / default password) is still active. "
                        + "Set SMARTLIB_ADMIN_EMAIL and SMARTLIB_ADMIN_PASSWORD (use start.bat) to use your own admin.",
                        DEMO_EMAIL);
            }
        });
    }
}
