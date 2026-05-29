package com.xiuxian.game.account.service;

import cn.hutool.crypto.SecureUtil;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.stereotype.Service;

@Service
public class PasswordHashService {

    private static final String BCRYPT_PREFIX = "{bcrypt}";
    private static final String LEGACY_SHA256_PREFIX = "{sha256}";

    private final BCryptPasswordEncoder encoder = new BCryptPasswordEncoder(12);

    public String hash(String password) {
        return BCRYPT_PREFIX + encoder.encode(password);
    }

    public boolean matches(String password, String storedHash) {
        if (storedHash == null || storedHash.isBlank()) {
            return false;
        }
        if (storedHash.startsWith(BCRYPT_PREFIX)) {
            return encoder.matches(password, storedHash.substring(BCRYPT_PREFIX.length()));
        }
        if (storedHash.startsWith(LEGACY_SHA256_PREFIX)) {
            return legacyHash(password).equals(storedHash.substring(LEGACY_SHA256_PREFIX.length()));
        }
        return legacyHash(password).equals(storedHash);
    }

    public boolean needsRehash(String storedHash) {
        return storedHash == null || !storedHash.startsWith(BCRYPT_PREFIX);
    }

    private String legacyHash(String password) {
        return SecureUtil.sha256("xiuxian:" + password);
    }
}
