package com.se.project.resaleplatform.utils;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;

/**
 * 密码摘要：MD5(密码 + 盐)，课程项目够用；要上生产请换 BCrypt。
 */
public class PasswordUtils {

    private static final String SALT = "resale";

    public static String encrypt(String password) {
        return md5(password + SALT);
    }

    public static boolean matches(String rawPassword, String encrypted) {
        return encrypted != null && encrypted.equals(encrypt(rawPassword));
    }

    private static String md5(String text) {
        try {
            MessageDigest md = MessageDigest.getInstance("MD5");
            byte[] bytes = md.digest(text.getBytes(StandardCharsets.UTF_8));
            StringBuilder sb = new StringBuilder();
            for (byte b : bytes) {
                sb.append(String.format("%02x", b));
            }
            return sb.toString();
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException("MD5 不可用", e);
        }
    }
}
