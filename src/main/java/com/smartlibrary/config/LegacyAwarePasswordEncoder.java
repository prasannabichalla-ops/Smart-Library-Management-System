package com.smartlibrary.config;

import com.smartlibrary.util.WerkzeugPasswordHasher;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;

/**
 * Password encoder used by the whole app.
 *
 *  - NEW passwords are hashed with BCrypt (strong, industry standard).
 *  - OLD passwords from the Flask app (Werkzeug scrypt/pbkdf2) are still accepted.
 *  - After an old-style student logs in successfully, Spring asks
 *    upgradeEncoding(); we answer "true" and the password is re-saved as BCrypt.
 */
public class LegacyAwarePasswordEncoder implements PasswordEncoder {

    private final BCryptPasswordEncoder bcrypt = new BCryptPasswordEncoder(10);

    @Override
    public String encode(CharSequence rawPassword) {
        return bcrypt.encode(rawPassword);
    }

    @Override
    public boolean matches(CharSequence rawPassword, String storedHash) {
        if (rawPassword == null || storedHash == null) {
            return false;
        }
        if (WerkzeugPasswordHasher.isWerkzeugHash(storedHash)) {
            return WerkzeugPasswordHasher.matches(rawPassword.toString(), storedHash);
        }
        if (storedHash.startsWith("$2")) {
            return bcrypt.matches(rawPassword, storedHash);
        }
        return false;
    }

    @Override
    public boolean upgradeEncoding(String storedHash) {
        return WerkzeugPasswordHasher.isWerkzeugHash(storedHash);
    }
}
