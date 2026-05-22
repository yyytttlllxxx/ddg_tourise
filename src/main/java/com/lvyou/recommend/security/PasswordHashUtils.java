package com.lvyou.recommend.security;

import org.bouncycastle.crypto.generators.SCrypt;
import org.springframework.util.StringUtils;

import javax.crypto.SecretKeyFactory;
import javax.crypto.spec.PBEKeySpec;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.SecureRandom;
import java.util.HexFormat;

public final class PasswordHashUtils {

    private static final SecureRandom RANDOM = new SecureRandom();
    private static final String SALT_CHARS = "abcdefghijklmnopqrstuvwxyzABCDEFGHIJKLMNOPQRSTUVWXYZ0123456789";

    private PasswordHashUtils() {
    }

    public static String generatePasswordHash(String password) {
        String salt = randomSalt(16);
        int n = 32768;
        int r = 8;
        int p = 1;
        byte[] derived = SCrypt.generate(
            password.getBytes(StandardCharsets.UTF_8),
            salt.getBytes(StandardCharsets.UTF_8),
            n,
            r,
            p,
            64
        );
        String hash = HexFormat.of().formatHex(derived);
        return "scrypt:" + n + ":" + r + ":" + p + "$" + salt + "$" + hash;
    }

    public static boolean checkPasswordHash(String storedHash, String password) {
        if (!StringUtils.hasText(storedHash) || password == null) {
            return false;
        }

        try {
            if (storedHash.startsWith("scrypt:")) {
                return verifyScrypt(storedHash, password);
            }
            if (storedHash.startsWith("pbkdf2:")) {
                return verifyPbkdf2(storedHash, password);
            }
        } catch (Exception ignore) {
            return false;
        }
        return false;
    }

    private static boolean verifyScrypt(String storedHash, String password) {
        String[] parts = storedHash.split("\\$");
        if (parts.length != 3) {
            return false;
        }

        String[] method = parts[0].split(":");
        if (method.length != 4) {
            return false;
        }

        int n = Integer.parseInt(method[1]);
        int r = Integer.parseInt(method[2]);
        int p = Integer.parseInt(method[3]);
        String salt = parts[1];
        byte[] expected = HexFormat.of().parseHex(parts[2]);

        byte[] actual = SCrypt.generate(
            password.getBytes(StandardCharsets.UTF_8),
            salt.getBytes(StandardCharsets.UTF_8),
            n,
            r,
            p,
            expected.length
        );

        return MessageDigest.isEqual(actual, expected);
    }

    private static boolean verifyPbkdf2(String storedHash, String password) throws Exception {
        String[] parts = storedHash.split("\\$");
        if (parts.length != 3) {
            return false;
        }

        String[] method = parts[0].split(":");
        if (method.length < 3) {
            return false;
        }

        String algorithm = method[1];
        int iterations = Integer.parseInt(method[2]);
        if (!"sha256".equalsIgnoreCase(algorithm)) {
            return false;
        }

        String salt = parts[1];
        byte[] expected = HexFormat.of().parseHex(parts[2]);

        PBEKeySpec spec = new PBEKeySpec(password.toCharArray(), salt.getBytes(StandardCharsets.UTF_8), iterations, expected.length * 8);
        SecretKeyFactory skf = SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256");
        byte[] actual = skf.generateSecret(spec).getEncoded();
        return MessageDigest.isEqual(actual, expected);
    }

    private static String randomSalt(int length) {
        StringBuilder sb = new StringBuilder(length);
        for (int i = 0; i < length; i++) {
            sb.append(SALT_CHARS.charAt(RANDOM.nextInt(SALT_CHARS.length())));
        }
        return sb.toString();
    }
}
