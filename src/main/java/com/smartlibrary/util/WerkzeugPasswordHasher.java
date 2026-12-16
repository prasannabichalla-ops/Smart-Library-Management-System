package com.smartlibrary.util;

import org.bouncycastle.crypto.generators.SCrypt;

import javax.crypto.SecretKeyFactory;
import javax.crypto.spec.PBEKeySpec;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;

/**
 * Checks passwords that were hashed by the OLD Python/Flask app (Werkzeug).
 *
 * Your existing students have hashes that look like:
 *     scrypt:32768:8:1$SALT$HEXHASH
 * Older Werkzeug versions used:
 *     pbkdf2:sha256:600000$SALT$HEXHASH
 *
 * This class lets those students keep logging in with their current password.
 * It only CHECKS passwords. New passwords are hashed with BCrypt instead.
 */
public final class WerkzeugPasswordHasher {

    private WerkzeugPasswordHasher() {
    }

    /** True if the stored text looks like a Werkzeug hash. */
    public static boolean isWerkzeugHash(String stored) {
        return stored != null
                && (stored.startsWith("scrypt:") || stored.startsWith("pbkdf2:"))
                && stored.split("\\$", -1).length == 3;
    }

    /** Returns true when rawPassword matches the stored Werkzeug hash. */
    public static boolean matches(String rawPassword, String stored) {
        if (rawPassword == null || !isWerkzeugHash(stored)) {
            return false;
        }
        try {
            String[] parts = stored.split("\\$", -1);
            String[] method = parts[0].split(":");
            String salt = parts[1];
            String expectedHex = parts[2];

            String actualHex;
            if (method[0].equals("scrypt")) {
                // Format: scrypt:N:r:p
                int n = Integer.parseInt(method[1]);
                int r = Integer.parseInt(method[2]);
                int p = Integer.parseInt(method[3]);
                byte[] out = SCrypt.generate(
                        rawPassword.getBytes(StandardCharsets.UTF_8),
                        salt.getBytes(StandardCharsets.UTF_8),
                        n, r, p, expectedHex.length() / 2);
                actualHex = toHex(out);
            } else {
                // Format: pbkdf2:sha256:ITERATIONS
                String digest = method[1];
                int iterations = Integer.parseInt(method[2]);
                int keyBits = expectedHex.length() * 4;
                String algorithm;
                switch (digest) {
                    case "sha1" -> algorithm = "PBKDF2WithHmacSHA1";
                    case "sha256" -> algorithm = "PBKDF2WithHmacSHA256";
                    case "sha512" -> algorithm = "PBKDF2WithHmacSHA512";
                    default -> {
                        return false;
                    }
                }
                PBEKeySpec spec = new PBEKeySpec(
                        rawPassword.toCharArray(),
                        salt.getBytes(StandardCharsets.UTF_8),
                        iterations, keyBits);
                byte[] out = SecretKeyFactory.getInstance(algorithm).generateSecret(spec).getEncoded();
                actualHex = toHex(out);
            }
            // Constant-time comparison
            return MessageDigest.isEqual(
                    actualHex.getBytes(StandardCharsets.UTF_8),
                    expectedHex.toLowerCase().getBytes(StandardCharsets.UTF_8));
        } catch (Exception e) {
            // Any problem (bad format, etc.) simply means "no match".
            return false;
        }
    }

    private static String toHex(byte[] bytes) {
        StringBuilder sb = new StringBuilder(bytes.length * 2);
        for (byte b : bytes) {
            sb.append(String.format("%02x", b));
        }
        return sb.toString();
    }
}
