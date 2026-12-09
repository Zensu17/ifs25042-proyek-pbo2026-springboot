package org.delcom.ifs25042springbootcrisissim.domain;

import org.delcom.ifs25042springbootcrisissim.domain.exception.DomainException;
import org.delcom.ifs25042springbootcrisissim.domain.exception.ValidationException;

import javax.crypto.SecretKeyFactory;
import javax.crypto.spec.PBEKeySpec;
import java.security.GeneralSecurityException;
import java.security.MessageDigest;
import java.security.SecureRandom;
import java.util.Arrays;
import java.util.Base64;
import java.util.HexFormat;

public final class PasswordHasher {

    private static final String PREFIX = "pbkdf2$";
    private static final int ITERATIONS = 210_000;
    private static final int SALT_LENGTH_BYTES = 16;
    private static final int KEY_LENGTH_BITS = 256;
    private static final SecureRandom RANDOM = new SecureRandom();

    private PasswordHasher() {
    }

    public static String hash(String rawPassword) {
        if (rawPassword == null || rawPassword.isBlank()) {
            throw new ValidationException("Password tidak boleh kosong.");
        }

        byte[] salt = new byte[SALT_LENGTH_BYTES];
        RANDOM.nextBytes(salt);
        byte[] derivedKey = deriveKey(rawPassword, salt, ITERATIONS);
        Base64.Encoder encoder = Base64.getEncoder();
        return PREFIX + ITERATIONS + "$" + encoder.encodeToString(salt) + "$"
                + encoder.encodeToString(derivedKey);
    }

    public static boolean needsUpgrade(String storedHash) {
        return storedHash == null || !storedHash.startsWith(PREFIX);
    }

    public static boolean verify(String rawPassword, String storedHash) {
        if (rawPassword == null || rawPassword.isBlank() || storedHash == null || storedHash.isBlank()) {
            return false;
        }

        if (storedHash.startsWith(PREFIX)) {
            return verifyPbkdf2(rawPassword, storedHash);
        }
        return verifyLegacySha256(rawPassword, storedHash);
    }

    private static boolean verifyPbkdf2(String rawPassword, String storedHash) {
        try {
            String[] parts = storedHash.split("\\$", -1);
            if (parts.length != 4 || Integer.parseInt(parts[1]) != ITERATIONS) {
                return false;
            }

            Base64.Decoder decoder = Base64.getDecoder();
            byte[] salt = decoder.decode(parts[2]);
            byte[] expected = decoder.decode(parts[3]);
            if (salt.length != SALT_LENGTH_BYTES || expected.length != KEY_LENGTH_BITS / 8) {
                return false;
            }
            return MessageDigest.isEqual(expected, deriveKey(rawPassword, salt, ITERATIONS));
        } catch (IllegalArgumentException ex) {
            return false;
        }
    }

    private static boolean verifyLegacySha256(String rawPassword, String storedHash) {
        if (!storedHash.matches("[0-9a-fA-F]{64}")) {
            return false;
        }
        try {
            byte[] expected = HexFormat.of().parseHex(storedHash);
            byte[] actual = MessageDigest.getInstance("SHA-256").digest(
                    rawPassword.getBytes(java.nio.charset.StandardCharsets.UTF_8));
            return MessageDigest.isEqual(actual, expected);
        } catch (GeneralSecurityException | IllegalArgumentException ex) {
            return false;
        }
    }

    private static byte[] deriveKey(String rawPassword, byte[] salt, int iterations) {
        char[] passwordChars = rawPassword.toCharArray();
        PBEKeySpec keySpec = new PBEKeySpec(passwordChars, salt, iterations, KEY_LENGTH_BITS);
        try {
            return SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256")
                    .generateSecret(keySpec)
                    .getEncoded();
        } catch (GeneralSecurityException ex) {
            throw new DomainException("Algoritma hash password tidak tersedia.", ex);
        } finally {
            keySpec.clearPassword();
            Arrays.fill(passwordChars, '\0');
        }
    }
}

