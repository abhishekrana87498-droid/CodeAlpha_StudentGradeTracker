package com.codealpha.gradetracker.util;

import java.nio.charset.StandardCharsets;
import java.security.*;
import java.util.Base64;
import javax.crypto.SecretKeyFactory;
import javax.crypto.spec.PBEKeySpec;

/** PBKDF2WithHmacSHA256 with a per-user salt and constant-time comparison. Plain passwords are never stored. */
public final class PasswordHasher {
    private static final int ITERATIONS = 120_000;

    private PasswordHasher() { }

    public static String newSalt() {
        byte[] salt = new byte[16];
        new SecureRandom().nextBytes(salt);
        return Base64.getEncoder().encodeToString(salt);
    }

    public static String hash(char[] password, String saltBase64) {
        try {
            PBEKeySpec spec = new PBEKeySpec(password, Base64.getDecoder().decode(saltBase64), ITERATIONS, 256);
            return Base64.getEncoder().encodeToString(
                    SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256").generateSecret(spec).getEncoded());
        } catch (GeneralSecurityException e) {
            throw new IllegalStateException("Password hashing is not available", e);
        }
    }

    public static boolean matches(char[] password, String saltBase64, String expectedBase64) {
        return MessageDigest.isEqual(hash(password, saltBase64).getBytes(StandardCharsets.UTF_8),
                expectedBase64.getBytes(StandardCharsets.UTF_8));
    }
}
