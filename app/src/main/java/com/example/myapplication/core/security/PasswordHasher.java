package com.example.myapplication.core.security;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;

/**
 * Tiện ích băm và xác minh mật khẩu bằng SHA-256 (có salt ứng dụng).
 */
public final class PasswordHasher {

    private static final String APP_SALT = "giathub_aosach_salt_v1:";

    private PasswordHasher() {
    }

    public static String hash(String rawPassword) {
        if (rawPassword == null) return "";
        try {
            MessageDigest md = MessageDigest.getInstance("SHA-256");
            byte[] digest = md.digest((APP_SALT + rawPassword).getBytes(StandardCharsets.UTF_8));
            StringBuilder sb = new StringBuilder(digest.length * 2);
            for (byte b : digest) {
                sb.append(String.format("%02x", b & 0xff));
            }
            return sb.toString();
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException("SHA-256 not available", e);
        }
    }

    public static boolean verify(String rawPassword, String storedHash) {
        if (rawPassword == null || storedHash == null || storedHash.isEmpty()) {
            return false;
        }
        String candidate = hash(rawPassword);
        if (candidate.length() != storedHash.length()) {
            return false;
        }
        int diff = 0;
        for (int i = 0; i < candidate.length(); i++) {
            diff |= candidate.charAt(i) ^ storedHash.charAt(i);
        }
        return diff == 0;
    }
}
