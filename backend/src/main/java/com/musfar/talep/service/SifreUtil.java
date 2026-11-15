package com.musfar.talep.service;

import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.HexFormat;

public final class SifreUtil {

    private static final PasswordEncoder ENCODER = new BCryptPasswordEncoder(11);
    private static final int LEGACY_HASH_LENGTH = 64;

    private SifreUtil() {
    }

    public static String hash(String sifre) {
        return ENCODER.encode(sifre);
    }

    public static boolean eskiHashMi(String hash) {
        return hash != null && hash.length() == LEGACY_HASH_LENGTH
                && hash.chars().allMatch(c -> (c >= '0' && c <= '9') || (c >= 'a' && c <= 'f'));
    }

    public static boolean dogrula(String sifre, String hash) {
        if (hash == null) {
            return false;
        }
        if (eskiHashMi(hash)) {
            return sha256(sifre).equals(hash);
        }
        return ENCODER.matches(sifre, hash);
    }

    public static boolean bcryptMi(String hash) {
        return hash != null && !eskiHashMi(hash);
    }

    private static String sha256(String sifre) {
        try {
            MessageDigest md = MessageDigest.getInstance("SHA-256");
            byte[] hash = md.digest(sifre.getBytes(StandardCharsets.UTF_8));
            return HexFormat.of().formatHex(hash);
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException("SHA-256 algoritması mevcut değil.", e);
        }
    }
}